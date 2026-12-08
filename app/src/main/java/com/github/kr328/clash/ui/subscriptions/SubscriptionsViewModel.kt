package com.github.kr328.clash.ui.subscriptions

import android.content.Context
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.service.backup.BackupBusyException
import kotlinx.coroutines.cancelChildren
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import java.util.concurrent.TimeUnit
import androidx.lifecycle.viewModelScope
import com.github.kr328.clash.core.model.FetchStatus
import com.github.kr328.clash.service.remote.IFetchObserver
import com.github.kr328.clash.service.remote.IProfileManager
import com.github.kr328.clash.service.remote.NativeFile
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.ui.config.ConfigDraft
import com.github.kr328.clash.ui.config.ConfigEdits
import com.github.kr328.clash.ui.config.ConfigResult
import com.github.kr328.clash.ui.config.configFile
import com.github.kr328.clash.ui.config.exportFileName
import com.github.kr328.clash.ui.config.readConfigText
import com.github.kr328.clash.ui.config.saveProfileConfig
import com.github.kr328.clash.ui.config.validate
import com.github.kr328.clash.ui.config.writeExport
import com.github.kr328.clash.ui.config.ConfigFileTooLargeException
import com.github.kr328.clash.ui.config.fileName
import com.github.kr328.clash.ui.config.readFile
import com.github.kr328.clash.ui.config.writeAtomically
import com.github.kr328.clash.ui.proxy.ProxyListStore
import com.github.kr328.clash.log.LogScrubber
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.service.util.outOfSpace
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.SubscriptionMirrors
import com.github.kr328.clash.service.util.writePending
import com.github.kr328.clash.service.util.sendOverrideChanged
import com.github.kr328.clash.service.store.UserRulesStore
import com.github.kr328.clash.service.store.ConfigAppsStore
import com.github.kr328.clash.service.store.ruledApps
import com.github.kr328.clash.service.model.UserRule
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.store.SOURCE_FILE
import com.github.kr328.clash.service.store.Announcement
import com.github.kr328.clash.service.store.AnnouncementStore
import com.github.kr328.clash.service.util.SubscriptionHeaders
import com.github.kr328.clash.remote.Remote
import com.github.kr328.clash.store.AppStore
import com.github.kr328.clash.ui.settings.SettingsStore
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withClash
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.rules.Bypass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/** What a local config's “⋯” shows (D-664): the menu, or a step it went on to without closing. */
data class LocalSheet(
    val uuid: UUID,
    /** The config file's size in bytes; `null` — not read (yet). */
    val size: Long? = null,
    val step: LocalStep = LocalStep.Menu,
    val busy: Boolean = false,
    /** How the step ended: «Сохранено в «X»», «Файл заменён»; the button says it after a check mark. */
    val done: String? = null,
    val error: String = "",
    /** «Заменить файл»: the chosen file's name and size; empty — none chosen. */
    val picked: String = "",
    val pickedSize: Long = 0,
)

enum class LocalStep { Menu, Export, Replace }

data class SubscriptionsState(
    /** In screen order: the active one, then favourites, then the rest (stage 19, package 4). */
    val profiles: List<Profile> = emptyList(),
    /** Subscriptions marked with a star in their “⋯”. */
    val favorites: Set<UUID> = emptySet(),
    /** Какая подписка сейчас обновляется — на её карточке показываем это. */
    val updating: UUID? = null,
    val sendHwid: Boolean = true,
    /** Почему не удалось обновить подписку. Пусто — прошлая попытка прошла или её не было. */
    val updateError: String = "",
    /** Какую подписку не удалось обновить: её имя — в карточке ошибки, «Не удалось» — на её кнопке. */
    val updateErrorFor: UUID? = null,
    /** Что именно не удалось — по этому карточка выбирает заголовок и кнопку (D-227). */
    val updateFailure: Failure? = null,
    val hwid: String = "",
    val loaded: Boolean = false,
    /**
     * The list could not be read, and the phone is out of space: the subscriptions are there, but their database
     * does not open. Home says so instead of the welcome (Q-104).
     */
    val outOfSpace: Boolean = false,
    /** Открыт ли диалог добавления и что в нём происходит. */
    val adding: Boolean = false,
    val input: String = "",
    /** The provider's mirrors that came with a link (stage 21, package 3): only while [input] is that very link. */
    val given: InstallLink? = null,
    val addError: String = "",
    /**
     * The provider's age key for an encrypted subscription (Remnawave's response rules). Its field shows only once a
     * download said the subscription is encrypted, or while a key is set: almost nobody needs it.
     */
    val addKey: String = "",
    val addKeyShown: Boolean = false,
    /** The picked OpenVPN file asks for a username and password (D-671): [input] is its name, read-only. */
    val addLogin: Boolean = false,
    val addUser: String = "",
    val addPassword: String = "",
    val busy: Boolean = false,
    /** Какую подписку правим. Пусто — окно правки закрыто. */
    val editing: UUID? = null,
    val editName: String = "",
    /** Название от провайдера — подсказка в пустом поле имени: оно вернётся, если стереть своё. */
    val editTitle: String = "",
    val editLink: String = "",
    val editInitialLink: String = "",
    /** The person's own hours; 0 — “Вручную”. */
    val editInterval: Long = 0,
    /** “Провайдер” is chosen; it shows only while [editProviderInterval] is above zero (D-286). */
    val editFollow: Boolean = false,
    val editProviderInterval: Long = 0,
    val editError: String = "",
    val editKey: String = "",
    val editKeyShown: Boolean = false,
    val editReach: SubscriptionReach = SubscriptionReach(),
    val editBusy: Boolean = false,
    /** The core asks a backup address of the subscription while it is saved: «Пробую запасной адрес…». */
    val editBackup: Boolean = false,
    /** Whose «Адреса подписки» are open (Q-82); `null` — closed. */
    val addressesFor: UUID? = null,
    /** Whose «Конфигурация» is open; `null` — closed. */
    val templateFor: UUID? = null,
    /** The template being switched to ("" — «Из подписки»); `null` — nothing running. */
    val templateSwitching: String? = null,
    /** Why the last switch was not applied; the sheet shows it. */
    val templateError: String = "",
    /** The subscription's config was edited by hand: a switch replaces the edits (D-125). */
    val templateEdited: Boolean = false,
    /** Какую подписку собираемся удалить. Пусто — вопрос не задан. */
    val deleting: UUID? = null,
    /** Имя остаётся и после закрытия: панель ещё уезжает вниз, и заголовок не должен пустеть. */
    val deletingName: String = "",
    val deleteBusy: Boolean = false,
    /** Сколько своих правил у каждой подписки — значок на карточке (D-123). */
    val ruleCounts: Map<UUID, Int> = emptyMap(),
    /** Подписка, чьи правила открыты; `null` — экран правил закрыт. */
    val rulesFor: UUID? = null,
    val rulesName: String = "",
    val rules: List<UserRule> = emptyList(),
    /** Кто при этой подписке идёт мимо туннеля; `null` — ещё не узнали у службы (D-135). */
    val rulesBypass: Bypass? = null,
    /** Обновление подписки с правленым вручную конфигом ждёт подтверждения (D-125). */
    val confirmUpdate: UUID? = null,
    /** Телевизор: что на месте QR в панели «+» (D-162). На телефоне и пока неизвестно — `null`. */
    val receive: Receive? = null,
    /**
     * Эта подписка загружена и выбрана — пора на главную, к кнопке питания: на телевизоре её
     * прислали с телефона (D-163), на телефоне добавили ссылкой со страницы провайдера (D-211).
     */
    val toPower: UUID? = null,
    /** Панель «+» открыта ссылкой со страницы провайдера (D-211): добавленное сразу становится активным. */
    val linked: Boolean = false,
    /** Доля загрузки добавляемой подписки, 0..1, — заливка кнопки «Добавить» (D-212). */
    val addProgress: Float? = null,
    /** The core asks a backup address of the subscription being added: «Пробую запасной адрес…». */
    val addBackup: Boolean = false,
    /** The subscription was added; the sheet says so while it leaves, and its link stays until it is gone. */
    val added: Boolean = false,
    /** Телефон: отсканирован код телевизора — открыта панель отправки (D-162). */
    val sendTo: TvLink? = null,
    val sendChoice: UUID? = null,
    val sendError: String = "",
    val sendBusy: Boolean = false,
    /** Телевизор подписку принял: панель говорит об этом, пока её не закроют. */
    val sent: Boolean = false,
    /** The providers' announcements of the last ten days, of the subscriptions in the list (stage 15). */
    val announcements: List<Announcement> = emptyList(),
    /** Up to when each subscription's announcements have been seen, by its number. */
    val announcementsSeen: Map<String, Long> = emptyMap(),
    /** A local config's “⋯” (D-664); `null` — it is closed or another subscription's. */
    val local: LocalSheet? = null,
) {
    /** Not seen yet: it came after its sheet was last opened, and not before the history began. */
    fun fresh(announcement: Announcement): Boolean =
        !announcement.known && announcement.at > (announcementsSeen[announcement.profile] ?: 0)

    /** The field shows a long [input] only by its beginning and is then read-only (F-268). */
    val inputLong: Boolean
        get() = input.length > FIELD_LIMIT

    /** What the field shows of [input]. */
    val inputShown: String
        get() {
            if (!inputLong) return input

            // Not through the middle of a character that takes two: a flag in a node's name.
            val end = if (input[FIELD_LIMIT - 1].isHighSurrogate()) FIELD_LIMIT - 1 else FIELD_LIMIT

            return input.substring(0, end) + "…"
        }
}

