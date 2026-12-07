package com.github.kr328.clash

import com.github.kr328.clash.ui.config.ConfigState
import com.github.kr328.clash.ui.components.LocalPlainIcons
import com.github.kr328.clash.ui.components.LocalGlassBackdrop
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animate
import com.github.kr328.clash.ui.components.BounceOverscroll
import com.github.kr328.clash.ui.components.glassBackground
import com.github.kr328.clash.ui.components.glassSource
import com.github.kr328.clash.ui.components.glassSourceChanges
import com.github.kr328.clash.ui.components.rememberGlassBackdrop
import com.github.kr328.clash.ui.components.StillFor
import com.github.kr328.clash.ui.components.rememberScreenWall
import com.github.kr328.clash.ui.components.WallMode
import com.github.kr328.clash.ui.components.screenWallMode
import com.github.kr328.clash.ui.components.screenWallSource
import androidx.activity.result.PickVisualMediaRequest
import com.github.kr328.clash.ui.components.backdropTopDark
import com.github.kr328.clash.ui.theme.LocalBackdropTone
import com.github.kr328.clash.ui.theme.airPageTravel
import androidx.compose.runtime.SideEffect
import com.github.kr328.clash.ui.components.glassSupported
import com.github.kr328.clash.ui.components.GLASS_TUNING_PACKAGE
import com.github.kr328.clash.ui.components.GlassTuning
import com.github.kr328.clash.ui.components.GlassTuningPanel
import com.github.kr328.clash.ui.components.LocalGlassTuning
import com.github.kr328.clash.ui.components.GlassStyle
import com.github.kr328.clash.ui.components.Symbols
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import com.github.kr328.clash.service.backup.BackupRuntime
import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import android.content.Intent
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.github.kr328.clash.ui.components.BackFollow
import com.github.kr328.clash.ui.components.BackLayer
import com.github.kr328.clash.ui.components.clearCardShadows
import com.github.kr328.clash.ui.components.SensitiveLock
import androidx.annotation.StringRes
import com.github.kr328.clash.ui.components.ScreenFrame
import com.github.kr328.clash.ui.components.TvFocus
import com.github.kr328.clash.ui.components.TvSplash
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.github.kr328.clash.ui.home.ThemeButton
import com.github.kr328.clash.ui.home.BrandTitle
import com.github.kr328.clash.ui.home.LocalWordmark
import com.github.kr328.clash.ui.components.TvTool
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.tvCanvas
import com.github.kr328.clash.ui.components.focusRoom
import com.github.kr328.clash.ui.components.pageBoundary
import com.github.kr328.clash.ui.components.TvPagerScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import com.github.kr328.clash.ui.subscriptions.AddSubscriptionButton
import com.github.kr328.clash.util.publishShortcuts
import androidx.annotation.RequiresApi
import android.graphics.drawable.Icon
import android.content.ComponentName
import android.app.StatusBarManager
import android.app.UiModeManager
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.LocaleList
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.Settings
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalFocusManager
import com.github.kr328.clash.ui.components.TABS
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.lifecycle.lifecycleScope
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.remote.Broadcasts
import com.github.kr328.clash.remote.Remote
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.ui.home.HomeScreen
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.home.NodePicker
import com.github.kr328.clash.ui.rules.RulesScreen
import com.github.kr328.clash.ui.config.ConfigScreen
import com.github.kr328.clash.ui.config.ConfigViewModel
import com.github.kr328.clash.ui.config.ConfigResult
import com.github.kr328.clash.ui.components.lowWindow
import com.github.kr328.clash.ui.home.HomeViewModel
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.mutableStateOf
import com.github.kr328.clash.ui.proxy.ProxyScreen
import com.github.kr328.clash.ui.settings.BackupActions
import com.github.kr328.clash.ui.settings.BackupDialogs
import com.github.kr328.clash.ui.settings.BackupViewModel
import com.github.kr328.clash.ui.settings.SettingsScreen
import com.github.kr328.clash.ui.settings.SettingsStore
import com.github.kr328.clash.ui.settings.SettingsViewModel
import com.github.kr328.clash.ui.apps.AppsScreen
import com.github.kr328.clash.ui.logs.LogsScreen
import com.github.kr328.clash.ui.logs.LogsViewModel
import com.github.kr328.clash.ui.apps.AppsViewModel
import com.github.kr328.clash.ui.probe.ProbeScreen
import com.github.kr328.clash.ui.features.ConnectionsScreen
import com.github.kr328.clash.ui.features.ConnectionVia
import com.github.kr328.clash.ui.features.ConnectionsViewModel
import com.github.kr328.clash.ui.features.ShareScreen
import com.github.kr328.clash.ui.features.ShareViewModel
import com.github.kr328.clash.ui.features.MobileScreen
import com.github.kr328.clash.ui.features.MobileViewModel
import com.github.kr328.clash.ui.features.FeaturesScreen
import com.github.kr328.clash.ui.bird.BirdScreen
import com.github.kr328.clash.ui.probe.ProbeViewModel
import com.github.kr328.clash.ui.proxy.ProxyViewModel
import com.github.kr328.clash.ui.subscriptions.AddSubscriptionDialog
import com.github.kr328.clash.ui.subscriptions.InstallLink
import com.github.kr328.clash.ui.subscriptions.SendToTvSheet
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.ui.subscriptions.SubscriptionAddressesSheet
import com.github.kr328.clash.ui.subscriptions.ConfigTemplateSheet
import com.github.kr328.clash.ui.subscriptions.shownName
import com.github.kr328.clash.ui.subscriptions.sendable
import com.github.kr328.clash.ui.subscriptions.clipboardLink
import com.github.kr328.clash.ui.home.WelcomeActions
import com.github.kr328.clash.ui.settings.LanguagePicker
import com.github.kr328.clash.ui.subscriptions.DeleteSubscriptionDialog
import com.github.kr328.clash.ui.subscriptions.EditSubscriptionDialog
import com.github.kr328.clash.ui.components.DuckerScaffold
import com.github.kr328.clash.ui.subscriptions.SubscriptionsScreen
import com.github.kr328.clash.ui.subscriptions.SubscriptionsViewModel
import com.github.kr328.clash.ui.subscriptions.UpdateEditedDialog
import com.github.kr328.clash.ui.subscriptions.local
import com.github.kr328.clash.ui.theme.DuckerTheme
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.ServiceStart
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.common.util.providerLink
import com.github.kr328.clash.service.StopNotice
import com.github.kr328.clash.service.util.sendBroadcastSelf
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.ui.home.BackgroundStep
import com.github.kr328.clash.ui.home.BackgroundSheet
import com.github.kr328.clash.ui.home.BackgroundNotice
import com.github.kr328.clash.ui.home.VpnSheet
import com.github.kr328.clash.ui.settings.MAIL
import com.github.kr328.clash.ui.update.UpdateSheet
import com.github.kr328.clash.ui.update.UpdatedSheet
import com.github.kr328.clash.update.Updater
import androidx.lifecycle.Lifecycle
import com.github.kr328.clash.util.requestBackgroundWork
import com.github.kr328.clash.util.openVendor
import com.github.kr328.clash.util.Vendor
import com.github.kr328.clash.store.TipsStore
import com.github.kr328.clash.store.AppStore
import com.github.kr328.clash.store.BackgroundReminder
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Главный экран приложения (этап 3).
 *
 * Не наследует BaseActivity из CMFA: та завязана на их слой Design с разметкой в XML,
 * а мы этот слой заменяем (D-2, D-3). Запуск службы и разрешение на VPN переиспользуются
 * как есть — это сетевой слой, его мы не трогаем.
 */
/**
 * Наследуемся от `AppCompatActivity`, а не от `ComponentActivity`: до Android 13 выбор языка
 * приложения работает только через подмену контекста, которую делает AppCompat (D-49).
 */
/** Сколько ждём остановки службы перед перезапуском после правки списка приложений. */
private const val RESTART_TIMEOUT = 5000L

class HomeActivity : AppCompatActivity(), Broadcasts.Observer {
    // Через `viewModels()`, а не `lazy { … }`: созданная руками вью-модель не привязана
    // к жизненному циклу, поэтому `onCleared()` у неё не вызывается никогда. Её корутины
    // продолжают работать после закрытия экрана — опрос трафика раз в секунду остаётся
    // висеть, а подписка на журнал не снимается. При смене языка или поворота экрана
    // каждая новая активити заводила ещё одну копию поверх старой.
    private var backupGeneration = ""
    private val viewModel: HomeViewModel by viewModels()
    private val proxyViewModel: ProxyViewModel by viewModels()
    private val subscriptionsViewModel: SubscriptionsViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val backupViewModel: BackupViewModel by viewModels()
    private val probeViewModel: ProbeViewModel by viewModels()
    private val connectionsViewModel: ConnectionsViewModel by viewModels()
    private val shareViewModel: ShareViewModel by viewModels()
    private val mobileViewModel: MobileViewModel by viewModels()
    private val appsViewModel: AppsViewModel by viewModels()
    private val logsViewModel: LogsViewModel by viewModels()
    private val configViewModel: ConfigViewModel by viewModels()

    /** Stage 15's lock before the subscription link and the config. */
    private val lock = SensitiveLock(this)

    /** [action] behind the lock when it is on; read from the store, so a tap right after the start is guarded too. */
    private fun guard(@StringRes reason: Int, action: () -> Unit) =
        lock.guard(SettingsStore(this).lockSensitive, reason, action)

    /** Кнопка «Подключиться» нажата без подписки — открыть вкладку подписок с окном добавления. */
    private val needSubscription = mutableStateOf(false)

    /** Открыли уведомлением о новой версии — показать панель обновления. */
    private val updateRequest = mutableStateOf(false)

    /** Запрос разрешения VPN ждёт, пока панель перед ним не отпустят (`askVpn`). */
    private val vpnRequest = mutableStateOf<Intent?>(null)

    private val tips by lazy { TipsStore(this) }

    private val backgroundReminder by lazy { mutableStateOf(tips.backgroundReminder) }
    private var backgroundForegroundEntry = false
    private var backgroundRequestLaunching = false
    // Keep the sheet mounted until its closing animation completes.
    private var backgroundOpen by mutableStateOf(false)
    private var backgroundShown by mutableStateOf(false)
    private var backgroundStep by mutableStateOf(BackgroundStep.Allow)

    /** The language the shortcuts were published in: a new one does not recreate the screen (D-508). */
    private var shortcutLocales: LocaleList? = null

    /** Returns to the foreground, including from transparent system windows. */
    private val resumes = mutableIntStateOf(0)

    /** Returns of the app to the foreground: «Прокси» reads the core again by them (D-299). */
    private val starts = mutableIntStateOf(0)

    /** ducker's own splash on a TV is up (D-379): until Home's data is there, see [holdSplash]. */
    private val splashing = mutableStateOf(false)
    private var splashTimedOut by mutableStateOf(false)
    private var launchWelcome by mutableStateOf(false)
    private var homeComposed = false
    private var composedWelcome = false

    private val qrScanner = registerForActivityResult(QrScanActivity.Scan) { text ->
        subscriptionsViewModel.scanned(text)
    }

