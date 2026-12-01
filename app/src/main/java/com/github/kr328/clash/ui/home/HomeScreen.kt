package com.github.kr328.clash.ui.home

import com.github.kr328.clash.ui.theme.tone
import com.github.kr328.clash.ui.theme.vivid
import com.github.kr328.clash.ui.theme.LocalPaletteButton
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import com.github.kr328.clash.ui.components.glassPanesOn
import com.github.kr328.clash.ui.components.GLASS_BANNER_SHIFT
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.settings.SettingsStore
import com.github.kr328.clash.ui.components.GLASS_CARD_TINT
import com.github.kr328.clash.ui.theme.failureOn
import com.github.kr328.clash.ui.theme.BackdropTone
import com.github.kr328.clash.ui.theme.AirCardCorner
import com.github.kr328.clash.ui.theme.AirMetric
import com.github.kr328.clash.ui.theme.AirPalette
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.Onest
import com.github.kr328.clash.ui.theme.AirPositive
import com.github.kr328.clash.ui.theme.proxyTiles
import com.github.kr328.clash.ui.subscriptions.AirBarHeight
import com.github.kr328.clash.ui.components.GlassCardButton
import com.github.kr328.clash.ui.components.LocalGlassBackdrop
import com.github.kr328.clash.ui.components.glass
import com.github.kr328.clash.ui.components.GlassMaterial
import com.github.kr328.clash.ui.components.POWER_BLUR_BOOST
import com.github.kr328.clash.ui.components.LocalGlassStyle
import com.github.kr328.clash.ui.components.HeroWave
import kotlin.math.pow
import androidx.compose.animation.core.Easing
import com.github.kr328.clash.ui.components.wave
import com.github.kr328.clash.ui.components.LocalGlassTuning
import com.github.kr328.clash.ui.components.GlassPress
import com.github.kr328.clash.ui.components.glassPressSwell
import androidx.compose.ui.layout.findRootCoordinates
import com.github.kr328.clash.ui.components.liquidGlass
import com.github.kr328.clash.ui.components.LocalGlassPanes
import com.github.kr328.clash.ui.components.GlassPanes
import com.github.kr328.clash.ui.components.paneDensity
import com.github.kr328.clash.ui.components.glassPress
import com.github.kr328.clash.ui.components.rememberGlassPress
import com.github.kr328.clash.ui.components.glassPressOwnTouch
import com.github.kr328.clash.ui.components.paneIndication
import com.github.kr328.clash.ui.components.INNER_BLUR
import com.github.kr328.clash.ui.components.glassAccentTint
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.focusRoom
import com.github.kr328.clash.ui.components.smoothResource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.foundation.focusable
import com.github.kr328.clash.ui.components.TvKeyScroll
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import com.github.kr328.clash.ui.components.ringCorner
import com.github.kr328.clash.ui.components.ringInk
import com.github.kr328.clash.ui.components.ringHold
import com.github.kr328.clash.ui.components.tvKeys
import com.github.kr328.clash.ui.components.tvEdge
import com.github.kr328.clash.ui.components.tvBringIntoView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import com.github.kr328.clash.ui.components.LocalTv
import com.github.kr328.clash.ui.proxy.ProxyState
import com.github.kr328.clash.core.model.ProxySort
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import com.github.kr328.clash.ui.components.tabEntry
import com.github.kr328.clash.ui.components.keepFocus
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.CompositingStrategy
import com.github.kr328.clash.ui.components.airWave
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import com.github.kr328.clash.ui.components.Icon
import com.github.kr328.clash.ui.components.PaneIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import com.github.kr328.clash.ui.theme.LocalTrafficWave
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import com.github.kr328.clash.ui.components.airShadow
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.components.LocalAirTabCards
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.unit.Constraints
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import com.github.kr328.clash.ui.components.ThinBar
import com.github.kr328.clash.ui.components.Pill
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.UpdateLabel
import com.github.kr328.clash.ui.components.UpdateShown
import com.github.kr328.clash.ui.components.rememberUpdateShown
import com.github.kr328.clash.ui.components.HeaderButton
import com.github.kr328.clash.ui.components.HeaderPull
import com.github.kr328.clash.ui.components.HeaderStep
import com.github.kr328.clash.ui.components.HeaderTrailingNudge
import com.github.kr328.clash.ui.components.HeaderTrailingWidth
import com.github.kr328.clash.ui.components.overscrollFor
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.em
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.github.kr328.clash.ui.theme.LocalThemeSwitch
import com.github.kr328.clash.R
import com.github.kr328.clash.common.util.firstProviderLink
import com.github.kr328.clash.common.util.providerLink
import com.github.kr328.clash.ui.subscriptions.local
import com.github.kr328.clash.util.Vendor
import com.github.kr328.clash.log.LogScrubber
import com.github.kr328.clash.store.DelayStore
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.util.nodeFailure
import com.github.kr328.clash.ui.components.BrandAvatar
import com.github.kr328.clash.ui.components.EmptyState
import com.github.kr328.clash.ui.components.Skeleton
import com.github.kr328.clash.ui.components.formatBytes
import com.github.kr328.clash.ui.components.formatDate
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.DuckerSheet
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.labelWeights
import com.github.kr328.clash.ui.components.airEdge
import com.github.kr328.clash.ui.components.MotionTime
import com.github.kr328.clash.ui.components.motionScale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.abs
import kotlin.math.sign
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.github.kr328.clash.ui.components.DuckerCard as Card
import com.github.kr328.clash.ui.components.AlertAction
import com.github.kr328.clash.ui.components.AlertSeverity
import com.github.kr328.clash.ui.components.DuckerAlertCard

/**
 * Главная. Всё, ради чего человек открывает приложение, должно быть здесь: состояние,
 * остаток трафика, срок, текущий сервер и переключение групп — без заходов в другие
 * вкладки.
 */
@Composable
fun HomeScreen(
    state: HomeState,
    /**
     * Цифры, меняющиеся каждую секунду. Приходят лямбдой и читаются только там, где
     * показываются (D-77): прочитать их здесь значило бы пересобирать всю главную
     * раз в секунду ради одних часов.
     */
    metrics: () -> HomeMetrics,
    onToggle: () -> Unit,
    onSettings: () -> Unit,
    onSupport: (String) -> Unit,
    onRefresh: () -> Unit,
    onCheckLink: () -> Unit,
    onOpenProxies: () -> Unit,
    onVpnSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Room for the system bars and the dock, inside the scrolling: the cards pass under them. */
    contentPadding: PaddingValues = PaddingValues(),
    /** Подписки есть, но ни одна не выбрана: кнопка ведёт на «Подписки» (D-213). */
    onChooseSubscription: () -> Unit = {},
    /** Крестик на карточке «VPN не включился» (D-227). */
    onDismissStop: () -> Unit = {},
    /** «Переключиться на самый быстрый» в карточке «нет связи»; `null` — выбирать не из чего. */
    onFastest: (() -> Unit)? = null,
    /** Подписок нет вовсе — вместо главной приветствие (D-98). */
    onboarding: Boolean = false,
    /** The subscriptions could not be read for want of space: the welcome says that instead (Q-104). */
    outOfSpace: Boolean = false,
    /** The Air welcome's own ways in (D-605); the other styles add through the dock's single button. */
    welcome: WelcomeActions? = null,
    /** Карточка про работу в фоне; `null` — не показывать (D-109). */
    backgroundNotice: BackgroundNotice? = null,
    /** «Работа в фоне» from the card of a VPN the system closed (F-418); `null` — nothing to set up there. */
    onBackground: (() -> Unit)? = null,
    /** Узлы для быстрой смены в карточке (D-116); `null` — ещё не загружены. */
    picker: NodePicker? = null,
    /** The prepared proxy-tab order, including favorites and non-selectable groups. */
    pickerState: ProxyState = ProxyState(),
    onSortNodes: (ProxySort) -> Unit = {},
    onCheckNodes: (String) -> Unit = {},
    onFavoriteNode: (String) -> Unit = {},
    /** Быстрая смена открылась — пора освежить задержки. */
    onOpenPicker: () -> Unit = {},
    /** The node sheet opened or closed: «Прокси» checks its nodes only while they are on screen (Q-102). */
    onPickerShown: (Boolean) -> Unit = {},
    onPickNode: (group: String, name: String) -> Unit = { _, _ -> },
    /** Узел выбран — показать его в плашке сразу, до [onPickNode]. */
    onPreviewNode: (name: String) -> Unit = {},
    /** Главная перед глазами: ушли с неё — быстрая смена узла сворачивается. */
    shown: Boolean = true,
    /** Активная подписка обновляется и чем кончилось последнее обновление (D-119). */
    updating: Boolean = false,
    updateFailed: Boolean = false,
    /** Шапка с маркой, темой и настройками. На телевизоре она в колонке дока (D-161). */
    header: Boolean = true,
    /** «Скопировать ошибку» на карточке о конфиге провайдера с ошибкой (D-246). */
    onCopyError: (String) -> Unit = {},
    /** Вышла новая версия приложения — её номер; `null` — ставить нечего. */
    update: String? = null,
    onUpdate: () -> Unit = {},
    /** «Позже» was pressed for this version: the header's button stands in for the card. */
    updatePostponed: Boolean = false,
    onUpdateLater: () -> Unit = {},
    /** Its download in percent while it runs, and the installation after it. */
    updateProgress: Int? = null,
    updateInstalling: Boolean = false,
    /** The app has just updated itself — to which version; `null` — nothing to say. */
    updated: String? = null,
    /** “What's new” on that card; `null` — the release came without notes. */
    onWhatsNew: (() -> Unit)? = null,
    onUpdatedSeen: () -> Unit = {},
    /** «Возможности» (stage 15): the page of tools behind the pill under the subscription card. */
    onFeatures: () -> Unit = {},
    /** Six quick taps on the header's title: Ducker Bird, the easter egg. */
    onBird: (() -> Unit)? = null,
) {
    // «Позже» only where the header can hold the button that replaces the card: not on a TV (D-161).
    val later = onUpdateLater.takeIf { header }
    val postponed = update != null && updatePostponed && later != null
    val card = update.takeIf { !postponed }
    val headerUpdate: HeaderUpdate? = if (postponed && update != null) HeaderUpdate(update, onUpdate) else null

    // The cards about the app's own version are the same with and without a subscription.
    val appCards: (@Composable () -> Unit)? = if (card == null && updated == null) null else {
        { AppUpdateCards(card, updateProgress, updateInstalling, onUpdate, later, updated, onWhatsNew, onUpdatedSeen) }
    }

    // Подписок нет — показывать нечего, кроме одного действия: добавить. Приветствие
    // по центру, а саму кнопку даёт панель внизу, ставшая одной кнопкой (D-98). Смена —
    // мягкая: после первой подписки главная проявляется на месте приветствия.
    Crossfade(targetState = onboarding, animationSpec = tween(ONBOARDING_MS), label = "onboarding") { first ->
        if (first) {
            if (LocalAirPalette.current != null && welcome != null) {
                AirWelcome(onSettings, onBird, headerUpdate, appCards, outOfSpace, welcome, contentPadding, shown, modifier)
            } else {
                Welcome(onSettings, onBird, header, headerUpdate, appCards, outOfSpace, modifier.padding(contentPadding))
            }
        } else {
            HomeRegular(
                state = state,
                metrics = metrics,
                onToggle = onToggle,
                onSettings = onSettings,
                onSupport = onSupport,
                onRefresh = onRefresh,
                onCheckLink = onCheckLink,
                onOpenProxies = onOpenProxies,
                onVpnSettings = onVpnSettings,
                onChooseSubscription = onChooseSubscription,
                onDismissStop = onDismissStop,
                onFastest = onFastest,
                backgroundNotice = backgroundNotice,
                onBackground = onBackground,
                picker = picker,
                pickerState = pickerState,
                onSortNodes = onSortNodes,
                onCheckNodes = onCheckNodes,
                onFavoriteNode = onFavoriteNode,
                onOpenPicker = onOpenPicker,
                onPickerShown = onPickerShown,
                onPickNode = onPickNode,
                onPreviewNode = onPreviewNode,
                shown = shown,
                updating = updating,
                updateFailed = updateFailed,
                header = header,
                onCopyError = onCopyError,
                appCards = appCards,
                headerUpdate = headerUpdate,
                onFeatures = onFeatures,
                onBird = onBird,
                contentPadding = contentPadding,
                modifier = modifier,
            )
        }
    }
}

/**
 * Приветствие, пока подписок нет (D-98): утка, пара строк и больше ничего. Раньше здесь
 * стояла карточка «первое подключение» без единой кнопки, а под ней — пустой экран.
 */