/**
 * The longest text the “Добавить” field takes whole. The field lays out and draws all of its text,
 * not the lines it shows: on the emulator 32,000 characters still fit a frame, 64,000 took two, 2 MB
 * took 56 s (F-268, F-269). The limit leaves room for a slower phone.
 */
internal const val FIELD_LIMIT = 16_000

/**
 * The longest list of links that is added, in characters. Turning a list into a config costs the
 * VPN service's process about 180 MB per megabyte of list (F-269): 1 MB is some four thousand nodes
 * and a peak of about 360 MB (F-270). A longer list is refused, not cut: nobody could tell which
 * nodes went.
 */
internal const val LIST_LIMIT = 1024 * 1024

/** Приём подписки с телефона (D-162): что панель «+» на телевизоре показывает на месте QR. */
sealed interface Receive {
    /** Ждём телефон: код для QR. */
    data class Waiting(val link: String) : Receive

    /** Телевизор не в домашней сети: ни Wi-Fi, ни кабеля. */
    data object NoNetwork : Receive

    /** Сеанс закрыт без подписки: вышло время, пришло много чужих сообщений или экран уходил. */
    data object Expired : Receive

    /** Подписка получена и загружается. */
    data object Received : Receive
}

/**
 * Третья вкладка: подписки и настройки (этап 5).
 *
 * Идентификатор устройства показывается здесь же (D-25): человеку нужно видеть, что именно
 * уходит провайдеру, и уметь это выключить (D-36).
 */
/** Как часто подписка обновляется сама. Восемь часов — три раза в сутки. */
private val UPDATE_INTERVAL = TimeUnit.HOURS.toMillis(8)

/**
 * The end of [profile]'s update after [since], as the service recorded it (D-436): `null` — none ended since; empty —
 * it succeeded; otherwise its raw failure. The screen hears of an end only while it is open.
 */
internal fun endedSince(profile: Profile?, since: Long): String? =
    profile?.takeIf { since > 0 && it.updateEndedAt > since }?.updateFailure

class SubscriptionsViewModel : ViewModel() {
    private val _state = MutableStateFlow(SubscriptionsState())
    val state: StateFlow<SubscriptionsState> = _state.asStateFlow()

    /** The order set by dragging — this is what is stored; the screen splits it into groups. */
    private var manual: List<Profile> = emptyList()

    /**
     * Picks of a subscription reach the service one at a time, in the order they were made: each went on its own
     * thread, and of two quick taps the first could arrive last and stay chosen.
     */
    private val picks = Mutex()

    /** When the screen's own update began, and when the failure it shows was set (D-436). */
    private var updateSince = 0L
    private var errorSince = 0L

    /** The «Нет ответа» deadline of the screen's own update; ends with it, so it can time out no later attempt. */
    private var watchdog: Job? = null

    /** The latest [refresh]: an older one that ends after it, a list read before a delete, is dropped. */
    private var refreshes = 0

    fun discardRestoredState() {
        viewModelScope.coroutineContext.cancelChildren()
        refreshes++
        manual = emptyList()
        updateSince = 0L
        errorSince = 0L
        _state.value = SubscriptionsState()
    }

    fun refresh(context: Context) {
        viewModelScope.launch {
            val generation = ++refreshes
            try {
                BackupRuntime.uiFileOperation(context) { refresh(context, generation) }
            } catch (_: BackupBusyException) {
                // Publication broadcasts the generation after both owners have finished.
            }
        }
    }

    private suspend fun refresh(context: Context, generation: Int) = withContext(Dispatchers.IO) {
        val order = AppStore(context).profileOrder
        val favorites = SettingsStore(context).favoriteProfiles
            .mapNotNullTo(HashSet()) { runCatching { UUID.fromString(it) }.getOrNull() }
        val all = runCatching { withProfile { queryAll() } }
        val read = all.getOrDefault(emptyList()).inOrder(order.split(',')) { it.uuid.toString() }
        val outOfSpace = all.isFailure && context.outOfSpace
        val profiles = read.shown(favorites)

        val sendHwid = ServiceStore(context).sendHwid
        val listed = profiles.mapTo(HashSet()) { it.uuid.toString() }
        val announcements = AnnouncementStore.read(context).filter { it.profile in listed }
        val seen = seenOf(AppStore(context).announcementsSeen)
        val rules = UserRulesStore(context)
        val counts = profiles.associate { it.uuid to rules.read(it.uuid).size }
        val hwid = SubscriptionHeaders.hwidOf(context)

        withContext(Dispatchers.Main.immediate) publish@{
            if (generation != refreshes) return@publish
            manual = read

            // An update that ended while the screen was not listening: from the shade, on schedule, or while the app
            // was in the background. Its end replaces «Обновляю…» or an older failure (D-436).
            val state = _state.value
            val ended = listOfNotNull(
                state.updating?.let { uuid -> endedSince(manual.find { it.uuid == uuid }, updateSince)?.let { uuid to it } },
                state.updateErrorFor?.let { uuid -> endedSince(manual.find { it.uuid == uuid }, errorSince)?.let { uuid to it } },
            ).firstOrNull()

            _state.update {
                it.copy(
                    profiles = profiles,
                    favorites = favorites,
                    ruleCounts = counts,
                    sendHwid = sendHwid,
                    announcements = announcements,
                    announcementsSeen = seen,
                    hwid = hwid,
                    loaded = true,
                    outOfSpace = outOfSpace,
                )
            }

            ended?.let { (uuid, failure) ->
                if (failure.isEmpty()) {
                    reportUpdateFinished(context, uuid, reload = false)
                } else {
                    reportUpdateFailed(context, uuid, failure, reload = false)
                    errorSince = manual.find { it.uuid == uuid }?.updateEndedAt ?: errorSince
                }
            }
        }
    }

    /** Its announcements' sheet opened: [profile]'s, or every subscription's for the bell. */
    fun seeAnnouncements(context: Context, profile: UUID?) {
        val now = System.currentTimeMillis()
        val seen = _state.value.announcementsSeen.toMutableMap()

        _state.value.announcements.map { it.profile }.distinct()
            .filter { profile == null || it == profile.toString() }
            .forEach { seen[it] = now }

        _state.update { it.copy(announcementsSeen = seen) }

        viewModelScope.launch(Dispatchers.IO) { AppStore(context).announcementsSeen = seenText(seen) }
    }

    fun showAdd(show: Boolean) {
        // Closing keeps the link, the error and the key on the sheet while it slides away: [addClosed] clears them.
        _state.update { if (show) it.reopened(addedLink).copy(adding = true, addError = "", added = false) else it.copy(adding = false) }
    }

    /** «Файл»: no system file window on this device (some TVs); the add sheet says so. */
    fun addPickerUnavailable(context: Context) = _state.update { it.copy(addError = context.getString(R.string.backup_no_picker)) }

    /** The add sheet has left the screen. */
    fun addClosed() {
        addedLink = null
        _state.update {
            if (it.adding) it
            else it.copy(input = "", given = null, addError = "", addKey = "", addKeyShown = false, linked = false, added = false)
                .withoutLogin()
        }
        if (!_state.value.adding) picked = null
    }

    fun setAddKey(value: String) = _state.update { it.copy(addKey = value) }

    fun setAddUser(value: String) = _state.update { it.copy(addUser = value) }

    fun setAddPassword(value: String) = _state.update { it.copy(addPassword = value) }

    /** Typed, pasted or scanned: the field is a link again, not the file waiting for its login. */
    fun setInput(value: String) {
        picked = null
        _state.update { it.copy(input = value, addError = "").withoutLogin() }
    }