    /** The glass style: the own picture behind Home, from the system's photo picker. */
    private val pickGlassImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) settingsViewModel.setGlassImage(this, uri)
    }

    /** «Файл» в окне добавления подписки: любой тип — у `.yaml` на телефоне часто нет своего. */
    private val pickSubscriptionFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) subscriptionsViewModel.addFile(this, uri)
    }

    /** A local config's «Экспорт» (D-664): the place and name of the file; the sheet stays open meanwhile. */
    private val exportLocalConfig = registerForActivityResult(ActivityResultContracts.CreateDocument("application/yaml")) { uri ->
        subscriptionsViewModel.exportLocal(this, uri)
    }

    /** A local config's «Заменить файл»: any type, as «Файл» when adding. */
    private val pickLocalConfig = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        subscriptionsViewModel.pickReplacement(this, uri)
    }

    /** Some TVs have no system file window (the Android 8 TV image): the screen that asked says so, not a crash. */
    private fun launchFiles(unavailable: () -> Unit, launch: () -> Unit) = try {
        launch()
    } catch (_: ActivityNotFoundException) {
        unavailable()
    }

    private fun launchLocal(launch: () -> Unit) = launchFiles({ subscriptionsViewModel.localPickerUnavailable(this) }, launch)

    private fun pickSubscriptionFile() = launchFiles({ subscriptionsViewModel.addPickerUnavailable(this) }) {
        pickSubscriptionFile.launch(arrayOf("*/*"))
    }

    private val pickBackup = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        backupViewModel.sourceChosen(uri)
    }

    private val createBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        backupViewModel.destinationChosen(uri)
    }

    private fun chooseBackup() {
        if (!backupViewModel.startImport()) return
        try {
            pickBackup.launch(arrayOf("*/*"))
        } catch (_: ActivityNotFoundException) {
            backupViewModel.pickerUnavailable()
        }
    }

    private fun submitBackupPassword() {
        val name = backupViewModel.submitPassword() ?: return
        try {
            createBackup.launch(name)
        } catch (_: ActivityNotFoundException) {
            backupViewModel.pickerUnavailable()
        }
    }

    /** Журнал сохраняется туда, куда укажет человек: своей папки у приложения нет. */
    private val saveLog = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@registerForActivityResult

        lifecycleScope.launch {
            val text = logsViewModel.report(this@HomeActivity)

            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    // Поток может не открыться (папка удалена, нет прав) — это отказ,
                    // а не успех: иначе человек увидит «сохранено» и пустое место.
                    val stream = contentResolver.openOutputStream(uri)
                        ?: error("не удалось открыть файл")

                    stream.use { it.write(text.toByteArray()) }
                }
            }.isSuccess

            Toast.makeText(
                this@HomeActivity,
                if (saved) R.string.logs_saved else R.string.logs_save_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    /**
     * Разрешение на уведомления. Без него на Android 13+ служба работает молча: не видно
     * ни скорости, ни самого факта подключения, и вернуться в приложение из шторки нельзя.
     * Просили его только экраны CMFA, поэтому на своём интерфейсе уведомления пропали.
     */
    /**
     * «Сохранить как» → файлом (D-124). Файл с телефона — окно открывается в его папке:
     * положить правленый рядом, под своим именем.
     */
    private val exportConfig = registerForActivityResult(
        object : ActivityResultContracts.CreateDocument("application/yaml") {
            override fun createIntent(context: Context, input: String): Intent =
                super.createIntent(context, input).apply {
                    configViewModel.state.value.file?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
                }
        }
    ) { uri ->
        if (uri != null) configViewModel.export(this, uri)
        else configViewModel.cancelExport()
    }

    private val notificationPermission = registerForActivityResult(RequestPermission()) { }

    private val vpnPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            when (startClashService()) {
                ServiceStart.Busy -> backupBusy()
                ServiceStart.Rejected -> startRefused()
                else -> Unit
            }
        } else {
            // В разрешении отказали — кнопку надо отпустить, иначе она останется
            // не нажимаемой до истечения таймаута.
            viewModel.cancelToggling()
        }
    }

    private val backgroundPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        backgroundRequestLaunching = false
        // The Settings action does not document a result code for the user's choice.
        val allowed = refreshBackgroundAccess()

        if (allowed && Vendor.current != null && !tips.backgroundHintSeen) {
            openBackground(BackgroundStep.Vendor)
        } else {
            backgroundOpen = false
        }
    }

    // A TV with a larger canvas than Android TV's 960×540 gets that canvas (see [tvCanvas]).
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(tvCanvas(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        backupGeneration = BackupRuntime.generation(this)

        // Настройка задаётся один раз, а применять её приходится каждой новой задаче.
        applyRecents(SettingsStore(this).hideFromRecents)

        // Ярлыки на значке (D-87). Вне главного потока: это вызов в системную службу,
        // а первому кадру он ни к чему.
        lifecycleScope.launch(Dispatchers.IO) { runCatching { publishShortcuts() } }
        shortcutLocales = resources.configuration.locales

        // Телевизор (этап 6, D-12): тот же APK, но док слева и управление пультом.
        val tv = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        // Edge to edge before Android 15 too, as 15 enforces it: otherwise the system paints the status bar itself,
        // and the theme wave (D-66) cannot cover it — the bar switched colour at once, ahead of the wave.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // And into the camera cutout, as 15 does: sideways the default left a black strip of its width at one side
        // (D-479). The screens keep clear of it through their `displayCutout` insets.
        // Android 9+: there is no cutout API before it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        // On a TV the keyboard lies over the app (D-377): before the window was drawn edge to edge, `adjustResize`
        // shrank the whole app on Android 14 — the dock included — whenever Gboard reported its height (F-362).
        if (tv) window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)

        // Not when the data is already there, as after a change of language: the splash would only blink.
        splashing.value = tv && !viewModel.state.value.loaded

        setContent {
            val home = viewModel.state.collectAsState()
            val loaded by remember(home) { derivedStateOf { home.value.loaded } }
            val welcome = launchWelcome
            val canDraw = loaded || splashTimedOut
            SideEffect {
                homeComposed = canDraw
                composedWelcome = welcome
            }

            val settingsState by settingsViewModel.state.collectAsState()

            // The liquid glass style: chosen, on a phone that draws it; otherwise the app is Air.
            val glassOn = !tv && glassSupported && settingsState.style == SettingsStore.STYLE_GLASS
            // Ducker Glass is dark only, the light theme keeps Air (the owner, 23.11): its glass was tuned on the dark
            // pictures, and Home's theme button and the theme choice hide while it is on.
            val dark = when {
                glassOn -> true
                settingsState.theme == SettingsStore.THEME_LIGHT -> false
                settingsState.theme == SettingsStore.THEME_DARK -> true
                // Телевизор смотрят в полутьме — там тёмная, что бы ни сообщала система, пока
                // проверки на настоящих телевизорах не покажут иного.
                else -> tv || isSystemInDarkTheme()
            }
            // The backdrop's top, under the status bar and the tabs' headers: they take its tone, whatever the theme.
            val backdropTop = if (glassOn) backdropTopDark(settingsState.glassBackdrop, settingsState.glassImageTopDark) else null
            // A screen over the tabs (settings, log…) hides the backdrop: the status bar is the theme's again there.
            val overScreen = remember { mutableStateOf(false) }

            val homeContent: @Composable () -> Unit = {
                val state by home
                val tuning = remember(tv) {
                    if (!tv && glassSupported && packageName == GLASS_TUNING_PACKAGE) GlassTuning(applicationContext) else null
                }
                CompositionLocalProvider(LocalGlassTuning provides tuning, LocalWordmark provides settingsState.wordmark) {
                val pagerState = rememberPagerState { TABS }
                val scope = rememberCoroutineScope()
                val focusManager = LocalFocusManager.current
                val tvFocus = remember { if (tv) TvFocus() else null }

                // Состояние вкладки «Прокси» живёт здесь, а не внутри экрана: страницу
                // уничтожает и заход в настройки, и уход на дальнюю вкладку, а поиск,
                // раскрытые группы и прокрутка должны это пережить (D-76).
                var proxyQuery by rememberSaveable { mutableStateOf("") }
                // Своим сейвером: штатный хранит только то, что кладётся в Bundle,
                // а список состояния туда не кладётся — приложение падало на запуске.
                val proxyFlipped = rememberSaveable(
                    saver = listSaver<MutableList<String>, String>(
                        save = { it.toList() },
                        restore = { it.toMutableStateList() },
                    ),
                ) { mutableStateListOf<String>() }
                val proxyList = rememberProxyList()

                var showSettings by rememberSaveable { mutableStateOf(false) }
                var showProbe by rememberSaveable { mutableStateOf(false) }
                // «Возможности» and its «Подключения» (stage 15), over the tabs as settings are.
                var showFeatures by rememberSaveable { mutableStateOf(false) }
                var showConnections by rememberSaveable { mutableStateOf(false) }
                // «Мобильная сеть» (D-423), over «Возможности» as «Подключения» is.
                var showMobile by rememberSaveable { mutableStateOf(false) }
                // «Раздача по Wi-Fi» (D-465), over «Возможности» as «Мобильная сеть» is.
                var showShare by rememberSaveable { mutableStateOf(false) }
                // Ducker Bird: the question after six taps on Home's title, then the game over everything.
                var birdAsk by remember { mutableStateOf(false) }
                var showBird by rememberSaveable { mutableStateOf(false) }
                val subscriptionsState by subscriptionsViewModel.state.collectAsState()
                // Панель правки, как и добавления, живёт в композиции, пока уезжает вниз (D-100).
                var editShown by remember { mutableStateOf(false) }
                // Свои правила подписки (D-123) и её конфиг (D-124): открываются из её правки.
                // Читаются сразу, а экран въезжает, когда панель уехала: вместе с ней, под
                // уезжающей панелью, он въезжал двумя встречными движениями, а если ждать
                // панель, чтобы только потом начать читать, — открывался дольше.
                // Кадром позже, чем уходит панель (D-128): на Redmi Note 9S закрытие её окна и
                // сборка экрана в одном кадре давали рывок в 190 мс.
                var editGone by remember { mutableStateOf(true) }

                LaunchedEffect(editShown) {
                    if (editShown) {
                        editGone = false
                    } else {
                        withFrameNanos { }
                        editGone = true
                    }
                }

                val showRules = subscriptionsState.rulesFor != null && editGone
                val configState by configViewModel.state.collectAsState()
                val showConfig = configState.open && editGone
                var showApps by rememberSaveable { mutableStateOf(false) }
                var showLogs by rememberSaveable { mutableStateOf(false) }
                val covered = showSettings || showProbe || showApps || showLogs || showRules || showConfig
                // The glass style: one picture under all three tabs, still as they move over it, and under the screens
                // over them (D-540, F-557's second half); the bird's game keeps its own. Air has none.
                val wallpaper = !tv && glassOn && settingsState.glassBackdrop != SettingsStore.BACKDROP_NONE
                val wallpaperBackdrop = if (wallpaper) rememberGlassBackdrop(still = StillFor.Tabs) else null
                // The screens over the tabs lie on iOS's plain background, or on it as the tuning panel says (the review app).
                val screenWall = rememberScreenWall(wallpaperBackdrop)
                // A plain background there (the same panel): the status bar and headers in the theme's tone, not the picture's.
                val plainScreens = screenWall !== wallpaperBackdrop && screenWallMode(tuning) != WallMode.PICTURE
                val screenTone = if (plainScreens) null else backdropTop
                // Over a glass screen the status bar keeps the picture's tone, as over the tabs.
                val airCovered = (wallpaperBackdrop == null || plainScreens) && (showProbe || showApps || showLogs || showConfig || showSettings || showRules)
                SideEffect { overScreen.value = airCovered }

                // Признаки «экран открыт» переживают выгрузку процесса, а данные экранов — нет.
                // Грузились они только по нажатию, и после возврата «Приложения» вечно показывали
                // загрузку, журнал молчал, а в замере нечего было выбрать (аудит, 9б.1). После
                // поворота экрана модели живы: список приложений с несохранёнными отметками не
                // перечитываем, остальные вызовы повтор переносят.
                LaunchedEffect(Unit) {
                    if (showApps && appsViewModel.state.value.loading) appsViewModel.load(this@HomeActivity)
                    if (showLogs) logsViewModel.start()
                    if (showProbe) probeViewModel.refresh()
                    if (showConnections) connectionsViewModel.start(this@HomeActivity)
                    if (showMobile) mobileViewModel.start(this@HomeActivity)
                }

                // «Подробный журнал» выключается сам через сутки (D-224), а настройки читаются один
                // раз, при создании окна: тумблер сверяем, открывая журнал и возвращаясь к нему.
                LaunchedEffect(showLogs, resumes.intValue) {
                    if (showLogs) settingsViewModel.refresh(this@HomeActivity)
                }

                // Закрытие экранов поверх вкладок — одно на жест «назад» и стрелку в шапке.
                val closeSettings = { showSettings = false }
                val closeApps = {
                    showApps = false

                    applyAppFilter()
                }
                val closeLogs = {
                    showLogs = false

                    logsViewModel.stop()
                }
                val closeProbe = { showProbe = false }
                val closeConnections = {
                    showConnections = false

                    // Air's hub under it keeps counting.
                    if (!showFeatures || tv || glassOn) connectionsViewModel.stop()
                }
                val closeMobile = {
                    showMobile = false

                    mobileViewModel.stop()
                }
                val closeShare = { showShare = false }
                val closeFeatures = { showFeatures = false }
                val closeBird = { showBird = false }

                // С дальних вкладок «назад» — это свайп на соседнюю вкладку: лента едет
                // за пальцем, отпустил — доезжает (D-91). С главной — выход из
                // приложения, его рисует система. Экраны поверх вкладок ловят «назад»
                // сами, в `BackLayer`.
                PredictiveBackHandler(
                    // По осевшей странице, а не по текущей: текущая переключается, как только
                    // лента под пальцем уехала за середину, обработчик выключался, и система
                    // обрывала жест прямо под пальцем.
                    // На телевизоре «назад» ведёт по доку, см. ниже.
                    enabled = !tv && !showSettings && !showProbe && !showApps && !showLogs && !showRules && !showConfig &&
                        !showFeatures && !showConnections && !showMobile && !showShare && pagerState.settledPage != 0,
                ) { events ->
                    val from = pagerState.settledPage
                    // The finger's way, caught up by a spring as a screen's card is: by a curved edge it leapt (BackFollow).
                    val way = Animatable(0f)

                    try {
                        var start = Float.NaN
                        var moved = 0f

                        pagerState.scroll {
                            coroutineScope {
                                launch { snapshotFlow { way.value }.collect { moved -= scrollBy(-(it - moved)) } }

                                events.collect { event ->
                                    if (start.isNaN()) start = event.touchX

                                    val target = abs(event.touchX - start)
                                        .coerceAtMost(pagerState.layoutInfo.pageSize.toFloat())

                                    launch(start = CoroutineStart.UNDISPATCHED) { way.animateTo(target, BackFollow) }
                                }

                                // Released: the page goes on by itself from where it is.
                                coroutineContext.cancelChildren()
                            }
                        }

                        pagerState.animateScrollToPage(from - 1)
                    } catch (e: CancellationException) {
                        scope.launch { pagerState.animateScrollToPage(from) }

                        throw e
                    }
                }

                // Без `by`: значение читает не экран, а те строки внизу, которые его
                // показывают. Иначе секундный тик пересобирал бы всю страницу (D-77).
                val metrics = viewModel.metrics.collectAsState()
                val proxyState by proxyViewModel.state.collectAsState()
                // «Без VPN» on «Подключения» is any node of type direct, the provider's DIRECTv4 too.
                LaunchedEffect(proxyState.nodeTypes) {
                    connectionsViewModel.nodeTypes = proxyState.nodeTypes
                }
                val probeState by probeViewModel.state.collectAsState()
                val connectionsState by connectionsViewModel.state.collectAsState()
                val shareState by shareViewModel.state.collectAsState()

                // «Раздача по Wi-Fi» goes off by itself when the network changes: its row and its page over «Возможности»
                // ask while «Возможности» is open.
                LaunchedEffect(showFeatures) {
                    if (showFeatures) shareViewModel.start() else shareViewModel.stop()

                    // The card says what is set for the mobile network.
                    if (showFeatures) mobileViewModel.load(this@HomeActivity)
                }

                // Air's hub shows the open connections live: the reading runs while the hub is up and the VPN on.
                val hubCounts = showFeatures && state.running && !tv && !glassOn
                LaunchedEffect(hubCounts, showConnections) {
                    if (hubCounts) connectionsViewModel.start(this@HomeActivity)
                    else if (!showConnections) connectionsViewModel.stop()
                }
                val mobileState by mobileViewModel.state.collectAsState()
                val appsState by appsViewModel.state.collectAsState()
                val logsState by logsViewModel.state.collectAsState()

                // Обновление приложения: панель живёт в композиции, пока уезжает вниз.
                val updateState by Updater.state.collectAsState()
                var updateOpen by remember { mutableStateOf(false) }
                var updateShown by remember { mutableStateOf(false) }
                val openUpdate = {
                    updateOpen = true
                    updateShown = true
                }

                // «Установка из этого источника» ещё не разрешена — сначала экран Android с этим
                // тумблером, и уже потом установщик. Иначе тот сам уводит в настройки, а после
                // возврата считает, что человек отказался: «Обновить» пришлось бы жать дважды.
                // Turning the download in advance on waits for it too: its notification installs with one tap.
                var afterInstallPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
                val withInstallPermission: (() -> Unit) -> Unit = { action ->
                    // Экрана с тумблером у системы нет — пусть спрашивает установщик.
                    if (packageManager.canRequestPackageInstalls() || !askInstallPermission()) {
                        action()
                    } else {
                        afterInstallPermission = action
                    }
                }

                LaunchedEffect(resumes.intValue) {
                    val action = afterInstallPermission ?: return@LaunchedEffect

                    afterInstallPermission = null

                    if (packageManager.canRequestPackageInstalls()) action()
                }

                // “What's new” in the version the app has just updated itself to.
                var updatedOpen by remember { mutableStateOf(false) }
                var updatedShown by remember { mutableStateOf(false) }

                // Из уведомления: что именно вышло, приложение после запуска узнаёт не сразу.
                LaunchedEffect(updateRequest.value, updateState.release) {
                    if (updateRequest.value && updateState.release != null) {
                        updateRequest.value = false
                        openUpdate()
                    }
                }

                // Android просит подтвердить установку. Его окно может открыть только окно
                // приложения — поэтому отсюда, а не из приёмника, и когда приложение на экране.
                LaunchedEffect(updateState.confirm, resumes.intValue) {
                    val confirm = updateState.confirm ?: return@LaunchedEffect

                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        Updater.confirmShown()
                        runCatching { startActivity(confirm) }
                    }
                }

                var shellSeen by remember { mutableStateOf(tips.backgroundHintSeen) }

                val markShellSeen = {
                    tips.backgroundHintSeen = true
                    shellSeen = true
                }

                // Первое подключение удалось — самое время объяснить, зачем работа в фоне, и
                // только потом показать системное окно. Один раз; дальше — карточка на
                // главной и «Работа в фоне» в настройках. Not on a TV: it is never off the charger, where Doze acts,
                // its request screens are stubs, and a TV's brand would pick a phone vendor's steps (F-346).
                LaunchedEffect(state.running) {
                    if (tv || !state.running || tips.backgroundAsked || refreshBackgroundAccess()) return@LaunchedEffect

                    delay(BACKGROUND_ASK_DELAY)

                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        tips.backgroundAsked = true
                        openBackground(BackgroundStep.Allow)
                    }
                }

                val backgroundNotice = when {
                    tv -> null

                    !settingsState.backgroundAllowed && tips.backgroundAsked &&
                        backgroundReminder.value.canShow(System.currentTimeMillis()) -> BackgroundNotice.Restricted(
                        onAllow = { openBackground(BackgroundStep.Allow) },
                        onLater = {
                            updateBackgroundReminder { it.snooze(System.currentTimeMillis()) }
                        },
                    )

                    // MIUI's autostart on: the step whose lack kills the VPN is done (F-418); the rest cannot be read.
                    settingsState.backgroundAllowed && !shellSeen &&
                        settingsState.autostart != true -> Vendor.current?.let { vendor ->
                        BackgroundNotice.Shell(vendor) { openBackground(BackgroundStep.Vendor) }
                    }

                    else -> null
                }

                // What is left to set up after the system closed the VPN (F-418): nothing on a TV, or on a phone
                // whose shell closes nothing itself once Android allows the background.
                val backgroundLeft = when {
                    tv -> null
                    !settingsState.backgroundAllowed -> BackgroundStep.Allow
                    Vendor.current != null -> BackgroundStep.Vendor
                    else -> null
                }

                LaunchedEffect(needSubscription.value) {
                    if (!needSubscription.value) return@LaunchedEffect

                    showSettings = false
                    showApps = false
                    showLogs = false

                    // Без анимации: поверх сразу открывается окно добавления,
                    // анимировать под ним нечего.
                    pagerState.scrollToPage(2)

                    subscriptionsViewModel.refresh(this@HomeActivity)
                    subscriptionsViewModel.showAdd(true)

                    needSubscription.value = false
                }

                // Данные вкладки обновляем, только когда листание закончилось.
                // `currentPage` переключается на середине жеста: незавершённый свайп
                // запускал бы замер задержек, которого никто не просил (D-76).
                LaunchedEffect(pagerState.settledPage) {
                    settledTab = pagerState.settledPage

                    when (pagerState.settledPage) {
                        1 -> proxyViewModel.open(this@HomeActivity)
                        2 -> subscriptionsViewModel.refresh(this@HomeActivity)
                    }
                }

                // «Прокси» is composed beside home and loads only once it is opened: after the process
                // was killed it shows the list it showed last instead of placeholders (D-391).
                LaunchedEffect(Unit) { proxyViewModel.restore(this@HomeActivity) }

                // The app came back with «Прокси» on screen: the page did not change, and the tab
                // would go on showing what it read before the app was left — on the walk home,
                // the delays of the mobile network (D-299). The first start is the effect above.
                LaunchedEffect(starts.intValue) {
                    if (starts.intValue > 1 && pagerState.settledPage == 1) {
                        proxyViewModel.open(this@HomeActivity)
                    }
                }

                // Выбор узла подтверждается службой не сразу, поэтому главную обновляем
                // и при возврате на неё, и когда подтверждение доходит уже после перехода.
                //
                // Only on a change: the first pass repeated what `onStart` has just asked for. And only of
                // what home shows — a group's choice, its node's delay, the mode: a check changes the list
                // every second, and home asked for its group again each time (F-393).
                LaunchedEffect(Unit) {
                    snapshotFlow {
                        val chosen = proxyState.groups.map { group ->
                            Triple(group.name, group.now, group.proxies.firstOrNull { it.name == group.now }?.delay)
                        }

                        Triple(pagerState.settledPage == 0 && !showSettings, chosen, proxyState.mode)
                    }.drop(1).collect { (onHome) ->
                        if (onHome) viewModel.refresh(this@HomeActivity)
                    }
                }

                // Клавиатуру снимаем на начале жеста, а не по остановке: иначе она едет
                // вместе с пальцем, а панель вкладок прыгает вверх вслед за ней.
                // На телевизоре ленту листает сам фокус в доке, и снимать его нельзя.
                if (!tv) LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.isScrollInProgress }
                        .filter { it }
                        .collect { focusManager.clearFocus(force = true) }
                }

                // Pending imports do not count. An inactive imported profile still needs the main dock (D-98).
                val outOfSpace = state.outOfSpace || subscriptionsState.outOfSpace
                val none = state.profile == null && !state.running &&
                    (state.hasSubscriptions == false || outOfSpace)

                // The first subscription is in the list a moment before home has it, and home without
                // it is the «Подписка не выбрана» card. The welcome stays until home has it and gives
                // way straight to the power button. A plain holder, not state: it is this line's own
                // previous answer.
                val arriving = state.profile == null &&
                    (subscriptionsState.busy || subscriptionsState.profiles.any { it.active })
                val welcomed = remember { booleanArrayOf(false) }
                val onboarding = (none || welcomed[0] && arriving).also { welcomed[0] = it }
                // The language sheet from the Air welcome's pill (D-605).
                var welcomeLanguage by remember { mutableStateOf(false) }

                // На главную — доездом, а не прыжком: подсветка на панели в это время
                // растягивается в кнопку, и обе к концу сходятся у левого края. Прыжком
                // подсветка на миг перескакивала на «Главную» ещё до слияния.
                LaunchedEffect(onboarding) {
                    if (onboarding) pagerState.animateScrollToPage(0)
                }

                // Быстрая смена узла на главной (D-116): узлы, задержки, избранное и сам выбор —
                // у вкладки «Прокси», главная берёт оттуда свою основную группу.
                val mainGroup = state.groups.firstOrNull()?.name
                val picker = remember(proxyState.groups, mainGroup) {
                    proxyState.groups.firstOrNull { it.name == mainGroup && it.selectable }
                        ?.let { NodePicker(group = it.name, now = it.now, nodes = it.proxies) }
                }

                val overlay = when {
                    showConfig -> "config"
                    showRules -> "rules"
                    showLogs -> "logs"
                    showApps -> "apps"
                    showProbe -> "probe"
                    showConnections -> "connections"
                    showMobile -> "mobile"
                    showShare -> "share"
                    showFeatures -> "features"
                    showBird -> "bird"
                    showSettings -> "settings"
                    else -> null
                }

                // «Прокси» checks its nodes by itself only while they are on screen (Q-102). Side effects
                // run before the effects of the same frame, so the tab knows it is open when it loads.
                val proxiesShown = pagerState.settledPage == 1 && overlay == null
                SideEffect { proxyViewModel.tabShown = proxiesShown }
                // The pages see the pager only through these, each changing as its own answer does, and read where it
                // is used: read in each page's content, the pager's page and scroll recomposed all three pages on
                // every tab switch, 10–13 ms of the main thread (F-590).
                val onHome = remember(pagerState) { derivedStateOf { pagerState.currentPage == 0 || pagerState.isScrollInProgress } }
                val onProxies = remember(pagerState) { derivedStateOf { pagerState.currentPage == 1 || pagerState.isScrollInProgress } }
                val settledHome = remember(pagerState) { derivedStateOf { pagerState.settledPage == 0 } }
                val noOverlay = overlay == null
                val homeMetrics = remember(noOverlay) {
                    { if (noOverlay && onHome.value) metrics.value else Snapshot.withoutReadObservation { metrics.value } }
                }
                val proxiesOnScreen = remember(noOverlay) { { noOverlay && onProxies.value } }

                // Пульт (этап 6). Старт — на вкладке в доке. «Назад» со страницы — в её вкладку,
                // из дока — на «Главную», с неё — выход. Экран поверх закрылся — фокус обратно
                // на страницу, на её начало, как при входе с дока (D-158).
                var pageFocused by remember { mutableStateOf(false) }
                // Вкладка, к которой едет лента на телевизоре.
                var tvTarget by remember { mutableIntStateOf(0) }
                var paging by remember { mutableStateOf<Job?>(null) }
                val flight = remember { PageFlight() }
                // Настройки или «Возможности» открыты кнопкой под доком, а не со страницы: focus returns to it.
                var fromTool by remember { mutableStateOf<FocusRequester?>(null) }
                // A TV asks before Back closes the app.
                var exitAsk by remember { mutableStateOf(false) }

                if (exitAsk) {
                    DuckerConfirmSheet(
                        title = stringResource(R.string.exit_title),
                        description = stringResource(if (state.running) R.string.exit_vpn_on else R.string.exit_vpn_off),
                        confirmLabel = stringResource(R.string.exit_yes),
                        cancelLabel = stringResource(R.string.exit_no),
                        isDestructive = false,
                        // As the system's own Back on the first screen: the app goes to the background.
                        onConfirm = {
                            exitAsk = false
                            moveTaskToBack(true)
                        },
                        onCancel = { exitAsk = false },
                    )
                }

                if (birdAsk) {
                    DuckerConfirmSheet(
                        title = stringResource(R.string.bird_title),
                        description = stringResource(R.string.bird_hint),
                        confirmLabel = stringResource(R.string.bird_yes),
                        cancelLabel = stringResource(R.string.bird_no),
                        isDestructive = false,
                        onConfirm = {
                            birdAsk = false
                            showBird = true
                        },
                        onCancel = { birdAsk = false },
                    )
                }

                if (tvFocus != null) {
                    // Подписок нет — во всём доке одна кнопка, и она на месте первой вкладки (D-98).
                    // В режиме касаний (мышь у эмулятора, пульт-указка) кнопки фокус не берут —
                    // тогда он встаёт в док с первым же нажатием клавиши.
                    val keys = LocalInputModeManager.current.inputMode == InputMode.Keyboard

                    // Not under a screen over the tabs: recreated with settings open (a new language), the dock took
                    // the focus from them and the frame showed through settings on the tab underneath. That screen
                    // takes the focus itself (`BackLayer`), and the page gets it back when it closes (below).
                    LaunchedEffect(onboarding, keys) {
                        if (keys && overlay == null) tvFocus.tabs[if (onboarding) 0 else pagerState.settledPage].requestFocus()
                    }

                    // Со страницы «назад» паркует пульт на её вкладке (D-161): фокус остаётся, где был,
                    // и вправо возвращает на то же место. Из дока — настоящий переход на «Главную».
                    val inPage = pageFocused && !tvFocus.parked

                    // On the dock's first tab Back closed the app at once: on a TV a stray press of the remote
                    // left it. Now it asks first. Declared before the handler below, which takes Back while it can.
                    BackHandler(enabled = overlay == null) { exitAsk = true }

                    BackHandler(enabled = overlay == null && (inPage || pagerState.settledPage != 0)) {
                        if (inPage) {
                            tvFocus.parked = true
                        } else {
                            tvFocus.parked = false
                            tvFocus.steer()
                            tvFocus.tabs[0].requestFocus()
                        }
                    }

                    var covered by remember { mutableStateOf(false) }

                    // Лента доезжает до вкладки дока, даже если её перебили: прокрутка к элементу в
                    // фокусе на прежней странице останавливала её между страницами (D-159).
                    // Settled elsewhere by itself (restored state, the jump to «Подписки») — the dock follows. Not
                    // while the dock is paging: after a quick Down-Up the stale settle on «Прокси» overwrote the
                    // fresh choice of «Главная», and Right then sent the remote into the page off the screen.
                    LaunchedEffect(pagerState.settledPage) {
                        if (paging?.isActive != true) tvTarget = pagerState.settledPage
                    }
                    LaunchedEffect(Unit) {
                        snapshotFlow { pagerState.isScrollInProgress }.collect { scrolling ->
                            if (!scrolling && pagerState.currentPageOffsetFraction != 0f) pagerState.animateScrollToPage(tvTarget)
                        }
                    }

                    LaunchedEffect(overlay == null) {
                        if (overlay != null) {
                            covered = true
                        } else if (covered) {
                            covered = false

                            // Настройки открывали шестерёнкой под доком — на неё и возвращаемся (D-161).
                            val tool = fromTool
                            if (tool != null) {
                                fromTool = null
                                tool.requestFocus()
                            } else {
                                tvFocus.enter(pagerState.settledPage)
                            }
                        }
                    }

                    // Вход во вкладку — с начала (D-158): «Прокси» — к первой группе, где точка входа. And only into a
                    // page the tape shows or is heading to: otherwise it comes on screen first, or the frame would
                    // go to an element off the screen.
                    tvFocus.reset = { page ->
                        if (pagerState.targetPage != page) {
                            tvTarget = page
                            pagerState.animateScrollToPage(page)
                        }

                        if (page == 1) proxyList.scrollToItem(0)
                    }
                    tvFocus.bird = { birdAsk = true }

                    // Ждёт подписку с телефона, пока открыта панель «+» (D-162).
                    DisposableEffect(subscriptionsState.adding) {
                        if (subscriptionsState.adding) subscriptionsViewModel.startReceive(this@HomeActivity)

                        onDispose { subscriptionsViewModel.stopReceive() }
                    }

                    // Подписка с телефона загружена (D-163): осталось её включить — пульт встаёт на
                    // кнопку питания. Не раньше, чем главная покажет эту подписку: до того кнопки
                    // может не быть вовсе — у первой подписки на её месте ещё приветствие.
                    val landed = subscriptionsState.toPower?.takeIf { it == state.profile?.uuid }

                    LaunchedEffect(landed) {
                        if (landed == null) return@LaunchedEffect

                        tvTarget = 0
                        paging?.cancel()
                        pagerState.animateScrollToPage(0)
                        tvFocus.enter(0)

                        subscriptionsViewModel.atPower()
                    }
                } else {
                    // Подписка по ссылке со страницы провайдера загружена и выбрана (D-211): на главную,
                    // к её имени и кнопке питания. Как и на телевизоре — когда главная её уже показывает.
                    val landed = subscriptionsState.toPower?.takeIf { it == state.profile?.uuid }

                    LaunchedEffect(landed) {
                        if (landed == null) return@LaunchedEffect

                        pagerState.animateScrollToPage(0)

                        subscriptionsViewModel.atPower()
                    }
                }

                // A low window — a phone on its side — hides the status bar in every screen: 40 of 360 dp. A swipe
                // from the top brings it back for a moment. Tablets and upright phones never see this (D-145, D-480).
                val low = lowWindow()
                DisposableEffect(low) {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)

                    if (low) {
                        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        bars.hide(WindowInsetsCompat.Type.statusBars())
                    }

                    onDispose { if (low) bars.show(WindowInsetsCompat.Type.statusBars()) }
                }

                DuckerScaffold(
                    // The connect wave runs over the whole screen from Home's card (the owner, 22.11).
                    wave = wallpaperBackdrop,
                    // Подсветка вкладки идёт по осевшей странице: по ней же выбирается
                    // плавающая кнопка, а её появление меняет отступы (D-76). На телевизоре — по
                    // вкладке, к которой лента едет: пока она едет, осевшая ещё прежняя, и возврат
                    // фокуса на неё не считался сменой вкладки (D-159).
                    selected = { if (tv) tvTarget else pagerState.settledPage },
                    airTarget = { pagerState.targetPage },
                    position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    scrolling = { pagerState.isScrollInProgress },
                    onSelect = { tab ->
                        // Перезапуск ядра после правки списка приложений и остановку
                        // журнала запускает только нажатие: палец, который просто листает
                        // страницы, ронять туннель не должен.
                        val fromOverlay = overlay != null

                        showSettings = false
                        showProbe = false
                        showFeatures = false
                        showShare = false

                        if (showConnections) closeConnections()
                        if (showMobile) closeMobile()

                        if (showApps) {
                            showApps = false

                            applyAppFilter()
                        }

                        if (showLogs) {
                            showLogs = false

                            logsViewModel.stop()
                        }

                        tvTarget = tab

                        // На телевизоре вкладку выбирает фокус, а не нажатие: лента всегда едет к ней.
                        // Иначе быстрое «вниз-вверх» по доку принималось за повторное нажатие — лента
                        // доезжала до соседней вкладки, а фокус оставался на прежней (D-159). Пока лента
                        // едет, и на телефоне касание вкладки — смена, а не повторное нажатие.
                        if (pagerState.currentPage == tab && !pagerState.isScrollInProgress &&
                            pagerState.currentPageOffsetFraction == 0f && !fromOverlay && !tv && paging?.isActive != true
                        ) {
                            // Повторное нажатие по своей же вкладке обновляет данные:
                            // страница не меняется, и эффект по `settledPage` промолчит.
                            // «Подписки» does not: a repeated tap there is the dock's «+ Добавить» or nothing
                            // (D-390), and pulling the list down still updates the subscription.
                            if (tab == 1) proxyViewModel.refresh(this@HomeActivity)
                        } else {
                            // Прежнее перелистывание отменяем сами: если лента ещё не тронулась,
                            // перелистывание на её же страницу считает себя сделанным и прежнее не
                            // перебивает — быстрое «вниз-вверх» доезжало до соседней вкладки (D-159).
                            paging?.cancel()
                            paging = scope.launch {
                                // Лента под экраном поверх — листать невидимое незачем,
                                // экран гаснет уже над нужной вкладкой.
                                if (fromOverlay) pagerState.scrollToPage(tab)
                                // On glass the page travels with the dock's lens, on its stiffness but without its
                                // overshoot: one motion, slower than Air's (the owner, 17.11: Home→Profiles flew off).
                                else if (glassOn) pagerState.glide(tab, flight)
                                else pagerState.animateScrollToPage(
                                    tab,
                                    animationSpec = if (tv) spring(stiffness = Spring.StiffnessMediumLow) else airPageTravel(
                                        abs(tab - pagerState.currentPage - pagerState.currentPageOffsetFraction),
                                    ),
                                )
                            }
                        }
                    },
                    // Пока открыт экран поверх вкладок, панель уезжает вниз (D-96).
                    // The Air welcome has its own add button, so the dock stays away until a subscription comes (D-605).
                    dockShown = overlay == null && !(onboarding && !tv && !glassOn),
                    // Подписок нет — вкладок будто и нет: панель становится одной кнопкой (D-98).
                    single = if (onboarding) stringResource(R.string.add_subscription) else null,
                    onSingle = { subscriptionsViewModel.showAdd(true) },
                    // The TV's «+» under its dock opens exactly as the subscriptions page slides in, and
                    // shrinks as it slides out (D-97). A phone has no such button (D-390).
                    actionShown = {
                        (pagerState.currentPage + pagerState.currentPageOffsetFraction - 1f).coerceIn(0f, 1f)
                    },
                    action = { AddSubscriptionButton() },
                    // Only once the subscriptions page has settled in view. On a phone it is what turns the
                    // «Подписки» tab into «+ Добавить» (D-390); Air adds from the list instead, so its dock keeps the tab.
                    onAction = if (overlay == null && pagerState.settledPage == 2 && LocalAirPalette.current == null) {
                        { subscriptionsViewModel.showAdd(true) }
                    } else null,
                    actionLabel = stringResource(R.string.add_subscription),
                    tv = tvFocus,
                    // На телевизоре шапка главной — в колонке дока: марка над ним, кнопки под ним (D-161).
                    tvTitle = { BrandTitle(state.profile) },
                    tvTools = {
                        ThemeButton { icon, description, onClick, modifier -> TvTool(icon, description, onClick, modifier) }

                        TvTool(
                            icon = Symbols.Settings,
                            description = stringResource(R.string.settings),
                            onClick = {
                                fromTool = tvFocus?.gear
                                showSettings = true
                            },
                            modifier = if (tvFocus != null) Modifier.focusRequester(tvFocus.gear) else Modifier,
                        )

                        // On a TV «Возможности» lives here, not under the subscription card: Home is 540 tall and the
                        // pill went under its bottom edge (D-446). Only with a subscription, as the pill.
                        if (state.profile != null) {
                            TvTool(
                                icon = Symbols.Widgets,
                                description = stringResource(R.string.features),
                                onClick = {
                                    fromTool = tvFocus?.features
                                    showFeatures = true
                                },
                                modifier = if (tvFocus != null) Modifier.focusRequester(tvFocus.features) else Modifier,
                            )
                        }
                    },
                ) { tabs, overlayInsets ->
                    // На телевизоре док слева (этап 6): лента встаёт справа от него целиком, а
                    // экранам остаются верх и низ — иначе колонка по центру сжалась бы на ширину дока.
                    // A phone on its side has its dock at the start edge too (D-480).
                    val direction = LocalLayoutDirection.current
                    val rail = !tv && lowWindow()
                    val sides = PaddingValues(start = tabs.calculateStartPadding(direction), end = tabs.calculateEndPadding(direction))
                    val insets = if (tv || rail) {
                        PaddingValues(top = tabs.calculateTopPadding(), bottom = tabs.calculateBottomPadding())
                    } else tabs
                    // A TV's lists take the safe area's top and bottom inside themselves (`tvEdge`) and run to the
                    // screen's edge; these are the paddings left outside them.
                    val homeInsets = if (tv) PaddingValues() else insets
                    val listInsets = if (tv) {
                        PaddingValues(start = overlayInsets.calculateStartPadding(direction), end = overlayInsets.calculateEndPadding(direction))
                    } else overlayInsets
                    // A phone's overlay screens keep the bottom open: their lists run under the three-button bar and
                    // fade out there (NavigationFade), and the keyboard lifts them. A TV keeps its insets as they were.
                    val phoneLayer = PaddingValues(
                        start = overlayInsets.calculateStartPadding(direction),
                        top = overlayInsets.calculateTopPadding(),
                        end = overlayInsets.calculateEndPadding(direction),
                    )
                    val layerModifier = { tvInsets: PaddingValues ->
                        if (tv) Modifier.padding(tvInsets).consumeWindowInsets(overlayInsets)
                        else Modifier.padding(phoneLayer).consumeWindowInsets(phoneLayer).imePadding()
                    }

                    // Под экраном поверх вкладок лента не должна ни читаться TalkBack,
                    // ни ловить фокус: человек её не видит.
                    val pagerModifier = Modifier.fillMaxSize()
                        .then(if (overlay != null) Modifier.clearAndSetSemantics {} else Modifier)
                        .then(
                            if (tv) {
                                Modifier.padding(sides)
                                    .onFocusChanged { pageFocused = it.hasFocus }
                                    // Under a screen over the tabs the remote does not enter them. When the element
                                    // under the frame disappeared there (the config editor's full-screen and search
                                    // buttons), Compose gave the focus to the first page it found — the tab under it.
                                    .focusProperties {
                                        onEnter = {
                                            if (overlay != null) tvFocus?.cover?.requestFocus() ?: cancelFocusChange()
                                        }
                                    }
                                    .focusGroup()
                            } else if (rail) {
                                // The sides hold the cutout already: the screens must not step it off again.
                                Modifier.padding(sides).consumeWindowInsets(sides)
                            } else Modifier,
                        )

                    val tabPage: @Composable PagerScope.(Int) -> Unit = { page ->
                        // Своим слоем: перемены на одной странице перезаписывают
                        // отрисовку только её, а не всех трёх вместе с панелью.
                        // Пульт входит в страницу из дока и выходит только обратно в свою вкладку.
                        // Страницы стоят друг под другом, и плавающий поиск «Прокси» заезжал
                        // на главную — на телевизоре каждая обрезана по своим краям.
                        Box(
                            Modifier.fillMaxSize().graphicsLayer()
                                // Phone: focus enters only the page on screen. A key from a sheet's field (Gboard's
                                // delete) takes Android out of touch mode, and the main window then gave its default
                                // focus to the first page that took it, «Прокси»: the tape slid there under the sheet,
                                // its edges flickering (the owner, 01.12: «мигает шторка целиком»).
                                .then(
                                    if (tvFocus == null) Modifier.focusProperties {
                                        onEnter = { if (page != pagerState.settledPage) cancelFocusChange() }
                                    } else Modifier,
                                )
                                .then(
                                    tvFocus?.let {
                                        Modifier.clipToBounds().pageBoundary().focusRoom(
                                            it.pages[page], it.entries[page], onLeft = { it.parked = true },
                                            rtl = direction == LayoutDirection.Rtl,
                                        )
                                    } ?: Modifier,
                                ),
                        ) {
                            ScreenFrame(entry = tvFocus?.entries?.get(page), mainTab = true) {
                                // Главную не видно — её часы стоят. Иначе раз в секунду пересобиралась и
                                // перерисовывалась страница за краем экрана, и телефон рисовал ради неё
                                // кадр на любой вкладке и поверх любого экрана (F-231). Пока ленту
                                // листают, главная может быть на экране — считаем её видимой ([homeMetrics]).

                                when (page) {
                                    1 -> ProxyScreen(
                                        state = proxyState,
                                        query = proxyQuery,
                                        onQuery = { proxyQuery = it },
                                        flipped = proxyFlipped,
                                        listState = proxyList,
                                        onSelect = { group, name ->
                                            proxyViewModel.select(this@HomeActivity, group, name)
                                        },
                                        onFavorite = { proxyViewModel.toggleFavorite(this@HomeActivity, it) },
                                        onHealthCheck = { proxyViewModel.healthCheck(this@HomeActivity, it) },
                                        onMode = { proxyViewModel.setMode(this@HomeActivity, it) },
                                        onSort = { proxyViewModel.setSort(this@HomeActivity, it) },
                                        modifier = Modifier.consumeWindowInsets(insets),
                                        contentPadding = insets,
                                        shown = proxiesOnScreen,
                                        // Потянуть вниз — перемерить основную группу; если мерить нечем
                                        // (туннель выключен, профиль не загружен) — перечитать список.
                                        refreshing = proxyState.checking != null,
                                        onRefresh = {
                                            val main = proxyState.groups.firstOrNull()

                                            if (proxyState.canCheck && main != null) {
                                                proxyViewModel.healthCheck(this@HomeActivity, main.name)
                                            } else {
                                                proxyViewModel.refresh(this@HomeActivity)
                                            }
                                        },
                                    )

                                    2 -> SubscriptionsScreen(
                                        state = subscriptionsState,
                                        onSelect = { subscriptionsViewModel.setActive(this@HomeActivity, it) },
                                        onUpdate = { subscriptionsViewModel.update(this@HomeActivity, it) },
                                        onEdit = { guard(R.string.edit_subscription) { subscriptionsViewModel.showEdit(it) } },
                                        onDelete = { subscriptionsViewModel.askDelete(it) },
                                        onAdd = { subscriptionsViewModel.showAdd(true) },
                                        onDismissError = { subscriptionsViewModel.dismissUpdateError() },
                                        onOpenLink = { open(it) },
                                        onFavorite = { subscriptionsViewModel.toggleFavorite(this@HomeActivity, it) },
                                        onMove = { from, to -> subscriptionsViewModel.move(from, to) },
                                        onMoved = { subscriptionsViewModel.saveOrder(this@HomeActivity) },
                                        onAddresses = { subscriptionsViewModel.showAddresses(it.uuid) },
                                        onTemplate = { subscriptionsViewModel.showTemplate(this@HomeActivity, it.uuid) },
                                        onRules = { subscriptionsViewModel.openRules(this@HomeActivity, it.uuid) },
                                        onSendToTv = {
                                            guard(R.string.send_tv_title) {
                                                subscriptionsViewModel.scanForTv(it.uuid)
                                                qrScanner.launch(true)
                                            }
                                        },
                                        guard = ::guard,
                                        onConfig = { guard(R.string.config_open) { configViewModel.open(this@HomeActivity, it) } },
                                        onLocalMenu = { subscriptionsViewModel.openLocal(this@HomeActivity, it) },
                                        onLocalStep = { subscriptionsViewModel.localStep(it) },
                                        onLocalExport = { bare ->
                                            subscriptionsViewModel.prepareLocalExport(this@HomeActivity, bare)?.let { name ->
                                                launchLocal { exportLocalConfig.launch(name) }
                                            }
                                        },
                                        onLocalPick = { launchLocal { pickLocalConfig.launch(arrayOf("*/*")) } },
                                        onLocalReplace = { subscriptionsViewModel.replaceLocal(this@HomeActivity) },
                                        onSeeAnnouncements = { subscriptionsViewModel.seeAnnouncements(this@HomeActivity, it) },
                                        modifier = Modifier.consumeWindowInsets(insets),
                                        contentPadding = insets,
                                        // Потянуть вниз — обновить подписку, которая сейчас в работе.
                                        refreshing = subscriptionsState.updating != null,
                                        onRefresh = {
                                            val active = subscriptionsState.profiles.firstOrNull { it.active }

                                            if (active != null && !active.local) {
                                                subscriptionsViewModel.update(this@HomeActivity, active.uuid)
                                            } else {
                                                subscriptionsViewModel.refresh(this@HomeActivity)
                                            }
                                        },
                                    )

                                    else -> HomeScreen(
                                        state = state,
                                        header = !tv,
                                        metrics = homeMetrics,
                                        onToggle = { toggle() },
                                        onSettings = { showSettings = true },
                                        onSupport = { open(it) },
                                        // Через вкладку «Подписки»: у неё сторож и итог обновления,
                                        // которые главная теперь показывает на кнопке (D-119).
                                        onRefresh = {
                                            state.profile?.uuid?.let { subscriptionsViewModel.update(this@HomeActivity, it) }
                                        },
                                        updating = state.profile?.uuid?.let { it == subscriptionsState.updating } == true,
                                        updateFailed = subscriptionsState.updateError.isNotEmpty() &&
                                            subscriptionsState.updateErrorFor == state.profile?.uuid,
                                        onCheckLink = { viewModel.checkLink() },
                                        onOpenProxies = {
                                            tvTarget = 1
                                            paging?.cancel()
                                            paging = scope.launch { pagerState.animateScrollToPage(1) }
                                            // Пульт (D-160): фокус — сразу в «Прокси», с их начала, как при
                                            // входе с дока. Иначе он оставался на кнопке закрывшейся панели
                                            // узлов, а с её уходом падал на «Главную» в доке.
                                            tvFocus?.let { scope.launch { it.enter(1) } }
                                        },
                                        onVpnSettings = {
                                            runCatching { startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) }
                                        },
                                        onDismissStop = { viewModel.dismissStop(this@HomeActivity) },
                                        onCopyError = { copyReport(it, R.string.error_copied) },
                                        update = updateState.release?.version,
                                        onUpdate = openUpdate,
                                        updatePostponed = updateState.release?.code == updateState.postponed,
                                        onUpdateLater = Updater::postpone,
                                        updateProgress = updateState.progress?.let { (it * 100).toInt() },
                                        updateInstalling = updateState.installing,
                                        updated = updateState.updated?.version,
                                        onWhatsNew = if (updateState.updated?.notes?.values?.any { it.isNotBlank() } == true) {
                                            {
                                                updatedOpen = true
                                                updatedShown = true
                                            }
                                        } else {
                                            null
                                        },
                                        onUpdatedSeen = Updater::acknowledged,
                                        onFeatures = { showFeatures = true },
                                        onBird = { birdAsk = true },
                                        onChooseSubscription = {
                                            tvTarget = 2
                                            paging?.cancel()
                                            paging = scope.launch { pagerState.animateScrollToPage(2) }
                                            tvFocus?.let { scope.launch { it.enter(2) } }
                                        },
                                        // Самый быстрый — из той же группы, что и быстрая смена (D-116):
                                        // у групп автовыбора узел выбирает ядро, и кнопке там делать нечего.
                                        onFastest = picker?.let { p ->
                                            {
                                                viewModel.switchToFastest {
                                                    proxyViewModel.fastest(this@HomeActivity, p.group)
                                                }
                                            }
                                        },
                                        onboarding = onboarding,
                                        outOfSpace = outOfSpace,
                                        welcome = WelcomeActions(
                                            onLanguage = { welcomeLanguage = true },
                                            onAdd = { subscriptionsViewModel.showAdd(true) },
                                            // Each chip opens the add sheet and starts its way in there (D-605).
                                            onPaste = { if (paste()) subscriptionsViewModel.showAdd(true) },
                                            onScan = {
                                                subscriptionsViewModel.showAdd(true)
                                                qrScanner.launch(false)
                                            },
                                            onFile = {
                                                subscriptionsViewModel.showAdd(true)
                                                pickSubscriptionFile()
                                            },
                                        ),
                                        backgroundNotice = backgroundNotice,
                                        onBackground = backgroundLeft?.let { step -> { openBackground(step) } },
                                        picker = picker,
                                        pickerState = proxyState,
                                        onSortNodes = { proxyViewModel.setSort(this@HomeActivity, it) },
                                        onCheckNodes = { proxyViewModel.healthCheck(this@HomeActivity, it) },
                                        onFavoriteNode = { proxyViewModel.toggleFavorite(this@HomeActivity, it) },
                                        shown = noOverlay && settledHome.value,
                                        onOpenPicker = { proxyViewModel.refresh(this@HomeActivity) },
                                        onPickerShown = { proxyViewModel.sheetShown = it },
                                        onPickNode = { group, name ->
                                            proxyViewModel.select(this@HomeActivity, group, name)
                                        },
                                        onPreviewNode = { name ->
                                            val delay = picker?.nodes?.firstOrNull { it.name == name }?.delay ?: 0

                                            viewModel.nodeChanged(name, delay)
                                        },
                                        // Inside its scrolling, so the cards pass under the dock and the status bar as the
                                        // lists of the other tabs do, rather than end in a straight cut above them (D-480).
                                        contentPadding = homeInsets,
                                        modifier = Modifier.consumeWindowInsets(insets),
                                    )
                                }
                            }
                        }
                    }

                    // Вкладки листаются пальцем (D-76), на телевизоре — фокусом в доке, и лента
                    // идёт сверху вниз, как стоят вкладки. Лента собрана всегда, в том числе
                    // под настройками (D-91): закрытие экрана поверх ничего не пересоздаёт.
                    // Три страницы держим собранными: соседняя иначе собирается
                    // на первом же пикселе жеста, а главная не ленивая —
                    // все карточки разом, в самый узкий кадр. Счёт идёт от видимых
                    // страниц: с единицей на крайней вкладке дальняя выпадала
                    // и собиралась заново в начале следующего свайпа (D-112).
                    if (tv) {
                        VerticalPager(
                            state = pagerState,
                            modifier = pagerModifier,
                            key = { it },
                            userScrollEnabled = false,
                            pageNestedScrollConnection = TvPagerScroll,
                            beyondViewportPageCount = TABS - 1,
                            pageContent = tabPage,
                        )
                    } else {
                        // Their cards and buttons are glass over the picture.
                        val backdrop = wallpaperBackdrop

                        if (wallpaper) {
                            Box(
                                Modifier.fillMaxSize()
                                    // A layer of its own: drawn in the screen's, the wallpaper was recorded again with
                                    // every frame of the dock or the pages, its still pictures were made anew, and one
                                    // made as the next tab switch began stopped the page for 20 ms (the owner, 17.11).
                                    .graphicsLayer()
                                    .then(if (backdrop != null) Modifier.glassSource(backdrop) else Modifier)
                                    .glassSourceChanges(backdrop)
                                    .glassBackground(settingsState.glassBackdrop, state.running),
                            )
                            Box(Modifier.fillMaxSize().screenWallSource(screenWall, backdrop))
                        }

                        // Past the first or the last tab the page moves aside and springs back, as the lists do at their
                        // ends: Android's stretch scaled the rendered page with its glass, like a stretched picture, and
                        // on Air stretched the cards (the owner, 23.11).
                        val pagerScope = rememberCoroutineScope()
                        val pagerBounce = remember(pagerScope) { BounceOverscroll(pagerScope) }

                        CompositionLocalProvider(LocalGlassBackdrop provides backdrop, LocalBackdropTone provides backdropTop) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = pagerModifier,
                                overscrollEffect = pagerBounce,
                                key = { it },
                                // Пока подписок нет, листать некуда: вкладкам нечего показывать (D-98).
                                userScrollEnabled = !onboarding,
                                beyondViewportPageCount = TABS - 1,
                                pageContent = tabPage,
                            )
                        }
                    }

                    // Экраны поверх вкладок — слоями над лентой, а не вместо неё (D-91).
                    BackLayer(
                        visible = showSettings,
                        onBack = closeSettings,
                        enabled = !showApps && !showLogs && !showProbe,
                        frameContent = false,
                        // Slides in from the side as its sections do (the owner, 30.11).
                        slide = !tv,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        // Settings keep their lighter weight-500 symbols, shared controls too (D-611).
                        CompositionLocalProvider(LocalPlainIcons provides true) {
                            val backupState by backupViewModel.state.collectAsState()
                            SettingsScreen(
                                state = settingsState,
                                onTheme = { settingsViewModel.setTheme(this@HomeActivity, it) },
                                onOled = { settingsViewModel.setOled(this@HomeActivity, it) },
                                onPalette = { settingsViewModel.setPalette(this@HomeActivity, it) },
                                onPaletteButton = { settingsViewModel.setPaletteButton(this@HomeActivity, it) },
                                onTrafficWave = { settingsViewModel.setTrafficWave(this@HomeActivity, it) },
                                onWordmark = { settingsViewModel.setWordmark(this@HomeActivity, it) },
                                onStyle = { settingsViewModel.setStyle(this@HomeActivity, it) },
                                onGlassBackdrop = { settingsViewModel.setGlassBackdrop(this@HomeActivity, it) },
                                onGlassBlurBoost = { settingsViewModel.setGlassBlurBoost(this@HomeActivity, it) },
                                onPickGlassImage = {
                                    pickGlassImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onExternalControl = { settingsViewModel.setAllowExternalControl(this@HomeActivity, it) },
                                onIpv6 = { settingsViewModel.setIpv6(this@HomeActivity, it) },
                                onAddTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    { requestAddTile() }
                                } else null,
                                onAccessControl = {
                                    showApps = true

                                    appsViewModel.load(this@HomeActivity)
                                },
                                onAllowBypass = { settingsViewModel.setAllowBypass(this@HomeActivity, it) },
                                onSystemProxy = { settingsViewModel.setSystemProxy(this@HomeActivity, it) },
                                onDnsHijacking = { settingsViewModel.setDnsHijacking(this@HomeActivity, it) },
                                onBypassPrivate = { settingsViewModel.setBypassPrivate(this@HomeActivity, it) },
                                onStack = { settingsViewModel.setStack(this@HomeActivity, it) },
                                onAutoRestart = { settingsViewModel.setAutoRestart(this@HomeActivity, it) },
                                onAlwaysOn = { runCatching { startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } },
                                onTrafficNotification = {
                                    settingsViewModel.setTrafficNotification(this@HomeActivity, it)
                                },
                                onHideRecents = {
                                    settingsViewModel.setHideRecents(this@HomeActivity, it)

                                    applyRecents(it)
                                },
                                onLockSensitive = { on ->
                                    when {
                                        // Nothing to check against: the screen lock is set up in Android first.
                                        !SensitiveLock.available(this@HomeActivity) ->
                                            runCatching { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                                        on -> settingsViewModel.setLockSensitive(this@HomeActivity, true)
                                        // Turning it off is behind the lock itself, or anyone could.
                                        else -> guard(R.string.lock_sensitive) { settingsViewModel.setLockSensitive(this@HomeActivity, false) }
                                    }
                                },
                                onDisguise = { settingsViewModel.setDisguise(this@HomeActivity, it) },
                                onLogs = {
                                    showLogs = true

                                    logsViewModel.start()
                                },
                                onProbe = {
                                    showProbe = true
                                    probeViewModel.refresh()
                                },
                                onDashboard = { startActivity(DashboardActivity::class.intent) },
                                onLink = { open(it) },
                                onMail = { mail() },
                                update = updateState,
                                onUpdate = {
                                    if (updateState.release != null) openUpdate() else Updater.check(manual = true)
                                },
                                onAutoUpdate = { on ->
                                    if (on) withInstallPermission { Updater.setAuto(true) } else Updater.setAuto(false)
                                },
                                onBetaUpdates = { settingsViewModel.setBetaUpdates(this@HomeActivity, it) },
                                onAllowBackground = { requestBackgroundWork() },
                                onVendor = { openVendor(it) },
                                hwid = subscriptionsState.hwid,
                                sendHwid = subscriptionsState.sendHwid,
                                onSendHwid = { subscriptionsViewModel.setSendHwid(this@HomeActivity, it) },
                                onLanguage = { settingsViewModel.setLanguage(it) },
                                active = showSettings && !showApps && !showLogs && !showProbe,
                                onBack = closeSettings,
                                modifier = layerModifier(listInsets),
                                backup = if (tv) null else { compact ->
                                    BackupActions(
                                        state = backupState,
                                        compact = compact,
                                        onExport = { guard(R.string.backup_create) { backupViewModel.startExport() } },
                                        onImport = ::chooseBackup,
                                    )
                                },
                            )
                            if (!tv) BackupDialogs(backupState, backupViewModel, ::submitBackupPassword)
                        }
                    }

                    BackLayer(
                        visible = showApps,
                        // Opened from Settings' rows: in from the side as Settings' sections (the owner, 24.11).
                        slide = !tv,
                        onBack = closeApps,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        AppsScreen(
                            state = appsState,
                            onMode = { appsViewModel.setMode(it) },
                            onToggle = { appsViewModel.toggle(it) },
                            onQuery = { appsViewModel.setQuery(it) },
                            onShowSystem = { appsViewModel.setShowSystem(it) },
                            onSelectAll = { appsViewModel.selectAll() },
                            onSelectNone = { appsViewModel.selectNone() },
                            onBack = closeApps,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showLogs,
                        // Opened from Settings' rows: in from the side as Settings' sections (the owner, 24.11).
                        slide = !tv,
                        onBack = closeLogs,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                        // On a TV the log takes the whole width: its lines wrap there, and in the readable
                        // width nearly every one did.
                        wide = tv,
                    ) {
                        LogsScreen(
                            state = logsState,
                            verbose = settingsState.debugLog,
                            onVerbose = { settingsViewModel.setDebugLog(this@HomeActivity, it) },
                            onCopy = {
                                lifecycleScope.launch { copyReport(logsViewModel.clipReport(this@HomeActivity)) }
                            },
                            onShare = { shareLog() },
                            onSave = {
                                launchFiles({ Toast.makeText(this@HomeActivity, R.string.backup_no_picker, Toast.LENGTH_SHORT).show() }) {
                                    saveLog.launch("ducker-log.txt")
                                }
                            },
                            onClear = { logsViewModel.clear() },
                            onBack = closeLogs,
                            modifier = layerModifier(overlayInsets),
                        )
                    }

                    // Конфиг сам обходит клавиатуру (D-124): снизу ему — только полоса навигации,
                    // а не общий отступ с клавиатурой, иначе и кнопки ехали бы вверх вместе с ней.
                    val navigation = WindowInsets.navigationBars.asPaddingValues()
                    val configInsets = remember(overlayInsets, navigation) {
                        object : PaddingValues {
                            override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                                overlayInsets.calculateLeftPadding(layoutDirection)

                            override fun calculateTopPadding() = overlayInsets.calculateTopPadding()

                            override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                                overlayInsets.calculateRightPadding(layoutDirection)

                            override fun calculateBottomPadding() = navigation.calculateBottomPadding()
                        }
                    }

                    val lastConfig = remember { arrayOfNulls<ConfigState>(1) }
                    BackLayer(
                        visible = showConfig,
                        // In from the side and back out there, as «Возможности» and Settings' pages (the owner, 01.12).
                        slide = !tv,
                        onBack = { configViewModel.close() },
                        backdrop = screenWall,
                        backdropTone = screenTone,
                        // Телефон боком — редактору вся ширина (D-145). A TV gives it the whole width too, in both
                        // views: its lines wrap there.
                        wide = lowWindow() || tv,
                        // Its own buttons stand right over the bar.
                        fade = false,
                    ) {
                        ConfigScreen(
                            // A page sliding out is closed at once, and `close()` empties the state: the editor went
                            // blank while it left (the owner, 01.12). The leaving page keeps the last open state.
                            state = if (configState.open) configState.also { lastConfig[0] = it } else lastConfig[0] ?: configState,
                            onFormat = { text, apply -> configViewModel.format(this@HomeActivity, text, apply) },
                            onSave = { configViewModel.save(this@HomeActivity, it) },
                            onSaveCopy = {
                                configViewModel.saveCopy(this@HomeActivity, it)
                                // Копия или файл — новая подписка в списке.
                                subscriptionsViewModel.refresh(this@HomeActivity)
                            },
                            onExport = { text, bare ->
                                configViewModel.prepareExport(text, bare)
                                launchFiles({
                                    configViewModel.cancelExport()
                                    configViewModel.show(ConfigResult.Invalid(getString(R.string.backup_no_picker), null))
                                }) { exportConfig.launch(configViewModel.exportName(this@HomeActivity, bare)) }
                            },
                            onResult = { configViewModel.show(it) },
                            onDirty = { configViewModel.markDirty() },
                            onSettle = { configViewModel.settle(it) },
                            onStash = { configViewModel.stash(it) },
                            onDraft = { configViewModel.answerDraft(it) },
                            onAskLeave = { configViewModel.askLeave(it) },
                            onClose = { configViewModel.close() },
                            secure = settingsState.lockSensitive,
                            modifier = Modifier.padding(configInsets).consumeWindowInsets(configInsets),
                        )
                    }

                    BackLayer(
                        visible = showRules,
                        onBack = { subscriptionsViewModel.closeRules() },
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        RulesScreen(
                            name = subscriptionsState.rulesName,
                            rules = subscriptionsState.rules,
                            bypass = subscriptionsState.rulesBypass,
                            onAdd = { subscriptionsViewModel.addRules(this@HomeActivity, it) },
                            onRemove = { subscriptionsViewModel.removeRule(this@HomeActivity, it) },
                            onBack = { subscriptionsViewModel.closeRules() },
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showProbe,
                        // Opened from Settings' rows: in from the side as Settings' sections (the owner, 24.11).
                        slide = !tv,
                        onBack = closeProbe,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        ProbeScreen(
                            state = probeState,
                            onSelect = { probeViewModel.select(it) },
                            onStart = { probeViewModel.start() },
                            onStop = { probeViewModel.stop() },
                            onCopy = { copyReport(probeViewModel.report(this@HomeActivity)) },
                            onBack = closeProbe,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showFeatures,
                        // Slides in from the side as its pages and Settings do (the owner, 30.11: in place of the pill morph).
                        slide = !tv,
                        onBack = closeFeatures,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                        enabled = !showConnections && !showMobile && !showShare,
                    ) {
                        FeaturesScreen(
                            share = shareState,
                            mobile = mobileState,
                            connections = connectionsState.count.takeIf { hubCounts && connectionsState.loaded },
                            onMobile = {
                                showMobile = true

                                mobileViewModel.start(this@HomeActivity)
                            },
                            onConnections = {
                                showConnections = true

                                connectionsViewModel.start(this@HomeActivity)
                                // Already reading for the hub: the page still opens unfiltered.
                                connectionsViewModel.clearApp()
                                connectionsViewModel.search("")
                                connectionsViewModel.via(ConnectionVia.All)
                            },
                            onShare = { showShare = true },
                            onBack = closeFeatures,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showConnections,
                        slide = !tv,
                        onBack = closeConnections,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        ConnectionsScreen(
                            state = connectionsState,
                            running = state.running,
                            onPick = { connectionsViewModel.pick(it) },
                            onClearApp = { connectionsViewModel.clearApp() },
                            onClearSite = { connectionsViewModel.clearSite() },
                            onSearch = { connectionsViewModel.search(it) },
                            onCloseAll = { connectionsViewModel.closeAll(this@HomeActivity) },
                            onVia = { connectionsViewModel.via(it) },
                            onOnly = { row, site -> connectionsViewModel.only(row, site) },
                            onClose = { connectionsViewModel.close(this@HomeActivity, it) },
                            onBack = closeConnections,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showMobile,
                        slide = !tv,
                        onBack = closeMobile,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        MobileScreen(
                            state = mobileState,
                            onTurn = { mobileViewModel.turn(it) },
                            onProvider = { mobileViewModel.turnProvider(it) },
                            onProfile = { mobileViewModel.pickProfile(it) },
                            onNodes = { mobileViewModel.setNodes(it) },
                            onMove = { from, to -> mobileViewModel.move(from, to) },
                            onMoved = { mobileViewModel.dropped() },
                            onBack = closeMobile,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    BackLayer(
                        visible = showShare,
                        slide = !tv,
                        onBack = closeShare,
                        backdrop = screenWall,
                        backdropTone = screenTone,
                    ) {
                        ShareScreen(
                            state = shareState,
                            onTurn = { shareViewModel.turn(it) },
                            onPassword = { shareViewModel.password(it) },
                            onNewPassword = { shareViewModel.newPassword() },
                            onBack = closeShare,
                            modifier = layerModifier(listInsets),
                        )
                    }

                    // Edge to edge, its own colours and its own arrow: no frame and no fade at the bottom.
                    BackLayer(
                        visible = showBird,
                        onBack = closeBird,
                        frameContent = false,
                        fade = false,
                    ) {
                        val store = remember { AppStore(this@HomeActivity) }

                        BirdScreen(best = store.birdBest, onBest = { store.birdBest = it }, onBack = closeBird)
                    }
                }

                // Панель удаления, как добавления и правки, живёт в композиции, пока уезжает вниз (D-118).
                var deleteShown by remember { mutableStateOf(false) }
                // Kept from the opening, as [editLocal]: the text must not change while the sheet leaves.
                var deleteLocal by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.deleting) {
                    val deleting = subscriptionsState.deleting ?: return@LaunchedEffect

                    deleteShown = true
                    deleteLocal = subscriptionsState.profiles.firstOrNull { it.uuid == deleting }?.local == true
                }

                if (deleteShown) {
                    DeleteSubscriptionDialog(
                        open = subscriptionsState.deleting != null,
                        name = subscriptionsState.deletingName,
                        busy = subscriptionsState.deleteBusy,
                        local = deleteLocal,
                        onConfirm = {
                            subscriptionsState.deleting?.let {
                                subscriptionsViewModel.delete(this@HomeActivity, it)
                            }
                        },
                        onDismiss = { subscriptionsViewModel.askDelete(null) },
                        onClosed = { deleteShown = false },
                    )
                }

                // Свой ли конфиг — запоминается при открытии: пока панель уезжает, правка уже
                // закрыта, и поля ссылки не должны возникать в ней на прощание.
                var editLocal by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.editing) {
                    val editing = subscriptionsState.editing ?: return@LaunchedEffect

                    editShown = true
                    editLocal = subscriptionsState.profiles.firstOrNull { it.uuid == editing }?.local == true
                }

                if (editShown) {
                    EditSubscriptionDialog(
                        open = subscriptionsState.editing != null,
                        name = subscriptionsState.editName,
                        title = subscriptionsState.editTitle,
                        rules = subscriptionsState.editing?.let { subscriptionsState.ruleCounts[it] } ?: 0,
                        onRules = {
                            subscriptionsState.editing?.let { uuid ->
                                subscriptionsViewModel.openRules(this@HomeActivity, uuid)
                                subscriptionsViewModel.showEdit(null)
                            }
                        },
                        onConfig = {
                            subscriptionsState.profiles.firstOrNull { it.uuid == subscriptionsState.editing }?.let { profile ->
                                guard(R.string.config_open) {
                                    configViewModel.open(this@HomeActivity, profile)
                                    subscriptionsViewModel.showEdit(null)
                                }
                            }
                        },
                        onAddresses = {
                            subscriptionsState.editing?.let { uuid ->
                                subscriptionsViewModel.showEdit(null)
                                subscriptionsViewModel.showAddresses(uuid)
                            }
                        },
                        local = editLocal,
                        link = subscriptionsState.editLink,
                        initialLink = subscriptionsState.editInitialLink,
                        interval = subscriptionsState.editInterval,
                        follow = subscriptionsState.editFollow,
                        providerInterval = subscriptionsState.editProviderInterval,
                        error = subscriptionsState.editError,
                        key = subscriptionsState.editKey,
                        keyShown = subscriptionsState.editKeyShown,
                        onKey = { subscriptionsViewModel.setEditKey(it) },
                        reach = subscriptionsState.editReach,
                        busy = subscriptionsState.editBusy,
                        backup = subscriptionsState.editBackup,
                        secure = settingsState.lockSensitive,
                        onName = { subscriptionsViewModel.setEditName(it) },
                        onLink = { subscriptionsViewModel.setEditLink(it) },
                        onInterval = { subscriptionsViewModel.setEditInterval(it) },
                        onFollow = { subscriptionsViewModel.followEditProvider() },
                        onConfirm = { subscriptionsViewModel.saveEdit(this@HomeActivity) },
                        onDismiss = { subscriptionsViewModel.showEdit(null) },
                        onClosed = {
                            editShown = false
                        },
                    )
                }

                var addressesShown by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.addressesFor) {
                    if (subscriptionsState.addressesFor != null) addressesShown = true
                }

                // While it slides away the sheet keeps the last list, as «+» and «Изменить» keep their
                // content: emptied at once, the sheet shrank on its way down. Not state — it is read
                // in the same composition that writes it.
                val keptAddresses = remember { arrayOfNulls<Profile>(1) }

                if (addressesShown) {
                    // The profile is looked up every time: an update while the list is open refreshes it.
                    subscriptionsState.profiles.firstOrNull { it.uuid == subscriptionsState.addressesFor }
                        ?.let { keptAddresses[0] = it }
                    val profile = keptAddresses[0]

                    SubscriptionAddressesSheet(
                        open = subscriptionsState.addressesFor != null && profile != null,
                        addresses = profile?.addresses.orEmpty(),
                        triedAt = profile?.triedAt ?: 0,
                        onDismiss = { subscriptionsViewModel.showAddresses(null) },
                        onClosed = { addressesShown = false },
                    )
                }

                var templateShown by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.templateFor) {
                    if (subscriptionsState.templateFor != null) templateShown = true
                }

                // Kept while the sheet slides away, as the addresses' sheet keeps its profile.
                val keptTemplate = remember { arrayOfNulls<Profile>(1) }

                if (templateShown) {
                    subscriptionsState.profiles.firstOrNull { it.uuid == subscriptionsState.templateFor }
                        ?.let { keptTemplate[0] = it }
                    val profile = keptTemplate[0]

                    ConfigTemplateSheet(
                        open = subscriptionsState.templateFor != null && profile != null,
                        name = profile?.shownName.orEmpty(),
                        local = profile?.local == true,
                        chosen = profile?.templateRequested.orEmpty(),
                        switching = subscriptionsState.templateSwitching,
                        error = subscriptionsState.templateError,
                        edited = subscriptionsState.templateEdited,
                        onChoose = { id -> profile?.let { subscriptionsViewModel.setTemplate(this@HomeActivity, it.uuid, id) } },
                        onDismiss = { subscriptionsViewModel.showTemplate(this@HomeActivity, null) },
                        onClosed = { templateShown = false },
                    )
                }

                var confirmShown by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.confirmUpdate) {
                    if (subscriptionsState.confirmUpdate != null) confirmShown = true
                }

                if (confirmShown) {
                    UpdateEditedDialog(
                        open = subscriptionsState.confirmUpdate != null,
                        onConfirm = {
                            subscriptionsState.confirmUpdate?.let { uuid ->
                                subscriptionsViewModel.dismissConfirmUpdate()
                                subscriptionsViewModel.update(this@HomeActivity, uuid, force = true)
                            }
                        },
                        onDismiss = { subscriptionsViewModel.dismissConfirmUpdate() },
                        onClosed = { confirmShown = false },
                    )
                }

                LanguagePicker(
                    open = welcomeLanguage, selected = settingsState.language,
                    onClose = { welcomeLanguage = false },
                    onLanguage = { settingsViewModel.setLanguage(it) },
                )

                // Панель добавления живёт в композиции и после закрытия, пока уезжает вниз (D-99).
                var addShown by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.adding) {
                    if (!subscriptionsState.adding) return@LaunchedEffect

                    addShown = true
                    // An empty field takes a link from the clipboard at once (stage 15): a person most often copies it
                    // from the chat with the provider, and «Добавить» is then the only tap.
                    if (subscriptionsState.input.isEmpty()) {
                        clipText()?.let { clipboardLink(it, subscriptionsState.profiles.map(Profile::source)) }
                            ?.let(subscriptionsViewModel::setInput)
                    }
                }

                // Air: «✓ Добавлено» stays a beat on the filled button before the sheet slides away. A fresh flag per success, so the
                // frame the subscription lands in still has the sheet open.
                val addBeat = !tv && LocalAirPalette.current != null
                var addBeatOver by remember(subscriptionsState.added) { mutableStateOf(false) }
                LaunchedEffect(subscriptionsState.added) {
                    if (subscriptionsState.added) {
                        delay(ADDED_BEAT_MS)
                        addBeatOver = true
                    }
                }

                if (addShown) {
                    AddSubscriptionDialog(
                        open = subscriptionsState.adding || (addBeat && subscriptionsState.added && !addBeatOver),
                        value = subscriptionsState.inputShown,
                        longText = subscriptionsState.inputLong,
                        error = subscriptionsState.addError,
                        key = subscriptionsState.addKey,
                        keyShown = subscriptionsState.addKeyShown,
                        onKey = { subscriptionsViewModel.setAddKey(it) },
                        login = subscriptionsState.addLogin,
                        user = subscriptionsState.addUser,
                        onUser = { subscriptionsViewModel.setAddUser(it) },
                        password = subscriptionsState.addPassword,
                        onPassword = { subscriptionsViewModel.setAddPassword(it) },
                        secure = settingsState.lockSensitive,
                        busy = subscriptionsState.busy,
                        progress = subscriptionsState.addProgress,
                        backup = subscriptionsState.addBackup,
                        onValue = { subscriptionsViewModel.setInput(it) },
                        onPaste = { paste() },
                        onScan = { qrScanner.launch(false) },
                        onFile = { pickSubscriptionFile() },
                        onConfirm = { subscriptionsViewModel.add(this@HomeActivity) },
                        onDismiss = {
                            subscriptionsViewModel.cancelAdd(this@HomeActivity)
                            subscriptionsViewModel.showAdd(false)
                        },
                        onClosed = {
                            addShown = false
                            subscriptionsViewModel.addClosed()
                        },
                        onCancel = { subscriptionsViewModel.cancelAdd(this@HomeActivity) },
                        added = subscriptionsState.added,
                        receive = subscriptionsState.receive,
                        onNewCode = { subscriptionsViewModel.startReceive(this@HomeActivity) },
                    )
                }

                // Сканер узнал код телевизора (D-162): панель живёт в композиции, пока уезжает вниз.
                var sendShown by remember { mutableStateOf(false) }

                LaunchedEffect(subscriptionsState.sendTo) {
                    if (subscriptionsState.sendTo != null) sendShown = true
                }

                if (sendShown) {
                    SendToTvSheet(
                        open = subscriptionsState.sendTo != null,
                        profiles = subscriptionsState.profiles.sendable,
                        chosen = subscriptionsState.sendChoice,
                        error = subscriptionsState.sendError,
                        busy = subscriptionsState.sendBusy,
                        sent = subscriptionsState.sent,
                        onChoose = { subscriptionsViewModel.chooseSend(it) },
                        onConfirm = { subscriptionsViewModel.confirmSend(this@HomeActivity) },
                        onDismiss = { subscriptionsViewModel.closeSend() },
                        onClosed = { sendShown = false },
                    )
                }

                if (backgroundShown) {
                    BackgroundSheet(
                        open = backgroundOpen,
                        step = backgroundStep,
                        vendor = Vendor.current,
                        autostart = settingsState.autostart,
                        onAllow = ::launchBackgroundRequest,
                        onOpen = {
                            markShellSeen()
                            openVendor(it)
                        },
                        onDismiss = {
                            if (backgroundStep == BackgroundStep.Vendor) markShellSeen()
                            backgroundOpen = false
                        },
                        onClosed = { backgroundShown = false },
                    )
                }

                // Панель перед системным окном VPN: живёт в композиции, пока уезжает вниз.
                val vpnAsk = vpnRequest.value
                var vpnShown by remember { mutableStateOf(false) }

                LaunchedEffect(vpnAsk) {
                    if (vpnAsk != null) vpnShown = true
                }

                if (vpnShown) {
                    VpnSheet(
                        open = vpnAsk != null,
                        onContinue = {
                            tips.vpnExplained = true
                            vpnRequest.value = null
                            vpnAsk?.let { vpnPermission.launch(it) }
                        },
                        onDismiss = {
                            vpnRequest.value = null
                            viewModel.cancelToggling()
                        },
                        onClosed = { vpnShown = false },
                    )
                }

                val updateRelease = updateState.release

                val updatedNow = updateState.updated

                if (updatedShown && updatedNow != null) {
                    UpdatedSheet(
                        open = updatedOpen,
                        updated = updatedNow,
                        onDismiss = { updatedOpen = false },
                        // Read — the card has done its job.
                        onClosed = {
                            updatedShown = false
                            Updater.acknowledged()
                        },
                    )
                }

                if (updateShown && updateRelease != null) {
                    UpdateSheet(
                        open = updateOpen,
                        release = updateRelease,
                        state = updateState,
                        vpn = state.running,
                        permitted = remember(resumes.intValue) { packageManager.canRequestPackageInstalls() },
                        onInstall = { withInstallPermission { Updater.install() } },
                        onSystemInstall = {
                            withInstallPermission {
                                Updater.systemInstall()?.let { runCatching { startActivity(it) } }
                            }
                        },
                        onAuto = { yes ->
                            if (yes) {
                                withInstallPermission {
                                    Updater.setAuto(true)
                                    Updater.install()
                                }
                            } else {
                                Updater.setAuto(false)
                            }
                        },
                        onDismiss = { updateOpen = false },
                        onClosed = { updateShown = false },
                    )
                }

                if (tv) TvSplash(visible = splashing.value)
                if (tuning != null && tuning.sheets.isEmpty()) {
                    GlassTuningPanel(tuning) {
                        val next = if (glassOn) SettingsStore.STYLE_AIR else SettingsStore.STYLE_GLASS
                        settingsViewModel.setStyle(this@HomeActivity, next)
                    }
                }
                }
            }

            DuckerTheme(
                dark = dark,
                // Pure black is the theme's background; Ducker Glass lies on its pictures and its own black.
                oled = settingsState.oled && !glassOn,
                // Тему переключает кнопка в шапке, и новая палитра накатывает волной
                // от неё же (D-66).
                onToggleDark = {
                    settingsViewModel.setTheme(
                        this@HomeActivity,
                        if (dark) SettingsStore.THEME_LIGHT else SettingsStore.THEME_DARK,
                    )
                },
                tv = tv,
                glass = GlassStyle(
                    enabled = glassOn,
                    backdrop = settingsState.glassBackdrop,
                    // The rest is the owner's tuning (GlassStyle's defaults); only the blur can be raised.
                    blur = SettingsStore.GLASS_BLUR + settingsState.glassBlurBoost,
                    blurBoost = settingsState.glassBlurBoost,
                    tint = SettingsStore.GLASS_TINT,
                    image = settingsState.glassImage,
                    imageTopDark = settingsState.glassImageTopDark,
                ),
                statusBarDark = if (overScreen.value) null else backdropTop,
                palette = settingsState.palette,
                trafficWave = settingsState.trafficWave,
                paletteButton = settingsState.paletteButton,
            ) {
                // Seed the initial welcome and dock without animating from the provisional layout.
                key(welcome) { homeContent() }
            }
        }

        // Фон окна не нужен: экран целиком закрашивает Compose. Иначе каждый кадр видеокарта
        // заливала весь экран дважды — на Redmi Note 9S список узлов упирался в неё (D-128).
        // После setContent: AppCompat, собирая свой декор, ставит фон из темы заново.
        window.setBackgroundDrawable(null)

        holdSplash(tv)

        // Главную обновляет onStart, в том же кадре. Отсюда нельзя: состояние туннеля
        // приложение узнаёт у службы только в onStart, и после выгрузки интерфейса здесь
        // читалось «выключено» — карточка открывалась выключенной и следом играла волну.
        settingsViewModel.refresh(this)

        if (savedInstanceState == null) openExternal(intent)
    }

    // A new language keeps the screen (D-508): Compose redraws its words, the rest is redone here.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        // Before Android 13 the language is AppCompat's and lives in the resources only: a rotation or night mode
        // rebuilds them in the system's language, and AppCompat does not lay its own over them again by itself.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) delegate.applyDayNight()

        // The resources, not newConfig: before Android 13 that is the system's language.
        val config = resources.configuration
        if (config.locales == shortcutLocales) return
        shortcutLocales = config.locales

        lifecycleScope.launch(Dispatchers.IO) { runCatching { publishShortcuts() } }
        // AppCompat swaps the resources, but only the system's own change turns the window right to left:
        // Arabic and Persian came in the old direction.
        window.decorView.layoutDirection = config.layoutDirection
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        openExternal(intent)
    }

    /**
     * Что открыли снаружи. Ссылка со страницы провайдера (`ducker://install-config?url=…`, а также
     * `clash://` и `clashmeta://`) — в панель «+», как если бы её вставили руками: имя, выбор и
     * ошибки — те же, а скачивается она только по «Добавить» (D-211). `.yaml` из файлового
     * менеджера — в редактор конфига (D-124). Уведомление о новой версии — в панель обновления.
     */
    private fun openExternal(intent: Intent?) {
        if (intent?.action == Updater.ACTION_SHOW) {
            updateRequest.value = true

            return
        }


        val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return

        if (uri.scheme in InstallLink.SCHEMES && uri.host == "install-config") {
            val url = uri.getQueryParameter("url")?.trim().orEmpty()

            if (url.isNotEmpty()) {
                // `mirror` repeats: the provider's backups for a link blocked from the start (stage 21, package 3).
                // `key` — an encrypted subscription's, from «Поделиться» read by a phone's camera (D-505); `name` — the
                // provider's, while it sends no `profile-title` (D-506).
                subscriptionsViewModel.openLink(
                    InstallLink(
                        url,
                        uri.getQueryParameters("mirror"),
                        InstallLink.ageKey(uri.getQueryParameter("key")),
                        InstallLink.linkName(uri.getQueryParameter("name")),
                    )
                )

                // Тот же вход, что у «Подключиться» без подписки: вкладка «Подписки» и панель «+».
                needSubscription.value = true
            }

            return
        }

        configViewModel.openFile(this, uri)
    }

    /** The tab the pager has settled on: read again when the app comes back (D-436). */
    private var settledTab = 0

    override fun onStart() {
        super.onStart()

        backgroundForegroundEntry = true
        proxyViewModel.hostStarted = true
        hiddenPolls(started = true)

        Remote.broadcasts.addObserver(this)

        // Человек мог вернуться из настроек Android, где включил блокировку без VPN:
        // служба сверится и при надобности пересоберёт туннель (F-110). Туннель не
        // поднят — сообщение просто никто не примет.
        sendBroadcastSelf(Intent(Intents.ACTION_CHECK_LOCKDOWN))

        // Секундный опрос живёт ровно столько, сколько экран на глазах (D-77): в фоне
        // он раз в секунду дёргал чужой процесс, а показывать его результат некому.
        viewModel.startTrafficPolling(this@HomeActivity)

        viewModel.refresh(this@HomeActivity)

        // Back from freeing space, perhaps: the list is read again, or home would stay on «кончилось место» (Q-104).
        // The open tab is read again too, as home is: what changed while the app was away — a node chosen on the
        // widget, the mobile network's switch, an update's end — came by broadcasts nobody heard (D-436).
        val subscriptions = subscriptionsViewModel.state.value
        if (settledTab == 2 || subscriptions.outOfSpace || subscriptions.updating != null || subscriptions.updateErrorFor != null) {
            subscriptionsViewModel.refresh(this@HomeActivity)
        }
        if (settledTab == 1) proxyViewModel.refresh(this@HomeActivity)

        starts.intValue++

        // Новая версия приложения: что знали в прошлый раз — сразу, проверка — если давно не было.
        Updater.opened()
    }

    /** The pages' polls wait while Home is out of sight, and go on from where they were (D-676). */
    private fun hiddenPolls(started: Boolean) {
        logsViewModel.hostStarted.value = started
        connectionsViewModel.hostStarted.value = started
        shareViewModel.hostStarted.value = started
        mobileViewModel.hostStarted.value = started
    }

    override fun onResume() {
        super.onResume()
        if (backupGeneration != BackupRuntime.generation(this)) onBackupDataChanged()

        // A Settings activity in another task can return without a result.
        backgroundRequestLaunching = false
        // A dialog can pause and resume Home without starting a new foreground entry.
        refreshBackgroundAccess(newForegroundEntry = backgroundForegroundEntry)
        backgroundForegroundEntry = false
        settingsViewModel.refreshAlwaysOn()
        settingsViewModel.refreshLock(this)
        resumes.intValue++

        // Приложение на экране: о несостоявшемся VPN скажет карточка главной (D-227).
        StopNotice.hide(this)
    }

    override fun onStop() {
        super.onStop()

        proxyViewModel.hostStarted = false
        hiddenPolls(started = false)

        clearCardShadows()

        Remote.broadcasts.removeObserver(this)

        viewModel.stopTrafficPolling()

        // Gone from the screen: the next look at the link or the config asks again.
        lock.relock()

        // Телевизор: кода на экране больше нет — порт закрыт (D-162).
        subscriptionsViewModel.expireReceive()

        // Заставку система рисует до запуска приложения и в своей теме: при тёмной теме ducker
        // и светлой системе запуск начинался с белого экрана. С Android 12 система запоминает
        // ночной режим приложения и берёт его для заставки. Здесь, а не по нажатию: это смена
        // конфигурации, и посреди волны темы (D-66) она пересобрала бы экран ещё раз.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
                when (settingsViewModel.state.value.theme) {
                    SettingsStore.THEME_LIGHT -> UiModeManager.MODE_NIGHT_NO
                    SettingsStore.THEME_DARK -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_AUTO
                }
            )
        }
    }

    /**
     * Заставка держится, пока главная не получила первые данные (D-77).
     *
     * Иначе виден стык: заставка гаснет, данных ещё нет, и человек полсекунды смотрит
     * на почти пустой экран. Первая отрисовка откладывается, пока данные не приедут,
     * и всё это время на экране остаётся то, что рисует система: с Android 12 — свой
     * сплэш со значком, раньше — фон окна из темы.
     *
     * Держим не дольше [SPLASH_HOLD]: если служба не отвечает, заглушки честнее, чем
     * бесконечная заставка. `setKeepOnScreenCondition` здесь не годится — он есть
     * только в androidx-совместимости, а платформенный `SplashScreen` такого не умеет.
     *
     * On a TV the first frame is drawn at once: it is ducker's own splash, Home is built under it, and the same wait
     * lifts it, not before [TV_SPLASH_MIN] (D-379).
     */
    private fun holdSplash(tv: Boolean) {
        val content: View = findViewById(android.R.id.content)

        var ready = false

        if (!tv) content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!ready || !homeComposed || composedWelcome != launchWelcome) return false

                content.viewTreeObserver.removeOnPreDrawListener(this)

                lifecycleScope.launch {
                    delay(TABS_REFRESH_DELAY)
                    if (!subscriptionsViewModel.state.value.loaded && settledTab != 2) {
                        subscriptionsViewModel.refresh(this@HomeActivity)
                    }
                }

                return true
            }
        })

        if (tv) subscriptionsViewModel.refresh(this)

        val started = SystemClock.uptimeMillis()

        lifecycleScope.launch {
            val initial = withTimeoutOrNull(SPLASH_HOLD) { viewModel.state.first { it.loaded } }
            launchWelcome = !tv && initial != null && !initial.running && initial.profile == null &&
                (initial.hasSubscriptions == false || initial.outOfSpace)
            splashTimedOut = initial == null

            ready = true

            // Отменённая отрисовка сама не повторится, если композиция к этому моменту
            // успокоилась: просим кадр явно.
            content.invalidate()

            // The data is often there by the first frame, and the splash faded out while the system was still fading
            // the window in, never seen whole on an Android TV emulator: it stays up a moment at least.
            if (tv) delay(TV_SPLASH_MIN - (SystemClock.uptimeMillis() - started))
            splashing.value = false
        }
    }

    /**
     * Предложить добавить плитку в быстрые настройки (D-87, Android 13+).
     *
     * Система показывает своё окно с названием и значком, а ответ приходит числом:
     * добавили, уже была, отказались. Отказов подряд система может перестать
     * показывать окно вовсе — поэтому предложение только по нажатию, никаких
     * всплывающих просьб при запуске.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun requestAddTile() {
        val manager = getSystemService(StatusBarManager::class.java) ?: return

        manager.requestAddTileService(
            ComponentName(this, TileService::class.java),
            getString(R.string.launch_name),
            Icon.createWithResource(this, com.github.kr328.clash.service.R.drawable.ic_logo_service),
            mainExecutor,
        ) { result ->
            val message = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.add_tile_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> R.string.add_tile_already
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> return@requestAddTileService
                else -> R.string.add_tile_failed
            }

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggle() {
        // Нажатие уже в работе: служба поднимает или опускает туннель, и второе
        // нажатие только гоняет её по кругу.
        if (viewModel.state.value.busy) return

        val running = Remote.broadcasts.clashRunning

        viewModel.markToggling(!running)

        if (running) {
            if (!stopClashService()) backupBusy()

            return
        }

        askNotifications()

        lifecycleScope.launch {
            val active = withProfile { queryActive() }

            if (active == null || !active.imported) {
                // Подписки ещё нет: отправляем туда, где её добавляют, а не на экран CMFA.
                needSubscription.value = true

                viewModel.cancelToggling()

                return@launch
            }

            // Подписка упёрлась в лимит устройств — подключение должно быть запрещено,
            // иначе лимит ничего не ограничивает (D-26).
            if (active.hwidBlocked) {
                // Без этого нажатие просто ничего не делает, и человек решит, что
                // сломалась кнопка, а не что провайдер отказал.
                Toast.makeText(
                    this@HomeActivity,
                    if (active.hwidReason == "not_supported") R.string.limit_hwid_required
                    else R.string.limit_max_devices,
                    Toast.LENGTH_LONG,
                ).show()

                viewModel.cancelToggling()

                return@launch
            }

            when (val start = startClashService()) {
                is ServiceStart.NeedsVpn -> askVpn(start.request)
                ServiceStart.Busy -> backupBusy()
                ServiceStart.Rejected -> startRefused()
                ServiceStart.Started -> Unit
            }
        }
    }

    /** A backup operation holds the service: say so and release the power button (D-661). */
    private fun backupBusy() {
        viewModel.cancelToggling()
        Toast.makeText(this, R.string.backup_vpn_busy, Toast.LENGTH_SHORT).show()
    }

    /** Android refused the start: no service will report back, so release the power button here. */
    private fun startRefused() {
        viewModel.cancelToggling()
        Toast.makeText(this, R.string.vpn_start_refused, Toast.LENGTH_LONG).show()
    }

    /**
     * Первое подключение: системное окно VPN пугает «сможет отслеживать трафик», и человек жмёт
     * «Отмена». Сначала своя панель — что сейчас спросят и зачем, один раз; дальше сразу окно.
     */
    private fun askVpn(request: Intent) {
        if (tips.vpnExplained) vpnPermission.launch(request) else vpnRequest.value = request
    }

    private fun openBackground(step: BackgroundStep) {
        backgroundStep = step
        backgroundOpen = true
        backgroundShown = true
    }

    private fun launchBackgroundRequest() {
        if (backgroundRequestLaunching) return

        backgroundRequestLaunching = true
        if (requestBackgroundWork { backgroundPermission.launch(it) }) {
            updateBackgroundReminder { it.onRequestLaunched(System.currentTimeMillis()) }
        } else {
            backgroundRequestLaunching = false
            backgroundOpen = false
        }
    }

    private fun refreshBackgroundAccess(newForegroundEntry: Boolean = false): Boolean {
        val allowed = settingsViewModel.refreshBackground(this)
        updateBackgroundReminder {
            it.onSystemReading(allowed, newForegroundEntry, System.currentTimeMillis())
        }
        return allowed
    }

    private fun updateBackgroundReminder(transform: (BackgroundReminder) -> BackgroundReminder) {
        val previous = backgroundReminder.value
        val next = transform(previous)
        if (next != previous) tips.backgroundReminder = next
        backgroundReminder.value = next
    }

    /**
     * Вставка из буфера: самый частый способ добавить подписку — скопировать ссылку
     * из чата с провайдером.
     */
    private fun paste(): Boolean {
        val clip = getSystemService(ClipboardManager::class.java)
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            .orEmpty()
            .trim()

        if (clip.isEmpty()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()

            return false
        }

        subscriptionsViewModel.setInput(clip)
        return true
    }

    /**
     * The clipboard's text for the add sheet to open with, read only when it is text: Android 12+ tells about every
     * read with a toast. A password manager's copy (marked sensitive, Android 13+) is left alone.
     */
    private fun clipText(): String? {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return null
        val description = runCatching { clipboard.primaryClipDescription }.getOrNull() ?: return null

        if (!description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) && !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST)) return null
        if (description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true) return null

        return runCatching { clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString() }.getOrNull()
    }

    private fun refreshAll() {
        if (!BackupRuntime.crossProcessReady(this)) return
        viewModel.refresh(this@HomeActivity)

        // Соседние вкладки собраны рядом с главной (D-76), и их обновление перерисовывает
        // их целиком: «Прокси» — 12–16 мс. Сразу после подключения это попадало в кадры
        // волны на кнопке и рвало её (D-91), поэтому — когда волна пройдёт.
        lifecycleScope.launch {
            delay(TABS_REFRESH_DELAY)

            proxyViewModel.refresh(this@HomeActivity)
            subscriptionsViewModel.refresh(this@HomeActivity)
        }
    }

    /**
     * Журнал — файлом в «Поделиться» (D-111). Его просят у человека издалека, и одно
     * касание до Telegram надёжнее, чем «скопируйте» (в сообщение не влезет) или
     * «сохраните и найдите файл».
     */
    private fun shareLog() {
        lifecycleScope.launch {
            val text = logsViewModel.report(this@HomeActivity)

            val uri = runCatching {
                withContext(Dispatchers.IO) {
                    val file = cacheDir.resolve("logs").apply { mkdirs() }.resolve("ducker-log.txt")

                    file.writeText(text)

                    FileProvider.getUriForFile(this@HomeActivity, "$packageName.logs", file)
                }
            }.getOrNull()

            if (uri == null) {
                Toast.makeText(this@HomeActivity, R.string.logs_save_failed, Toast.LENGTH_SHORT).show()

                return@launch
            }

            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, "ducker log")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            runCatching { startActivity(Intent.createChooser(send, getString(R.string.logs_share))) }
        }
    }

    private fun copyReport(text: String, done: Int = R.string.probe_copied) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        // A clip the system refuses (too large for one call) is a message, not a fall of the app.
        val copied = runCatching { clipboard?.setPrimaryClip(ClipData.newPlainText("ducker", text)) }.isSuccess

        Toast.makeText(this, if (copied) done else R.string.copy_failed, Toast.LENGTH_SHORT).show()
    }

    /**
     * Выбор приложений применяется только при создании туннеля, поэтому после изменения
     * ядро надо перезапустить — иначе человек увидит старое поведение и решит, что
     * настройка не работает.
     */
    private fun applyAppFilter() {
        lifecycleScope.launch {
            if (!appsViewModel.save(this@HomeActivity)) return@launch
            if (!Remote.broadcasts.clashRunning) return@launch

            if (!stopClashService()) return@launch backupBusy()

            // Ждём остановки, но не вечно: если служба почему-то не отчиталась, лучше
            // попробовать поднять туннель заново, чем молча оставить его выключенным.
            withTimeoutOrNull(RESTART_TIMEOUT) {
                while (Remote.broadcasts.clashRunning) {
                    delay(200)
                }
            }

            // Разрешение на VPN могли отозвать в системных настройках, пока приложение
            // работало: тогда служба вернёт запрос, и его надо показать.
            when (val start = startClashService()) {
                is ServiceStart.NeedsVpn -> vpnPermission.launch(start.request)
                ServiceStart.Busy -> backupBusy()
                ServiceStart.Rejected -> startRefused()
                ServiceStart.Started -> Unit
            }
        }
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val granted = ActivityCompat.checkSelfPermission(
            this, android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        // Отказ ничего не ломает: туннель поднимется всё равно, просто без уведомления.
        if (!granted) notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun applyRecents(hide: Boolean) {
        runCatching {
            getSystemService(ActivityManager::class.java)?.appTasks?.forEach {
                it.setExcludeFromRecents(hide)
            }
        }
    }

    private fun open(url: String) {
        val destination = providerLink(url) ?: return
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destination))) }
    }

    /** Экран Android «Установка неизвестных приложений» для ducker. Открылся ли. */
    private fun askInstallPermission(): Boolean = runCatching {
        startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
    }.isSuccess

    /** Письмо — в почтовое приложение; нет его (телевизор) — адрес в буфер обмена. */
    private fun mail() {
        runCatching { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$MAIL"))) }
            .onFailure { copyReport(MAIL, R.string.mail_copied) }
    }

    override fun onBackupDataChanged() {
        if (!BackupRuntime.crossProcessReady(this)) return
        val current = BackupRuntime.generation(this)
        if (backupGeneration != current) {
            backupGeneration = current
            configViewModel.close()
            subscriptionsViewModel.discardRestoredState()
            appsViewModel.discardRestoredState(this)
            settingsViewModel.refresh(this)
        }
        refreshAll()
    }

    override fun onServiceRecreated() = refreshAll()
    override fun onStarted() = refreshAll()
    override fun onStopped(cause: String?) {
        // Причину остановки главная читает с диска и показывает карточкой (D-227).
        refreshAll()

        settingsViewModel.refreshAlwaysOn()
    }
    override fun onProfileChanged() = refreshAll()
    override fun onProfileUpdateCompleted(uuid: UUID?) {
        subscriptionsViewModel.reportUpdateFinished(this, uuid)
        viewModel.refresh(this@HomeActivity)
    }

    // Загрузка идёт в фоновой задаче, поэтому о её исходе мы узнаём только отсюда.
    override fun onProfileUpdateFailed(uuid: UUID?, reason: String?) {
        subscriptionsViewModel.reportUpdateFailed(this, uuid, reason)
        viewModel.refresh(this@HomeActivity)
    }
    override fun onSelectorChanged() {
        viewModel.refresh(this)
    }

    override fun onProfileLoaded() {
        refreshAll()

        // «Постоянный VPN» система отвечает, только пока туннель поднят: его могли поднять
        // плиткой или командой при открытых настройках (F-218).
        settingsViewModel.refreshAlwaysOn()
    }

    private companion object {
        /** Дольше этого сплэш не держим: служба может и не ответить. */
        const val SPLASH_HOLD = 500L

        /** The least time ducker's splash on a TV stays up, from the window's creation (D-379). */
        const val TV_SPLASH_MIN = 1000L

        /** Волна на кнопке идёт 520 мс — соседние вкладки обновляем после неё. */
        const val TABS_REFRESH_DELAY = 700L

        /** Окно «работа в фоне» — после волны, а не поверх неё (D-106). */
        const val BACKGROUND_ASK_DELAY = 1500L
    }
}