@Composable
private fun Welcome(
    onSettings: () -> Unit,
    onBird: (() -> Unit)?,
    header: Boolean,
    headerUpdate: HeaderUpdate?,
    appCards: (@Composable () -> Unit)?,
    outOfSpace: Boolean,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize()
            .screenInsets()
            .padding(horizontal = 16.dp, vertical = 12.dp + tvEdge()),
    ) {
        if (header) BrandHeader(null, onSettings, onBird, headerUpdate)

        // A new version matters before the first subscription too: whoever got an old file
        // from a friend should update before setting anything up. The notification cannot
        // tell them — on a fresh install it is not permitted yet.
        if (appCards != null) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                appCards()
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

            Image(
                bitmap = smoothResource(if (dark) R.drawable.ducker_mark_dark else R.drawable.ducker_mark_light, 112.dp),
                contentDescription = null,
                modifier = Modifier.size(112.dp).clip(RoundedCornerShape(28.dp)),
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = stringResource(if (outOfSpace) R.string.no_space_title else R.string.welcome_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(if (outOfSpace) R.string.no_space_hint else R.string.welcome_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeRegular(
    state: HomeState,
    /**
     * Цифры, меняющиеся каждую секунду. Приходят лямбдой и читаются только там, где
     * показываются (D-77): прочитать их здесь значило бы пересобирать всю главную
     * раз в секунду ради одних часов.
     */
    metrics: () -> HomeMetrics,
    onToggle: () -> Unit,
    onSettings: () -> Unit,
    onSupport: (String) -> Unit,
    onRefresh: () -> Unit,
    onCheckLink: () -> Unit,
    onOpenProxies: () -> Unit,
    onVpnSettings: () -> Unit,
    onChooseSubscription: () -> Unit,
    onDismissStop: () -> Unit,
    onFastest: (() -> Unit)?,
    backgroundNotice: BackgroundNotice?,
    onBackground: (() -> Unit)?,
    picker: NodePicker?,
    pickerState: ProxyState,
    onSortNodes: (ProxySort) -> Unit,
    onCheckNodes: (String) -> Unit,
    onFavoriteNode: (String) -> Unit,
    onOpenPicker: () -> Unit,
    onPickerShown: (Boolean) -> Unit,
    onPickNode: (group: String, name: String) -> Unit,
    onPreviewNode: (name: String) -> Unit,
    shown: Boolean,
    updating: Boolean,
    updateFailed: Boolean,
    header: Boolean,
    onCopyError: (String) -> Unit,
    appCards: (@Composable () -> Unit)?,
    headerUpdate: HeaderUpdate?,
    onFeatures: () -> Unit,
    onBird: (() -> Unit)?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile

    val scroll = rememberScrollState()

    // Быстрая смена узла (D-116). Открыта ли она — здесь, а не в карточке: касание мимо
    // карточки видно только отсюда.
    var picking by remember { mutableStateOf(false) }
    var pickerMounted by remember { mutableStateOf(false) }
    var pickerClosed by remember { mutableStateOf(false) }
    var pendingPick by remember { mutableStateOf<Pair<String, String>?>(null) }
    val tv = LocalTv.current
    // Display-size changes alter the logical window height; text keeps the system's own scale. A TV is
    // 540 tall: there the full-size power button pushed the subscription card's buttons under the bottom edge.
    val compact = LocalConfiguration.current.screenHeightDp < if (tv) 640 else 840
    // A provider's announcement on a TV: Home keeps only the safe area above and below, and the power card tightens,
    // so the subscription card stays on screen under up to three lines of it.
    val tight = tv && profile != null && profile.announce.isNotEmpty() && !profile.hwidBlocked
    val requestNodes by rememberUpdatedState(onOpenPicker)
    val nodesLoaded by rememberUpdatedState(pickerState.loaded)
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var heroCard by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(shown) {
        if (!shown) picking = false
    }

    // The first open built the sheet's window and content in its first frame, 87 ms on the phone against 27 ms for
    // the kept one (F-718): build it hidden once Home has settled, and the first open is a kept one's (D-625).
    LaunchedEffect(shown, tv) {
        if (tv || !shown || pickerMounted) return@LaunchedEffect
        delay(PICKER_PREWARM_MS)
        pickerClosed = true
        pickerMounted = true
    }

    // Before the effect below asks for the nodes: it is launched after this one.
    LaunchedEffect(picking) { onPickerShown(picking) }

    LaunchedEffect(picking, tv) {
        if (!tv && picking) {
            pickerMounted = true
            pickerClosed = false
            // Loaded content can open first; refreshing the sibling tab must not interrupt the sheet. Not at the
            // slide's last frame either: the refresh's frame (26–29 ms on the phone, F-718) landed as it arrived.
            if (nodesLoaded) delay(PICKER_REFRESH_MS)
            requestNodes()
        }
    }

    // On a TV the column comes all the way to its start near it, as the lazy lists do.
    val bring = remember(scroll) { tvBringIntoView(scroll) }

    // The pane glass (F-550), as on Proxies and Subscriptions; the node sheet below keeps the other glass for now.
    GlassPanes { CompositionLocalProvider(
        LocalBringIntoViewSpec provides if (tv) bring else LocalBringIntoViewSpec.current,
        LocalAirTabCards provides true,
    ) {
        Column(
            modifier = modifier
                // Во всю высоту, а не по содержимому: иначе касание в пустое место под
                // карточками было мимо главной и панель узлов не сворачивало.
                .fillMaxSize()
                .screenInsets()
                // Панель открыта — касание мимо карточки только сворачивает её: как выйти,
                // человек не гадает, а «Обновить» или шестерёнка под пальцем не срабатывают.
                .onGloballyPositioned { viewport = it }
                .pointerInput(picking) {
                    if (!picking || !tv) return@pointerInput

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val box = viewport?.takeIf { it.isAttached }
                        val card = heroCard?.takeIf { it.isAttached }

                        if (box == null || card == null || down.position !in box.localBoundingBoxOf(card)) {
                            down.consume()
                            picking = false
                        }
                    }
                }
                // Прокрутка остаётся страховкой на крупный шрифт и редкие карточки
                // (лимит устройств, потеря связи), но в обычном состоянии экран должен
                // помещаться целиком: 12 между карточками вместо 16 — ровно та разница,
                // из-за которой подписка уезжала под панель.
                .verticalScroll(scroll, overscrollEffect = overscrollFor(scroll))
                .padding(contentPadding)
                .padding(horizontal = 16.dp, vertical = (if (tight) 0.dp else 12.dp) + tvEdge()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (header) BrandHeader(profile, onSettings, onBird, headerUpdate)

            if (profile != null && profile.hwidBlocked) {
                LimitCard(profile, onSupport, onRefresh)
            }

            if (profile != null && profile.announce.isNotEmpty() && !profile.hwidBlocked) {
                AnnouncementCard(profile.announce)
            }

            // Список ссылок — сообщение без текста ошибки ядра (D-81): ошибка там всегда одна и
            // та же, «это не конфиг mihomo», и советовать «покажите провайдеру» не за что —
            // ничего не сломалось. Другое дело, когда шаблон включён из-за ошибки в конфиге
            // провайдера (D-246): тут ошибка настоящая, и её стоит переслать.
            if (profile != null && profile.usedTemplate) {
                if (profile.templateFromConfig) {
                    InfoCard(
                        stringResource(R.string.template_config),
                        Symbols.WarningAmber,
                        severity = AlertSeverity.Warning,
                        action = stringResource(R.string.template_config_copy) to { onCopyError(profile.lastError) },
                    )
                } else {
                    InfoCard(stringResource(R.string.template_used), Symbols.Info, severity = AlertSeverity.Info)
                }
            }

            // Банк «сломался» ровно после включения блокировки в настройках Android — связать
            // одно с другим человек сам не сможет, поэтому говорим прямо и ведём куда надо.
            if (state.running && state.lockdownOffline) {
                InfoCard(
                    stringResource(R.string.lockdown_offline),
                    Symbols.WarningAmber,
                    severity = AlertSeverity.Warning,
                    action = stringResource(R.string.vpn_settings) to onVpnSettings,
                )
            }

            // Работа в фоне (D-109): человек винит в обрывах VPN, а не телефон, который его
            // усыпил. Пока Android может усыплять ducker — просим разрешить; разрешил, но оболочка
            // телефона закрывает приложения сама (F-116, F-121), — ведём к её настройкам.
            if (state.running) {
                when (backgroundNotice) {
                    is BackgroundNotice.Restricted -> InfoCard(
                        stringResource(R.string.background_restricted_card),
                        Symbols.ErrorOutline,
                        severity = AlertSeverity.Warning,
                        title = stringResource(R.string.background_restricted),
                        action = stringResource(R.string.background_allow) to backgroundNotice.onAllow,
                        secondary = stringResource(R.string.not_now) to backgroundNotice.onLater,
                    )

                    is BackgroundNotice.Shell -> InfoCard(
                        stringResource(R.string.background_hint, stringResource(backgroundNotice.vendor.names)),
                        Symbols.ErrorOutline,
                        severity = AlertSeverity.Warning,
                        title = stringResource(R.string.background_title),
                        action = stringResource(R.string.background_hint_action) to backgroundNotice.onSetUp,
                    )

                    null -> Unit
                }
            }

            if (state.loaded && profile == null) {
                // Сюда попадают, только когда подписки есть, а активной нет — её удалили: без подписок
                // вовсе вместо главной приветствие (D-98). Прежний текст говорил «подписок пока нет».
                EmptyState(
                    icon = Symbols.Shield,
                    title = stringResource(R.string.home_no_active_title),
                    message = stringResource(R.string.home_no_active_text),
                    action = stringResource(R.string.home_choose_subscription) to onChooseSubscription,
                )
            } else if (!state.loaded) {
                HomeSkeleton(compact)
            }

            // VPN остановился не по команде (D-227) — почему и что с этим делать. Без подписки
            // причина уже не к месту: об этом говорит заглушка выше.
            if (profile != null && state.stopFailure != null) {
                StopCard(state.stopFailure, profile, onRefresh, onSupport, onVpnSettings, onBackground, onDismissStop)
            }

            // Туннель поднят, а связи нет — про это надо сказать прямо, иначе человек
            // видит «Подключено» и считает, что сломалось приложение (D-58).
            if (state.linkOk == false) {
                LinkFailedCard(state, onCheckLink, onOpenProxies, onFastest)
            }

            // Новая версия приложения: карточка висит, пока её не поставят, — обновление по
            // умолчанию решает человек, и напоминание должно быть на виду.
            appCards?.invoke()

            if (profile != null || state.running) {
                HeroCard(
                    state = state,
                    metrics = metrics,
                    onToggle = onToggle,
                    onOpenProxies = onOpenProxies,
                    picker = picker,
                    picking = picking,
                    onPicking = { picking = it },
                    onOpenPicker = onOpenPicker,
                    onPickNode = onPickNode,
                    onPreviewNode = onPreviewNode,
                    compact = compact,
                    tight = tight,
                    shown = shown,
                    modifier = Modifier.onGloballyPositioned { heroCard = it },
                )
            }

            // Свой конфиг — без срока, трафика и обновлений: карточке нечего показать (D-125).
            if (profile != null && !profile.local) {
                SubscriptionCard(profile, updating, updateFailed, onRefresh, onSupport)
            }

            // Under the subscription card («До …»), or under the power card when a config of one's own has no subscription card.
            // A TV has it under the dock instead (`HomeActivity`, `tvTools`).
            if (profile != null && !tv) {
                // Up by its touch room: its 40 dp pill lies in 48 dp for a finger, and the 4 dp above it widened the
                // gap over it to 16 dp, past the cards' 12 (the owner, 23.11). The label's line is 40 dp at most even
                // at the largest font, so the room stays 4 dp.
                FeaturesPill(onFeatures, Modifier.align(Alignment.CenterHorizontally).offset(y = -FEATURES_TOUCH_ROOM))
            }

        }
    } }

    if (!tv && pickerMounted) {
        // Hidden, the kept sheet takes no new input (D-521): the proxy tab's checks and Home's updates would recompose
        // it for no one. Its callbacks read the current values through states, so they stay the same objects.
        val live = picking || !pickerClosed
        val heldState = remember { Held(pickerState) }
        val heldGroup = remember { Held<String?>(null) }
        if (live) {
            heldState.value = pickerState
            heldGroup.value = picker?.group ?: state.groups.firstOrNull()?.name
        }
        val firstGroup by rememberUpdatedState(state.groups.firstOrNull()?.name)
        val previewNode by rememberUpdatedState(onPreviewNode)
        val pickNode by rememberUpdatedState(onPickNode)
        val sortNodes by rememberUpdatedState(onSortNodes)
        val checkNodes by rememberUpdatedState(onCheckNodes)
        val favoriteNode by rememberUpdatedState(onFavoriteNode)

        NodePickerSheet(
            open = picking,
            state = heldState.value,
            onSort = { sortNodes(it) },
            onCheck = { checkNodes(it) },
            onFavorite = { favoriteNode(it) },
            initialGroup = heldGroup.value,
            onPick = { group, name ->
                // A service-specific group must not replace the main connection's node label.
                if (group == firstGroup) previewNode(name)
                // A pick closes the sheet and is applied once it has gone: applying rebuilds the proxy
                // tab and would cost the closing frames (D-91), as with the old panel (D-116).
                pendingPick = group to name
                picking = false
            },
            onDismiss = { picking = false },
            // The sheet stays composed with its window hidden, so the next open needs no new window (D-521).
            onClosed = {
                pickerClosed = true
                pendingPick?.let { (group, name) ->
                    pendingPick = null
                    pickNode(group, name)
                }
            },
        )
    }
}

/** A value composition keeps without observing it: the hidden node sheet's last input (D-521). */
private class Held<T>(var value: T)

/**
 * Заглушка на время, пока служба не ответила (D-77).
 *
 * Повторяет не картинку, а разметку: те же карточки с теми же отступами, только
 * содержимое серыми плашками. Поэтому, когда данные приезжают, ничего не прыгает —
 * высота уже занята. Полоса загрузки, которая стояла здесь раньше, мигала пол-секунды
 * и роняла весь экран вниз, когда исчезала.
 */
@Composable
private fun HomeSkeleton(compact: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = if (compact) 16.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 22.dp else 26.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skeleton(height = 26.dp, width = 190.dp)
                Skeleton(height = 14.dp, width = 130.dp)
            }

            Box(
                modifier = Modifier.size(if (compact && !LocalTv.current) 96.dp else 112.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )

            Skeleton(height = 48.dp)
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Skeleton(height = 12.dp, width = 90.dp)
            Skeleton(height = 22.dp, width = 210.dp)
            Skeleton(height = 6.dp)
        }
    }
}

@Composable
internal fun BrandHeader(
    profile: Profile?,
    onSettings: () -> Unit,
    onBird: (() -> Unit)?,
    update: HeaderUpdate?,
    /** In the brand's place: the Air welcome's language pill (D-605). */
    leading: (@Composable () -> Unit)? = null,
) = BackdropTone {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
    ) {
        if (leading == null) BrandTitle(profile, onBird) else Box(Modifier.weight(1f)) { leading() }

        // Icons [HeaderStep] apart, half the gap whole 48 dp targets left (the owner, 24.11). Side by side, never over
        // each other (Q-106: an overlapping theme button took the settings' touches): each target, 48 dp tall, reaches
        // halfway to its neighbour, so a touch goes to the nearest icon. Settings keeps its place, 24 dp from the row's
        // end, its target to the end.
        Row(verticalAlignment = Alignment.CenterVertically) {
            // After «Позже» on the update card: beside the theme button on Air, beside settings on glass.
            // Each circle left of settings pulled [HeaderPull] further towards the start than its neighbour, so all the
            // circles stand evenly. Glass has no theme button: the update stands next to settings.
            if (update != null) {
                val pulls = if (LocalGlassStyle.current.enabled) 1 else 2
                UpdateHeaderButton(update, -HeaderPull * pulls, Modifier.width(HeaderStep))
            }

            ThemeButton { icon, description, onClick, modifier ->
                HeaderButton(icon, description, onClick, modifier.width(HeaderStep), nudge = -HeaderPull)
            }

            // Настройки с главной: раньше до них надо было идти через вкладку подписок.
            HeaderButton(
                icon = Symbols.Settings,
                description = stringResource(R.string.settings),
                onClick = onSettings,
                modifier = Modifier.width(HeaderTrailingWidth),
                nudge = HeaderTrailingNudge,
            )
        }
    }
}

/** Марка в шапке: значок и название провайдера или наша. Занимает всё свободное место строки. */
@Composable
internal fun RowScope.BrandTitle(profile: Profile?, onBird: (() -> Unit)? = null) {
    // Шапку задаёт только `ducker-brand-name` — заголовок, который провайдер ставит
    // осознанно для этого приложения. `profile-title` сюда не годится: панель задаёт
    // его глобально для всех клиентов, и убрать его правилом нельзя (D-67).
    val brand = profile?.brandName?.takeIf { it.isNotBlank() }

    val logo = profile?.brandLogo?.takeIf { it.isNotBlank() }

    // Значок — только провайдерский. Свой рядом с собственным же названием
    // ничего не добавляет и забирает место у двух кнопок.
    if (logo != null) BrandAvatar(logo)

    // Two steps of the type scale larger on a TV: above the dock, seen from the sofa, the phone's size read small.
    val style = if (LocalTv.current) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall

    // A provider's name counts too: the egg is the app's, and their people would never find it otherwise.
    val taps = birdTaps(onBird)

    if (brand != null) {
        BrandName(brand, style.copy(fontWeight = FontWeight.Bold), Modifier.weight(1f), taps)
    } else if (!LocalWordmark.current || profile?.wordmarkHidden == true) {
        // DUCKER off by the person or by the provider's `ducker-wordmark: off` (D-634): the tab's name in the other
        // tabs' title type (ScreenHeader), the egg's taps on it.
        Box(Modifier.weight(1f)) {
            FitLabel(
                stringResource(R.string.home_tab),
                if (LocalAirPalette.current != null) style else style.copy(fontWeight = FontWeight.Bold),
                taps,
            )
        }
    } else {
        Wordmark(style, Modifier.weight(1f), taps)
    }
}

/** DUCKER in Home's header, as Appearance's switch says (D-634). */
internal val LocalWordmark = staticCompositionLocalOf { true }

/**
 * Six quick taps open Ducker Bird ([onBird]). The first is felt as nothing — a single tap on the title stays a plain tap —
 * and each after it harder than the last: the system's touch feedback, no permission to vibrate, so nothing with touch
 * feedback turned off. A longer pause than [TAP_PAUSE_MS] starts over. No ripple and nothing for TalkBack: the title
 * does not look like a button.
 */
@Composable
internal fun birdTaps(onBird: (() -> Unit)?): Modifier {
    if (onBird == null) return Modifier

    val view = LocalView.current
    val open by rememberUpdatedState(onBird)

    return Modifier.pointerInput(Unit) {
        var count = 0
        var last = 0L

        detectTapGestures {
            val now = SystemClock.uptimeMillis()

            count = if (now - last <= TAP_PAUSE_MS) count + 1 else 1
            last = now

            TAP_FEEDBACK[count - 1]?.let(view::performHapticFeedback)

            if (count == TAP_FEEDBACK.size) {
                count = 0
                open()
            }
        }
    }
}

/** Silence, then AOSP's five steps from the faintest tick to the double knock; a maker's own mapping may differ. */
private val TAP_FEEDBACK = listOf(
    null,
    HapticFeedbackConstants.CLOCK_TICK,
    HapticFeedbackConstants.CONTEXT_CLICK,
    HapticFeedbackConstants.VIRTUAL_KEY,
    HapticFeedbackConstants.LONG_PRESS,
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS,
)

private const val TAP_PAUSE_MS = 1000L

/** A provider's name in the header's room, sized and broken by [fitBrand]. */
@Composable
private fun BrandName(name: String, style: TextStyle, modifier: Modifier, taps: Modifier) {
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier) {
        val room = constraints.maxWidth.toFloat()
        val fit = remember(name, room, style) {
            fitBrand(name, room, style.fontSize.value, BRAND_FLOOR.value) {
                measurer.measure(it, style, softWrap = false, maxLines = 1).size.width.toFloat()
            }
        }
        val scale = fit.size / style.fontSize.value

        Text(
            text = fit.text,
            style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale),
            maxLines = if ('\n' in fit.text) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = taps,
        )
    }
}

