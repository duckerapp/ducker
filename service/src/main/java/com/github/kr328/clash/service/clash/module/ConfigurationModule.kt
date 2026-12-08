package com.github.kr328.clash.service.clash.module

import com.github.kr328.clash.service.store.UserRulesStore
import android.app.Service
import android.content.Intent
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.ConfigurationOverride
import com.github.kr328.clash.service.ProfileProcessor
import com.github.kr328.clash.service.StatusProvider
import com.github.kr328.clash.service.keepGlobalOffDirect
import com.github.kr328.clash.service.data.ImportedDao
import com.github.kr328.clash.service.data.SelectionDao
import com.github.kr328.clash.service.data.carriedSelections
import com.github.kr328.clash.service.model.CoreConfig
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.AgeKeys
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.util.sendProfileLoaded
import com.github.kr328.clash.service.util.sendProfileUpdateFailed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.*

/**
 * Загрузка конфига в ядро — одна за раз: для туннеля и для замера узлов без туннеля (D-63).
 *
 * Замер защищался от туннеля только проверкой «туннель запущен», а его запрос мог
 * проскочить за мгновение до создания службы туннеля. Тогда туннель снимал с ядра правки
 * замера (DNS ядра и порты выключены), замер тут же накладывал их снова, и туннель грузил
 * конфиг уже с ними — без DNS ядра. Под замком проверка и загрузка идут подряд (D-110).
 */
internal val configLoadLock = Mutex()

/**
 * The subscription whose config is in the core, set under [configLoadLock]. A pick is saved under it: the active one
 * changes before its config has loaded, and a pick made from the screen of the one before overwrote the new one's.
 */
@Volatile
internal var coreProfile: UUID? = null
    set(value) {
        field = value
        coreConfig = CoreConfig(value, coreConfig.load + 1)
    }

/**
 * [coreProfile] for the screens, with a count of the configs the core has taken: a list read across a load mixed two
 * configs, and one read while the selection had moved on was filed under the new subscription.
 */
@Volatile
internal var coreConfig = CoreConfig()
    private set

/**
 * Whether events that came in together need [current] loaded: a switch, a change of settings (null) or news of the
 * loaded subscription itself, such as its update; not when each one is about another subscription.
 */
internal fun needsLoad(current: UUID, loaded: UUID?, changed: List<UUID?>): Boolean =
    current != loaded || changed.any { it == null || it == loaded }