/** How fast the glass pager was going when a tap took it: the next glide goes on from that speed. */
private class PageFlight {
    var velocity = 0f
    var at = 0L

    /** The speed of a glide cut off a moment ago; a page at rest, or left by a swipe, starts from none. */
    fun take(): Float = if (SystemClock.uptimeMillis() - at < FLIGHT_FRESH_MS) velocity else 0f
}

private const val FLIGHT_FRESH_MS = 50L

/**
 * The glass pager to [page], as [PagerState.animateScrollToPage] on the lens's stiffness, but from the speed a
 * tap caught it at: a tab tapped while the page still travelled restarted it from rest, and it stopped dead before
 * setting off again (the owner, 17.11: freezes as the tabs change).
 */
private suspend fun PagerState.glide(page: Int, flight: PageFlight) {
    val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
    if (pageSize <= 0) return scrollToPage(page)

    scroll {
        val distance = (page - currentPage - currentPageOffsetFraction) * pageSize
        var done = 0f

        animate(0f, distance, flight.take(), spring(dampingRatio = 1f, stiffness = 260f)) { value, velocity ->
            done += scrollBy(value - done)
            flight.velocity = velocity
            flight.at = SystemClock.uptimeMillis()
        }
    }
    flight.at = 0L
    // A fraction of a pixel short is still a page between two: the dock read it as moving.
    if (currentPage != page || currentPageOffsetFraction != 0f) scrollToPage(page)
}

/**
 * «Прокси»'s list, a screen's height above and below the view kept composed and laid out: the list moves by itself as
 * a group unrolls or rolls up (`ProxyScreen`'s `foldGroup`), and the rows it brought into view were composed in the
 * middle of that motion, a frame late at times (the owner, 23.11; F-591).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun rememberProxyList() =
    rememberLazyListState(cacheWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f))

/** How long «✓ Добавлено» shows before the add sheet leaves. */
private const val ADDED_BEAT_MS = 550L