/** A brand name as shown: its text, with a line break when it takes two, and its size in sp. */
internal data class BrandFit(val text: String, val size: Float)

/**
 * How a provider's name fits [room] (Q-95), from [width] — a text's width at the [base] size. One line, shrunk down to
 * three quarters of [base]; else two lines broken at a space — the one that makes them most even — at the largest size
 * both fit, down to [floor]; else one line at [floor] with «…». A word is never broken. Two lines are taken only when
 * they are a quarter larger than one — «A / Supercalifragilistic» gained a tenth and read worse — or one line would
 * fall below [floor].
 */
internal fun fitBrand(name: String, room: Float, base: Float, floor: Float, width: (String) -> Float): BrandFit {
    val text = name.trim()
    // A little under the room: the font's widths do not scale exactly with its size, and a pixel over wrapped the line.
    fun sizeFor(w: Float) = minOf(base, base * room * FIT_SLACK / w.coerceAtLeast(1f))

    val whole = sizeFor(width(text))

    if (whole >= base * BRAND_ONE_LINE) return BrandFit(text, whole)

    val split = text.indices.filter { text[it] == ' ' }
        .map { text.substring(0, it).trimEnd() to text.substring(it + 1).trimStart() }
        .filter { (first, second) -> first.isNotEmpty() && second.isNotEmpty() }
        .maxByOrNull { (first, second) -> sizeFor(maxOf(width(first), width(second))) }

    if (split != null) {
        val size = sizeFor(maxOf(width(split.first), width(split.second)))

        if (size >= floor && (whole < floor || size >= whole * BRAND_TWO_LINES)) {
            return BrandFit("${split.first}\n${split.second}", size)
        }
    }

    return BrandFit(text, maxOf(whole, floor))
}

/** One line down to this share of the header's size. */
private const val BRAND_ONE_LINE = 0.75f
private const val BRAND_TWO_LINES = 1.25f
private const val FIT_SLACK = 0.98f

/** The smallest a provider's name gets: a card's title, larger than its text. «Невидимка» beside a TV's logo needs 17.96. */
private val BRAND_FLOOR = 16.sp

/**
 * Марка приложения. Прописными с разрядкой: то же слово, но набрано, а не просто
 * написано — в чёрно-белом стиле это единственный способ сделать шапку заметной.
 */
@Composable
private fun Wordmark(style: TextStyle, modifier: Modifier = Modifier, taps: Modifier = Modifier) {
    // The room around the word is not part of it: only the word takes the taps.
    Box(modifier) {
        Text(
            text = "DUCKER",
            modifier = taps,
            style = style,
            fontFamily = if (LocalAirPalette.current != null) Onest else FontFamily.Default,
            fontWeight = FontWeight.Black,
            // Air's Onest tighter (the owner, 30.11, twice).
            letterSpacing = if (LocalAirPalette.current != null) 0.07.em else 0.14.em,
            maxLines = 1,
        )
    }
}

/**
 * Переключатель темы. Волна пойдёт от него же — отсюда и координаты (D-66). [button] — чем его
 * рисовать: на телевизоре кнопка другая, под доком.
 */
@Composable
internal fun ThemeButton(
    button: @Composable (icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier) -> Unit =
        { icon, description, onClick, modifier -> HeaderButton(icon, description, onClick, modifier) },
) {
    // Ducker Glass is dark only.
    if (LocalGlassStyle.current.enabled) return
    val switch = LocalThemeSwitch.current

    // The theme itself, not the palette here: in Home's header over a picture the palette is the picture's tone.
    val dark = LocalThemeDark.current

    var center by remember { mutableStateOf(Offset.Zero) }

    button(
        if (dark) Symbols.LightMode else Symbols.DarkMode,
        stringResource(R.string.theme),
        { switch?.toggle(center) },
        Modifier.onGloballyPositioned { center = it.boundsInRoot().center },
    )
}

/**
 * Главная карточка: состояние, кнопка питания и текущий узел.
 *
 * Смена состояния — волна (D-93). Карточка рисуется дважды: внизу прежнее состояние,
 * сверху новое, и новое открывается кругом из кнопки питания. Всё, через что проходит
 * круг, — фон, заголовок, подпись, кнопка — уже новое, остальное ещё прежнее. Поэтому
 * ничего не перещёлкивается: раньше текст менялся мгновенно, цвет его тянулся отдельно
 * от волны, а значок в кнопке перекрашивался скачком посреди наката. Круг режет видеочип
 * по контуру слоя — перезаписывать отрисовку на каждом кадре не приходится.
 */
@Composable
private fun HeroCard(
    state: HomeState,
    metrics: () -> HomeMetrics,
    onToggle: () -> Unit,
    onOpenProxies: () -> Unit,
    picker: NodePicker?,
    /** Быстрая смена узла открыта (D-116). */
    picking: Boolean,
    onPicking: (Boolean) -> Unit,
    onOpenPicker: () -> Unit,
    onPickNode: (group: String, name: String) -> Unit,
    onPreviewNode: (name: String) -> Unit,
    compact: Boolean,
    /** A TV with an announcement above: tighter gaps and the small button. */
    tight: Boolean,
    shown: Boolean,
    modifier: Modifier = Modifier,
) {
    val backdrop = LocalGlassBackdrop.current
    val air = LocalAirPalette.current
    val onNode = if (state.groups.isNotEmpty()) ({ onPicking(true) }) else onOpenProxies
    if (air != null && backdrop == null && !LocalTv.current) {
        AirConnectionCard(state, metrics, onToggle, onNode, shown, air, modifier)
        return
    }

    val active = state.running
    val glassStyle = LocalGlassStyle.current
    // The glass style: the card is glass over Home's backdrop. Null backdrop — Air, the card as it always was.
    val isGlass = backdrop != null
    // The pane glass: a finger on the card, not on its buttons, swells it (F-550).
    val heroPress = rememberGlassPress()
    val density = LocalDensity.current

    val scheme = MaterialTheme.colorScheme
    val ringInset = if (air == null) HERO_RING else 0.dp
    val innerShape = if (air == null) LegacyHeroInner else HeroInner
    val dark = scheme.background.luminance() < 0.5f
    val tintFactor = (glassStyle.tint / 50f).coerceIn(0f, 2f)
    val baseAlphaOn = glassAccentTint(dark)
    // Over an own picture as dense as the other cards: the thinner glass left the letters on leaves, rocks and a white sky
    // (F-388). The built-in gradients carry no detail and keep the lighter pane.
    // At rest the card is the same glass as every other pane (GlassMaterial.Surface), with the same response to the
    // tint setting; only its connected fill is its own.
    val baseAlphaOff = GlassMaterial.Surface.tint
    val alphaOn = if (tintFactor <= 1f) baseAlphaOn * tintFactor else baseAlphaOn + (1f - baseAlphaOn) * ((tintFactor - 1f) * 0.65f)
    // The pane glass's tint, as dense as on every other pane of it (F-550).
    // Read as the other panes read it: the constant alone left the card denser, greyer, once the panes were tuned thinner.
    val alphaOff = (baseAlphaOff * tintFactor * if (LocalGlassPanes.current) paneDensity() else 1f).coerceAtMost(0.92f)
    // On glass connected is the same glass of the same colour, not a pane turned over to the accent (the owner, 17.11;
    // clearer it changed its colour, 22.11): its rim and bend grow stronger and the power button glows, see the card's
    // veil below. Air keeps its fill.
    val tintOff = scheme.surface.copy(alpha = alphaOff.coerceIn(0f, 1f))
    val tintOn = if (isGlass) tintOff
    else scheme.primaryContainer.copy(alpha = alphaOn.coerceIn(0f, 1f))
    // The glow's colour: the accent where the theme has one (the system's colours), else light.
    val glowColor = scheme.primary.let { if (maxOf(it.red, it.green, it.blue) - minOf(it.red, it.green, it.blue) > 0.2f) it else Color.White }

    val cardPath = remember { Path() }
    val circlePath = remember { Path() }
    val outsidePath = remember { Path() }

    // Какое состояние лежит внизу целиком. Пока идёт волна, поверх него — новое.
    var settled by remember { mutableStateOf(active) }
    // What the circle holds: the state the wave goes to, and, once the change went back, the one it closes over.
    var upper by remember { mutableStateOf(active) }
    val wave = remember { Animatable(0f) }
    // The connected glass's stronger bend and rim come in with the wave and go out with it: switched at its end,
    // the picture in the card jumped in size and its rim lit at once (the owner, 17.11).
    val connected by animateFloatAsState(
        if (active) 1f else 0f,
        tween(GLASS_ON_MS, easing = FastOutSlowInEasing),
        label = "connected glass",
    )

    var card by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var buttonCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var center by remember { mutableStateOf(Offset.Unspecified) }
    var reach by remember { mutableFloatStateOf(0f) }
    // Where the wave leaves from: Air's fill from the button's edge, the glass ring from its centre (the owner, 22.11).
    var start by remember { mutableFloatStateOf(0f) }
    var buttonRadius by remember { mutableFloatStateOf(0f) }
    // On glass the ring crosses the whole screen and leaves it: from the button's centre to the farthest corner.
    var screenReach by remember { mutableFloatStateOf(0f) }

    // Нажатие одно на обе копии: иначе под волной и над ней кнопка проседала бы по-разному.
    val press = remember { MutableInteractionSource() }
    // And one size: the copy over the wave, made after the press, stood at full size at once while the one under it
    // was still springing back from the dip, and the button grew back with a jerk.
    val buttonScale = pressScale(press, dips = !isGlass)
    // On glass the button is a pane like the cards: it swells and sways under a finger rather than sinks (the owner,
    // 22.11). In both styles it swells softly as the state changes and springs back; Air's only sank under a finger
    // (the owner, 23.11: its animation could be smoother).
    val buttonPress = rememberGlassPress()
    val buttonSwell = remember { Animatable(0f) }
    var swelledFor by remember { mutableStateOf(active) }
    // The wave's and the button's knobs: the tuning panel's in the review app, else [HeroWave]'s.
    val tuning = LocalGlassTuning.current
    // Air's wave with a soft edge ([AirWave]); 0 — the hard circle from the button's edge, as before.
    val soft = if (isGlass) 0f else tuning.airWave("soft")
    val softEdge = soft > 0f

    LaunchedEffect(active) {
        if (swelledFor == active) return@LaunchedEffect
        swelledFor = active
        buttonSwell.animateTo(1f, tween(tuning.wave("swellMs").roundToInt(), easing = FastOutSlowInEasing))
        buttonSwell.animateTo(0f, spring(dampingRatio = tuning.wave("swellBounce"), stiffness = tuning.wave("swellSpeed")))
    }

    val buttonSize = { buttonScale.value * (1f + tuning.wave("swell") * buttonSwell.value) }

    // The ring's radius at the wave's [t]: one for the card's change and the screen's bend, so they meet.
    // Air's soft wave spreads from the button's centre, faded in, as ink: from its edge the new colour stood as a disc at once.
    fun radius(t: Float) = if (isGlass && screenReach > 0f) screenReach * t else {
        val from = if (softEdge) 0f else start
        from + (reach - from).coerceAtLeast(0f) * t
    }
    // How far the card's change has gone: on glass the ring crosses the card early on its way over the screen.
    fun cardWave(): Float = if (isGlass && reach > 0f && screenReach > 0f) (radius(wave.value) / reach).coerceIn(0f, 1f) else wave.value
    // On glass the ring crosses the whole screen: longer, out of the button fast and slowing as a ripple.
    val waveMs = if (isGlass) tuning.wave("duration").roundToInt() else if (softEdge) tuning.airWave("ms").roundToInt() else WAVE_MS
    val brake = tuning.wave("brake")
    // The soft wave eases out of the button rather than shooting out of it.
    val waveEasing = if (isGlass) Easing { 1f - (1f - it).pow(brake) } else if (softEdge) FastOutSlowInEasing else WaveEasing

    LaunchedEffect(active) {
        buttonCoords?.takeIf { it.isAttached }?.let { b ->
            backdrop?.waveCenter = b.positionInRoot() + Offset(b.size.width / 2f, b.size.height / 2f)
        }

        // Передумали посреди наката: the circle closes from where it is. Removed at once, the new copy vanished,
        // and with quick presses on the button the fill was never seen.
        if (active == settled) {
            if (wave.value > 0f) {
                try {
                    backdrop?.waveActive = true
                    wave.animateTo(0f, tween((waveMs * wave.value).roundToInt(), easing = waveEasing)) {
                        backdrop?.waveProgress = value
                        backdrop?.waveRadius = radius(value)
                    }
                } finally {
                    backdrop?.waveActive = false
                    backdrop?.waveProgress = 0f
                    backdrop?.waveRadius = 0f
                }
            }

            upper = settled

            return@LaunchedEffect
        }

        // Changed back and forth: the wave to this state is still there and goes on from where it is.
        if (upper != active || wave.value == 0f) {
            upper = active

            // The frame that composes the new copy — with the rest of Home rearranging after the change — is the
            // heavy one (70 ms on the emulator when VPN went off). It passes while the circle has no size yet:
            // inside the wave it made the circle jump at its start.
            withFrameNanos {}
            withFrameNanos {}
        }

        try {
            backdrop?.waveActive = true
            wave.animateTo(1f, tween((waveMs * (1f - wave.value)).roundToInt(), easing = waveEasing)) {
                backdrop?.waveProgress = value
                backdrop?.waveRadius = radius(value)
            }
        } finally {
            backdrop?.waveActive = false
            backdrop?.waveProgress = 0f
            backdrop?.waveRadius = 0f
        }

        settled = active

        wave.snapTo(0f)
    }

    fun locate(button: LayoutCoordinates) {
        val box = card?.takeIf { it.isAttached } ?: return

        if (!button.isAttached) return

        buttonCoords = button

        val c = box.localPositionOf(button, Offset(button.size.width / 2f, button.size.height / 2f))

        center = c
        buttonRadius = button.size.width / 2f
        start = if (isGlass) 0f else buttonRadius
        reach = Size(box.size.width.toFloat(), box.size.height.toFloat()).farthestFrom(c)

        val rootCenter = button.positionInRoot() + Offset(button.size.width / 2f, button.size.height / 2f)
        backdrop?.waveCenter = rootCenter
        val root = button.findRootCoordinates()
        screenReach = Size(root.size.width.toFloat(), root.size.height.toFloat()).farthestFrom(rootCenter) +
            with(density) { tuning.wave("ring").dp.toPx() }
    }

    // Быстрая смена узла (D-116): плашка узла раскрывается на всю карточку.
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    // Панель в композиции: и раскрытая, и пока сворачивается.
    var pickerShown by remember { mutableStateOf(false) }
    var nodeRow by remember { mutableStateOf(Rect.Zero) }
    val loadedPicker by rememberUpdatedState(picker)
    val requestNodes by rememberUpdatedState(onOpenPicker)

    // Пульт (этап 6): раскрытая панель забирает фокус — кнопка питания и плашка остаются под
    // ней и ловили бы его, — а после выбора узла или «назад» фокус возвращается на плашку.
    val keys = tvKeys()
    val tv = LocalTv.current
    val focusManager = LocalFocusManager.current
    val rowFocus = remember { FocusRequester() }
    val panelFocus = remember { FocusRequester() }
    val currentFocus = remember { FocusRequester() }

    // Панель ещё сворачивается поверх плашки, а фокус уже на ней: пока панель в дереве, она
    // его не держит, а после её ухода возврат не срабатывал.
    fun close() {
        if (keys) rowFocus.requestFocus()

        onPicking(false)
    }

    // Свежие задержки просим после раскрытия, а выбранный узел применяем после
    // сворачивания: и то и другое перерисовывает соседнюю вкладку «Прокси» целиком
    // (12–16 мс, D-91) и рвало бы кадры анимации. Сразу — только если узлов ещё нет.
    LaunchedEffect(picking, tv) {
        if (!tv) return@LaunchedEffect
        if (picking) {
            val loaded = loadedPicker != null

            if (!loaded) requestNodes()

            pickerShown = true

            progress.animateTo(1f, tween(PICKER_OPEN_MS, easing = FastOutSlowInEasing))

            if (loaded) requestNodes()
        } else if (pickerShown) {
            progress.animateTo(0f, tween(PICKER_CLOSE_MS, easing = FastOutSlowInEasing))

            pickerShown = false
        }
    }

    BackHandler(enabled = picking && tv) { close() }

    fun placeNodeRow(row: LayoutCoordinates) {
        val box = card?.takeIf { it.isAttached } ?: return

        if (row.isAttached) nodeRow = box.localBoundingBoxOf(row)
    }

    // Both wave copies share the inner clip.
    Card(
        // Пока панель раскрывается или сворачивается, рамки пульта нет: фокус переходит сразу, а
        // узлы ещё не выехали — или плашка ещё под панелью (D-161).
        modifier = modifier.fillMaxWidth().then(if (tv) Modifier.ringHold(progress.isRunning) else Modifier)
            .glassPress(heroPress, own = false),
        colors = CardDefaults.cardColors(
            containerColor = when {
                air == null && airEdge() != null -> scheme.outlineVariant
                else -> Color.Transparent
            },
        ),
        border = null,
        // The remote's node panel unfolds inside this card.
        resizing = tv,
    ) {
        Box(
            Modifier.fillMaxWidth().padding(ringInset).onGloballyPositioned { card = it }
                .then(
                    if (isGlass) {
                        Modifier
                            .liquidGlass(
                                backdrop = backdrop,
                                base = MaterialTheme.colorScheme.background,
                                tint = Color.Transparent,
                                shape = innerShape,
                                bendBoost = 1f + (tuning.wave("onBend") - 1f) * connected,
                                rimBoost = 1f + (tuning.wave("onRim") - 1f) * connected,
                                press = heroPress,
                            ) {
                                val curRadius = radius(wave.value)
                                val centerOffset = if (center.isSpecified) center else Offset(size.width / 2f, size.height / 2f)

                                // Connected, a soft light spreads from the power button over the clearer glass.
                                fun state(on: Boolean, area: Path?) {
                                    val tint = if (on) tintOn else tintOff
                                    if (area == null) drawRect(tint) else drawPath(area, tint)
                                    val glowAlpha = tuning.wave("glow")
                                    if (!on || !center.isSpecified || glowAlpha <= 0f) return

                                    val radius = buttonRadius * tuning.wave("glowReach")
                                    val glow = Brush.radialGradient(
                                        0f to glowColor.copy(alpha = glowAlpha),
                                        1f to glowColor.copy(alpha = 0f),
                                        center = center,
                                        radius = radius,
                                    )
                                    if (area == null) drawCircle(glow, radius, center) else drawPath(area, glow)
                                }

                                if (settled == upper || wave.value <= 0f) {
                                    state(settled, null)
                                } else {
                                    cardPath.reset()
                                    cardPath.addRect(Rect(0f, 0f, size.width, size.height))
                                    circlePath.reset()
                                    circlePath.addOval(Rect(centerOffset, curRadius))
                                    outsidePath.reset()
                                    outsidePath.op(cardPath, circlePath, PathOperation.Difference)

                                    state(settled, outsidePath)
                                    state(upper, circlePath)
                                }
                            }
                    } else Modifier
                )
                // After the glass: its faint dark line lies just outside the rim, and a clip before it cut that off.
                // On Air, while the wave runs, both copies are drawn into one layer and cut round once: cut each by
                // itself, the old copy's smoothed edge showed under the new one's as a light dotted line round the
                // corners until the old copy went (the owner, 23.11).
                .graphicsLayer {
                    shape = innerShape
                    clip = true
                    compositingStrategy = if (!isGlass && settled != upper) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                },
        ) {
            // The wave's bend is the whole screen's now ([HeroWave]): the card's copies change under its ring.
            Box(Modifier.fillMaxWidth()) {
                HeroFace(
                    running = settled,
                    state = state,
                    metrics = metrics,
                    press = press,
                    buttonScale = buttonSize,
                    buttonPress = buttonPress,
                    // On glass both copies' button and node row are see-through: the old ones fade out as the new
                    // ones fade in. Air's lower copy stays whole under the new one.
                    buttonAlpha = { if (isGlass && settled != upper) 1f - fade(cardWave(), 0f, GLASS_BUTTON_FADE) else 1f },
                    nodeRowAlpha = { if (isGlass && settled != upper) 1f - fade(cardWave(), 0.08f, 0.28f) else 1f },
                    onToggle = onToggle,
                    onNode = onNode,
                    compact = compact,
                    tight = tight,
                    onButtonPlaced = ::locate,
                    onNodePlaced = ::placeNodeRow,
                    nodeFocus = Modifier.focusRequester(rowFocus),
                    // Надписи прежнего состояния гаснут в первой трети волны, новые проявляются
                    // во второй половине. Фронт проходит по пустому месту, и два разных слова не
                    // встречаются на экране — без этого волна резала заголовок пополам.
                    textAlpha = { if (settled != upper) 1f - fade(cardWave(), 0f, TEXT_OUT) else 1f },
                    isGlass = isGlass,
                    // The focus stays in this copy, but the wave leaves from the button: around it the card is the new
                    // state's at once, and below Android 10 the old ink drew the ring and its glow in the colour under
                    // them until the wave ended (the owner, 24.11).
                    ringState = upper,
                    cardTint = if (settled) tintOn else tintOff,
                )

                if (settled != upper) {
                    val oldFill = heroFill(scheme, air, settled)
                    HeroFace(
                        running = upper,
                        state = state,
                        metrics = metrics,
                        press = press,
                        buttonScale = buttonSize,
                        buttonPress = buttonPress,
                        buttonAlpha = { 1f },
                        nodeRowAlpha = { if (isGlass) fade(cardWave(), 0.08f, 0.28f) else 1f },
                        onToggle = onToggle,
                        onNode = onNode,
                        compact = compact,
                        tight = tight,
                        onButtonPlaced = {},
                        onNodePlaced = {},
                        textAlpha = { fade(cardWave(), TEXT_IN, 1f) },
                        isGlass = isGlass,
                        cardTint = if (upper) tintOn else tintOff,
                        modifier = Modifier.matchParentSize().graphicsLayer {
                            clip = true
                            // The button changes by a crossfade, and the hard wave leaves from its edge: a hard circle
                            // growing from the centre crossed the small button in a frame or two, and the press filled
                            // it with a jerk. The soft one starts at the centre, under the crossfade.
                            alpha = fade(cardWave(), 0f, if (isGlass) GLASS_BUTTON_FADE else BUTTON_FADE)
                            shape = WaveShape(
                                center = if (center.isSpecified) center else Offset(size.width / 2f, size.height / 2f),
                                radius = radius(wave.value) + soft.dp.toPx(),
                            )
                        }.then(
                            // The soft edge: over its last [soft] the circle takes back the old state's colour. Drawn
                            // inside the clipped circle, not by masking an offscreen copy: such a copy came out past the
                            // card's round corners, jagged, until it went (the owner, 23.11).
                            if (softEdge) Modifier.drawWithContent {
                                drawContent()
                                val c = if (center.isSpecified) center else Offset(size.width / 2f, size.height / 2f)
                                val r = radius(wave.value)
                                val outer = r + soft.dp.toPx()
                                // Over the whole copy, the circle's clip its only edge: a circle of its own drew a
                                // second smoothed edge there, a light line ahead of the colour.
                                drawRect(
                                    Brush.radialGradient(
                                        0f to Color.Transparent, (r / outer).coerceIn(0f, 1f) to Color.Transparent, 1f to oldFill,
                                        center = c, radius = outer,
                                    ),
                                )
                            } else Modifier,
                        ).then(
                            // Air keeps one steady card tone. Show the wave front during the transition.
                            if (air != null) Modifier.drawWithContent {
                                drawContent()
                                val t = wave.value
                                val front = radius(t)
                                if (front > 0f) {
                                    drawCircle(
                                        color = scheme.onSurface.copy(alpha = 0.32f * t * (1f - t)),
                                        radius = front,
                                        center = if (center.isSpecified) center else Offset(size.width / 2f, size.height / 2f),
                                        style = Stroke(6.dp.toPx()),
                                    )
                                }
                            } else Modifier,
                        ),
                    )
                }
            }

            if (pickerShown) {
                val scheme = MaterialTheme.colorScheme

                // On every opening, not only when the panel appears: opened again while it was still folding away,
                // it stayed in place, and the focus stayed on the node row under it.
                LaunchedEffect(picking) { if (keys && picking) panelFocus.requestFocus() }

                CompositionLocalProvider(
                    LocalContentColor provides if (active) scheme.onPrimaryContainer else scheme.onSurface,
                ) {
                    NodePickerPanel(
                        picker = picker,
                        from = nodeRow,
                        progress = { progress.value },
                        fill = if (active) scheme.primaryContainer else scheme.surface,
                        onPick = { group, name ->
                            close()
                            onPreviewNode(name)

                            // Своей корутиной: открыли панель снова посреди сворачивания —
                            // выбор всё равно должен примениться.
                            scope.launch {
                                delay(PICKER_CLOSE_MS.toLong())
                                onPickNode(group, name)
                            }
                        },
                        onAll = {
                            onPicking(false)
                            onOpenProxies()
                        },
                        modifier = Modifier.matchParentSize()
                            // Drawn over the card, not inside it: the ring takes the panel's ink itself (D-483).
                            .then(if (tv) Modifier.ringInk(if (active) scheme.onPrimaryContainer else scheme.onSurface) else Modifier)
                            .then(
                                if (tv) {
                                    // Вверх с верхнего узла и вниз со строки «Все узлы» — закрыть панель, фокус
                                    // на плашке (D-161). Дальше идти некуда — значит, край: комната не выпускает.
                                    Modifier.onPreviewKeyEvent {
                                        val direction = when (it.key) {
                                            Key.DirectionUp -> FocusDirection.Up
                                            Key.DirectionDown -> FocusDirection.Down
                                            else -> null
                                        }

                                        if (direction == null) return@onPreviewKeyEvent false
                                        if (it.type == KeyEventType.KeyDown && !focusManager.moveFocus(direction)) close()

                                        true
                                    }.focusRoom(panelFocus, entry = currentFocus)
                                } else Modifier,
                            ),
                        current = currentFocus,
                    )
                }
            }
        }
    }
}