class ConfigurationModule(
    service: Service,
    private val applyConfig: (UUID, apply: () -> Unit) -> Unit,
) : Module<ConfigurationModule.LoadException>(service) {
    data class LoadException(val message: String)

    private val store = ServiceStore(service)
    private val reload = Channel<Unit>(Channel.CONFLATED)

    /** Конфиг туннеля уже в ядре: по нему служба решает, перемерять ли узлы (D-110). */
    @Volatile
    var ready = false
        private set

    /** Зовётся после каждой удачной загрузки, уже после [ready] (D-110). */
    var onLoaded: (() -> Unit)? = null

    override suspend fun run() {
        val broadcasts = receiveBroadcast {
            addAction(Intents.ACTION_PROFILE_CHANGED)
            addAction(Intents.ACTION_OVERRIDE_CHANGED)
        }

        var loaded: UUID? = null
        var loadedTemplate = ""

        reload.trySend(Unit)

        fun Intent.changed(): UUID? =
            if (action == Intents.ACTION_PROFILE_CHANGED) UUID.fromString(getStringExtra(Intents.EXTRA_UUID)) else null

        while (true) {
            val changed = mutableListOf(select<UUID?> {
                broadcasts.onReceive { it.changed() }
                reload.onReceive { null }
            })

            // What came during the last load is answered by one load, which reads all it announced: two picks in a row
            // loaded the second subscription twice, closing its connections again.
            while (true) changed += (broadcasts.tryReceive().getOrNull() ?: break).changed()
            if (reload.tryReceive().isSuccess) changed += null

            try {
                val current = store.activeProfile
                    ?: throw NullPointerException(Failure.NO_PROFILE)

                if (!needsLoad(current, loaded, changed))
                    continue

                val active = ImportedDao().queryByUUID(current)
                    ?: throw NullPointerException(Failure.NO_PROFILE)

                // Сведения провайдера лежат файлом в каталоге профиля, а не в базе (D-32).
                // Read with the config under publishLock below: read before it, an update published in between
                // loaded its config with the previous revision's flags (audit M3).
                lateinit var provider: ProviderInfo
                var switched = false

                fun ConfigurationOverride.forProfile(): ConfigurationOverride {
                    // `ducker-local-proxy: off` — провайдер просит туннель без входов локального
                    // прокси (D-218): порты и `listeners` закрываем оверрайдом, файл конфига не трогаем.
                    // ponytail: `tunnels`, `ss-config`, `vmess-config` и `tuic-server` остаются как в
                    // конфиге — в подписках не встречались; понадобятся — такими же полями оверрайда.
                    val port = if (provider.localProxyOff) 0 else null

                    return copy(
                        mixedPort = port,
                        httpPort = port,
                        socksPort = port,
                        redirectPort = port,
                        tproxyPort = port,
                        listeners = if (provider.localProxyOff) emptyList() else null,
                        allowLan = null,
                        dns = dns.copy(listen = if (provider.localProxyOff) "" else null),
                        mode = if (switched || provider.globalHidden) null else mode,
                    )
                }

                configLoadLock.withLock {
                    // Замер узлов при выключенном туннеле глушит порты и DNS сессионным
                    // оверрайдом (D-63). Туннелю они нужны, поэтому снимаем — и только эти
                    // поля: в том же слоте живёт оверрайд веб-панели.
                    AgeKeys.apply()
                    val rules = UserRulesStore(service).raw(active.uuid)
                    val context = currentCoroutineContext()
                    var applied = false
                    var superseded = false

                    try {
                        // One revision of the directory: not between an update's two renames (D-643 2.5).
                        ProfileProcessor.publishLock.withLock {
                            val path = service.importedDir.resolve(active.uuid.toString())
                            provider = ProviderInfo.read(path)

                            // Режим, выбранный кнопкой на «Прокси», — выбор для этой подписки: при
                            // обновлении он остаётся, а у другой подписки действует её `mode` (D-143).
                            // Another configuration template of the same subscription is another config as well (D-493).
                            // `ducker-global: off` forbids changing the mode, so the config's `mode` applies (D-143 amendment).
                            switched = current != loaded || provider.template != loadedTemplate

                            val override = Clash.queryOverride(Clash.OverrideSlot.Session).forProfile()
                            Clash.withPreparedLoad(path, override, rules) { apply ->
                                context.ensureActive()
                                // Another subscription was picked during the parse, and its own event loads it next:
                                // applying this one only closed connections and restarted sessions on the way.
                                if (store.activeProfile != current) superseded = true
                                else applyConfig(current) { applied = true; apply() }
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException || e is TunModule.TunnelUnavailable) throw e

                        // Первая загрузка не удалась — ядру не с чем работать, служба остановится.
                        // Метка — чтобы главная назвала причиной конфиг, а не туннель (D-227).
                        if (!ready) throw Exception(Failure.LOAD + e.message)

                        // Повторная (обновилась подписка, поменяли настройку или своё правило):
                        // ядро не применяет конфиг, пока он не разобрался, и работает на прежнем
                        // (`config/load.go`, `Load`). Гасить из-за этого VPN — значит молча пустить
                        // трафик мимо него (аудит 2.9, D-207). Ошибку видно на карточке подписки.
                        Log.w("Profile ${active.name} reload failed, the previous config stays: ${e.message}")

                        // A refused switch leaves the core on the loaded subscription, so the selection goes back to
                        // it unless a newer pick came; else the screens showed one subscription and the core ran
                        // another (D-674).
                        val previous = loaded
                        if (previous != null && previous != current && !applied)
                            ProfileProcessor.restoreActive(service, refused = current, loaded = previous)

                        service.sendProfileUpdateFailed(current, Failure.RELOAD + e.message)

                        continue
                    }

                    if (superseded) {
                        Log.d("Profile ${active.name} superseded before it applied")

                        continue
                    }

                    Clash.patchOverride(Clash.OverrideSlot.Session, Clash.queryOverride(Clash.OverrideSlot.Session).forProfile())
                    Clash.setUserRules(rules)
                    ShareModule.providerClosed = provider.shareOff

                    // Marked only once in the core: after a failed load the core keeps the previous
                    // subscription, and the next good load of this one is still a switch (D-461).
                    loaded = current
                    coreProfile = current
                    loadedTemplate = provider.template

                    // Only a group of this config that refuses the pick: the other template mode's groups keep theirs.
                    val groups = Clash.queryGroupNames(false).toSet()
                    val remove = SelectionDao().carriedSelections(active.uuid, groups)
                        .filterNot { Clash.patchSelector(it.proxy, it.selected) }
                        .map { it.proxy }
                        .filter { it in groups }

                    SelectionDao().removeSelections(active.uuid, remove)

                    keepGlobalOffDirect(active.uuid)

                    // Another subscription: what is open goes through the nodes of the previous
                    // one and would stay there. A choice applied above closes only what its own
                    // group has on another member (D-300). The same one: a choice it refused (a node
                    // the update removed) closes nothing, so what is left on a way the config no
                    // longer has is closed here (audit M4).
                    if (ready) {
                        if (switched) Clash.closeAllConnections() else Clash.closeStaleConnections()
                    }
                }

                ready = true

                onLoaded?.invoke()

                // В шторке и на плитке должно стоять имя провайдера, а не имя подписки:
                // подписка обычно называется ссылкой, по которой её добавили.
                StatusProvider.currentProfile = provider.brandName
                    .ifBlank { provider.profileTitle }
                    .ifBlank { active.name }

                service.sendProfileLoaded(current)

                Log.d("Profile ${active.name} loaded")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return enqueueEvent(LoadException(e.message ?: "Unknown"))
            }
        }
    }
}
