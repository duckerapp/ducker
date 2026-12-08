package com.github.kr328.clash.ui.apps

import android.Manifest.permission.INTERNET
import android.content.Context
import com.github.kr328.clash.service.backup.BackupBusyException
import com.github.kr328.clash.service.backup.BackupRuntime
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Process
import android.widget.Toast
import com.github.kr328.clash.R
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.cancelChildren
import androidx.lifecycle.viewModelScope
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.core.model.ProfileNetwork
import com.github.kr328.clash.service.store.ConfigAppsStore
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.PackageFilter
import com.github.kr328.clash.util.withClash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

data class AppRow(
    val packageName: String,
    val label: String,
    val system: Boolean,
    /** Судьбу решает конфиг провайдера, галочка ничего не изменит. */
    val locked: Boolean = false,
    /** A row of the config's own lists the person may turn the other way (D-471). */
    val provider: Boolean = false,
    /** The person turned the provider's decision for it the other way. */
    val changed: Boolean = false,
    /** A rule in «Мои правила» takes it into the tunnel (D-473): changed there, not here. */
    val ruled: Boolean = false,
    /** Фактический исход при текущем режиме и выборе. */
    val inTunnel: Boolean = false,
)

data class AppsState(
    val loading: Boolean = true,
    /** Пока не прочитан — null: иначе экран на миг открывался на «Все» и прыгал на свой режим. */
    val mode: AccessControlMode? = null,
    val apps: List<AppRow> = emptyList(),
    val selected: Set<String> = emptySet(),
    val query: String = "",
    val showSystem: Boolean = false,
    val total: Int = 0,
    /** Сколько приложений выводит мимо туннеля сам конфиг. */
    val profileExcluded: Int = 0,
    /** Непусто, если конфиг пускает в туннель только перечисленные приложения. */
    val profileIncluded: Int = 0,
    /** Сколько из списка провайдера реально стоит на этом телефоне. */
    val profileInstalled: Int = 0,
    /** The active subscription's config apps the person reversed (D-471). */
    val reversed: Set<String> = emptySet(),
    /** `ducker-override-user: on`: the config's rows stay locked (D-60, D-471). */
    val providerLock: Boolean = false,
)

/**
 * Выбор приложений, которые идут через туннель (замена экрана CMFA, этап 8.3).
 *
 * Список собирается один раз и держится в памяти целиком, а в состояние уходит уже
 * отфильтрованный: приложений на телефоне несколько сотен, и перечитывать `PackageManager`
 * на каждую букву поиска незачем.
 */
class AppsViewModel : ViewModel() {
    private val _state = MutableStateFlow(AppsState())
    val state: StateFlow<AppsState> = _state.asStateFlow()

    private var all: List<AppRow> = emptyList()
    private var saved: Set<String> = emptySet()
    private var savedMode: AccessControlMode? = null
    /** Each mode's own marks (D-680); [AppsState.selected] holds the shown mode's while it is shown. */
    private var marks: Map<AccessControlMode, Set<String>> = emptyMap()
    private var profile: ProfileNetwork = ProfileNetwork()
    /** The active subscription: the config's lists and the person's reversals of them are its own (D-471). */
    private var subscription: UUID? = null
    private var savedReversed: Set<String> = emptySet()
    /** The config's rows the person may reverse; empty under the provider's lock. */
    private var reversible: Set<String> = emptySet()
    /** The config's apps this subscription's rules take into the tunnel. */
    private var ruled: Set<String> = emptySet()

    /** Кого решает конфиг, а не галочка. Зависит от режима и профиля, но не от отметок. */
    private var locked: Set<String> = emptySet()
    private var lockedFor: AccessControlMode? = null
    private var backupGeneration = ""

    fun discardRestoredState(context: Context) {
        viewModelScope.coroutineContext.cancelChildren()
        _state.value = AppsState()
        subscription = null
        load(context)
    }

    fun load(context: Context) {
        viewModelScope.launch {
            try {
                BackupRuntime.uiFileOperation(context) { loadState(context) }
            } catch (_: BackupBusyException) {
                // The replacement refreshes the app filter once both stores are ready.
            }
        }
    }