private enum class AirConnection(val waveScale: Float, val waveAlpha: Float) {
    // A touch grayer off than before, it was hardly visible (the owner, 30.11).
    Off(0.78f, 0.55f),
    Connecting(1f, 1f),
    Connected(1f, 1f),
}

private val AirPowerSize = 102.dp
private val AirConnectionTopInset = 16.dp
private val AirConnectionWaveSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 180f)
private const val AirPowerMaxDepth = 0.09f
private const val AirPowerDepth = 0.05f
private const val AirPowerLobes = 7
private const val AirPowerDriftSpeed = 12f

// FlClash's start toggle (D-623): one 450 ms curve, Flutter's easeOutBack, for the shape, scale and glyph fold. Off
// uses it too (amendment): FlClash's easeInCubic held still for the first 150 ms and read as slower.
private val AirPowerSpec = tween<Float>(450, easing = CubicBezierEasing(0.175f, 0.885f, 0.32f, 1.275f))
// The turns: an ease-out without overshoot, a little longer than the morph so they settle softly into the drift.
private val AirTurnSpec = tween<Float>(600, easing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f))
private const val AirShadowStops = 16
// The wave turns with the button by one of its lobes, clockwise on and back off, and coasts out.
private val AirWaveTurnSpec = tween<Float>(1400, easing = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f))

// The press after FlClash's ElasticPress: a bouncy swell, the pull tracking the finger critically damped.
// Growth and pull leave the swollen, pulled cookie inside the card's 14–16 dp margins.
private val AirPressSpring = spring<Float>(dampingRatio = 0.593f, stiffness = 311f)
private val AirPullSpring = spring(dampingRatio = 0.593f, stiffness = 311f, visibilityThreshold = Offset(0.5f, 0.5f))
private val AirTrackSpring = spring(dampingRatio = 1f, stiffness = 2700f, visibilityThreshold = Offset(0.5f, 0.5f))
private const val AirPowerGrowth = 0.13f
private val AirPowerPullLimit = 8.dp
private const val AirPowerPullStretch = 0.5f
private const val AirPowerLiftSnap = 0.975f


@Composable
private fun AirConnectionCard(
    state: HomeState,
    metrics: () -> HomeMetrics,
    onToggle: () -> Unit,
    onNode: () -> Unit,
    shown: Boolean,
    air: AirPalette,
    modifier: Modifier,
) {
    val connection = when {
        state.running -> AirConnection.Connected
        state.busy -> AirConnection.Connecting
        else -> AirConnection.Off
    }
    // The button answers the tap itself (D-623) and keeps the tapped state while the toggle is in flight: a stop can
    // report `running = false` before it clears `busy`. A cancelled toggle (no subscription, refused permission,
    // timeout) clears `busy` with the tunnel unchanged, and the button turns back.
    var target by remember { mutableStateOf<Boolean?>(null) }
    val busy by rememberUpdatedState(state.busy)
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        // HomeActivity.toggle sets busy in the tap's own call.
        if (withTimeoutOrNull(1_000) { snapshotFlow { busy }.first { it } } != null) {
            snapshotFlow { busy }.first { !it }
        }
        target = null
    }
    val on = target ?: (state.running || state.busy)
    val dark = LocalThemeDark.current
    val scheme = MaterialTheme.colorScheme
    // The sheets' title style: the status and the sheet titles are one size and weight.
    val titleStyle = MaterialTheme.typography.titleLarge
    val titleHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = HeroInner,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer, contentColor = scheme.onSurface),
    ) {
        Box(Modifier.fillMaxWidth().clip(HeroInner)) {
            AirConnectionWave(connection, on, shown, Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth().zIndex(1f)
                    .padding(start = AirHomeControlInset, end = AirHomeControlInset,
                        top = AirConnectionTopInset, bottom = AirHomeControlInset),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(top = 5.dp, end = 12.dp)) {
                        // Two words only, turned with the button (D-628): «Подключаемся» flashed by on a quick start and
                        // said nothing the timer's dot does not. The old word fades out, then the new one fades in.
                        AnimatedContent(
                            targetState = on,
                            modifier = Modifier.fillMaxWidth().heightIn(min = titleHeight),
                            contentAlignment = Alignment.TopStart,
                            transitionSpec = {
                                (fadeIn(tween(260, delayMillis = 90, easing = LinearOutSlowInEasing)) togetherWith
                                    fadeOut(tween(110, easing = FastOutLinearInEasing))).using(null)
                            },
                            label = "Connection status",
                        ) { connected ->
                            FitLabel(
                                text = stringResource(if (connected) R.string.hero_protected else R.string.air_hero_off),
                                // A touch over the sheet titles' SemiBold (the owner, 30.11).
                                style = titleStyle.copy(fontWeight = FontWeight(650)),
                                color = LocalAirPalette.current.tone(if (dark) Color(0xFFF2F2F2) else Color(0xFF1A1A1A)),
                            )
                        }
                        // No protocol line (the owner, 30.11): the timer pill 54 px under the status's baseline at 480 dpi;
                        // the protocol's 36 looked too close under the status, twice that too far.
                        Spacer(Modifier.height(7.dp))
                        AirConnectionTimer(connection, metrics, dark, air.oled, shown)
                    }
                    AirConnectionButton(
                        on = on,
                        spinning = on && connection == AirConnection.Connected,
                        busy = state.busy,
                        dark = dark,
                        shown = shown,
                    ) {
                        target = !on
                        onToggle()
                    }
                }
                if (state.groups.isNotEmpty() || state.profile != null) {
                    Spacer(Modifier.height(14.dp))
                    NodeRow(state, onNode, Modifier)
                }
            }
        }
    }
}