    /**
     * Ссылка со страницы провайдера, `ducker://install-config?url=…` (D-211): то же, что вставить
     * её в поле, — скачивается она, только когда человек нажмёт «Добавить». Панель открывает
     * главный экран.
     */
    fun openLink(given: InstallLink) {
        if (_state.value.busy) return

        picked = null
        _state.update {
            it.withoutLogin().copy(
                input = given.link, given = given, addError = "", linked = true,
                // The tab's other sheets give way, so «+» opens as glass over the screen, not frosted over a sheet.
                // Not the editor (unsaved changes) nor a sheet still at work.
                templateFor = it.templateFor.takeIf { _ -> it.templateSwitching != null },
                addressesFor = null,
                deleting = it.deleting.takeIf { _ -> it.deleteBusy },
                confirmUpdate = null,
                sendTo = it.sendTo.takeIf { _ -> it.sendBusy },
            ).keyOf(given, it.given)
        }
    }

    /**
     * Ссылка на подписку добавляется как обычный профиль по адресу, а набор ссылок
     * протоколов — через конвертацию в службе (D-17, D-19). Отличаем по схеме: всё, что
     * не http(s), скачивать неоткуда.
     */
    fun add(context: Context, fromPhone: Boolean = false) {
        picked?.takeIf { _state.value.addLogin }?.let { return addPicked(context, it) }

        val raw = _state.value.input.trim()

        if (raw.isEmpty()) return

        // Со страницы провайдера подписку добавляют, чтобы включить, — как присланную с телефона.
        val activate = fromPhone || _state.value.linked
        val key = _state.value.addedKey(raw)
        val given = _state.value.given?.takeIf { it.link == raw }
        val mirrors = given?.mirrors.orEmpty()

        addJob = viewModelScope.launch {
            _state.update { it.copy(busy = true, addError = "", addProgress = 0f, addBackup = false) }

            val result = runCatching {
                val isUrl = raw.startsWith("http://", true) || raw.startsWith("https://", true)

                if (!isUrl && raw.length > LIST_LIMIT) throw Told(context.getString(R.string.add_list_too_large))

                // The same link again is no second subscription (audit LOW). Sent from the provider's page or the phone,
                // it came to be turned on, so the one already there is picked.
                val existing = if (isUrl) withProfile { queryAll() }.sameLink(raw) else null
                if (existing != null) {
                    if (!activate) throw Told(context.getString(R.string.add_duplicate, existing.shownName.isolated()))
                    picks.withLock { withProfile { setActive(existing) } }
                    return@runCatching existing.uuid
                }

                val uuid = if (isUrl) {
                    val name = defaultName(raw).ifEmpty { context.getString(R.string.subscription_default_name) }

                    draft({ create(Profile.Type.Url, name, raw, key) }) { created ->
                        withProfile {
                            // Ядро создаёт профиль с interval = 0, то есть без автообновления,
                            // и человек об этом не узнает, пока узлы не протухнут. Ставим сами,
                            // до commit: патч правит ещё не импортированный профиль, поэтому
                            // лишней загрузки не будет. A new subscription follows its provider's
                            // hours; the eight are what it keeps while the provider sends none (D-286).
                            patch(created, name, raw, UPDATE_INTERVAL, true, key)

                            // The core tries them already at this first download, as it tries the previous
                            // download's on an update (`ProfileProcessor.fetchProfile`): the link may be blocked
                            // from the start. The own link's answer then decides, as on every update (D-345).
                            // The link's name waits there for a download without `profile-title` (D-506).
                            if (mirrors.isNotEmpty() || given?.name != null) context.writePending(created) { draft ->
                                ProviderInfo.write(
                                    draft,
                                    ProviderInfo(
                                        source = raw,
                                        mirrors = SubscriptionMirrors.resolve(raw, mirrors.joinToString(","), ""),
                                        linkName = given?.name.orEmpty(),
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    // As a file: a long list does not fit into the arguments of a command (F-268).
                    val file = context.cacheDir.resolve(PASTED).apply { writeText(raw) }

                    try {
                        draft({ createFromContent(context.getString(R.string.subscription_default_name), file.absolutePath) })
                    } finally {
                        file.delete()
                    }
                }

                commitNew(uuid, activate)
                uuid
            }

            if (result.isSuccess) fillUp()

            finishAdd(context, result, fromPhone, toPower = activate)
        }
    }

    /** Config files become local profiles. Link lists go into the field for review before adding. */
    fun addFile(context: Context, uri: Uri) {
        if (_state.value.busy) return

        picked = null

        addJob = viewModelScope.launch {
            _state.update { it.copy(busy = true, addError = "", addProgress = 0f, addBackup = false).withoutLogin() }

            val result = runCatching {
                val text = readPicked(context, uri)
                val native = nativeFile(text)

                if (native == null && !CONFIG.containsMatchIn(text)) {
                    if (text.isBlank()) throw Told(context.getString(R.string.file_not_subscription))
                    // A config with no nodes is not a link list for the field (audit LOW).
                    if (isConfigWithoutNodes(text)) throw Told(context.getString(R.string.add_config_no_nodes))
                    // Said here, not after “Добавить”: the field would promise to add all of it.
                    if (text.length > LIST_LIMIT) throw Told(context.getString(R.string.add_list_too_large))

                    _state.update { it.copy(input = text.trim()) }

                    return@runCatching false
                }

                val file = withContext(Dispatchers.IO) { fileName(context, uri) }
                val name = file.substringBeforeLast('.').ifEmpty { file }
                    .ifEmpty { context.getString(R.string.subscription_default_name) }

                addLocal(context, Picked(text, name), native)
            }

            // Ссылки легли в поле или файлу нужен логин — окно остаётся открытым, добавит «Добавить».
            if (result.getOrNull() == false) {
                addJob = null
                _state.update { it.copy(busy = false) }

                return@launch
            }

            if (result.isSuccess) fillUp()

            finishAdd(context, result)
        }
    }

    /** «Добавить» on the login step: the kept OpenVPN file again, with the username and password (D-671). */
    private fun addPicked(context: Context, file: Picked) {
        if (_state.value.busy) return

        addJob = viewModelScope.launch {
            _state.update { it.copy(busy = true, addError = "", addProgress = 0f, addBackup = false) }

            val result = runCatching { addLocal(context, file, NativeFile.OpenVPN, _state.value.addUser, _state.value.addPassword) }

            if (result.getOrNull() == false) {
                addJob = null
                _state.update { it.copy(busy = false) }

                return@launch
            }

            if (result.isSuccess) fillUp()

            finishAdd(context, result)
        }
    }

    /**
     * A local profile from a picked [file]. `false`: an OpenVPN file asked for a username and password, and the sheet
     * now shows its login step with the file kept for the next «Добавить».
     */
    private suspend fun CoroutineScope.addLocal(
        context: Context,
        file: Picked,
        native: NativeFile?,
        username: String = "",
        password: String = "",
    ): Boolean {
        val uuid = draft({ create(Profile.Type.File, file.name) }) { uuid ->
            withContext(Dispatchers.IO) {
                context.writePending(uuid) { it.resolve("config.yaml").writeText(file.text) }
            }
        }

        try {
            commitNew(uuid, native = native, username = username, password = password)
        } catch (e: Exception) {
            if (native != NativeFile.OpenVPN || e.message != Failure.OPENVPN_CREDENTIALS) throw e

            picked = file
            _state.update { it.copy(input = file.name, addError = "", addLogin = true) }

            return false
        }

        return true
    }

    /**
     * A new draft whose UUID a cancel cannot lose: created out of the cancel's reach, then [fill]ed. A failed or cancelled
     * fill releases it, so no never-downloaded subscription is left in the list (audit M7).
     */
    private suspend fun CoroutineScope.draft(create: suspend IProfileManager.() -> UUID, fill: suspend (UUID) -> Unit = {}): UUID {
        val uuid = withContext(NonCancellable) { withProfile { create() } }

        try {
            ensureActive()
            fill(uuid)
        } catch (e: Exception) {
            withContext(NonCancellable) { runCatching { withProfile { release(uuid) } } }
            throw e
        }

        return uuid
    }

    /** A chosen file's text, or [Told] why it is none: «Файл» when adding and «Заменить файл» (D-664). */
    private suspend fun readPicked(context: Context, uri: Uri): String {
        val text = try {
            withContext(Dispatchers.IO) { readFile(context, uri) }?.removePrefix("\uFEFF")
        } catch (_: ConfigFileTooLargeException) {
            // `readFile` words it for the editor.
            throw Told(context.getString(R.string.add_file_too_large))
        } ?: throw Told(context.getString(R.string.config_file_unreadable))

        if ('\u0000' in text) throw Told(context.getString(R.string.file_not_subscription))

        return text
    }

    /**
     * Заготовка загружается: не загрузилась — убираем её, иначе в списке остаётся подписка, которая
     * ни разу не загрузилась, и каждая новая попытка добавляет ещё одну (D-100). A new subscription
     * with none chosen is chosen by the service itself (D-370). One sent from a phone or added by a
     * link from the provider's page ([activate], D-163, D-211) is chosen over another one too: it is
     * added to be turned on.
     */
    private suspend fun commitNew(
        uuid: UUID,
        activate: Boolean = false,
        native: NativeFile? = null,
        username: String = "",
        password: String = "",
    ) {
        // Ядро сообщает ход загрузки (D-212). Доля только растёт: запасной путь через встроенный
        // шаблон начинает счёт заново, а заливке пятиться незачем.
        val job = currentCoroutineContext().job
        val report = IFetchObserver { status ->
            // A cancelled add's download goes on in the service: its progress must not fill the next add's button.
            if (!job.isActive) return@IFetchObserver

            addProgress(status)?.let { part ->
                _state.update { it.copy(addProgress = maxOf(it.addProgress ?: 0f, part)) }
            }
            backupTry(status)?.let { backup -> _state.update { it.copy(addBackup = backup) } }
        }

        runCatching { withProfile { commit(uuid, report, native, username, password) } }.onFailure { failure ->
            // Cancelled: the service may publish it all the same, and a published one stays — release drops only the
            // draft, atomically with the publish (audit M7).
            withContext(NonCancellable) {
                runCatching { withProfile { if (failure is CancellationException) release(uuid) else delete(uuid) } }
            }
            throw failure
        }

        if (activate) withProfile { queryByUUID(uuid) }?.let { picks.withLock { withProfile { setActive(it) } } }
    }

    /** Загрузка удалась: кнопка доливается до конца — и только потом панель закрывается (D-212). */
    private suspend fun fillUp() {
        _state.update { it.copy(addProgress = 1f) }

        delay(FILL_UP_MS)
    }

    /** Итог добавления: ошибка — в окно, успех — окно уезжает. */
    private fun CoroutineScope.finishAdd(
        context: Context,
        result: Result<*>,
        fromPhone: Boolean = false,
        toPower: Boolean = false,
    ) {
        // Cancelled (cancelAdd): the sheet has already let go, and the draft was cleaned up on the way out (draft, commitNew).
        if (!isActive) return

        val uuid = result.getOrNull() as? UUID

        addJob = null

        result.onFailure { failure ->
            _state.update {
                it.copy(
                    busy = false,
                    addError = failure.shown(context).ifEmpty { context.getString(R.string.add_failed) },
                    addKeyShown = it.addKeyShown || failure.encrypted,
                    // Код одноразовый: ссылка осталась в поле — повторить можно кнопкой «Добавить».
                    receive = if (fromPhone) Receive.Expired else it.receive,
                )
            }
        }

        result.onSuccess {
            _state.update {
                // With the sheet open its link stays until it has gone (addClosed); without, nothing will clear it later.
                if (it.adding) {
                    addedLink = it.input
                    it.copy(busy = false, adding = false, added = true, toPower = uuid.takeIf { toPower })
                }
                else it.copy(busy = false, input = "", given = null, linked = false, toPower = uuid.takeIf { toPower })
            }
        }

        refresh(context)
    }

    private var addJob: Job? = null

    /** The OpenVPN file of the add sheet's login step; its text never enters the state. */
    private var picked: Picked? = null

    /** The link a success left on the open sheet for its slide away; [showAdd] drops it if «+» comes back first. */
    private var addedLink: String? = null

    /**
     * Окно закрыли, пока подписка грузится: провайдер может молчать дольше минуты, и держать
     * человека в окне без выхода нельзя. The add cleans up after itself on the way out (draft, commitNew): an unfinished
     * draft is released, and the service then publishes nothing (`ProfileProcessor.apply`); a subscription the service
     * had already published stays (audit M7).
     */
    fun cancelAdd(context: Context) {
        val job = addJob ?: return

        addJob = null
        job.cancel()

        _state.update { it.copy(busy = false, addError = "") }

        viewModelScope.launch {
            job.join()
            refresh(context)
        }
    }

    private var receiving: Job? = null

    /**
     * Телевизор ждёт подписку с телефона (D-162). Порт открыт, пока идёт эта работа: её
     * останавливают закрытие панели «+» ([stopReceive]) и уход приложения с экрана
     * ([expireReceive]). Сеть сменилась — сеанс и код новые. Принятая ссылка добавляется так же,
     * как введённая руками.
     */
    fun startReceive(context: Context) {
        val app = context.applicationContext
        val page = transferPage(context)

        _state.update { it.copy(toPower = null) }

        receiving?.cancel()
        receiving = viewModelScope.launch {
            val link = channelFlow<InstallLink?> {
                homeAddress(app).collectLatest { address ->
                    if (address != null) {
                        return@collectLatest send(receive(address, page) { code ->
                            _state.update { it.copy(receive = Receive.Waiting(code.toString())) }
                        })
                    }

                    // Система сообщает о сети чуть позже запроса: «нет сети» не должно мигать.
                    delay(NO_NETWORK_MS)
                    _state.update { it.copy(receive = Receive.NoNetwork) }
                }
            }.first()

            if (link == null) {
                _state.update { it.copy(receive = Receive.Expired) }

                return@launch
            }

            _state.update { it.copy(receive = Receive.Received) }

            // Идёт своё добавление, руками, — дождаться: два разом не ведём.
            _state.first { !it.busy }
            _state.update { it.copy(input = link.link, given = link, addError = "").keyOf(link, it.given) }

            add(app, fromPhone = true)
        }
    }

    /** Панель «+» закрылась: порт закрыт, код забыт. */
    fun stopReceive() {
        receiving?.cancel()
        receiving = null

        _state.update { it.copy(receive = null) }
    }

    /** Приложение ушло с экрана: кода никто не видит — и слушать сеть незачем (D-162). */
    fun expireReceive() {
        if (receiving?.isActive != true) return

        receiving?.cancel()

        _state.update { it.copy(receive = Receive.Expired) }
    }

    /** Главная показана: на телевизоре пульт встал на кнопку питания. */
    fun atPower() = _state.update { it.copy(toPower = null) }

    /** «Отправить на телевизор» in a subscription's menu: the sheet starts with it chosen, not the active one. */
    private var sendNext: UUID? = null

    /** The scanner opens for the TV's code to send [uuid] to. */
    fun scanForTv(uuid: UUID) {
        sendNext = uuid
    }

    /**
     * Сканер вернул текст. Код телевизора (D-162) — вместо поля открывается панель отправки, и
     * активная подписка в ней уже выбрана. Всё остальное — ссылка в поле, как раньше. `null`: the scanner was
     * closed.
     */
    fun scanned(text: String?) {
        val from = sendNext.also { sendNext = null }

        if (text == null) return

        val tv = TvLink.parse(text.trim())

        if (tv == null) {
            // «Поделиться» and a provider's page may give the link with its mirrors (stage 21, package 3).
            val given = InstallLink.parse(text.trim())

            return _state.update { it.copy(input = given?.link ?: text, given = given, addError = "").keyOf(given, it.given) }
        }

        _state.update {
            val sendable = it.profiles.sendable
            val chosen = sendable.firstOrNull { profile -> profile.uuid == from }
                ?: sendable.firstOrNull { profile -> profile.active } ?: sendable.firstOrNull()

            it.copy(
                adding = false,
                input = "",
                addError = "",
                sendTo = tv,
                sendChoice = chosen?.uuid,
                sendError = "",
                sendBusy = false,
                sent = false,
            )
        }
    }

    fun chooseSend(uuid: UUID) = _state.update { it.copy(sendChoice = uuid, sendError = "") }

    /** Выбор, итог и ошибка остаются: панель ещё уезжает вниз. */
    fun closeSend() = _state.update { it.copy(sendTo = null) }

    /**
     * Ссылка выбранной подписки уходит на телевизор, зашифрованная ключом из его кода. With the
     * provider's mirrors, so the TV does not start from a blocked link (stage 21, package 3), and the age key of an
     * encrypted one (D-505).
     */
    fun confirmSend(context: Context) {
        val state = _state.value
        val to = state.sendTo ?: return
        val link = state.profiles.firstOrNull { it.uuid == state.sendChoice }?.installLink ?: return

        viewModelScope.launch {
            _state.update { it.copy(sendBusy = true, sendError = "") }

            val accepted = try {
                send(to, link.toString())
            } catch (e: IOException) {
                null
            }

            _state.update {
                it.copy(
                    sendBusy = false,
                    sent = accepted == true,
                    sendError = when (accepted) {
                        true -> ""
                        false -> context.getString(R.string.send_tv_rejected)
                        null -> context.getString(R.string.send_tv_unreachable)
                    },
                )
            }
        }
    }

    /**
     * `update` в службе только ставит задачу в очередь, сама загрузка идёт в фоне
     * (`ProfileWorker`). Поэтому исключение сюда не приходит и результат узнаётся
     * бродкастами: [reportUpdateFinished] и [reportUpdateFailed].
     */
    fun update(context: Context, uuid: UUID, force: Boolean = false) {
        // Подписка, которая ни разу не загрузилась, обновлению не поддаётся: обновлять
        // нечего, чинится ссылка или удаление (D-83). Молча оставлять кнопку крутиться
        // нельзя — это и было прежнее поведение.
        val loaded = _state.value.profiles.firstOrNull { it.uuid == uuid }?.imported != false

        if (!loaded) {
            errorSince = System.currentTimeMillis()
            _state.update {
                it.copy(
                    updating = null,
                    updateError = context.getString(R.string.profile_not_loaded_hint),
                    updateErrorFor = uuid,
                    updateFailure = null,
                )
            }

            return
        }

        // Правку конфига обновление сотрёт — сначала спросить (D-125).
        if (!force && ConfigEdits.edited(context, uuid)) {
            _state.update { it.copy(confirmUpdate = uuid) }

            return
        }

        viewModelScope.launch {
            watchdog?.cancel()
            updateSince = System.currentTimeMillis()
            _state.update { it.copy(updating = uuid, updateError = "", updateErrorFor = null, updateFailure = null) }

            runCatching { withProfile { update(uuid) } }
                .onFailure { failure -> reportUpdateFailed(context, uuid, failure.message) }

            refresh(context)

            // Об окончании работы служба сообщает бродкастом, а он может и не прийти:
            // службу убили, приложение было свёрнуто. Без сторожа карточка осталась бы
            // в «Обновляю…» навсегда.
            if (_state.value.updating == uuid) watchdog = launch {
                delay(UPDATE_TIMEOUT)

                if (_state.value.updating == uuid) {
                    // From the update's start: an end the screen did not hear of replaces this at the next refresh.
                    errorSince = updateSince
                    _state.update {
                        it.copy(
                            updating = null,
                            updateError = context.getString(R.string.update_timeout),
                            updateErrorFor = uuid,
                            updateFailure = null,
                        )
                    }

                    refresh(context)
                }
            }
        }
    }

    fun dismissConfirmUpdate() = _state.update { it.copy(confirmUpdate = null) }

    /**
     * Окончание — только своей подписки: служба сообщает и о фоновых обновлениях по расписанию,
     * и чужое «готово» снимало «Обновляю…» с той, что ещё качается. Удалось — её прежняя ошибка
     * больше не правда.
     */
    fun reportUpdateFinished(context: Context, uuid: UUID?, reload: Boolean = true) {
        if (_state.value.updating == uuid) watchdog?.cancel()

        _state.update {
            it.copy(
                updating = if (it.updating == uuid) null else it.updating,
                updateError = if (it.updateErrorFor == uuid) "" else it.updateError,
                updateErrorFor = if (it.updateErrorFor == uuid) null else it.updateErrorFor,
                updateFailure = if (it.updateErrorFor == uuid) null else it.updateFailure,
            )
        }

        if (reload) refresh(context)
    }

    /**
     * Молчать нельзя: профиль при отказе остаётся прежним, и без объяснения это выглядит
     * так, будто кнопка «Обновить» ничего не делает (D-26).
     */
    fun reportUpdateFailed(context: Context, uuid: UUID?, reason: String?, reload: Boolean = true) {
        if (_state.value.updating == uuid) watchdog?.cancel()
        errorSince = System.currentTimeMillis()

        // Причина приходит сырым текстом ядра или службы — словами её говорит `Failure` (D-227).
        val failure = reason?.takeIf { it.isNotBlank() }?.let { Failure.of(it, Failure.Kind.BadConfig, context.outOfSpace) }

        _state.update {
            it.copy(
                updating = if (it.updating == uuid) null else it.updating,
                updateError = failure?.text(context) ?: context.getString(R.string.update_failed),
                updateErrorFor = uuid,
                updateFailure = failure,
            )
        }

        if (reload) refresh(context)
    }

    fun dismissUpdateError() {
        _state.update { it.copy(updateError = "", updateErrorFor = null, updateFailure = null) }
    }

    fun showEdit(profile: Profile?) {
        _state.update {
            if (profile == null) {
                it.copy(editing = null, editError = "", editBusy = false)
            } else {
                it.copy(
                    editing = profile.uuid,
                    // То, что видно на карточке, а не внутреннее имя: при добавлении по
                    // ссылке это домен, и в правке вместо названия подписки стоял сайт (D-117).
                    editName = profile.shownName,
                    editTitle = profile.profileTitle,
                    editLink = profile.source,
                    editInitialLink = profile.source,
                    editInterval = profile.interval,
                    editFollow = profile.followProvider,
                    editProviderInterval = profile.providerInterval,
                    editError = "",
                    editKey = profile.ageSecretKey.orEmpty(),
                    // The update card's «Изменить» after an encrypted download opens the field at once.
                    editKeyShown = !profile.ageSecretKey.isNullOrBlank() ||
                        it.updateErrorFor == profile.uuid && it.updateFailure?.kind == Failure.Kind.Encrypted,
                    editReach = SubscriptionReach(
                        backups = profile.backups,
                        movedFrom = profile.movedFrom,
                        movedAt = profile.movedAt,
                    ),
                    editBusy = false,
                )
            }
        }
    }

    fun showAddresses(uuid: UUID?) = _state.update { it.copy(addressesFor = uuid) }

    /** A running switch keeps the sheet: it closes by itself when the switch succeeds. */
    fun showTemplate(context: Context, uuid: UUID?) = _state.update {
        if (it.templateSwitching != null) it
        else it.copy(templateFor = uuid, templateError = "", templateEdited = uuid != null && ConfigEdits.edited(context, uuid))
    }

    /**
     * The service rebuilds locally when it can, else downloads; a failure commits nothing and is thrown here, so it is
     * told in the sheet rather than on the card's update error (D-495).
     */
    fun setTemplate(context: Context, uuid: UUID, id: String) {
        if (_state.value.templateSwitching != null) return
        // Already chosen and in effect: nothing to run. A choice not in effect yet is tried again.
        val profile = _state.value.profiles.firstOrNull { it.uuid == uuid }
        if (profile != null && id == profile.template && id == profile.templateRequested) return

        viewModelScope.launch {
            _state.update { it.copy(templateSwitching = id, templateError = "") }

            val failure = runCatching { withProfile { setTemplate(uuid, id) } }.exceptionOrNull()

            _state.update {
                it.copy(
                    templateSwitching = null,
                    templateFor = if (failure == null) null else it.templateFor,
                    templateError = failure?.let { e -> templateFailure(context, e) }.orEmpty(),
                )
            }

            refresh(context)
        }
    }

    fun setEditName(value: String) = _state.update { it.copy(editName = value) }

    fun setEditLink(value: String) = _state.update { it.copy(editLink = value) }

    fun setEditKey(value: String) = _state.update { it.copy(editKey = value) }

    /** “Вручную” (0) or the person's own hours: either way the provider's are no longer followed. */
    fun setEditInterval(value: Long) = _state.update { it.copy(editInterval = value, editFollow = false) }

    fun followEditProvider() = _state.update { it.copy(editFollow = true) }

    /**
     * Сохраняет правку. `patch` кладёт изменения в ожидающий профиль, а `commit` их
     * применяет — то есть заново скачивает подписку по ссылке, поэтому это может занять
     * несколько секунд и может не получиться.
     */
    fun saveEdit(context: Context) {
        val current = _state.value
        val uuid = current.editing ?: return

        _state.update { it.copy(editBusy = true, editError = "", editBackup = false) }

        val link = current.editLink.trim()
        val typed = current.editName.trim()

        // Название провайдера себе не присваиваем: оставили как есть или стёрли — имя снова
        // «не своё», и карточка покажет то, что пришлёт провайдер при следующем обновлении.
        val name = if (typed.isEmpty() || typed == current.editTitle) {
            defaultName(link).ifEmpty { context.getString(R.string.subscription_default_name) }
        } else typed

        viewModelScope.launch {
            val result = runCatching {
                withProfile {
                    patch(uuid, name, link, current.editInterval, current.editFollow, current.editKey.trim().takeIf { it.isNotEmpty() })
                    try {
                        commit(uuid, IFetchObserver { status ->
                            backupTry(status)?.let { backup -> _state.update { it.copy(editBackup = backup) } }
                        })
                    } catch (e: Exception) {
                        // The draft a failed save left stood in for the subscription: its card showed the new link and
                        // no traffic while the config went on with the old one. The sheet keeps what was typed.
                        runCatching { release(uuid) }

                        throw e
                    }
                }
            }

            result.onSuccess {
                _state.update { it.copy(editing = null, editBusy = false) }

                refresh(context)
            }

            result.onFailure { failure ->
                _state.update {
                    it.copy(
                        editBusy = false,
                        editError = failure.shown(context).ifEmpty { context.getString(R.string.update_failed) },
                        editKeyShown = it.editKeyShown || failure.encrypted,
                    )
                }
            }
        }
    }

    /**
     * Подписку [from] перетащили на место [to]: пока палец на экране — только в списке на экране.
     * Both are in the same group, so the move in the stored order keeps the other groups' places.
     */
    fun move(from: UUID, to: UUID) {
        manual = manual.moved(from, to) { it.uuid }

        _state.update { it.copy(profiles = manual.shown(it.favorites)) }
    }

    /** Палец отпустили — порядок запоминается. */
    fun saveOrder(context: Context) {
        val order = manual.joinToString(",") { it.uuid.toString() }

        viewModelScope.launch(Dispatchers.IO) { AppStore(context).profileOrder = order }
    }

    fun toggleFavorite(context: Context, uuid: UUID) {
        val favorites = _state.value.favorites.let { if (uuid in it) it - uuid else it + uuid }

        _state.update { it.copy(favorites = favorites, profiles = manual.shown(favorites)) }
        viewModelScope.launch(Dispatchers.IO) {
            SettingsStore(context).favoriteProfiles = favorites.mapTo(HashSet()) { it.toString() }
        }
    }

    private fun List<Profile>.shown(favorites: Set<UUID>) = grouped({ it.active }, { it.uuid in favorites })

    fun setActive(context: Context, profile: Profile) {
        viewModelScope.launch {
            runCatching { picks.withLock { withProfile { setActive(profile) } } }

            refresh(context)
        }
    }

    fun openRules(context: Context, uuid: UUID) {
        val profile = _state.value.profiles.firstOrNull { it.uuid == uuid }

        viewModelScope.launch {
            val rules = try {
                BackupRuntime.uiFileOperation(context) { withContext(Dispatchers.IO) { UserRulesStore(context).read(uuid) } }
            } catch (_: BackupBusyException) {
                return@launch
            }

            _state.update {
                it.copy(rulesFor = uuid, rulesName = profile?.shownName.orEmpty(), rules = rules, rulesBypass = null)
            }

            // Списки провайдера читает служба — файл профиля разбирает ядро; выбор человека в
            // «Приложениях» — тот же, что у туннеля (PackageFilter). The config's rows are open to a rule unless the
            // provider locks them, read as the service reads it (D-473).
            val bypass = runCatching {
                val network = withClash { queryProfileNetwork(uuid) }
                val (mode, chosen) = withContext(Dispatchers.IO) {
                    // Uninstalled marks dropped as the service drops them, or one left alone narrowed every app here (D-680).
                    ServiceStore(context).let { store ->
                        store.accessControlMode to store.accessControlPackages.filterTo(HashSet()) {
                            runCatching { context.packageManager.getApplicationInfo(it, 0) }.isSuccess
                        }
                    }
                }
                val (locked, reversed) = withContext(Dispatchers.IO) {
                    BackupRuntime.uiFileOperation(context) { ConfigAppsStore(context).let { it.locked(uuid) to it.read(uuid) } }
                }

                Bypass(network, mode, chosen, locked, reversed, ruled = rules.ruledApps())
            }.getOrNull()

            // The rules as they are now: one may have been added while the service answered.
            _state.update { if (it.rulesFor == uuid) it.copy(rulesBypass = bypass?.copy(ruled = it.rules.ruledApps())) else it }
        }
    }

    fun closeRules() = _state.update { it.copy(rulesFor = null) }

    /**
     * Правило на тот же сайт или приложение заменяет прежнее на его месте, а не встаёт вторым:
     * второе ядро всё равно не увидело бы — решает первое совпадение (D-135). Several at once (apps picked
     * together, D-326) are saved once, so the core reloads once.
     */
    fun addRules(context: Context, added: List<UserRule>) = saveRules(context) { rules ->
        added.fold(rules) { all, rule ->
            val same = all.indexOfFirst { it.type == rule.type && it.value == rule.value }

            if (same < 0) all + rule else all.toMutableList().apply { set(same, rule) }
        }
    }

    fun removeRule(context: Context, rule: UserRule) = saveRules(context) { it - rule }

    /**
     * Правила — в файл подписки, а если она в работе — служба перечитывает профиль с ними
     * (D-123). У неактивной подписки правила вступят в силу, когда её выберут.
     */
    private fun saveRules(context: Context, change: (List<UserRule>) -> List<UserRule>) {
        val uuid = _state.value.rulesFor ?: return
        val previous = _state.value.rules
        val rules = change(previous)

        showRules(uuid, rules)

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { UserRulesStore(context).write(uuid, rules) }
            } catch (_: BackupBusyException) {
                return@launch
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                // The file keeps the previous rules: the list goes back to them unless it changed since.
                if (_state.value.rules === rules) showRules(uuid, previous)
                Toast.makeText(context.applicationContext, R.string.config_save_failed, Toast.LENGTH_SHORT).show()

                return@launch
            }

            val active = _state.value.profiles.firstOrNull { it.uuid == uuid }?.active == true

            if (active && Remote.broadcasts.clashRunning) context.sendOverrideChanged()
        }
    }

    // A rule on a config's app takes it into the tunnel, its removal gives it back to the provider (D-473).
    private fun showRules(uuid: UUID, rules: List<UserRule>) = _state.update {
        it.copy(
            rules = rules,
            ruleCounts = it.ruleCounts + (uuid to rules.size),
            rulesBypass = it.rulesBypass?.copy(ruled = rules.ruledApps()),
        )
    }

    fun askDelete(profile: Profile?) {
        _state.update {
            if (profile == null) it.copy(deleting = null)
            else it.copy(
                deleting = profile.uuid,
                deletingName = profile.shownName,
            )
        }
    }

    fun delete(context: Context, uuid: UUID) {
        _state.update { it.copy(deleteBusy = true) }

        viewModelScope.launch {
            // Удалять подписку, через которую сейчас идёт трафик, и оставлять туннель
            // поднятым неправильно: человек убрал провайдера, а трафик продолжает идти
            // через его узлы. Ядро работает с уже загруженным конфигом и само бы
            // не остановилось.
            val active = runCatching { withProfile { queryActive() } }.getOrNull()

            if (active?.uuid == uuid && Remote.broadcasts.clashRunning) {
                context.stopClashService()
            }

            runCatching { withProfile { delete(uuid) } }

            withContext(Dispatchers.IO) { ProxyListStore(context).forget(uuid) }

            _state.update { it.copy(deleting = null, deleteBusy = false) }

            refresh(context)
        }
    }

    /** «Заменить файл»: the chosen text, checked, and the profiles' generation when it was read (D-664). */
    private var replacement: Pair<String, String>? = null

    /** «Экспорт»: without servers, while the system window is open. */
    private var exportBare = false

    /** The “⋯” of [profile] opened, or closed (`null`): a local config's sheet (D-664) shows its file's size. */
    fun openLocal(context: Context, profile: Profile?) {
        replacement = null
        if (profile == null || !profile.local) {
            _state.update { it.copy(local = null) }

            return
        }

        val uuid = profile.uuid
        _state.update { it.copy(local = LocalSheet(uuid)) }
        viewModelScope.launch {
            val size = withContext(Dispatchers.IO) { runCatching { configFile(context, uuid).takeIf { it.isFile }?.length() }.getOrNull() }
            updateLocal(uuid) { it.copy(size = size) }
        }
    }

    private fun updateLocal(uuid: UUID, change: (LocalSheet) -> LocalSheet) =
        _state.update { state -> state.local?.takeIf { it.uuid == uuid }?.let { state.copy(local = change(it)) } ?: state }

    /** The sheet goes on to [step] or back to its menu; a step starts clean. Not while one is working. */
    fun localStep(step: LocalStep) {
        val local = _state.value.local?.takeIf { !it.busy } ?: return
        replacement = null
        updateLocal(local.uuid) { it.copy(step = step, done = null, error = "", picked = "", pickedSize = 0) }
    }

    /** «Целиком» or «Без серверов» chosen; the system window opens next with the name this returns. */
    fun prepareLocalExport(context: Context, bare: Boolean): String? {
        val local = _state.value.local?.takeIf { !it.busy } ?: return null
        exportBare = bare
        updateLocal(local.uuid) { it.copy(done = null, error = "") }
        val name = _state.value.profiles.firstOrNull { it.uuid == local.uuid }?.shownName.orEmpty()

        return exportFileName(context, name.ifEmpty { context.getString(R.string.subscription_default_name) }, bare)
    }

    /** The system window gave a place ([uri]) for the export, or was closed (`null`): then the choice stays. */
    fun exportLocal(context: Context, uri: Uri?) {
        val uuid = _state.value.local?.uuid ?: return
        if (uri == null) return
        val bare = exportBare
        updateLocal(uuid) { it.copy(busy = true, done = null, error = "") }

        viewModelScope.launch {
            val (done, error) = try {
                val text = BackupRuntime.uiFileOperation(context) {
                    withContext(Dispatchers.IO) { configFile(context, uuid).inputStream().use(::readConfigText) }
                }
                writeExport(context, uri, text, bare)?.let { context.getString(R.string.config_exported, it) to "" }
                    ?: (null to context.getString(R.string.config_export_failed))
            } catch (_: BackupBusyException) {
                null to context.getString(R.string.backup_busy)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null to context.getString(R.string.local_export_unreadable)
            }
            updateLocal(uuid) { it.copy(busy = false, done = done, error = error) }
        }
    }

    /**
     * «Заменить файл»: the system window gave a file ([uri]), checked as «Файл» checks one when adding; closed (`null`)
     * before anything was chosen, the sheet goes back to its menu.
     */
    fun pickReplacement(context: Context, uri: Uri?) {
        val local = _state.value.local?.takeIf { !it.busy } ?: return
        if (uri == null) {
            if (local.picked.isEmpty() && local.error.isEmpty()) localStep(LocalStep.Menu)

            return
        }

        replacement = null
        updateLocal(local.uuid) { it.copy(busy = true, done = null, error = "", picked = "", pickedSize = 0) }

        viewModelScope.launch {
            val generation = BackupRuntime.generation(context)
            val read = try {
                val text = readPicked(context, uri)
                // A link list is a subscription, not a config to put in its place.
                if (!CONFIG.containsMatchIn(text) && !isWireGuardFile(text)) throw Told(context.getString(R.string.local_replace_links))
                Result.success(text)
            } catch (e: Told) {
                Result.failure(e)
            }
            val name = withContext(Dispatchers.IO) { fileName(context, uri) }
            read.onSuccess { replacement = it to generation }
            updateLocal(local.uuid) {
                it.copy(
                    busy = false,
                    picked = name,
                    pickedSize = read.getOrNull()?.toByteArray()?.size?.toLong() ?: 0,
                    error = read.exceptionOrNull()?.message.orEmpty(),
                )
            }
        }
    }

    /**
     * «Заменить»: checked by the core, then saved as the editor saves (D-643) — or, built by a template or a WireGuard
     * file, rebuilt from the new file ([replaceSource]). A failure leaves the old file.
     */
    fun replaceLocal(context: Context) {
        val local = _state.value.local?.takeIf { !it.busy } ?: return
        val (text, generation) = replacement ?: return
        val uuid = local.uuid
        val profile = _state.value.profiles.firstOrNull { it.uuid == uuid } ?: return
        // A WireGuard or AmneziaWG file is converted and checked by the service's commit, as when added (D-665, D-674).
        val native = NativeFile.WireGuard.takeIf { isWireGuardFile(text) }
        val committed = native != null || profile.template.isNotEmpty() || profile.templateRequested.isNotEmpty()
        updateLocal(uuid) { it.copy(busy = true, error = "") }

        viewModelScope.launch {
            val error = try {
                when (val invalid = if (native == null) validate(context, text) else null) {
                    null -> if (committed) {
                        runCatching { replaceSource(context, profile, text, generation, native) }.exceptionOrNull()?.let { e ->
                            if (e is CancellationException || e is BackupBusyException) throw e
                            templateFailure(context, e)
                        }
                    } else {
                        saveProfileConfig(context, uuid, text, generation, edited = false)
                        null
                    }
                    ConfigResult.NoSpace -> context.getString(com.github.kr328.clash.service.R.string.no_space)
                    is ConfigResult.Invalid -> context.getString(R.string.local_replace_invalid) + "\n" + invalid.message
                    else -> context.getString(R.string.local_replace_failed)
                }
            } catch (_: BackupBusyException) {
                context.getString(R.string.backup_busy)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                context.getString(if (context.outOfSpace) com.github.kr328.clash.service.R.string.no_space else R.string.local_replace_failed)
            }

            if (error == null) {
                replacement = null
                // The editor's unsaved edit was of the old file.
                withContext(Dispatchers.IO) { runCatching { ConfigDraft(context.noBackupFilesDir.resolve("config-draft")).drop(uuid.toString()) } }
                // A commit reloads the active config itself.
                val active = !committed && runCatching { withProfile { queryActive() } }.getOrNull()?.uuid == uuid
                if (active && Remote.broadcasts.clashRunning) context.sendOverrideChanged()
            }
            // What runs: a template builds a config of another size than the file.
            val size = if (error == null) withContext(Dispatchers.IO) { runCatching { configFile(context, uuid).length() }.getOrNull() } else null
            updateLocal(uuid) {
                it.copy(
                    busy = false,
                    error = error.orEmpty(),
                    done = if (error == null) context.getString(R.string.local_replaced) else null,
                    size = size ?: it.size,
                )
            }
            if (error == null) refresh(context)
        }
    }

    /**
     * A file replaced in template mode (D-664) or a [native] one: the editor's save would write the built config or the
     * unconverted file. The new file goes into a draft as its `config.yaml`, without the kept one, and the commit builds
     * it again; a failure drops the draft.
     */
    private suspend fun replaceSource(context: Context, profile: Profile, text: String, generation: String, native: NativeFile?) =
        BackupRuntime.uiFileOperation(context) {
            if (BackupRuntime.generation(context) != generation) throw BackupBusyException()
            val uuid = profile.uuid

            withProfile {
                patch(uuid, profile.name, profile.source, profile.interval, profile.followProvider, profile.ageSecretKey)
                try {
                    context.writePending(uuid) {
                        writeAtomically(it.resolve("config.yaml"), text)
                        it.resolve(SOURCE_FILE).delete()
                    }
                    commit(uuid, native = native)
                } catch (e: Exception) {
                    withContext(NonCancellable) { runCatching { release(uuid) } }
                    throw e
                }
            }
        }

    /** No system file window on this device (some TVs): the sheet says so. */
    fun localPickerUnavailable(context: Context) {
        val uuid = _state.value.local?.uuid ?: return
        updateLocal(uuid) { it.copy(busy = false, error = context.getString(R.string.backup_no_picker)) }
    }

    fun setSendHwid(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { ServiceStore(context).sendHwid = enabled }

            refresh(context)
        }
    }

    private companion object {
        /**
         * Сколько ждём ответа службы об окончании обновления, прежде чем сдаться. Only a killed service needs
         * this: a subscription with mirrors may take longer than 90 s — 10 s for each silent address, twice with
         * the VPN on, and 60 s for the last (`subscription_mirrors.go`) — and was told «Нет ответа» mid-download.
         */
        const val UPDATE_TIMEOUT = 5 * 60_000L

        /** Сколько ждём от системы адрес домашней сети, прежде чем сказать, что её нет. */
        const val NO_NETWORK_MS = 500L

        /** The pasted text on its way to the service, in the cache directory: one add runs at a time. */
        const val PASTED = "pasted-links.txt"
    }

}

/**
 * Список в порядке [order] (номера подписок): известные — по нему, новые — в конце, в каком пришли
 * от службы (по времени добавления). Сортировка устойчивая, поэтому новые друг с другом не мешаются.
 */
internal fun <T> List<T>.inOrder(order: List<String>, key: (T) -> String): List<T> {
    val place = order.withIndex().associate { it.value to it.index }

    return sortedBy { place[key(it)] ?: Int.MAX_VALUE }
}

/**
 * The screen's order (stage 19, package 4): the active one, then favourites, then the rest. The sort
 * is stable, so each group keeps the stored order.
 */
internal fun <T> List<T>.grouped(active: (T) -> Boolean, favorite: (T) -> Boolean): List<T> =
    sortedBy { if (active(it)) 0 else if (favorite(it)) 1 else 2 }

/**
 * [from] takes the place of [to]: before it when dragged up, after it when dragged down. Others
 * keep their order; an unknown key leaves the list as it is.
 */
internal fun <T, K> List<T>.moved(from: K, to: K, key: (T) -> K): List<T> {
    val target = indexOfFirst { key(it) == to }
    val moved = indexOfFirst { key(it) == from }

    if (target < 0 || moved < 0) return this

    return toMutableList().apply { add(target, removeAt(moved)) }
}

/**
 * Доля загрузки добавляемой подписки по сообщению ядра (D-212). Конфиг приходит одним куском
 * неизвестного размера — ему отдан небольшой запас в начале. Наборы правил и провайдеры узлов
 * качаются по одному, ядро называет номер и общее число — основная часть идёт по этому счёту.
 * Остаток — проверка конфига. Сообщение не о ходе загрузки — `null`.
 */
internal fun addProgress(status: FetchStatus): Float? = when (status.action) {
    FetchStatus.Action.FetchConfiguration -> CONFIG_PART
    FetchStatus.Action.FetchProviders ->
        if (status.max > 0) CONFIG_PART + PROVIDERS_PART * status.progress.coerceIn(0, status.max) / status.max
        else null
    FetchStatus.Action.Verifying -> CONFIG_PART + PROVIDERS_PART
    else -> null
}

/**
 * The core asks another address of the subscription after the first one failed (stage 21): the sheets
 * say «Пробую запасной адрес…». Each try sets it anew; a message that is not a try — `null`.
 */
internal fun backupTry(status: FetchStatus): Boolean? =
    if (status.action == FetchStatus.Action.FetchConfiguration) status.args.getOrNull(1) == "backup" else null

/**
 * Доли заливки: скачивание конфига и наборы правил; остальное — проверка. По замеру на боевой
 * подписке (F-220): из 10 с конфиг занял 2, наборы правил — 7,7.
 */
private const val CONFIG_PART = 0.2f
private const val PROVIDERS_PART = 0.77f

/** Сколько панель ждёт, пока кнопка дольётся до конца: чуть дольше самой доливки (`SheetButton`). */
private const val FILL_UP_MS = 350L

/** Ошибка, у которой текст уже для человека, — в отличие от сырых текстов службы и ядра. */
private class Told(text: String) : Exception(text)

/**
 * Неудача загрузки подписки словами (D-227). Незнакомую ошибку ядра дописываем строкой ниже, без
 * адресов: по ней поддержка поймёт, что не так с конфигом.
 */
/** The download failed on an encrypted subscription: no key, or not the one it was encrypted to. */
private val Throwable.encrypted: Boolean
    get() = this !is Told && Failure.of(message).kind == Failure.Kind.Encrypted

/**
 * A template switch's failure: a download one in the words of an update's, else the reason itself — the converter's
 * refusals are written for people, and «check the link» would send them the wrong way.
 */
private fun templateFailure(context: Context, error: Throwable): String {
    val failure = Failure.of(error.message, Failure.Kind.BadConfig, context.outOfSpace)
    val reason = if (failure.kind == Failure.Kind.BadConfig) LogScrubber.scrub(failure.detail) else failure.text(context)

    return context.getString(R.string.config_template_failed, reason.ifBlank { Failure(Failure.Kind.Unknown).text(context) })
}

/** Конфиг mihomo, а не ссылки: без узлов или их источников конфиг подписке ни к чему. */
private val CONFIG = Regex("""^(proxies|proxy-providers)\s*:""", RegexOption.MULTILINE)

/** A top-level YAML key; a link's scheme is followed by `//`, not by a space or the line's end. */
private val YAML_KEY = Regex("""^[A-Za-z][\w-]*[ \t]*:(?:[ \t]|$)""", RegexOption.MULTILINE)

/** Whether [text] reads as a mihomo config with no nodes: [CONFIG] found none, yet it has YAML keys. */
internal fun isConfigWithoutNodes(text: String): Boolean = !CONFIG.containsMatchIn(text) && YAML_KEY.containsMatchIn(text)

/** The downloaded subscription with this [link], if any. */
internal fun List<Profile>.sameLink(link: String): Profile? =
    firstOrNull { it.type == Profile.Type.Url && it.imported && it.source.trim() == link }

private class Picked(val text: String, val name: String)

private fun SubscriptionsState.withoutLogin() = copy(addLogin = false, addUser = "", addPassword = "")

/** The native VPN file in [text], by content (D-665, D-671); `null` — YAML or links. */
internal fun nativeFile(text: String): NativeFile? = when {
    isWireGuardFile(text) -> NativeFile.WireGuard
    CONFIG.containsMatchIn(text) -> null
    OPENVPN_LINE.containsMatchIn(text) -> NativeFile.OpenVPN
    else -> null
}

/**
 * A line every OpenVPN file has one of. A YAML config is told apart above; a server file goes to the converter too,
 * for its refusal.
 */
private val OPENVPN_LINE = Regex("""^[ \t]*(?:client|tls-client|dev[ \t]+\S|remote[ \t]+\S)""", RegexOption.MULTILINE)

internal fun isWireGuardFile(text: String): Boolean {
    // Only the first meaningful line can be a header. A later one could be part of a YAML scalar.
    val header = text.lineSequence().map { it.substringBefore('#').trim() }.firstOrNull { it.isNotEmpty() }
    return header.equals("[Interface]", ignoreCase = true) || header.equals("[Peer]", ignoreCase = true)
}

private fun Throwable.shown(context: Context): String {
    if (this is Told) return message.orEmpty()

    val failure = message?.takeIf { it.isNotBlank() }?.let { Failure.of(it, Failure.Kind.BadConfig, context.outOfSpace) }
        ?: return ""

    return listOf(failure.text(context), LogScrubber.scrub(failure.detail)).filter { it.isNotBlank() }.joinToString("\n")
}

/**
 * What the add sheet opens with (stage 15): the clipboard's text when it is a subscription link or the node links the
 * core converts (`common/convert/converter.go`), a list of them included, and not the link of a subscription already
 * there — copied to add it, it would come back with every next «+».
 */
internal fun clipboardLink(text: String, sources: Collection<String>): String? {
    val link = text.trim()

    return link.takeIf { CLIP_LINK.containsMatchIn(it) && it !in sources }
}

private val CLIP_LINK = Regex(
    "^(https?|vless|vmess|trojan|ss|ssr|hysteria|hysteria2|hy2|tuic|anytls|socks5?)://\\S",
    RegexOption.IGNORE_CASE,
)

/** «number:millis,number:millis» — `AppStore.announcementsSeen`. */
internal fun seenOf(text: String): Map<String, Long> = text.split(',').mapNotNull { pair ->
    val (profile, at) = pair.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null

    at.toLongOrNull()?.let { profile to it }
}.toMap()

internal fun seenText(seen: Map<String, Long>): String = seen.entries.joinToString(",") { "${it.key}:${it.value}" }

/** Имя подписки, добавленной по ссылке, пока человек не назвал её сам: домен ссылки. */
internal fun defaultName(link: String): String = runCatching { Uri.parse(link).host }.getOrNull().orEmpty()

/**
 * Имя подписки на экране (D-117): своё, если человек его задал; иначе название от
 * провайдера (`profile-title`); иначе то, что поставили при добавлении, — домен ссылки.
 */
/**
 * Свой конфиг — без ссылки (D-125): копия правленого конфига или файл с телефона. Обновлять
 * его неоткуда, трафика и срока у него нет.
 */
val Profile.local: Boolean
    get() = source.isBlank()

/** Что можно отправить на телевизор (D-162): подписки со ссылкой, которую он возьмёт. */
internal val List<Profile>.sendable: List<Profile>
    get() = filter { subscriptionLink(it.source) != null }

/** What «Поделиться» and the TV transfer carry: the link, its mirrors and its age key (D-505). */
internal val Profile.installLink: InstallLink
    get() = InstallLink.of(source, mirrors, ageSecretKey)

/**
 * A link that came with a key fills the key field and shows it, as if pasted there; one without leaves what the
 * person typed (D-505), but not a key the [previous] link brought: that key belongs to its own subscription.
 */
internal fun SubscriptionsState.keyOf(given: InstallLink?, previous: InstallLink?): SubscriptionsState = when {
    given?.key != null -> copy(addKey = given.key, addKeyShown = true)
    previous?.key != null && addKey == previous.key -> copy(addKey = "")
    else -> this
}

/** The key saved with [raw]: a key a link brought goes only with that link, not with one typed over it. */
/**
 * The add sheet opened again while the last success still slides away (its `onClosed`, which clears, then never comes):
 * the added link would wait in the field for a second «Добавить», a duplicate. A link given since stays.
 */
internal fun SubscriptionsState.reopened(addedLink: String?): SubscriptionsState =
    if (!added || addedLink == null || input != addedLink) this
    else copy(input = "", given = null, addKey = "", addKeyShown = false, linked = false)

internal fun SubscriptionsState.addedKey(raw: String): String? =
    addKey.trim().takeIf { it.isNotEmpty() && (it != given?.key || given.link == raw) }

val Profile.shownName: String
    get() = if (name.isNotEmpty() && name != defaultName(source)) name else profileTitle.ifEmpty { name }