    private suspend fun loadState(context: Context) {
        val currentGeneration = BackupRuntime.generation(context)
        val store = withContext(Dispatchers.IO) { ServiceStore(context) }

        val (stored, loaded) = withContext(Dispatchers.IO) {
            store.accessControlMode.let { mode -> mode to SHOWN_MODES.associateWith { store.marks(it, mode) } }
        }
        val uuid = withContext(Dispatchers.IO) { store.activeProfile }

        // Режима «Все» на экране нет (D-139): это «Без VPN» без отметок. Список, оставшийся
        // от прежнего выбора, при «Все» не действовал — отметить его значило бы включить молча: `marks` gives none there.
        val mode = if (stored == AccessControlMode.AcceptAll) AccessControlMode.DenySelected else stored
        val selected = loaded[mode].orEmpty()

        marks = loaded
        saved = selected
        savedMode = mode

        // Режим — сразу: список приложений собирается заметно дольше.
        _state.update { it.copy(mode = mode, selected = selected) }

        all = withContext(Dispatchers.IO) { loadApps(context) }

        // An uninstalled app's mark was counted and «Снять все» could not reach it (D-677). Saved as dropped: the
        // service ignores it already, so the tunnel needs no restart for it.
        val installed = all.mapTo(HashSet(), AppRow::packageName)
        marks = loaded.mapValues { (_, list) -> list.filterTo(HashSet()) { it in installed } }
        saved = marks[mode].orEmpty()
        _state.update { it.copy(selected = marks[it.mode].orEmpty()) }

        // Списки из профиля: их читает служба, а файл профиля разбирает ядро.
        // Если служба не поднята, считаем, что ограничений нет, — экран всё равно
        // покажет только выбор человека.
        profile = runCatching { withClash { queryProfileNetwork(null) } }
            .getOrDefault(ProfileNetwork())
        // The same reading as the service's (D-473): the lock from the last download, the reversals, the rules.
        val (providerLock, changes) = withContext(Dispatchers.IO) {
            uuid?.let { ConfigAppsStore(context).let { store -> store.locked(it) to store.changes(it) } }
                ?: (true to PackageFilter.Changes())
        }
        val reversed = changes.reversed

        subscription = uuid
        savedReversed = reversed
        ruled = changes.ruled.intersect(PackageFilter.listed(profile))
        reversible = if (providerLock) emptySet() else PackageFilter.listed(profile) - ruled
        lockedFor = null

        _state.update {
            it.copy(
                loading = false,
                mode = mode,
                total = all.size,
                profileExcluded = profile.excludePackage.size,
                profileIncluded = profile.includePackage.size,
                profileInstalled = all.count {
                    it.packageName in profile.excludePackage ||
                        it.packageName in profile.includePackage
                },
                reversed = reversed,
                providerLock = providerLock,
            )
        }

        backupGeneration = currentGeneration
        refilter(resort = true)
    }

    fun setMode(mode: AccessControlMode) {
        val current = _state.value
        if (current.mode == mode) return
        // Each mode keeps its own marks (D-680): a switch no longer turns the apps sent past the tunnel into the only
        // ones in it.
        current.mode?.let { marks = marks + (it to current.selected) }
        _state.update { it.copy(mode = mode, selected = marks[mode].orEmpty()) }

        refilter(resort = true)
    }

    fun toggle(packageName: String) {
        _state.update {
            // A config row turns the provider's decision the other way and back; the marks are for the other apps.
            if (packageName in reversible) {
                return@update it.copy(
                    reversed = if (packageName in it.reversed) it.reversed - packageName else it.reversed + packageName
                )
            }

            val selected =
                if (packageName in it.selected) it.selected - packageName
                else it.selected + packageName

            it.copy(selected = selected)
        }

        refilter()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }

        refilter(resort = true)
    }

    fun setShowSystem(value: Boolean) {
        _state.update { it.copy(showSystem = value) }

        refilter(resort = true)
    }

    fun selectAll() {
        _state.update {
            // Заблокированные конфигом не трогаем: их галочка всё равно ничего не решает. The config's rows change only
            // one by one, on purpose: a bank must not go into the tunnel with «Отметить все» (D-471).
            it.copy(selected = it.selected + it.apps.filterNot { it.locked || it.provider }.map(AppRow::packageName))
        }

        refilter()
    }

    fun selectNone() {
        _state.update {
            it.copy(selected = it.selected - it.apps.map(AppRow::packageName).toSet())
        }

        refilter()
    }

    /**
     * Сохраняет выбор. Возвращает true, если он изменился, — тогда вызывающему нужно
     * перезапустить ядро: список приложений задаётся при создании туннеля и на лету
     * не меняется.
     */
    suspend fun save(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            BackupRuntime.uiFileOperation(context) { saveState(context) }
        } catch (_: BackupBusyException) {
            false
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            withContext(Dispatchers.Main) {
                Toast.makeText(context.applicationContext, R.string.config_save_failed, Toast.LENGTH_SHORT).show()
            }
            false
        }
    }

    private fun saveState(context: Context): Boolean {
        if (backupGeneration != BackupRuntime.generation(context)) return false
        val store = ServiceStore(context)
        val current = _state.value
        // «Только выбранные» with nothing marked is stored as it is (D-680, amending D-677): the tunnel takes it as
        // everything through the VPN (D-139), and stored as «Все, кроме» it would switch on that mode's own marks.
        val mode = current.mode ?: return false
        val all = marks + (mode to current.selected)

        // С прежним «Все» сравниваем как с «Без VPN» без отметок: для туннеля это одно и то же,
        // перезапускать его незачем.
        val changed = current.selected != saved || mode != savedMode || current.reversed != savedReversed

        // The file first: if it fails, nothing of the choice is saved.
        subscription?.let { if (current.reversed != savedReversed) ConfigAppsStore(context).write(it, current.reversed) }
        store.saveAppFilter(
            mode, all[AccessControlMode.DenySelected].orEmpty(), all[AccessControlMode.AcceptSelected].orEmpty(),
        )

        marks = all
        saved = current.selected
        savedMode = mode
        savedReversed = current.reversed

        return changed
    }

    /**
     * [resort] — пересобрать порядок. При простой отметке галочки его трогать нельзя:
     * список отсортирован «отмеченные сверху», и приложение прыгало бы из середины
     * наверх прямо под пальцем.
     */
    private fun refilter(resort: Boolean = false) {
        val current = _state.value
        val mode = current.mode ?: return
        val query = current.query.trim()
        val decision = PackageFilter.decide(mode, current.selected, profile, PackageFilter.Changes(current.reversed, ruled))

        if (lockedFor != mode) {
            locked = PackageFilter.lockedByProfile(all.map(AppRow::packageName), mode, profile) - reversible
            lockedFor = mode
        }

        val apps = all
            .asSequence()
            .filter { current.showSystem || !it.system }
            .filter {
                query.isEmpty() ||
                    it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
            .map {
                it.copy(
                    locked = it.packageName in locked,
                    provider = it.packageName in reversible,
                    changed = it.packageName in current.reversed,
                    ruled = it.packageName in ruled,
                    inTunnel = PackageFilter.inTunnel(it.packageName, decision),
                )
            }
            .toList()
            .let { list ->
                if (!resort) {
                    // Порядок берём прежний: он уже показан человеку.
                    val order = current.apps.withIndex().associate { (i, row) -> row.packageName to i }

                    list.sortedBy { order[it.packageName] ?: Int.MAX_VALUE }
                } else {
                    // The config's rows the person may turn first, then their own marks; the rows the config locks
                    // last: they cannot be chosen and pushed the apps to search for down the list (D-677).
                    list.sortedWith(
                        compareBy<AppRow> { it.locked }
                            .thenByDescending { it.provider }
                            .thenByDescending { it.packageName in current.selected }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
                    )
                }
            }

        _state.update { it.copy(apps = apps) }
    }
}

private val SHOWN_MODES = listOf(AccessControlMode.DenySelected, AccessControlMode.AcceptSelected)

/**
 * Приложения, которым нужен интернет: и для «Приложений», и для своих правил (D-123). Список
 * собирается один раз на процесс (аудит 9б.7): с названиями это секунды на слабом телефоне, а
 * открывают его оба экрана. Заново — когда на телефоне что-то поставили, обновили или удалили
 * (об этом Android говорит сам) и при смене языка: названия переведены.
 */
internal suspend fun loadApps(context: Context): List<AppRow> = appsLock.withLock {
    val locales = context.resources.configuration.locales.toLanguageTags()
    // `null` — с прошлого вызова набор приложений не менялся.
    val changed = context.packageManager.getChangedPackages(appsSequence)

    apps?.takeIf { changed == null && locales == appsLocales }
        ?: queryApps(context).also {
            apps = it
            if (changed != null) appsSequence = changed.sequenceNumber
            appsLocales = locales
        }
}

private val appsLock = Mutex()
private val labelDispatcher = Dispatchers.IO.limitedParallelism(4)
private var apps: List<AppRow>? = null
private var appsSequence = 0
private var appsLocales = ""

private suspend fun queryApps(context: Context): List<AppRow> {
    val pm = context.packageManager
    val ownPackage = context.packageName
    val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

    fun readRows(batch: List<PackageInfo>): List<AppRow> = batch.mapNotNull { info ->
        if (info.packageName == ownPackage) return@mapNotNull null
        val app = info.applicationInfo ?: return@mapNotNull null

        // Без доступа в интернет приложению туннель не нужен; системные службы
        // с uid ниже пользовательского оставляем — у них разрешения не заявлены.
        val wantsInternet = info.requestedPermissions?.contains(INTERNET) == true ||
            app.uid < Process.FIRST_APPLICATION_UID

        if (!wantsInternet) return@mapNotNull null

        AppRow(
            packageName = info.packageName,
            label = app.loadLabel(pm).toString(),
            system = app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
        )
    }

    return try {
        coroutineScope {
            packages.chunked(16).map { batch ->
                async(labelDispatcher) { readRows(batch) }
            }.awaitAll().flatten()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: RuntimeException) {
        // Retry serially if concurrent resource reads fail.
        readRows(packages)
    }
}