@Composable
private fun AirConnectionTimer(
    connection: AirConnection,
    metrics: () -> HomeMetrics,
    dark: Boolean,
    oled: Boolean,
    shown: Boolean,
) {
    val locale = LocalConfiguration.current.locales[0]
    val elapsed = if (connection == AirConnection.Connected) metrics().uptimeMs.coerceAtLeast(0L) else null
    val uptime = remember(elapsed, locale) { elapsed?.let { formatUptime(it, locale) } ?: NO_UPTIME }
    val zero = remember(locale) { formatUptime(0L, locale).first().toString() }
    val fill = LocalAirPalette.current.tone(when {
        oled -> Color(0xFF1E1E1E)
        dark -> Color(0xFF262626)
        else -> Color(0xFFF2F2F2)
    })
    val dot = animateColorAsState(
        targetValue = when {
            connection == AirConnection.Connected -> AirPositive
            dark -> LocalAirPalette.current.tone(Color(0xFF5A5A5A))
            else -> LocalAirPalette.current.tone(Color(0xFFB0B0B0))
        },
        animationSpec = tween(220),
        label = "Status dot color",
    )
    val dotOpacity = remember { Animatable(1f) }
    LaunchedEffect(connection, shown) {
        snapshotFlow { coroutineContext.motionScale }.collectLatest { scale ->
            when {
                !shown || scale <= 0f -> dotOpacity.snapTo(1f)
                connection == AirConnection.Connecting -> dotOpacity.animateTo(
                    0.45f,
                    infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                )
                else -> dotOpacity.animateTo(1f, tween(220))
            }
        }
    }
    val style = MaterialTheme.typography.labelMedium.copy(
        color = LocalAirPalette.current.tone(if (dark) Color(0xFFDCDCDC) else Color(0xFF333333)),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )

    Row(
        modifier = Modifier.background(fill, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 4.dp)
            .clearAndSetSemantics { text = AnnotatedString(uptime) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(6.dp).graphicsLayer {
                alpha = dotOpacity.value
            }.drawBehind { drawCircle(dot.value) },
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val minWidth = remember(measurer, density, zero, style) {
                val digitWidth = measurer.measure(zero, style, maxLines = 1, softWrap = false).size.width
                val colonWidth = measurer.measure(":", style, maxLines = 1, softWrap = false).size.width
                with(density) {
                    val placeholderWidth = 6 * AirTimerDashWidth.roundToPx() + 3 * AirTimerDashGap.roundToPx() +
                        2 * AirTimerMarkSize.roundToPx() + 4 * AirTimerColonGap.roundToPx()
                    maxOf(6 * digitWidth + 2 * colonWidth, placeholderWidth).toDp()
                }
            }
            AnimatedContent(
                targetState = uptime,
                contentKey = { it != NO_UPTIME },
                modifier = Modifier.widthIn(min = minWidth)
                    .heightIn(min = with(density) { style.lineHeight.toDp() }),
                contentAlignment = Alignment.Center,
                transitionSpec = { (fadeIn(tween(180)) togetherWith fadeOut(tween(180))).using(null) },
                label = "Uptime display",
            ) { display ->
                if (display == NO_UPTIME) {
                    AirTimerPlaceholder(LocalAirPalette.current.tone(if (dark || oled) Color(0xFF666666) else Color(0xFFA3A3A3)))
                } else {
                    AirUptimeDigits(display, zero, style)
                }
            }
        }
    }
}

private val AirTimerDashWidth = 5.dp
private val AirTimerDashGap = 2.dp
private val AirTimerMarkSize = 1.8.dp
private val AirTimerColonGap = 3.5.dp
private val AirTimerDashShape = RoundedCornerShape(50)

@Composable
private fun AirTimerPlaceholder(color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { pair ->
            if (pair > 0) {
                Column(
                    Modifier.padding(horizontal = AirTimerColonGap),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    repeat(2) { Box(Modifier.size(AirTimerMarkSize).background(color, CircleShape)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AirTimerDashGap)) {
                repeat(2) {
                    Box(Modifier.size(AirTimerDashWidth, AirTimerMarkSize).background(color, AirTimerDashShape))
                }
            }
        }
    }
}

@Composable
private fun AirUptimeDigits(uptime: String, zero: String, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        uptime.forEachIndexed { index, character ->
            key(index - uptime.length) {
                if (character == ':') {
                    Text(text = ":", style = style, maxLines = 1, softWrap = false)
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = zero,
                            modifier = Modifier.drawWithContent {}.clearAndSetSemantics {},
                            style = style,
                            maxLines = 1,
                            softWrap = false,
                        )
                        AnimatedContent(
                            targetState = character,
                            modifier = Modifier.matchParentSize().clipToBounds(),
                            contentAlignment = Alignment.Center,
                            transitionSpec = {
                                ((slideInVertically(tween(180)) { it } + fadeIn(tween(180))) togetherWith
                                    (slideOutVertically(tween(180)) { -it } + fadeOut(tween(180)))).using(null)
                            },
                            label = "Uptime digit",
                        ) { digit ->
                            Text(text = digit.toString(), style = style, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AirConnectionButton(
    on: Boolean,
    spinning: Boolean,
    busy: Boolean,
    dark: Boolean,
    shown: Boolean,
    onToggle: () -> Unit,
) {
    // Always the filled button, off too (D-623, the owner after the gray try: «все таки так лучше было»).
    // The palette's own faint hue, as every gray; with Appearance's «Цветная кнопка» its sample strength (D-634).
    // The glyph follows the button (the owner, 01.12: «квадрат и треугольник … не окрашивается»).
    val air = LocalAirPalette.current
    val vivid = LocalPaletteButton.current
    val gray = if (dark) Color(0xFFC6C6C6) else Color(0xFF464646)
    val fill = if (vivid) air.vivid(gray) else air.tone(gray)
    val ink = if (vivid) air.vivid(if (dark) Color(0xFF141414) else Color(0xFFF7F7F7))
    else air.tone(if (dark) Color(0xFF141414) else Color.White)
    val shadowAlpha = if (dark) 0.27f else 0.13f
    // One curve drives the cookie's depth, the glyph's morph and the state scale.
    val morph = remember { Animatable(if (on) 1f else 0f) }
    // The turns (the cookie's lobe and the glyph's quarter) ease out without the overshoot: past 1 they turned back
    // against the direction, «немного назад двигается против часовой» (the owner).
    val turn = remember { Animatable(if (on) 1f else 0f) }
    LaunchedEffect(on) {
        launch { turn.animateTo(if (on) 1f else 0f, AirTurnSpec) }
        morph.animateTo(if (on) 1f else 0f, AirPowerSpec)
    }
    val drift = airPowerRotation(spinning, shown)
    val lift = remember { Animatable(0f) }
    val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val action = stringResource(if (on) R.string.ducker_disconnect else R.string.ducker_connect)

    Box(
        modifier = Modifier.size(AirPowerSize)
            .semantics { contentDescription = action }
            .pointerInput(Unit) {
                val limit = AirPowerPullLimit.toPx()
                var release: Job? = null
                // Watched on the initial pass, so the click below sees a tap. Past the touch slop the pull takes
                // the touch: the tabs do not swipe and the page does not scroll, and a pull is no tap.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    release?.cancel()
                    scope.launch { lift.animateTo(1f, AirPressSpring) }
                    var pulling = false
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) break
                        val moved = change.position - down.position
                        if (!pulling) pulling = moved.getDistance() > viewConfiguration.touchSlop
                        if (pulling) change.consume()
                        val target = Offset(rubberBand(moved.x, limit), rubberBand(moved.y, limit))
                        scope.launch { pull.animateTo(target, AirTrackSpring) }
                    }
                    release = scope.launch {
                        launch { pull.animateTo(Offset.Zero, AirPullSpring) }
                        // A tap lets go before the swell has risen: it rises all the way first, then springs back.
                        snapshotFlow { lift.value >= AirPowerLiftSnap || !lift.isRunning }.first { it }
                        lift.animateTo(0f, AirPressSpring)
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = action,
            ) {
                // A toggle in flight takes no second one (HomeActivity.toggle); the press still answers the finger.
                if (busy) return@clickable
                haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            },
    ) {
        Box(
            Modifier.matchParentSize().graphicsLayer {
                val stretch = pull.value
                val scale = (0.90f + 0.10f * morph.value) * (1f + AirPowerGrowth * lift.value)
                scaleX = scale * (1f + abs(stretch.x) / size.width * AirPowerPullStretch)
                scaleY = scale * (1f + abs(stretch.y) / size.height * AirPowerPullStretch)
                translationX = stretch.x
                translationY = stretch.y
            },
            contentAlignment = Alignment.Center,
        ) {
            // A gradient for the shadow: blurred paint is software-only before Android 9, and the cookie is round
            // enough that a circle under it reads as its own. A Gaussian edge in many stops, dithered: four linear
            // stops showed kinks and bands.
            Box(
                Modifier.matchParentSize().drawWithCache {
                    val baseR = (size.minDimension / 2f) / (1f + AirPowerMaxDepth)
                    val center = size.center + Offset(0f, 6.dp.toPx())
                    val sigma = 5.dp.toPx()
                    val reach = baseR + 3f * sigma
                    val stops = AirShadowStops
                    val positions = FloatArray(stops) { (baseR - 3f * sigma + 6f * sigma * it / (stops - 1)) / reach }
                    val colors = IntArray(stops) { index ->
                        // The logistic approximation of the normal CDF across the circle's edge.
                        val x = (positions[index] * reach - baseR) / sigma
                        Color.Black.copy(alpha = shadowAlpha / (1f + exp(1.702f * x))).toArgb()
                    }
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        isDither = true
                        shader = android.graphics.RadialGradient(
                            center.x, center.y, reach,
                            intArrayOf(colors[0]) + colors, floatArrayOf(0f) + positions,
                            android.graphics.Shader.TileMode.CLAMP,
                        )
                    }
                    onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawCircle(center.x, center.y, reach, paint) } }
                },
            )
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer { rotationZ = drift.value + turn.value * 360f / AirPowerLobes }
                    .drawWithCache {
                        val baseR = (size.minDimension / 2f) / (1f + AirPowerMaxDepth)
                        val lobeDepth = (AirPowerDepth * morph.value).coerceAtLeast(0f)
                        val outline = if (lobeDepth == 0f) null else connectionOutline(size.center, baseR) { point ->
                            1f + lobeDepth * ConnectionCookieCosines[point]
                        }
                        onDrawBehind {
                            if (outline == null) drawCircle(fill, baseR)
                            else drawPath(outline, fill)
                        }
                    },
            )
            // Play folds into Stop while turning a quarter.
            Box(Modifier.size(30.dp).drawWithCache {
                val unit = size.minDimension / 30f
                val shift = 2.dp.toPx()
                val fold = morph.value.coerceIn(0f, 1f)
                fun at(playX: Float, playY: Float, stopX: Float, stopY: Float) = Offset(
                    lerp(playX * unit + shift, stopX * unit, fold),
                    lerp(playY * unit, stopY * unit, fold),
                )
                val glyph = Path().apply {
                    val corners = if (fold == 0f) {
                        listOf(at(3f, 1f, 3f, 3f), at(28f, 15f, 27f, 3f), at(3f, 29f, 3f, 27f))
                    } else {
                        listOf(at(3f, 1f, 3f, 3f), at(28f, 15f, 27f, 3f), at(28f, 15f, 27f, 27f), at(3f, 29f, 3f, 27f))
                    }
                    corners.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                    close()
                }
                val paint = Paint().apply {
                    color = ink
                    pathEffect = PathEffect.cornerPathEffect(lerp(7f, 6f, fold).dp.toPx())
                }
                onDrawBehind {
                    rotate(90f * turn.value) { drawIntoCanvas { it.drawPath(glyph, paint) } }
                }
            })
        }
    }
}

/** FlClash's rubber band: the pull slows as it grows and never passes [limit]. */
private fun rubberBand(overshoot: Float, limit: Float): Float =
    limit * (1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)) * sign(overshoot)

/**
 * The connected cookie's slow drift. It ticks only while Home is on screen, the tunnel is up and system animations
 * are on; it eases out when that ends and then waits without frames. In the background Compose's frame clock pauses.
 */
@Composable
private fun airPowerRotation(spinning: Boolean, shown: Boolean): State<Float> {
    val targetSpeed by rememberUpdatedState(if (spinning) AirPowerDriftSpeed else 0f)
    val visible by rememberUpdatedState(shown)
    val rotationAngle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val context = coroutineContext
        var currentSpeed = 0f
        snapshotFlow { visible && context.motionScale > 0f }.collectLatest { canRotate ->
            if (!canRotate) return@collectLatest
            var last = 0L
            while (isActive) {
                if (targetSpeed == 0f && currentSpeed < 0.1f) {
                    currentSpeed = 0f
                    snapshotFlow { targetSpeed > 0f }.first { it }
                    last = 0L
                }
                withFrameNanos { now ->
                    val durationScale = context.motionScale
                    if (last != 0L && durationScale > 0f) {
                        val elapsed = ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                        val dt = (elapsed / durationScale).coerceAtMost(0.05f)
                        val target = targetSpeed
                        val damping = if (target > currentSpeed) 1.5f else 2.8f
                        currentSpeed += (target - currentSpeed) * (1f - exp(-dt * damping))
                        rotationAngle.floatValue = (rotationAngle.floatValue + currentSpeed * dt) % 360f
                    }
                    last = now
                }
            }
        }
    }
    return rotationAngle
}

@Composable
private fun AirConnectionWave(
    connection: AirConnection,
    on: Boolean,
    shown: Boolean,
    modifier: Modifier,
) {
    val scale = animateFloatAsState(connection.waveScale, AirConnectionWaveSpring, label = "Wave scale")
    val opacity = animateFloatAsState(connection.waveAlpha, AirConnectionWaveSpring, label = "Wave opacity")
    val angle = connectionRotation(48_000.takeIf { shown })
    // A tap turns the wave with the button (D-623 amendment); the turns add up, so a quick re-tap reverses mid-way.
    val turn = remember { Animatable(0f) }
    val lastOn = remember { booleanArrayOf(on) }
    LaunchedEffect(on) {
        if (lastOn[0] == on) return@LaunchedEffect
        lastOn[0] = on
        turn.animateTo(turn.targetValue + if (on) 360f / 7 else -360f / 7, AirWaveTurnSpec)
    }
    // The page's own color on the card, so it follows the palette as the page does (the owner, 30.11: the sample's
    // strength was too much). Opaque at the wave's opacity: it lies on the card alone.
    val color = MaterialTheme.colorScheme.background

    Box(modifier.drawWithCache {
        // Use the button's rounded layout pixels as the origin for the wave offsets.
        val halfButton = AirPowerSize.roundToPx() / 2f
        val end = AirHomeControlInset.roundToPx() + halfButton
        val buttonX = if (layoutDirection == LayoutDirection.Ltr) size.width - end else end
        val center = Offset(
            buttonX + 6.dp.toPx(),
            AirConnectionTopInset.roundToPx() + halfButton - 10.dp.toPx(),
        )
        val wave = connectionOutline(center, 268.dp.toPx() / 2f * scale.value) { ConnectionWave[it] }
        onDrawBehind {
            rotate(angle.value + turn.value, pivot = center) {
                drawPath(wave, color, alpha = opacity.value.coerceIn(0f, 1f))
            }
        }
    })
}

@Composable
internal fun connectionRotation(periodMillis: Int?): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(periodMillis) {
        if (periodMillis == null) return@LaunchedEffect
        val context = coroutineContext
        snapshotFlow { context.motionScale }.collectLatest { durationScale ->
            if (durationScale <= 0f) return@collectLatest
            val start = angle.floatValue
            val time = MotionTime(previous = withFrameNanos { it })
            val period = periodMillis * 1_000_000L
            while (isActive) {
                val elapsed = time.advance(withFrameNanos { it }, durationScale)
                angle.floatValue = (start + 360f * (elapsed % period) / period) % 360f
            }
        }
    }
    return angle
}

private const val ConnectionOutlinePoints = 96
private val ConnectionAngles = DoubleArray(ConnectionOutlinePoints) { 2 * PI * it / ConnectionOutlinePoints }
private val ConnectionDirections = Array(ConnectionOutlinePoints) { index ->
    val angle = ConnectionAngles[index]
    Offset(cos(angle).toFloat(), sin(angle).toFloat())
}
private val ConnectionCookieCosines = FloatArray(ConnectionOutlinePoints) { cos(7 * ConnectionAngles[it]).toFloat() }
private val ConnectionWave = connectionRadii(7, 0.08f)

private fun connectionRadii(lobes: Int, depth: Float) = FloatArray(ConnectionOutlinePoints) { index ->
    (1f + depth * cos(lobes * ConnectionAngles[index]).toFloat()) / (1f + depth)
}

private inline fun connectionOutline(center: Offset, radius: Float, relativeRadius: (Int) -> Float) = Path().apply {
    ConnectionDirections.forEachIndexed { index, direction ->
        val point = center + direction * (radius * relativeRadius(index))
        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}

/** Круг волны. Круг выражен скруглённым прямоугольником — такой контур видеочип режет сам. */
private class WaveShape(private val center: Offset, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(center, radius), CornerRadius(radius)))
}

/** Одна копия карточки — целиком в одном состоянии. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroFace(
    running: Boolean,
    state: HomeState,
    metrics: () -> HomeMetrics,
    press: MutableInteractionSource,
    buttonScale: () -> Float,
    /** On glass: the button's swell under a finger, one for both copies. */
    buttonPress: GlassPress? = null,
    buttonAlpha: () -> Float = { 1f },
    nodeRowAlpha: () -> Float = { 1f },
    onToggle: () -> Unit,
    onNode: () -> Unit,
    compact: Boolean,
    tight: Boolean,
    onButtonPlaced: (LayoutCoordinates) -> Unit,
    /** Где стоит плашка узла: из неё раскрывается быстрая смена (D-116). */
    onNodePlaced: (LayoutCoordinates) -> Unit,
    /** Куда пульт возвращается после быстрой смены — только у нижнего, осевшего состояния. */
    nodeFocus: Modifier = Modifier,
    /** Прозрачность надписей, которые у двух состояний разные. Читается при отрисовке. */
    textAlpha: () -> Float,
    isGlass: Boolean = false,
    /** The state whose ink the remote's ring takes below Android 10, see [ringInk]: this copy's, or the one the wave brings. */
    ringState: Boolean = running,
    /**
     * The glass card's tint in this copy's state. The button and the node row lay it under their own: they show
     * Home's backdrop, not the card, and without it they read as holes through the card to the backdrop.
     */
    cardTint: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    val solidFill = heroFill(scheme, air, running)
    val fill = if (isGlass) Color.Transparent else solidFill
    // On glass the card does not turn over when connected: its letters keep the surface's colour.
    val ink = if (air == null && running && !isGlass) scheme.onPrimaryContainer else scheme.onSurface
    val ringInk = if (air == null && ringState && !isGlass) scheme.onPrimaryContainer else scheme.onSurface
    val padY = if (tight) 12.dp else if (compact) 16.dp else 22.dp
    val panelInset = if (tight) 12.dp else AirHomeControlInset
    val side = if (air != null) panelInset else 20.dp

    CompositionLocalProvider(LocalContentColor provides ink) {
        Column(
            modifier = modifier.fillMaxWidth()
                // The card turns over when connected: below Android 10 the ring inside it takes the card's ink.
                .then(if (LocalTv.current) Modifier.ringInk(ringInk) else Modifier)
                .background(fill)
                .padding(start = side, end = side, top = padY, bottom = if (air != null) panelInset else padY),
            verticalArrangement = Arrangement.spacedBy(if (tight) 8.dp else if (compact) 12.dp else 16.dp),
        ) {
            val status: @Composable (Modifier) -> Unit = { titleModifier ->
                Column(titleModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val title = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    val titleText = when {
                        air != null && running && state.mobile -> R.string.mobile
                        running -> R.string.hero_protected
                        else -> R.string.hero_off
                    }

                    // Reserve the same title line in both copies of the wave, throughout the transition.
                    Reserved({
                        (if (air != null) AIR_HERO_TITLES else HERO_TITLES).forEach { FitLabel(stringResource(it), title) }
                    }) {
                        FitLabel(text = stringResource(titleText), style = title)
                    }

                    if (air == null) {
                        val hintStyle = MaterialTheme.typography.bodyMedium
                        val hint = when {
                            state.busy && running -> R.string.hero_disconnecting
                            state.busy -> R.string.hero_connecting
                            running && state.mobile -> R.string.mobile
                            running -> R.string.hero_protected_hint
                            else -> R.string.hero_off_hint
                        }

                        Reserved({ HERO_HINTS.forEach { Text(stringResource(it), style = hintStyle) } }) {
                            key(running) {
                                AnimatedContent(
                                    targetState = hint,
                                    transitionSpec = {
                                        fadeIn(tween(HINT_IN_MS, delayMillis = HINT_OUT_MS)) togetherWith
                                            fadeOut(tween(HINT_OUT_MS))
                                    },
                                    label = "hint",
                                ) {
                                    Text(text = stringResource(it), style = hintStyle, color = ink.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }
            val clock: @Composable () -> Unit = {
                // Centred on the title's line, a little below its middle where the letters are: at its top it stood
                // 5 dp above them (the owner, 23.11: «высоко задран»).
                val titleLine = MaterialTheme.typography.headlineSmall
                val density = LocalDensity.current
                Box(
                    Modifier.height(with(density) { titleLine.lineHeight.toDp() })
                        .offset(y = with(density) { (titleLine.fontSize * 0.08f).toDp() }),
                    contentAlignment = Alignment.Center,
                ) {
                    UptimePill(running, metrics, isGlass = isGlass)
                }
            }
            val header = Modifier.graphicsLayer { alpha = textAlpha() }
            if (air != null) {
                Row(
                    modifier = header.fillMaxWidth().padding(horizontal = 20.dp - side),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    status(Modifier.weight(1f))
                    clock()
                }
            } else {
                FlowRow(
                    modifier = header,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2,
                ) {
                    status(Modifier.weight(1f).widthIn(min = 160.dp))
                    clock()
                }
            }

            PowerButton(
                running = running,
                busy = state.busy,
                press = press,
                scale = buttonScale,
                glassPress = buttonPress,
                buttonAlpha = buttonAlpha,
                onToggle = onToggle,
                compact = compact,
                tight = tight,
                isGlass = isGlass,
                cardTint = cardTint,
                modifier = Modifier.align(Alignment.CenterHorizontally)
                    .onGloballyPositioned(onButtonPlaced),
            )

            if (state.groups.isNotEmpty() || state.profile != null) {
                NodeRow(
                    state = state,
                    onClick = onNode,
                    modifier = Modifier
                        .then(if (isGlass) Modifier.graphicsLayer { alpha = nodeRowAlpha() } else Modifier)
                        .onGloballyPositioned(onNodePlaced)
                        .then(nodeFocus),
                    glass = isGlass,
                    cardTint = cardTint,
                )
            }
        }
    }
}

private fun heroFill(scheme: ColorScheme, air: AirPalette?, running: Boolean): Color =
    when {
        air != null -> scheme.surfaceContainer
        running -> scheme.primaryContainer
        else -> scheme.surface
    }

private val HERO_TITLES = listOf(R.string.hero_protected, R.string.hero_off)
private val AIR_HERO_TITLES = HERO_TITLES + R.string.mobile
private val AirHomeControlInset = 14.dp
private val HERO_HINTS = listOf(
    R.string.hero_protected_hint, R.string.hero_off_hint, R.string.hero_connecting, R.string.hero_disconnecting,
    R.string.mobile,
)

/** [content] in the room of the biggest of [variants], which are measured but neither drawn nor read out (D-389). */
@Composable
private fun Reserved(
    variants: @Composable () -> Unit,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    Box(contentAlignment = contentAlignment) {
        Box(Modifier.drawWithContent {}.clearAndSetSemantics {}) { variants() }
        content()
    }
}

/** Радиус, при котором круг из точки накрывает всю карточку. */
internal fun Size.farthestFrom(point: Offset): Float = maxOf(
    hypot(point.x, point.y),
    hypot(width - point.x, point.y),
    hypot(point.x, height - point.y),
    hypot(width - point.x, height - point.y),
)

/** Сколько туннель работает. Прочерк, пока не работает, — плашка не пропадает. */
@Composable
private fun UptimePill(running: Boolean, metrics: () -> HomeMetrics, isGlass: Boolean = false) {
    val air = LocalAirPalette.current
    val ink = when {
        air == null -> LocalContentColor.current.copy(alpha = if (running) 1f else 0.7f)
        running -> air.scheme.onSurface
        else -> air.scheme.onSurfaceVariant
    }
    val hiFactor = if (isGlass) (LocalGlassStyle.current.highlight / 60f).coerceIn(0f, 1.8f) else 1f
    // Over a picture: a glass pill as the subscription's «Обновить» (the owner, 23.11).
    val backdrop = if (isGlass) LocalGlassBackdrop.current else null
    Row(
        // Своим слоем: часы тикают каждую секунду и не должны тянуть за собой карточку.
        modifier = Modifier.graphicsLayer()
            .then(
                when {
                    backdrop != null -> Modifier.glass(backdrop, GlassMaterial.Control, CircleShape)
                    isGlass -> Modifier.background(LocalContentColor.current.copy(alpha = 0.08f), CircleShape)
                        .border(1.dp, LocalContentColor.current.copy(alpha = 0.30f * hiFactor), CircleShape)
                    air != null -> Modifier.background(air.scheme.surfaceContainerHigh, CircleShape)
                    else -> Modifier.border(1.dp, LocalContentColor.current.copy(alpha = 0.22f), CircleShape)
                },
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(6.dp)
                .clip(CircleShape)
                .background(if (running && air != null) air.positive else LocalContentColor.current.copy(alpha = if (running) 1f else 0.4f)),
        )

        // Туннель остановился, и счётчик уже обнулён, а волна до плашки ещё не дошла:
        // держим последнее значение, пока его не накроет новое состояние.
        val last = remember { longArrayOf(0L) }
        val uptime = metrics().uptimeMs.also { if (it > 0) last[0] = it }

        // Выключенный туннель прошлое время не держит: иначе следующее подключение первую
        // секунду показывало бы время прошлого сеанса.
        if (!running) last[0] = 0

        // Цифры одной ширины: пропорциональные каждую секунду чуть двигали строку.
        val style = (if (air != null) AirMetric else MaterialTheme.typography.labelMedium).copy(fontFeatureSettings = "tnum")
        val locale = LocalConfiguration.current.locales[0]

        // One width in both states: the dashes are narrower than the digits, and the title beside the pill
        // got a different width to wrap in (D-389).
        Reserved(
            { listOf(NO_UPTIME, formatUptime(0, locale)).forEach { Text(it, style = style, maxLines = 1) } },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                // Включённый туннель сразу показывает нули, а не прочерк: под волной и над ней
                // иначе стояли бы разные строки, и первая секунда перещёлкивала бы плашку.
                text = if (running) formatUptime(if (uptime > 0) uptime else last[0], locale) else NO_UPTIME,
                style = style,
                color = ink,
                maxLines = 1,
            )
        }
    }
}

/**
 * Кнопка питания (D-93). Нажатие — пружина: кнопка проседает под пальцем и мягко
 * возвращается. Ожидание ответа службы — тонкое кольцо вокруг кнопки; появляется, только
 * если служба думает дольше [RING_DELAY_MS], чтобы на быстром ответе ничего не мигало.
 * Прежняя кнопка на время ожидания просто тускнела, и было непонятно, идёт ли работа.
 */
@Composable
private fun PowerButton(
    running: Boolean,
    busy: Boolean,
    press: MutableInteractionSource,
    /** The button's size, one for both copies: see [pressScale]. */
    scale: () -> Float,
    /** On glass: it swells and sways under a finger as the cards do, see [glassPressSwell]. */
    glassPress: GlassPress? = null,
    buttonAlpha: () -> Float = { 1f },
    onToggle: () -> Unit,
    compact: Boolean,
    tight: Boolean,
    isGlass: Boolean = false,
    /** On glass: the card's tint, laid under the button's own, see [HeroFace]. */
    cardTint: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tv = LocalTv.current

    val face = LocalContentColor.current
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    val satin = if (air != null && running) remember(air.graphite) {
        Brush.verticalGradient(listOf(lerp(air.graphite, Color.White, 0.06f), air.graphite))
    } else null
    val buttonInk = when {
        isGlass -> face
        air == null -> heroFill(scheme, air, running)
        running -> air.tone(if (LocalThemeDark.current) Color(0xFF252525) else Color(0xFFF2F2F2))
        else -> air.graphite
    }

    // A TV keeps the full-size button with the compact card around it: it is what the remote is there for. Under an
    // announcement it takes the small one, so the subscription card stays on screen.
    val small = air != null || (compact && (!tv || tight))
    val diameter = if (small) 96.dp else 112.dp

    // The glass style: a disc of the card's glass with a shade of the card's letters over it, the icon in the letters'
    // colour; Air fills the circle with the letters' colour and draws the icon in the card's.
    val backdrop = LocalGlassBackdrop.current

    Box(modifier.size(diameter + 20.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = busy,
            enter = fadeIn(tween(200, delayMillis = RING_DELAY_MS)),
            exit = fadeOut(tween(150)),
        ) {
            // Вращение живёт, только пока кольцо на экране: в покое ничего не крутится (D-91).
            val turn by rememberInfiniteTransition(label = "ring").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
                label = "turn",
            )

            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = turn }) {
                val stroke = 2.5.dp.toPx()

                drawArc(
                    color = face.copy(alpha = 0.5f),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }

        Box(
            modifier = Modifier.size(diameter)
                .glassPressSwell(glassPress)
                .graphicsLayer {
                    scaleX = scale()
                    scaleY = scale()
                    alpha = buttonAlpha()
                }
                .clip(CircleShape)
                .then(
                    if (isGlass) {
                        Modifier.liquidGlass(
                            backdrop = backdrop,
                            base = Color.Transparent,
                            tint = face.copy(alpha = GLASS_BUTTON_SHADE).compositeOver(cardTint),
                            shape = CircleShape,
                            blurBoost = INNER_BLUR + POWER_BLUR_BOOST,
                            clipped = true,
                        )
                    } else if (satin != null) Modifier.background(satin)
                    else Modifier.background(air?.powerIdle ?: face),
                )
                // Пульт входит на главную сразу на кнопку питания (этап 6).
                .tabEntry()
                .clickable(
                    interactionSource = press,
                    // On glass no grey ripple inside: it swells, as the cards do (the owner, 22.11).
                    indication = if (isGlass) null else ripple(color = buttonInk),
                    // С пульта на время подключения кнопка держит фокус (D-158).
                    enabled = keepFocus(!busy),
                    role = Role.Button,
                    onClickLabel = stringResource(if (running) R.string.ducker_disconnect else R.string.ducker_connect),
                    onClick = {
                        if (busy) return@clickable

                        // On glass it swells instead, see [glassPress].
                        if (!tv && !isGlass) scope.launch {
                            press.emit(Dip.Start)
                            delay(DIP_MS)
                            press.emit(Dip.End)
                        }

                        // Отклик рукой: подключение — главное действие приложения. Системные
                        // типы сами уважают выключенную в настройках вибрацию.
                        haptic.performHapticFeedback(
                            if (running) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                        )

                        onToggle()
                    },
                )
                .glassPressOwnTouch(glassPress),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Symbols.PowerSettingsNew,
                // Без названия TalkBack читал кнопку питания просто «кнопкой».
                contentDescription = stringResource(if (running) R.string.ducker_disconnect else R.string.ducker_connect),
                modifier = Modifier.size(if (small) 44.dp else 48.dp),
                tint = buttonInk,
            )
        }
    }
}

/** The power button's size: dipping while pressed, lifted under the remote's focus; springs between them. */
@Composable
private fun pressScale(press: MutableInteractionSource, dips: Boolean = true, pressedScale: Float = 0.92f): State<Float> {
    val pressed by press.collectIsPressedAsState()
    // A tap ends before a touch screen shows the press, so on a phone the button did not move; a remote's OK holds
    // it for a moment, and on a TV it dips and springs back. A tap now dips it as long ([Dip], from [PowerButton]).
    val dipping by produceState(false, press) {
        press.interactions.collect { if (it is Dip) value = it == Dip.Start }
    }
    // Пульт (D-161): в фокусе кнопка чуть вырастает — белую кнопку на тёмной карточке одной
    // рамкой с дивана не отличить. Источник нажатий общий у обеих копий, под волной и над ней.
    val lifted = LocalTv.current && press.collectIsFocusedAsState().value

    return animateFloatAsState(
        targetValue = if (dips && (pressed || dipping)) pressedScale else if (lifted) TV_LIFT else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
}

/** A tap's dip of the power button on a phone, see [PowerButton]. */
private sealed interface Dip : Interaction {
    data object Start : Dip
    data object End : Dip
}

private const val DIP_MS = 120L

/** Плавный переход 0→1 на участке [from, to] хода волны. */
internal fun fade(progress: Float, from: Float, to: Float): Float {
    val t = ((progress - from) / (to - from)).coerceIn(0f, 1f)

    return t * t * (3f - 2f * t)
}

/** Волна: быстрый выход из кнопки и долгое мягкое торможение к краям карточки. */
private val WaveEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
/** Насколько кнопка питания вырастает под фокусом пульта. */
private const val TV_LIFT = 1.07f
/** Скругление плашки узла (`shapes.medium`) — рамке пульта. */
private val NODE_ROW_CORNER = 18.dp
/** «Подписка кончается»: меньше трёх дней (D-119). */
internal const val DAY_MS = 24 * 60 * 60 * 1000L
private const val SOON_MS = 3 * DAY_MS

/** Быстрая смена узла раскрывается и сворачивается (D-116). */
private const val PICKER_OPEN_MS = 380
private const val PICKER_CLOSE_MS = 300
private const val PICKER_PREWARM_MS = 1200L
private const val PICKER_REFRESH_MS = 450L

/** Смена названия узла в плашке: старое гаснет, потом проявляется новое (D-116). */
private const val NODE_OUT_MS = 120
private const val NODE_IN_MS = 220

private const val WAVE_MS = 650

/** The room around «Возможности»'s 40 dp pill to its 48 dp touch target, above and below. */
private val FEATURES_TOUCH_ROOM = 4.dp

/** Кольцо обводки главной карточки — как обводка остальных карточек. */
private val HERO_RING = 1.dp

/** Скругление внутри кольца — на его ширину меньше, чем у карточки (`shapes.large`, 24dp). */
private val HeroInner = RoundedCornerShape(AirCardCorner)
private val LegacyHeroInner = RoundedCornerShape(24.dp - HERO_RING)

/** Смена приветствия на главную и обратно (D-98). */
private const val ONBOARDING_MS = 360

/** До какой доли волны гаснут старые надписи и с какой проявляются новые. */
private const val TEXT_OUT = 0.3f
private const val TEXT_IN = 0.45f
/** До какой доли волны кнопка перетекает в новый цвет. */
private const val BUTTON_FADE = 0.15f
/** The same on glass, where the button is see-through and both copies show: slower, or the change read as a flash. */
private const val GLASS_BUTTON_FADE = 0.28f
/** How much of the card's letters' colour shades the glass power button, so it stands out of the card. */
private const val GLASS_BUTTON_SHADE = 0.14f
/** Connected on glass: how long the card's stronger bend and rim come in ([HeroWave.ON_BEND], [HeroWave.ON_RIM]). */
private const val GLASS_ON_MS = 900
private const val HINT_OUT_MS = 90
private const val HINT_IN_MS = 150
private const val RING_DELAY_MS = 150

/**
 * Строка с текущим узлом внутри главной карточки. [glass] — the glass style's pill: Air's plate over the card's
 * [cardTint], see [HeroFace].
 */
@Composable
private fun NodeRow(
    state: HomeState,
    onClick: () -> Unit,
    modifier: Modifier,
    glass: Boolean = false,
    cardTint: Color = Color.Transparent,
) {
    val group = state.groups.firstOrNull()
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme

    // "Нет ответа" under the button is this screen's own verdict — two checks of the connection
    // in a row that failed, the same that brings the "нет связи" card. A check of the list that
    // one node did not answer does not put it here: the server may well be working (D-282).
    val delay = if (state.linkOk == false) DelayStore.NO_ANSWER else group?.delay ?: 0
    // The pane glass: it swells under a finger as Update and Support do (the owner, 18.11).
    val press = if (glass) rememberGlassPress() else null

    Row(
        modifier = modifier.fillMaxWidth()
            .glassPress(press, own = true)
            .clip(if (glass || air != null) CircleShape else MaterialTheme.shapes.medium)
            .then(
                when {
                    glass -> Modifier.glass(LocalGlassBackdrop.current, GlassMaterial.Control, CircleShape, press = press)
                    air != null -> Modifier.background(scheme.surfaceContainerHigh)
                    else -> Modifier.background(LocalContentColor.current.copy(alpha = PLATE_ALPHA))
                },
            )
            .then(if (LocalTv.current) Modifier.ringCorner(NODE_ROW_CORNER) else Modifier)
            .then(
                if (press != null) Modifier.clickable(interactionSource = null, indication = null, onClick = onClick)
                else if (air != null) Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
                else Modifier.clickable(onClick = onClick)
            )
            .padding(start = if (glass) 16.dp else 14.dp, end = if (glass) 12.dp else 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Сменился узел — старое название гаснет, новое проявляется (D-116): скачком
        // подмена бросалась в глаза. Свежая задержка того же узла — без анимации.
        AnimatedContent(
            targetState = group?.now.orEmpty() to delay,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                fadeIn(tween(NODE_IN_MS, delayMillis = NODE_OUT_MS)) togetherWith fadeOut(tween(NODE_OUT_MS))
            },
            contentKey = { it.first },
            label = "node",
        ) { (name, shownDelay) ->
            // The delay is measured first in a row: under the largest font on a narrow phone «нет ответа» took the
            // row and left the node «G…». It gets at most this share and shrinks within it; the name keeps the rest.
            BoxWithConstraints {
                val delayRoom = maxWidth * DELAY_SHARE

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Имя узла приходит от провайдера уже с флагом страны — своего значка здесь
                    // не нужно, а название группы ничего не сообщает.
                    Text(
                        text = name.asName().ifEmpty { stringResource(R.string.proxies_tab) },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge.named(),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Значение приходит из общего хранилища замеров (D-72): «нет ответа» тут
                    // означает, что замер был и не удался, а не что его ещё не делали.
                    FitLabel(
                        text = when {
                            shownDelay >= DelayStore.SLOW -> stringResource(R.string.delay_slow, shownDelay / 1000)
                            shownDelay > 0 -> stringResource(R.string.delay_ms, shownDelay)
                            shownDelay == DelayStore.NO_ANSWER -> stringResource(R.string.delay_failed)
                            else -> stringResource(R.string.value_unknown)
                        },
                        style = if (air != null) AirMetric else MaterialTheme.typography.labelLarge,
                        modifier = Modifier.widthIn(max = delayRoom),
                        color = when {
                            shownDelay == DelayStore.NO_ANSWER -> if (air != null) scheme.error else failureOn(LocalContentColor.current)
                            air != null -> scheme.onSurfaceVariant
                            else -> LocalContentColor.current.copy(alpha = 0.7f)
                        },
                    )
                }
            }
        }

        Icon(
            imageVector = Symbols.KeyboardArrowRight,
            contentDescription = null,
            tint = if (air != null) scheme.onSurfaceVariant else LocalContentColor.current.copy(alpha = 0.7f),
        )
    }
}

/** The node row's most for its delay: the name keeps the rest. */
private const val DELAY_SHARE = 0.45f

/** The uptime pill while the tunnel is off. */
private const val NO_UPTIME = "--:--:--"

/**
 * Часы работы туннеля: `02:41:18`. In the app's language, not the process's default: after a change of language in
 * the app the default kept the old one, and Russian showed Persian digits.
 */
private fun formatUptime(ms: Long, locale: Locale): String {
    val total = ms / 1000
    return "%02d:%02d:%02d".format(locale, total / 3600, (total % 3600) / 60, total % 60)
}

/** Карточка про работу в фоне на главной (D-109). */
sealed interface BackgroundNotice {
    /** Android может усыплять ducker: разрешить или отложить на неделю. */
    class Restricted(val onAllow: () -> Unit, val onLater: () -> Unit) : BackgroundNotice

    /** Android разрешил, но оболочка телефона закрывает приложения сама (D-107). */
    class Shell(val vendor: Vendor, val onSetUp: () -> Unit) : BackgroundNotice
}

/**
 * Cards about the app's own version: “just updated” and “a new one is out”. The second one
 * follows the download when the sheet is closed.
 */
@Composable
private fun AppUpdateCards(
    update: String?,
    progress: Int?,
    installing: Boolean,
    onUpdate: () -> Unit,
    onLater: (() -> Unit)?,
    updated: String?,
    onWhatsNew: (() -> Unit)?,
    onUpdatedSeen: () -> Unit,
) {
    if (LocalAirPalette.current != null) {
        // On Air «Закрыть» and «Позже» are the card's ✕ (the owner, 29.11).
        if (updated != null) {
            DuckerAlertCard(
                AlertSeverity.Info, stringResource(R.string.app_update_done_title, updated), null,
                primary = onWhatsNew?.let { AlertAction(stringResource(R.string.app_update_whats_new), onClick = it) },
                onDismiss = onUpdatedSeen,
            )
        }
        if (update != null) {
            val idle = !installing && progress == null
            DuckerAlertCard(
                AlertSeverity.Info,
                when {
                    installing -> stringResource(R.string.app_update_card_installing, update)
                    progress != null -> stringResource(R.string.app_update_card_downloading, update, progress)
                    else -> stringResource(R.string.app_update_card, update)
                },
                null,
                primary = AlertAction(stringResource(R.string.update), onClick = onUpdate).takeIf { idle },
                onDismiss = onLater?.takeIf { idle },
            )
        }
        return
    }

    // The update closed the app and Android does not let it reopen itself: this is where the
    // person learns that it worked, with or without notifications.
    if (updated != null) {
        val seen = stringResource(R.string.dismiss) to onUpdatedSeen
        val whatsNew = onWhatsNew?.let { stringResource(R.string.app_update_whats_new) to it }

        AppCard(
            stringResource(R.string.app_update_done_title, updated),
            Symbols.CheckCircle,
            action = whatsNew ?: seen,
            secondary = seen.takeIf { whatsNew != null },
        )
    }

    if (update != null) {
        // Nothing to press while it downloads: the installation follows by itself.
        val idle = !installing && progress == null

        AppCard(
            when {
                installing -> stringResource(R.string.app_update_card_installing, update)
                progress != null -> stringResource(R.string.app_update_card_downloading, update, progress)
                else -> stringResource(R.string.app_update_card, update)
            },
            Symbols.SystemUpdate,
            action = (stringResource(R.string.update) to onUpdate).takeIf { idle },
            secondary = onLater?.let { stringResource(R.string.app_update_later) to it }?.takeIf { idle },
        )
    }
}

/**
 * A card about the app's own version: the same card as its neighbours (white on Air, glass on glass), not the grey
 * of [InfoCard]; the icon on the text's line, and the buttons under them across the card, equal halves (the owner, 24.11).
 */
@Composable
private fun AppCard(
    text: String,
    icon: ImageVector,
    action: Pair<String, () -> Unit>?,
    secondary: Pair<String, () -> Unit>? = null,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }

            if (action != null) {
                // The action black, the other one grey beside it (D-326).
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(action.first, action.second, Modifier.weight(1f), selected = true, onCard = true)
                    secondary?.let { (label, onClick) -> Pill(label, onClick, Modifier.weight(1f), onCard = true) }
                }
            }
        }
    }
}

/** The new version Home's header offers after «Позже» on its card. */
internal class HeaderUpdate(val version: String, val onOpen: () -> Unit)

/** The header's update button: a circled arrow with a small status dot. */
@Composable
private fun UpdateHeaderButton(update: HeaderUpdate, nudge: Dp, modifier: Modifier) {
    // Air: the running green of the timer and the badges (the owner, 30.11).
    val dot = LocalAirPalette.current?.positive ?: UPDATE_DOT
    Box(modifier) {
        HeaderButton(
            Symbols.ArrowCircleDown,
            stringResource(R.string.app_update_card, update.version),
            update.onOpen,
            nudge = nudge,
        )
        // Centred on the arrow's ring at its lower right (the ring: radius 10 about the 24 dp icon's centre), over it;
        // drawn in its own colour on Air and on glass.
        Box(
            Modifier.align(Alignment.Center)
                .offset(x = 7.dp + nudge, y = 7.dp)
                .size(7.dp)
                .background(dot, CircleShape),
        )
    }
}

private val UPDATE_DOT = Color(0xFF34C759)

@Composable
private fun AnnouncementCard(text: String) {
    var mounted by remember(text) { mutableStateOf(false) }
    var open by remember(text) { mutableStateOf(false) }
    val more = stringResource(R.string.announcement_read_more)
    val style = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val tv = LocalTv.current

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Measure before drawing so the disclosure never adds a late row and shifts the page.
        val inset = if (tv) 12.dp else 16.dp
        // Air on a phone: the subscription card's 14 dp above, and below 12 dp from the last line's box, which leaves
        // 14 dp from its letters to the edge, as from the card's buttons (the owner, 30.11; 18 dp before).
        val air = LocalAirPalette.current != null && !tv
        val top = if (air) AirHomeControlInset else inset
        val bottom = if (air) AirHomeControlInset - 2.dp else inset
        val iconSize = 24.dp
        val gap = 12.dp
        val textWidth = with(density) { (maxWidth - inset * 2 - iconSize - gap).roundToPx().coerceAtLeast(1) }
        val overflows = measurer.measure(
            text = text, style = style, maxLines = 3, overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = textWidth),
        ).hasVisualOverflow
        // On a TV the card is never taller than three lines: «Подробнее» takes the third, and the subscription card
        // under Home's power card stays on screen.
        val lines = if (tv && overflows) 2 else 3

        val press = rememberGlassPress()
        Card(Modifier.fillMaxWidth(), press = press.takeIf { overflows }) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .then(if (overflows) Modifier.clickable(interactionSource = null, indication = paneIndication(), role = Role.Button, onClickLabel = more) {
                        mounted = true
                        open = true
                    }.glassPressOwnTouch(press) else Modifier)
                    .padding(start = inset, top = top, end = inset, bottom = bottom),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Symbols.Campaign, contentDescription = null, modifier = Modifier.size(iconSize))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text, style = style, maxLines = lines, overflow = TextOverflow.Ellipsis)
                    if (overflows) {
                        Text(more, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (mounted) {
        // On a TV the text scrolls inside its card, which takes no more than the room left on screen, and the remote
        // scrolls it by keys, as the log: the text takes no focus, so the sheet opened on «Готово», scrolled to it, and
        // the start of a long announcement could not be brought back.
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        val keyScroll = remember(scroll, scope) { TvKeyScroll(scroll, scope) }

        DuckerSheet(
            open = open, title = stringResource(R.string.provider_announcement), busy = false,
            onDismiss = { open = false }, onClosed = { mounted = false }, scrollable = !tv,
        ) {
            Card(Modifier.fillMaxWidth().then(if (tv) Modifier.weight(1f, fill = false) else Modifier)) {
                val keys = if (tv) {
                    Modifier
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false

                            val step = scroll.viewportSize / 3f

                            when (event.key) {
                                Key.DirectionUp -> scroll.canScrollBackward.also { if (it) keyScroll.by(-step) }
                                Key.DirectionDown -> scroll.canScrollForward.also { if (it) keyScroll.by(step) }
                                else -> false
                            }
                        }
                        .focusable()
                        .verticalScroll(scroll)
                } else Modifier

                SelectionContainer(keys) {
                    Text(text, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            SheetButton(
                text = stringResource(R.string.done), busyText = stringResource(R.string.done),
                busy = false, enabled = true, onClick = { open = false },
            )
        }
    }
}

@Composable
private fun InfoCard(
    text: String,
    icon: ImageVector = Symbols.Campaign,
    action: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
    severity: AlertSeverity = AlertSeverity.Info,
    /** Air only: the other styles keep their single line of text. */
    title: String? = null,
) {
    if (LocalAirPalette.current != null) {
        // On Air «Не сейчас» is the card's ✕ (the owner, 29.11).
        DuckerAlertCard(
            severity, title, text,
            primary = action?.let { (label, onClick) -> AlertAction(label, onClick = onClick) },
            onDismiss = secondary?.second,
        )
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = text, style = MaterialTheme.typography.bodyMedium)

                // The action black, «Не сейчас» and the like white beside it (D-326).
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    action?.let { (label, onClick) -> Pill(text = label, onClick = onClick, selected = true) }
                    secondary?.let { (label, onClick) -> Pill(text = label, onClick = onClick) }
                }
            }
        }
    }
}

/**
 * Лимит устройств (D-26). Профиль при этом остался прежним, поэтому важно объяснить,
 * почему подключение не работает, и дать оба выхода: написать в поддержку или обновить
 * подписку после отвязки устройства в панели.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimitCard(profile: Profile, onSupport: (String) -> Unit, onRefresh: () -> Unit) {
    if (LocalAirPalette.current != null) {
        val support = providerLink(profile.supportUrl)?.let { AlertAction(stringResource(R.string.support)) { onSupport(it) } }
        val refresh = AlertAction(stringResource(R.string.update), onClick = onRefresh)
        DuckerAlertCard(
            AlertSeverity.Error,
            stringResource(
                when (profile.hwidReason) {
                    "max_devices" -> R.string.limit_max_devices
                    "not_supported" -> R.string.limit_not_supported
                    else -> R.string.limit_unknown
                }
            ),
            profile.announce.ifEmpty { null },
            primary = support ?: refresh,
            secondary = listOfNotNull(refresh.takeIf { support != null }),
        )
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    when (profile.hwidReason) {
                        "max_devices" -> R.string.limit_max_devices
                        "not_supported" -> R.string.limit_not_supported
                        else -> R.string.limit_unknown
                    }
                ),
                fontWeight = FontWeight.SemiBold,
            )

            if (profile.announce.isNotEmpty()) {
                Text(text = profile.announce)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                providerLink(profile.supportUrl)?.let { support ->
                    Pill(text = stringResource(R.string.support), onClick = { onSupport(support) }, selected = true)
                }

                Pill(text = stringResource(R.string.update), onClick = onRefresh)
            }
        }
    }
}

/**
 * VPN остановился не по команде (D-227): что случилось, что с этим делать и кнопка. Раньше была
 * строка на пару секунд, и только про один случай из четырёх.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StopCard(
    failure: Failure,
    profile: Profile,
    onRefresh: () -> Unit,
    onSupport: (String) -> Unit,
    onVpnSettings: () -> Unit,
    onBackground: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val actions = buildList<Pair<String, () -> Unit>> {
        when (failure.kind.fix) {
            // Свой конфиг не обновляется (D-125) — и спросить за него некого.
            Failure.Fix.Retry -> if (!profile.local) {
                add(stringResource(R.string.update) to onRefresh)
                providerLink(profile.supportUrl)?.let { add(stringResource(R.string.support) to { onSupport(it) }) }
            }

            Failure.Fix.VpnSettings -> add(stringResource(R.string.vpn_settings) to onVpnSettings)

            Failure.Fix.Background -> onBackground?.let { add(stringResource(R.string.background_title) to it) }

            else -> Unit
        }
    }

    if (LocalAirPalette.current != null) {
        DuckerAlertCard(
            AlertSeverity.Error,
            stringResource(failure.stopTitle),
            failure.text(LocalContext.current),
            detail = failure.detail.takeIf { it.isNotBlank() }?.let { LogScrubber.scrub(it) },
            primary = actions.firstOrNull()?.let { (label, onClick) -> AlertAction(label, onClick = onClick) },
            secondary = actions.drop(1).map { (label, onClick) -> AlertAction(label, onClick = onClick) },
            onDismiss = onDismiss,
        )
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    // Тот же заголовок, что у уведомления в шторке.
                    text = stringResource(failure.stopTitle),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )

                PaneIconButton(onClick = onDismiss, modifier = Modifier.offset(x = if (glassPanesOn()) -GLASS_BANNER_SHIFT else 0.dp)) {
                    Icon(Symbols.Close, contentDescription = stringResource(R.string.dismiss))
                }
            }

            Text(text = failure.text(LocalContext.current), modifier = Modifier.padding(end = 12.dp))

            // Текст ядра для незнакомой ошибки — мелко и без адресов, как в карточке «нет связи».
            if (failure.detail.isNotBlank()) {
                Text(
                    text = LogScrubber.scrub(failure.detail),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }

            if (actions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.forEachIndexed { index, (label, onClick) ->
                        Pill(text = label, onClick = onClick, selected = index == 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkFailedCard(
    state: HomeState,
    onCheckLink: () -> Unit,
    onOpenProxies: () -> Unit,
    onFastest: (() -> Unit)?,
) {
    if (LocalAirPalette.current != null) {
        val known = nodeFailure(state.linkError)?.let { stringResource(it) }
        DuckerAlertCard(
            AlertSeverity.Error,
            stringResource(R.string.link_failed),
            stringResource(R.string.link_failed_hint),
            // The node's address is scrubbed: this screen goes to support as a screenshot first (invariant 4).
            detail = state.linkError.takeIf { it.isNotEmpty() && known == null }?.let { LogScrubber.scrub(it) },
            primary = onFastest?.let {
                AlertAction(
                    stringResource(if (state.switching) R.string.link_fastest_busy else R.string.link_fastest),
                    enabled = !state.switching, onClick = it,
                )
            },
            secondary = listOf(
                AlertAction(
                    stringResource(if (state.checking) R.string.checking else R.string.link_check),
                    enabled = !state.checking, onClick = onCheckLink,
                ),
                AlertAction(stringResource(R.string.link_other_node), onClick = onOpenProxies),
            ),
        ) {
            val type = MaterialTheme.typography
            if (known != null) {
                Text(known, Modifier.padding(top = 4.dp), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Не ответил ни один узел — менять узел бесполезно, дело в сети.
            if (state.noneAnswered) {
                Text(
                    stringResource(R.string.link_none_answered), Modifier.padding(top = 4.dp),
                    style = type.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        return
    }

    val tv = LocalTv.current
    // A step larger on a TV: beside the column of buttons the text has the room, and it is read from the sofa.
    val type = MaterialTheme.typography
    val body = if (tv) type.bodyMedium else type.bodySmall

    val about: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Symbols.WarningAmber, contentDescription = null,
                modifier = Modifier.size(if (tv) 22.dp else 20.dp))
            Text(stringResource(R.string.link_failed),
                style = if (tv) type.titleMedium else type.titleSmall, fontWeight = FontWeight.SemiBold)
        }

        Text(stringResource(R.string.link_failed_hint), style = body)

        if (state.linkError.isNotEmpty()) {
            // Причину показываем, адрес узла — нет: этот экран первым уходит
            // скриншотом в поддержку. Правило то же, что для выгрузки журнала
            // (инвариант 4), и чистильщик тот же.
            Text(nodeFailure(state.linkError)?.let { stringResource(it) } ?: LogScrubber.scrub(state.linkError),
                style = if (tv) type.bodySmall else type.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Не ответил ни один узел — менять узел бесполезно, дело в сети.
        if (state.noneAnswered) {
            Text(stringResource(R.string.link_none_answered), style = body, fontWeight = FontWeight.SemiBold)
        }
    }

    @Composable
    fun Fastest(modifier: Modifier) {
        if (onFastest != null) {
            Pill(
                text = stringResource(if (state.switching) R.string.link_fastest_busy else R.string.link_fastest),
                onClick = { if (!state.switching) onFastest() },
                modifier = modifier,
                selected = true,
                enabled = keepFocus(!state.switching),
                fit = true,
            )
        }
    }

    @Composable
    fun Check(modifier: Modifier) {
        Pill(
            text = stringResource(if (state.checking) R.string.checking else R.string.link_check),
            onClick = { if (!state.checking) onCheckLink() },
            modifier = modifier,
            enabled = keepFocus(!state.checking),
            fit = true,
        )
    }

    @Composable
    fun Other(modifier: Modifier) {
        Pill(
            text = stringResource(R.string.link_other_node),
            onClick = onOpenProxies,
            modifier = modifier,
            fit = true,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        if (tv) {
            // The TV's screen is short and the card wide: what happened on the left, the ways out on the right,
            // one under another and as wide as the longest of their labels, the busy ones included — a press
            // does not move them. Stacked under the text, the card took a third of the screen.
            val width = labelWeights(
                listOf(
                    stringResource(R.string.link_fastest), stringResource(R.string.link_fastest_busy),
                    stringResource(R.string.link_check), stringResource(R.string.checking),
                    stringResource(R.string.link_other_node),
                ),
                MaterialTheme.typography.labelLarge,
                PILL_EDGE,
            ).max()

            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    about()
                }

                // No gap of their own: a pill's touch margin already parts them, and the card stays lower.
                Column(Modifier.width(with(LocalDensity.current) { width.toDp() })) {
                    Fastest(Modifier.fillMaxWidth())
                    Check(Modifier.fillMaxWidth())
                    Other(Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                about()

                // Главное действие — во всю ширину: рядом с двумя другими кнопками длинная
                // подпись не влезает, а искать узел руками человеку в этот момент некогда.
                Fastest(Modifier.fillMaxWidth().heightIn(min = 44.dp))

                // Обе кнопки делят строку поровну — во всю ширину, как кнопка над ними.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Check(Modifier.weight(1f))
                    Other(Modifier.weight(1f))
                }
            }
        }
    }
}

/** A pill's side padding ([Pill]): its label's width plus this on both sides is the whole pill. */
private val PILL_EDGE = 14.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionCard(
    profile: Profile,
    /** Подписка сейчас обновляется — с главной или с вкладки «Подписки». */
    updating: Boolean,
    /** Последнее обновление кончилось ошибкой. */
    updateFailed: Boolean,
    onRefresh: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // «Сейчас» — заново при каждом возврате на экран и раз в час: главная бывает открыта сутками,
    // и срок оставался вчерашним (аудит 9в.8).
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(System.currentTimeMillis(), profile) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(3_600_000)
            }
        }
    }
    val used = profile.upload + profile.download

    // Подписка кончается — справа красным, сколько осталось, а вторая кнопка — «Продлить».
    val left = when (val end = ending(profile.expire, now, profile.total, used)) {
        Ending.Expired -> stringResource(R.string.subscription_expired)
        is Ending.Days -> pluralStringResource(R.plurals.days_left, end.days, end.days)
        is Ending.Traffic -> stringResource(R.string.traffic_left, formatBytes(end.bytes))
        null -> null
    }

    // Вторая кнопка — только если провайдер прислал ссылку (D-119).
    val renew = firstProviderLink(profile.buyUrl, profile.supportUrl, profile.profileWebPageUrl)
    val support = providerLink(profile.supportUrl)
    val website = providerLink(profile.profileWebPageUrl)
    val link = when {
        left != null && renew != null -> Triple(R.string.renew, Symbols.CreditCard, renew)
        support != null -> Triple(R.string.support, Symbols.SupportAgent, support)
        website != null -> Triple(R.string.provider_site, Symbols.Language, website)
        else -> null
    }

    // The remote comes into the card on «Обновить»: from the node row above, both buttons stand equally far from
    // its middle, and a fraction of a pixel picked one or the other.
    val update = remember { FocusRequester() }
    val air = LocalAirPalette.current

    Card(
        Modifier.fillMaxWidth()
            .then(
                if (LocalTv.current) Modifier.focusProperties { onEnter = { update.requestFocus() } }.focusGroup()
                else Modifier,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                start = AirHomeControlInset,
                top = AirHomeControlInset,
                end = AirHomeControlInset,
                // Air's 40 dp pill sits centered in a 48 dp touch target.
                bottom = if (air != null) AirHomeControlInset - 4.dp else AirHomeControlInset,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // One line on a TV as well: there the date under its own label cost the short screen a row.
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    // No date and a cap: nothing here, as on «Подписки» — the bar under it gives the cap, and
                    // «Безлимит» beside it said the opposite.
                    text = when {
                        profile.expire > 0 -> stringResource(R.string.valid_until, formatDate(profile.expire))
                        profile.total > 0 -> ""
                        else -> stringResource(R.string.traffic_unlimited)
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    // Air: the plan's lead line, a step firmer than the figures under the bar.
                    fontWeight = if (air != null) FontWeight.Medium else FontWeight.Normal,
                )

                if (left != null) {
                    Text(
                        text = left,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.error,
                    )
                }
            }

            // Полоса — во всю ширину карточки: рядом с кнопкой она была короткой
            // и упиралась в «Обновить».
            if (profile.total > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // On glass in the card's ink, as on the subscription's card: the opaque grey track stood out of the glass
                    // (the owner, 18.11). Air as it was.
                    if (LocalGlassBackdrop.current != null) {
                        ThinBar(
                            fraction = (used.toFloat() / profile.total).coerceIn(0f, 1f),
                            color = LocalContentColor.current,
                            trackColor = LocalContentColor.current.copy(alpha = 0.15f),
                        )
                    } else {
                        ThinBar(
                            fraction = (used.toFloat() / profile.total).coerceIn(0f, 1f),
                            color = air?.graphite ?: scheme.primary,
                            // Air: firmer, as on «Подписки» (the owner, 30.11).
                            height = if (air != null) AirBarHeight else 6.dp,
                            wave = LocalTrafficWave.current,
                        )
                    }

                    // Сколько израсходовано — под полосой, а не над ней: сначала видно
                    // саму полосу, потом цифры к ней.
                    Text(
                        text = "${formatBytes(used)} ${stringResource(R.string.ducker_traffic_of, formatBytes(profile.total))}",
                        style = if (air != null) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelMedium,
                        fontWeight = if (air != null) FontWeight.Medium else null,
                        // Air: the proxy tiles' protocol gray, as on «Подписки» (the owner, 30.11).
                        color = air?.proxyTiles(LocalThemeDark.current)?.protocol ?: scheme.onSurfaceVariant,
                    )
                }
            }

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val updateLabels = listOf(
                    stringResource(R.string.update), stringResource(R.string.updating),
                    stringResource(R.string.updated), stringResource(R.string.update_failed_short),
                )
                val linkLabel = link?.let { stringResource(it.first) }
                // Include every update outcome so clicking Update never rearranges the buttons.
                val widths = labelWeights(updateLabels + listOfNotNull(linkLabel), MaterialTheme.typography.labelMedium, 23.dp)
                val half = with(LocalDensity.current) { ((maxWidth - 8.dp) / 2).toPx() }
                val stacked = link != null && widths.any { it > half }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = if (stacked) 1 else 2,
                ) {
                    UpdatePill(updating, updateFailed, onRefresh, Modifier.weight(1f).focusRequester(update))

                    if (link != null) {
                        val (_, icon, url) = link

                        CardPill(onClick = { onOpen(url) }, modifier = Modifier.weight(1f)) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = linkLabel.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(start = 6.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * «Возможности» (stage 15): a small pill, not a card — Home stays the button, the node and the subscription, and the
 * tools wait one tap away.
 */
@Composable
private fun FeaturesPill(onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    // The glass style: it lies on the backdrop as the cards do, so it is a pane of the same glass.
    val backdrop = LocalGlassBackdrop.current
    val press = rememberGlassPress()

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .glassPress(press, own = true)
            .then(
                when {
                    backdrop != null -> Modifier.glass(backdrop, GlassMaterial.Surface, CircleShape, press = press)
                    air != null -> Modifier.duckerSoftShadow(CircleShape)
                    else -> Modifier.airShadow(CircleShape)
                },
            )
            .clip(CircleShape)
            .then(if (backdrop != null) Modifier else Modifier.background(if (air != null) scheme.surfaceContainer else scheme.surface))
            // The pane glass answers a press by swelling and lighting up, as iOS's, not with a ripple.
            .then(
                if (press != null) Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)
            )
            .heightIn(min = 40.dp)
            .padding(start = 14.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Symbols.Widgets, contentDescription = null, modifier = Modifier.size(18.dp), tint = air?.graphite ?: scheme.primary)
        val label = MaterialTheme.typography.labelLarge
        Text(
            stringResource(R.string.features),
            style = if (air != null) label.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium) else label,
            maxLines = 1,
        )
        Icon(Symbols.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
    }
}

/** Подписка кончается (D-119, этап 10). */
internal sealed interface Ending {
    data object Expired : Ending
    data class Days(val days: Int) : Ending
    data class Traffic(val bytes: Long) : Ending
}

/**
 * Кончается ли подписка: срок — меньше трёх дней (дни — с округлением вверх: 2,5 дня — это
 * «осталось 3»), трафик — меньше десятой части. Срок важнее: без него трафик не поможет.
 * `null` — всё спокойно, карточка без предупреждения.
 */
internal fun ending(expire: Long, now: Long, total: Long, used: Long): Ending? {
    val left = expire - now

    return when {
        expire > 0 && left <= 0 -> Ending.Expired
        expire > 0 && left < SOON_MS -> Ending.Days(((left + DAY_MS - 1) / DAY_MS).toInt())
        total > 0 && total - used < total / 10 -> Ending.Traffic((total - used).coerceAtLeast(0))
        else -> null
    }
}

/**
 * «Обновить» с ответом (D-119): раньше после нажатия не было понятно, обновилась подписка
 * или загрузка упала. Пока идёт — кольцо и «Обновляю…», потом на пару секунд «Обновлено»
 * или «Не удалось», и кнопка возвращается.
 */
@Composable
private fun UpdatePill(updating: Boolean, failed: Boolean, onRefresh: () -> Unit, modifier: Modifier) {
    val shown = rememberUpdateShown(updating, failed)

    val active = !updating && shown != UpdateShown.Busy

    CardPill(onClick = { if (active) onRefresh() }, enabled = keepFocus(active), modifier = modifier) {
        UpdateLabel(shown, MaterialTheme.typography.labelMedium, 16.dp)
    }
}

/** Кнопка в карточке подписки: серая пилюля, как была «Обновить». */
@Composable
private fun CardPill(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    // The glass style: the shared frosted button, blurred more than the card so the two do not merge.
    if (LocalGlassBackdrop.current != null) {
        GlassCardButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        return
    }
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    val fill = if (air != null) scheme.surfaceContainerHigh else scheme.surfaceVariant

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = if (air != null) CircleShape else ButtonDefaults.shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = air?.graphite ?: scheme.onSurface,
            disabledContainerColor = fill,
            disabledContentColor = air?.graphite ?: scheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = modifier.heightIn(min = 40.dp),
        content = content,
    )
}
