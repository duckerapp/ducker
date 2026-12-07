package com.github.kr328.clash.ui.components

import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import com.github.kr328.clash.ui.theme.overlay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.unit.IntSize
import com.github.kr328.clash.ui.theme.AirCompactFieldShape
import com.github.kr328.clash.ui.theme.AirFloatingSheetShape
import com.github.kr328.clash.ui.theme.AirSheetShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.derivedStateOf
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.activity.compose.PredictiveBackHandler
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.findViewTreeNavigationEventDispatcherOwner
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.UiComposable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R

/**
 * Панель снизу (D-99, D-100, D-109): общий каркас, поле и кнопка — у добавления и правки
 * подписки и у просьбы о работе в фоне, чтобы все панели выглядели и вели себя одинаково.
 *
 * [open] — показывать ли панель; когда он становится `false`, панель уезжает вниз
 * и только потом зовёт [onClosed]: сразу убрать её из композиции — значит оборвать
 * на полпути и анимацию закрытия.
 *
 * Своя, а не `ModalBottomSheet` Material (D-127): у того затемнение фона не шло за пальцем, а
 * гасло и зажигалось целиком, стоило сдвинуть панель на 56dp, — у этого порога всё мигало, и
 * отпущенная за ним панель захлопывалась. Здесь панель едет за пальцем один в один,
 * затемнение тает вместе с ней; закрывается, если утянута больше чем на треть или смахнута
 * вниз, иначе встаёт на место без пружины; в тупике — ничего, без растяжения.
 *
 * [onAsk] — закрыть значит бросить введённое: «назад», свайп и касание мимо зовут его, а
 * панель остаётся на месте (D-135).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DuckerSheet(
    open: Boolean,
    title: String?,
    busy: Boolean,
    hint: String? = null,
    onAsk: (() -> Unit)? = null,
    /** Куда пульт встаёт при открытии, если не на первое: у необратимого действия — на отказ. */
    start: FocusRequester? = null,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    /** A lazy body manages its own scrolling while the sheet's footer stays visible. */
    scrollable: Boolean = true,
    /** Leave room for a lazy body and a fixed footer in a short window. */
    compact: Boolean = false,
    /** A fixed fraction of the full window; keyboard insets expand it only as far as space allows. */
    heightFraction: Float? = null,
    /** Let a floating sheet wrap its content up to this fraction of the full window. */
    maxHeightFraction: Float? = null,
    titleAction: (@Composable () -> Unit)? = null,
    /**
     * The glass style: the screen under the sheet ([SheetGlass.screen]), which the sheet then shows through itself
     * as a pane of glass, its controls as glass on it. Null (outside the app's scaffold) — a frosted sheet.
     */
    backdrop: GlassBackdrop? = LocalSheetGlass.current?.screen,
    floating: Boolean = false,
    floatingShadow: Boolean = false,
    expandable: Boolean = false,
    centerTitle: Boolean = false,
    titleStyle: TextStyle? = null,
    /**
     * The hint is the title's second line, smaller, beside [titleAction] rather than under its whole height: the
     * floating sheet's 48 dp action pushed it down (a local config's sheet, the owner, 06.12).
     */
    hintBesideAction: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A fullscreen Dialog owns input even when its sheet and scrim draw nothing.
    var windowMounted by remember { mutableStateOf(open) }
    // A sheet first composed closed never showed, so it has nothing to report closed (D-661).
    var everMounted by remember { mutableStateOf(open) }
    val closed by rememberUpdatedState(onClosed)
    if (!open && !windowMounted) {
        if (everMounted) LaunchedEffect(Unit) { closed() }
        return
    }
    if (open && !windowMounted) SideEffect {
        windowMounted = true
        everMounted = true
    }

    // Пока подписка загружается, панель не закрывается ни свайпом, ни «назад», ни касанием
    // мимо: иначе человек не узнает, чем кончилось.
    val working by rememberUpdatedState(busy)
    val shown by rememberUpdatedState(open)
    val dismiss by rememberUpdatedState(onDismiss)
    val ask by rememberUpdatedState(onAsk)
    val tv = LocalTv.current
    val air = LocalAirPalette.current
    val floatingHeightLimit = maxHeightFraction?.takeIf { floating }
    // A capped floating sheet takes the 12 dp insets only when it asks to be compact, as Home's node picker does.
    val compactFloating = floating && (heightFraction != null || (floatingHeightLimit != null && compact))
    val airSheetFill = air?.scheme?.let { if (LocalThemeDark.current) it.surfaceContainerHigh else it.surfaceContainer }
    var glassVisible by remember { mutableStateOf(open) }
    val sheetShape = remember(tv, air != null) {
        when {
            tv -> TvSheetShape
            air != null -> AirSheetShape
            else -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        }
    }

    /** Жест закрытия: занята — нельзя, есть что бросить — спросить, иначе закрыть. Закрылась ли. */
    fun close(): Boolean {
        if (!shown || working) return false

        ask?.let {
            it()

            return false
        }

        dismiss()

        return true
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Окно — во весь экран и без своего: системное затемнение включается разом, а
        // выезд и затемнение здесь свои.
        val tuning = LocalGlassTuning.current
        val sheet = remember { Any() }
        if (tuning != null && glassVisible) {
            DisposableEffect(tuning, sheet) {
                tuning.sheets.add(sheet)
                onDispose { tuning.sheets.remove(sheet) }
            }
        }
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        // Полосы системы — прозрачные, значки — как у приложения: окно диалога заливало их
        // своими цветами, сверху чёрным, снизу белым.
        val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
        // Each set below asks the system to lay the window out anew (up to 5 ms of the main thread as a sheet opened or
        // closed, with this run at every recomposition, F-584): set only what differs. Set once only, the soft input
        // mode was lost after the window's first show, the dialog's own reset.
        SideEffect {
            window?.apply {
                val attrs = attributes
                val match = ViewGroup.LayoutParams.MATCH_PARENT
                if (attrs.width != match || attrs.height != match) setLayout(match, match)
                if (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                if (attrs.flags and WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS == 0) {
                    addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                }
                if (attrs.windowAnimations != 0) setWindowAnimations(0)
                // Floating sheets use Compose Dialog's edge-to-edge IME mode for each API level.
                if (!floating || tv) {
                    // The TV sheet lifts the active field itself (D-377).
                    @Suppress("DEPRECATION")
                    val adjust = if (tv) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    else WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    if (attrs.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST != adjust) setSoftInputMode(adjust)
                }
                @Suppress("DEPRECATION")
                if (statusBarColor != android.graphics.Color.TRANSPARENT) statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                if (navigationBarColor != android.graphics.Color.TRANSPARENT) navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isNavigationBarContrastEnforced) isNavigationBarContrastEnforced = false

                WindowCompat.getInsetsController(this, decorView).apply {
                    if (isAppearanceLightStatusBars != light) isAppearanceLightStatusBars = light
                    if (isAppearanceLightNavigationBars != light) isAppearanceLightNavigationBars = light
                }
            }
        }

        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        val imeFrom = WindowInsets.imeAnimationSource
        val imeTo = WindowInsets.imeAnimationTarget
        val bars = WindowInsets.navigationBars
        val status = WindowInsets.statusBars
        // Высота панели и её сдвиг вниз от раскрытого положения, пиксели. Пока высота не
        // измерена, панель стоит за нижним краем.
        var height by remember { mutableFloatStateOf(0f) }
        var offset by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        var motion by remember { mutableStateOf<Job?>(null) }
        var exitVelocity by remember { mutableStateOf<Float?>(null) }
        val gestureDensity by rememberUpdatedState(LocalDensity.current.density)
        val expansion = remember(floating, expandable) {
            if (floating && expandable) FloatingSheetExpansion() else null
        }
        var expansionMotion by remember { mutableStateOf<Job?>(null) }

        suspend fun animateOffset(to: Float, spec: FiniteAnimationSpec<Float>) {
            val startHeight = height
            animate(offset.coerceAtMost(startHeight), to, animationSpec = spec) { value, _ ->
                // Stay on the same path if the IME changes the height during entry or exit.
                offset = if (floating && startHeight > 0f) value / startHeight * height else value
            }
        }

        fun move(to: Float, spec: FiniteAnimationSpec<Float>) {
            if (!shown) return
            motion?.cancel()
            motion = scope.launch { animateOffset(to, spec) }
        }

        // A leaving sheet follows neither a finger nor a scroll: Compose's scroll to the focused field reaches it as
        // one, and it cancelled the slide-out, leaving the closed sheet on screen with Back unable to close it.
        /**
         * A compact floating sheet's path runs past the bar's strip under it to leave by the screen's edge (D-669): its
         * shown shift is [offset] times this. A finger's move is divided by it, so the sheet follows the finger 1:1.
         */
        fun stretch(): Float =
            if (floating && expansion == null && height > 0f) 1f + with(density) { safeBottom(bars, ime) } / height else 1f

        fun drag(by: Float) {
            if (!shown) return

            motion?.cancel()
            exitVelocity = null
            offset = (offset + by / stretch()).coerceIn(0f, height)
        }

        fun dragExpansion(by: Float): Float {
            if (!shown || expansion == null || by == 0f) return 0f
            expansionMotion?.cancel()
            return expansion.drag(by)
        }

        fun dragSheet(by: Float) {
            if (expansion == null) {
                drag(by)
            } else if (by < 0f) {
                val restore = maxOf(by, -offset)
                if (restore < 0f) drag(restore)
                dragExpansion(by - restore)
            } else {
                val rest = by - dragExpansion(by)
                if (rest > 0f) drag(rest)
            }
        }

        fun settleExpansion(target: Float, velocity: Float = 0f) {
            if (!shown || expansion == null) return

            expansionMotion?.cancel()
            expansionMotion = scope.launch {
                val from = expansion.fraction
                val distance = (from - target) * expansion.rangePx
                animate(from, target, animationSpec = sheetReleaseSpec(distance, velocity, SETTLE_MS)) { value, _ ->
                    expansion.fraction = value.coerceIn(0f, 1f)
                }
            }
        }

        fun settle(velocity: Float) {
            if (!shown) return

            if (expansion != null && expansion.fraction > 0f && expansion.fraction < 1f) {
                val speed = velocity / gestureDensity
                val target = when {
                    speed < -700f -> 1f
                    speed > 700f -> 0f
                    expansion.fraction >= 0.5f -> 1f
                    else -> 0f
                }
                settleExpansion(target, velocity)
                return
            }

            val down = sheetShouldClose(offset, height, velocity / gestureDensity)
            exitVelocity = if (down) velocity else null
            if (!(down && close())) {
                exitVelocity = null
                move(0f, sheetReleaseSpec(-offset, velocity, SETTLE_MS))
            }
        }

        // Predictive Back (Android 14+): the sheet sinks with the gesture's progress, as if eased down by a finger, set
        // straight from it — the system's progress is already smooth, and a spring here got only its first frame before
        // the next event cancelled it; released, it leaves from there, cancelled — or kept open by a busy sheet or a
        // question first — it rises back (the owner, 30.11). Before 14 the flow is empty and
        // Back closes it as before. Over the Dialog's own Back, which it replaces while shown, on the dialog's own
        // dispatcher: the activity's reaches this composition through its locals, and a handler there never saw the
        // gesture, which goes to the dialog's window (the owner, 30.11: «нет такого»).
        val dialogView = LocalView.current
        val dialogBack = remember(dialogView) { dialogView.findViewTreeNavigationEventDispatcherOwner() }
        if (dialogBack != null) CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides dialogBack) {
        PredictiveBackHandler(enabled = open && !tv) { events ->
            val peak = minOf(height * BACK_SINK, BACK_SINK_MAX.value * gestureDensity)
            try {
                events.collect { event ->
                    if (!shown) return@collect
                    val p = event.progress
                    val target = peak * (1f - (1f - p) * (1f - p))
                    motion?.cancel()
                    offset = target
                }
                if (!close()) move(0f, tween(SETTLE_MS, easing = FastOutSlowInEasing))
            } catch (e: CancellationException) {
                // Closed by itself mid-gesture (a busy sheet's work ending), its exit is already under way: rising
                // back would cancel it, and the sheet would stay up, never closed.
                if (shown) move(0f, tween(SETTLE_MS, easing = FastOutSlowInEasing))
                throw e
            }
        }
        }

        val ride = remember { ImeRide() }
        val sizeSpring = remember { SizeSpring() }
        // Место под панель и её высота без клавиатуры, пиксели.
        var room by remember { mutableFloatStateOf(0f) }
        var natural by remember { mutableFloatStateOf(0f) }

        fun Density.keyboard(insets: WindowInsets) =
            (insets.getBottom(this) - bars.getBottom(this)).coerceAtLeast(0).toFloat()

        /**
         * Насколько панель отстаёт от клавиатуры. Панель выше места над клавиатурой упиралась в
         * верх за первые кадры выезда, на самой скорости, и вставала как вкопанная (D-135). Теперь
         * подъём растянут на весь выезд — та же кривая, что у клавиатуры, в меньшем размахе, — и
         * к концу выезда отставания нет: панель там же, где стояла бы.
         */
        fun Density.lag(): Float {
            if (tv || floating) return 0f

            val now = keyboard(ime)
            val full = maxOf(keyboard(imeFrom), keyboard(imeTo))
            val gap = room - natural

            if (full <= gap || now >= full) return 0f

            return (minOf(now, gap) - gap * now / full).coerceIn(0f, now)
        }

        // On a TV the keyboard lies over the sheet, and the sheet does not grow by its height: Gboard there jumps in
        // without animating its inset, and the sheet's top jumped to the screen's top with it (F-362). The sheet stays,
        // and only when the field being typed into would end under the keyboard it slides up by that much (D-377).
        val typing = remember { TvTyping() }
        val keyboardTop = if (tv) tvKeyboardTop(typing.active) else null
        val lift = remember { Animatable(0f) }

        if (tv) LaunchedEffect(keyboardTop, typing.active) {
            val field = typing.field?.takeIf { it.isAttached }
            val target = if (keyboardTop == null || field == null) 0f else {
                val bottom = field.boundsInWindow().bottom + lift.value

                (bottom + with(density) { LIFT_GAP.toPx() } - keyboardTop).coerceIn(0f, (room - height).coerceAtLeast(0f))
            }

            lift.animateTo(target, tween(LIFT_MS, easing = FastOutSlowInEasing))
        }

        // The glass style: the screen under the sheet blurs as it comes out.
        val glass = !floating && !tv && LocalGlassStyle.current.enabled
        val rim = glassRim(MaterialTheme.colorScheme.background)
        // Over another glass sheet, frosted: its glass would show the screen under both, a hole through the lower sheet.
        // Settled at each open, so it does not change while shown.
        var nested by remember { mutableStateOf(false) }
        val pane = if (glass && !nested) backdrop else null
        val sheetGlass = if (glass) LocalSheetGlass.current else null
        val glassOwner = remember { Any() }

        // Выезд и отъезд — от того места, где панель сейчас: закрытие жестом продолжается
        // с того места, где палец её отпустил.
        LaunchedEffect(open) {
            if (open) {
                snapshotFlow { height }.first { it > 0f }
                glassVisible = true
                exitVelocity = null
                nested = sheetGlass?.othersOpen(glassOwner) == true
                if (glass && backdrop != null && !nested && sheetGlass != null) {
                    sheetGlass.want(glassOwner, true)
                    // Drawn live for each pane, the screen cost every frame of the slide; a few frames' wait at most.
                    withTimeoutOrNull(STILL_WAIT_MS) { snapshotFlow { sheetGlass.ready }.first { it } }
                }
                move(0f, tween(ENTER_MS, easing = FastOutSlowInEasing))
            } else {
                // Closing belongs to the visibility effect. Touch and Back can interrupt only open motion.
                try {
                    motion?.cancelAndJoin()
                    expansionMotion?.cancel()
                    // A leaving sheet no longer counts as one under a new sheet (an editor giving way to its addresses).
                    sheetGlass?.want(glassOwner, false)
                    if (offset < height) {
                        val spec = exitVelocity?.let { sheetReleaseSpec(height - offset, it, EXIT_MS) }
                            ?: tween(EXIT_MS, easing = if (floating) FastOutSlowInEasing else FastOutLinearInEasing)
                        animateOffset(height, spec)
                    }
                } finally {
                    if (!shown) {
                        glassVisible = false
                        windowMounted = false
                    }
                }
            }
        }

        // Пульт (этап 6): пальца нет, а к полю в фокусе Compose прокручивает тем же путём, что и
        // жест (F-190). Панель принимала это за свайп, бросала выезд и оставалась за нижним краем.
        val keys by rememberUpdatedState(tvKeys())
        // Панель встала на место: пока она выезжает или уезжает, рамки пульта нет — иначе рамка
        // оставалась висеть на месте поля, а панель с ним уже уехала (D-161).
        val settled by remember { derivedStateOf { offset <= 0f } }

        // Содержимое листается само; упёрлось вверху — дальше едет панель, сдвинута —
        // сначала встаёт на место. Остаток жеста съедается: в тупике ничего не тянется.
        val connection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (keys || source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero

                    val used = maxOf(available.y, -offset * stretch())
                    if (used < 0f) drag(used)

                    return Offset(0f, used + dragExpansion(available.y - used))
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (keys || source != NestedScrollSource.UserInput) return Offset.Zero
                    if (available.y > 0f) dragSheet(available.y)

                    return available
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val partiallyExpanded = expansion?.fraction?.let { it > 0f && it < 1f } == true
                    if (keys || (offset <= 0f && !partiallyExpanded)) return Velocity.Zero

                    settle(available.y)

                    return available
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
            }
        }

        if (glass && sheetGlass != null) {
            LaunchedEffect(sheetGlass, glassOwner) {
                snapshotFlow {
                    if (glassVisible && height > 0f) (1f - offset / height).coerceIn(0f, 1f) else 0f
                }.collect { sheetGlass.update(glassOwner, it) }
            }
            DisposableEffect(sheetGlass, glassOwner) { onDispose { sheetGlass.remove(glassOwner) } }
        }

        // Затемнение — отдельным слоем под панелью: касание панели до него не доходит.
        val glassScrim = sheetBody("scrim", GLASS_SCRIM)
        Box(
            Modifier.fillMaxSize()
                .drawBehind {
                    val shown = if (height > 0f) (1f - offset / height).coerceIn(0f, 1f) else 0f
                    // Over a blurred screen a light dim, or none, is enough.
                    drawRect(Color.Black, alpha = (if (glass) glassScrim else SCRIM) * shown)
                }
                .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { close() } } else Modifier),
        )

        // A glass sheet over the screen is a pane of the pane glass, and so is everything on it (F-552); its panes are
        // tuned apart ([GlassTuningGroup.SheetPane], the owner, 23.11), from the cards'. One call either way (GlassPanes).
        GlassPanes(on = pane != null) {
            val sheetTuning = LocalGlassTuning.current
            CompositionLocalProvider(
                LocalPaneGroup provides if (pane != null) GlassTuningGroup.SheetPane else LocalPaneGroup.current,
                LocalGlassStyle provides
                    if (pane != null) sheetTuning.optics(GlassTuningGroup.SheetPane, LocalGlassStyle.current.asSheet()) else LocalGlassStyle.current,
            ) {
            Box(
                // Панель — своё окно, и рамка выделения пультом (этап 6) у неё своя.
                Modifier.fillMaxSize()
                    .then(if (tv) Modifier.okOnce().focusRing().ringHold(!open || !settled) else Modifier)
                    .statusBarsPadding()
                    .then(
                        when {
                            floating -> Modifier.padding(top = 8.dp).imePadding().then(
                                if (expansion == null) Modifier.navigationBarsPadding()
                                else Modifier.windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal)),
                            )
                            tv -> Modifier.padding(top = TV_TOP)
                            else -> Modifier
                        },
                    )
                    .then(if (floating) Modifier else Modifier.onSizeChanged { room = it.height.toFloat() }),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = (if (floating) Modifier else Modifier.widthIn(max = ReadableWidth))
                        .fillMaxWidth()
                        .then(
                            (heightFraction ?: floatingHeightLimit)?.let { fraction ->
                                Modifier.layout { measurable, constraints ->
                                    val fullWindow = constraints.maxHeight + status.getTop(this)
                                    val target = if (floating) {
                                        val nav = bars.getBottom(this)
                                        val keyboardLift = (ime.getBottom(this) - nav).coerceAtLeast(0)
                                        // Leave a tall sheet's header in place while the IME takes room from its body.
                                        (fullWindow + nav + keyboardLift + 8.dp.roundToPx()) * fraction - keyboardLift
                                    } else {
                                        fullWindow * fraction + if (tv) 0f else keyboard(ime)
                                    }
                                    val bounded = target.roundToInt().coerceIn(0, constraints.maxHeight)
                                    val minimum = if (heightFraction != null) bounded else constraints.minHeight.coerceAtMost(bounded)
                                    val placeable = measurable.measure(constraints.copy(minHeight = minimum, maxHeight = bounded))
                                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                }
                            } ?: Modifier,
                        )
                        // After the height limit: it reads the window's height from its constraints.
                        .then(if (floating && !tv && expansion == null) Modifier.imeRide(ride, ime, imeFrom, imeTo, bars) else Modifier)
                        .onSizeChanged {
                            height = it.height.toFloat()

                            // Пока панель не упёрлась в верх, её высота — содержимое плюс клавиатура.
                            if (!floating) {
                                val now = with(density) { keyboard(ime) }
                                if (now == 0f || height < room) natural = height - now
                            }
                        }
                        .then(
                            if (floating) Modifier.graphicsLayer {
                                // A compact sheet stands above the navigation bar, and its own height left the bar's
                                // strip showing its top, once cut off by a clip at the bar (D-649): the whole path
                                // stretches by the strip, so it leaves past the screen's edge.
                                translationY = offset.coerceAtMost(height) * stretch()
                            }
                            else Modifier.offset { IntOffset(0, (offset.coerceAtMost(height) + lag() - lift.value).roundToInt()) },
                        )
                        .then(if (floating) Modifier.floatingSheetFrame(bars, ime, expansion) else Modifier)
                        // Уезжающая панель не нажимается ни пальцем, ни пультом (аудит 9в.11): за время
                        // отъезда кнопка успевала сработать второй раз.
                        .pointerInput(open) {
                            if (!open) awaitPointerEventScope {
                                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                        .onPreviewKeyEvent { !open }
                        .nestedScroll(connection)
                        .draggable(
                            state = rememberDraggableState { dragSheet(it) },
                            orientation = Orientation.Vertical,
                            onDragStopped = { settle(it) },
                        )
                        // Its height animates: a platform outline shadow avoids rebuilding
                        // a full-sheet blur mask for each new height.
                        // On glass the shadow showed through the pane as a dark inner frame; the light rim marks the edge instead.
                        .then(
                            when {
                                floating && floatingShadow -> Modifier.duckerSoftShadow(AirFloatingSheetShape, AirShadow.Floating)
                                glass || air != null -> Modifier
                                else -> Modifier.shadow(8.dp, sheetShape, clip = false)
                            },
                        )
                        .then(
                            if (floating) Modifier.floatingSheetSurface(
                                MaterialTheme.colorScheme.surfaceContainer, air?.oled == true,
                            )
                            else Modifier.clip(sheetShape),
                        )
                        .then(
                            // A pane of glass over the screen as blurred as the screen around it, its rim catching light as
                            // Home's cards do (the owner, 17.11).
                            if (pane != null) Modifier.liquidGlass(
                                pane,
                                base = MaterialTheme.colorScheme.background,
                                tint = MaterialTheme.colorScheme.surface.copy(alpha = sheetBody("tint", SHEET_TINT)),
                                shape = sheetShape,
                                blurBoost = sheetBlur(),
                                // The light catches the top and fades down the sides: cut off at the screen's bottom edge
                                // it read as a stray stripe (the owner, 18.11).
                                rimFade = SHEET_RIM_FADE,
                            )
                            // Over another sheet, opaque: at 0.85 the lower sheet's text showed through, sharp.
                            else if (glass) Modifier
                                .background(MaterialTheme.colorScheme.background.copy(alpha = if (nested) 1f else 0.85f), sheetShape)
                                .drawWithContent {
                                    drawContent()
                                    // Light catches the glass's top edge and fades down its sides, as on the glass sheet.
                                    drawRoundRect(
                                        rimFadeBrush(rim, SHEET_RIM_FADE.toPx(), 28.dp.toPx()),
                                        size = Size(size.width, size.height + 28.dp.toPx()),
                                        cornerRadius = CornerRadius(28.dp.toPx()),
                                        style = Stroke(1.dp.toPx()),
                                    )
                                }
                            else if (floating) Modifier
                            else if (airSheetFill != null) Modifier.background(airSheetFill)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, sheetShape)
                            else Modifier.background(MaterialTheme.colorScheme.background, sheetShape),
                        )
                        // Inside the surface, which clips: the content keeps its own size and the sheet's edge moves.
                        .then(
                            if (floating && !tv && expansion == null) Modifier.sizeSpring(sizeSpring, scope) {
                                imeFrom.getBottom(density) == imeTo.getBottom(density)
                            } else Modifier,
                        ),
                ) {
                    // Ручка — знак, что панель тянется. Пульту тянуть нечем: на телевизоре на её месте поле.
                    if (tv && !floating) {
                        Spacer(Modifier.height(24.dp))
                    } else {
                        val handleColor = when {
                            !floating -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            else -> LocalAirPalette.current.overlay(LocalThemeDark.current, if (LocalThemeDark.current) 0.16f else 0.12f)
                        }
                        Box(
                            Modifier.align(Alignment.CenterHorizontally)
                                .then(if (expansion != null) Modifier.semantics {
                                    if (expansion.fraction < 1f) {
                                        expand {
                                            settleExpansion(1f)
                                            true
                                        }
                                    } else {
                                        collapse {
                                            settleExpansion(0f)
                                            true
                                        }
                                    }
                                } else Modifier)
                                .padding(
                                    top = if (floating) 10.dp else 22.dp,
                                    bottom = if (floating) 12.dp else 22.dp,
                                )
                                .size(
                                    width = when {
                                        compactFloating -> 36.dp
                                        floating -> 40.dp
                                        else -> 32.dp
                                    },
                                    height = if (floating && !compactFloating) 3.5.dp else 4.dp,
                                )
                                .background(handleColor, CircleShape),
                        )
                    }

                    SheetBody(tv) {
                        Column(
                            // Прокрутка — на случай низкого экрана с открытой клавиатурой.
                            modifier = Modifier.fillMaxWidth()
                                .then(
                                    if (tv) Modifier.focusProperties { if (start != null) onEnter = { start.requestFocus() } }.focusGroup()
                                    else Modifier,
                                )
                                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                .then(
                                    when {
                                        expansion != null -> Modifier.floatingSheetBottomInset(expansion, bars, ime)
                                        floating -> Modifier
                                        else -> Modifier.navigationBarsPadding().then(if (tv) Modifier else Modifier.imePadding())
                                    },
                                )
                                // The legacy body anchors its footer during local height changes (D-314).
                                .then(
                                    // Air's viewport follows the system IME directly. Its content owns any other resize.
                                    if (!floating && heightFraction == null) Modifier.animateContentSize(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        alignment = Alignment.BottomStart,
                                    ) else Modifier,
                                )
                                // On a TV the sheet stands on the bottom edge as on the phone (D-380), and the safe area a TV
                                // may cut from the frame is kept inside the scroll, as the phone keeps the navigation bar's:
                                // scrolled, the rows run to the edge, and at the end the last one stands above the area.
                                // Outside the scroll it cut the rows at an empty band.
                                .padding(
                                    start = if (compactFloating) 12.dp else 20.dp,
                                    end = if (compactFloating) 12.dp else 20.dp,
                                    bottom = (if (compact) 12.dp else 20.dp) + if (tv) TV_TOP else 0.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
                        ) {
                            // Цвет текста — под фон панели: окно диалога берёт чёрный по умолчанию, и в
                            // тёмной теме заголовок и строки-переходы пропадали на фоне.
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                                LocalTvTyping provides typing,
                                LocalGlassExtraBlur provides if (pane != null) sheetBlur() else 0.dp,
                                LocalFrosted provides (glass && pane == null),
                                LocalFloatingSheet provides floating,
                            ) {
                                // Air: one title style for every sheet, its own weight; elsewhere the bold headline.
                                val titleTextStyle = titleStyle
                                    ?: if (air != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall
                                val titleWeight = if (air != null) null else FontWeight.Bold
                                val beside = hintBesideAction && floating && titleAction != null && hint != null
                                val hintText = @Composable { text: String, style: TextStyle ->
                                    // A sheet may change its hint while it works («Добавить подписку»): a fade, not a cut.
                                    Crossfade(text, label = "Sheet hint") { shown ->
                                        Text(text = shown, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (title != null) Column(
                                    modifier = if (centerTitle) Modifier.fillMaxWidth() else Modifier,
                                    horizontalAlignment = if (centerTitle) Alignment.CenterHorizontally else Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (titleAction == null) {
                                        Text(
                                            text = title,
                                            style = titleTextStyle,
                                            fontWeight = titleWeight,
                                            textAlign = if (centerTitle) TextAlign.Center else null,
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = if (floating) Alignment.CenterVertically else Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (beside) {
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(text = title, style = titleTextStyle, fontWeight = titleWeight)
                                                    hintText(hint!!, MaterialTheme.typography.bodySmall)
                                                }
                                            } else {
                                                Text(
                                                    text = title,
                                                    modifier = Modifier.weight(1f),
                                                    style = titleTextStyle,
                                                    fontWeight = titleWeight,
                                                )
                                            }
                                            Box(
                                                if (floating) Modifier else
                                                    Modifier.height(with(density) { MaterialTheme.typography.headlineSmall.lineHeight.toDp() }),
                                                contentAlignment = Alignment.Center,
                                            ) { titleAction() }
                                        }
                                    }

                                    if (hint != null && !beside) hintText(hint, MaterialTheme.typography.bodyMedium)
                                }

                                // A sheet opened from a tab would hand its cards the tab's backdrop, which lies under the
                                // sheet: inside it everything is Air, unless the sheet is itself glass over the screen, whose
                                // controls are then glass over the same screen.
                                CompositionLocalProvider(LocalGlassBackdrop provides pane) { content() }
                            }
                        }
                    }
                }
            }
            }
        }
        if (tuning != null && glassVisible && tuning.sheets.lastOrNull() === sheet) {
            GlassTuningPanel(tuning)
        }
    }
}

private const val ENTER_MS = 280
private const val STILL_WAIT_MS = 120L
private const val EXIT_MS = 220
private const val LIFT_MS = 240

/**
 * The sheet's body; on a TV it scrolls to the focus by the app's rule (D-161). A sheet stands at the window's root,
 * outside the TV layout that provides that rule, and got Compose's own for a TV: the focus pinned at 30 % of the body —
 * a fraction of a pixel the scroll never reached, so the rows stepped a pixel back and forth for good (F-367).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SheetBody(tv: Boolean, content: @Composable @UiComposable LookaheadScope.() -> Unit) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides if (tv) TvBringIntoView else LocalBringIntoViewSpec.current) {
        LookaheadScope(content)
    }
}

/**
 * A sheet on a TV: rounded at the top, its outline running on [LIFT_ROOM] below its bottom edge. The keyboard lifts the
 * sheet off that edge (D-377), and a hole opened under it; now its background and shadow reach the screen's edge.
 */
private val TvSheetShape = object : Shape {
    private val top = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        top.createOutline(size.copy(height = size.height + with(density) { LIFT_ROOM.toPx() }), layoutDirection, density)
}

/** No lift goes higher than a TV's canvas, 540 dp high (`tvCanvas`). */
private val LIFT_ROOM = 540.dp

/** A floating sheet's height as the keyboard began its move, and that move's ends, pixels ([imeRide]). */
private class ImeRide {
    var from = -1
    var to = -1
    var start = 0
    var last = 0
    /**
     * Its content's own height, where a closing keyboard leaves it: measured whenever the keyboard stands still and the
     * content falls short of its room, or at least that room when it fills it. Taken only with no keyboard, it went
     * stale as a pasted link grew the field: the sheet shrank to the old height and sprang back (the owner, 01.12).
     */
    var natural = 0
    /** The bottom gap [natural] was measured with: it follows the keyboard ([compactBottomGap]). */
    var naturalGap = 0
}

/**
 * A floating sheet's height carried along the keyboard's own move. Its room came and went by the keyboard's curve, but a
 * tall sheet gave way only once it met the top: opening, it rose with the keyboard's fastest frames, stopped dead and
 * then shrank from below; closing, it first grew and only then fell (the owner, 01.12: «резко сокращается … рывком»).
 * Here its height goes from where it stood to where it ends in step with the keyboard, so its top and bottom arrive
 * together, as [lag] does for the other sheets (D-135). A filtered list given back as the keyboard leaves grows with it.
 */
private fun Modifier.imeRide(ride: ImeRide, ime: WindowInsets, from: WindowInsets, to: WindowInsets, bars: WindowInsets) =
    layout { measurable, constraints ->
        val a = from.getBottom(this)
        val b = to.getBottom(this)
        val now = ime.getBottom(this)
        val nav = bars.getBottom(this)
        val still = a == b
        val cap = if (still || !constraints.hasBoundedHeight) {
            ride.from = -1
            Constraints.Infinity
        } else {
            if (a != ride.from || b != ride.to) {
                ride.from = a
                ride.to = b
                ride.start = ride.last
            }
            // The room the sheet will have once the keyboard stands still, or its own height if that is less: led to the
            // whole room, a closing sheet grew first and fell after as before. The bar under the keyboard is room for
            // neither: the keyboard's share is counted above it, or the sheet dipped as the keyboard crossed the bar.
            val room = constraints.maxHeight + maxOf(now, nav) - maxOf(b, nav)
            val end = if (ride.natural > 0) minOf(room, ride.natural - ride.naturalGap + compactBottomGap(b, nav)) else room
            val ride0 = maxOf(a, nav)
            val ride1 = maxOf(b, nav)
            val share = if (ride0 == ride1) 1f else ((maxOf(now, nav) - ride0).toFloat() / (ride1 - ride0)).coerceIn(0f, 1f)
            (ride.start + (end - ride.start) * share).roundToInt().coerceAtLeast(0)
        }
        val max = minOf(constraints.maxHeight, cap)
        val placeable = measurable.measure(constraints.copy(minHeight = constraints.minHeight.coerceAtMost(max), maxHeight = max))
        ride.last = placeable.height
        if (still) {
            // The gap belongs to the height it was measured with: a tall sheet kept its keyboard-free height, and took
            // the keyboard's 12 dp gap for it, so a closing keyboard led it 12 dp short and it jumped at the end.
            val gap = compactBottomGap(now, nav)
            if (placeable.height < constraints.maxHeight || placeable.height - gap >= ride.natural - ride.naturalGap) {
                ride.natural = placeable.height
                ride.naturalGap = gap
            }
        }
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** The floating sheet's shown height while it springs to its content's ([sizeSpring]), pixels. */
private class SizeSpring {
    val height = Animatable(0f)
    var target = -1
    var springing = false
}

/**
 * A floating sheet's height springs to a sudden change of its content while the keyboard stands still: «Очистить» gave
 * the whole node list back at once, and the sheet grew to it in one frame (the owner, 01.12: «да», make it smooth).
 * Changes of a frame or two pixels (the content's own folds) pass straight, or retarget a running spring; while the
 * keyboard moves the height follows the content at once, [imeRide] carrying it with the keyboard.
 */
private fun Modifier.sizeSpring(spring: SizeSpring, scope: CoroutineScope, still: () -> Boolean) =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val content = placeable.height
        if (content != spring.target) {
            val from = spring.target
            spring.target = content
            when {
                from < 0 || !still() -> {
                    spring.springing = false
                    scope.launch { spring.height.snapTo(content.toFloat()) }
                }
                spring.springing || abs(content - from) > SIZE_JUMP.roundToPx() -> {
                    if (!spring.springing) {
                        spring.springing = true
                        scope.launch { spring.height.snapTo(from.toFloat()) }
                    }
                    scope.launch {
                        spring.height.animateTo(content.toFloat(), SizeSpringSpec)
                        if (spring.target == content) spring.springing = false
                    }
                }
                else -> scope.launch { spring.height.snapTo(content.toFloat()) }
            }
        } else if (spring.springing && !still()) {
            spring.springing = false
            scope.launch { spring.height.snapTo(content.toFloat()) }
        }
        val shown = if (spring.springing) spring.height.value.roundToInt() else content
        val height = shown.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(placeable.width, height) { placeable.place(0, 0) }
    }

private val SIZE_JUMP = 24.dp
private val SizeSpringSpec = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)
private const val KEYBOARD_LEAVE_MS = 700L

/** Between the field being typed into and a TV keyboard's top. */
private val LIFT_GAP = 16.dp
private const val SETTLE_MS = 200

/** How far Back's gesture sinks a sheet at its end: a share of its height, at most [BACK_SINK_MAX]. */
private const val BACK_SINK = 0.35f
private val BACK_SINK_MAX = 220.dp
private const val SCRIM = 0.32f
/** The owner's (23.11, F-585): no dim under a glass sheet, and its body dense; 0.12 and the panes' 0.55 before. */
internal const val GLASS_SCRIM = 0f
internal const val SHEET_TINT = 1f

/** A glass sheet's blur, its own and the screen's under it: [SHEET_BLUR], or as tuned in the review app. */
@Composable
internal fun sheetBlur(): Dp = sheetBody("blur", SHEET_BLUR.value).dp

/** A glass sheet's body knob ([GlassTuningGroup.SheetBody]). */
@Composable
internal fun sheetBody(key: String, fallback: Float): Float =
    LocalGlassTuning.current?.value(GlassTuningGroup.SheetBody, key, fallback) ?: fallback

/** Поле — как поиск узлов: белое, скруглённое, вместо поля с рамкой Material (D-99). */
@Composable
internal fun SheetField(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    error: Boolean = false,
    maxLines: Int = 1,
    readOnly: Boolean = false,
    /** On a TV, where «Готово» takes the frame: the sheet's next step (D-377). */
    next: FocusRequester? = null,
    /** A link, a domain, a search in a config: left to right in every language ([machine]). */
    machine: Boolean = false,
    /** A name: in its own direction, as a [named] name in a list. */
    named: Boolean = false,
    compact: Boolean = false,
    compactEdit: Boolean = false,
    passwordVisible: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val air = LocalAirPalette.current
    val shape = when {
        compactEdit -> AirCompactFieldShape
        compact -> RoundedCornerShape(18.dp)
        air != null -> MaterialTheme.shapes.medium
        else -> RoundedCornerShape(20.dp)
    }
    val scheme = MaterialTheme.colorScheme
    val floating = air?.takeIf { LocalFloatingSheet.current }
    var focused by remember { mutableStateOf(false) }
    // Turned off while typed into (a download began): the keyboard leaves first and the field keeps its focus, its edits
    // dropped, until it has gone. Dropped at once, Gboard changed its height mid-move, stopped 96 px short of the bottom and its
    // top bar vanished in one frame (F-730); Back, which hides the keyboard first, never showed it.
    var typing by remember { mutableStateOf(false) }
    var released by remember(enabled) { mutableStateOf(enabled) }
    val keyboard = LocalSoftwareKeyboardController.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    LaunchedEffect(enabled) {
        if (enabled || !typing) return@LaunchedEffect
        keyboard?.hide()
        withTimeoutOrNull(KEYBOARD_LEAVE_MS) { snapshotFlow { ime.getBottom(density) }.first { it == 0 } }
        released = true
    }
    val fieldEnabled = enabled || (typing && !released)
    val fieldFill by animateColorAsState(
        when {
            compactEdit || floating == null -> scheme.surfaceContainerHigh
            !focused -> floating.sheetNestedSurface
            LocalThemeDark.current -> lerp(floating.sheetNestedSurface, scheme.surfaceContainer, 0.5f)
            else -> scheme.surfaceContainerHigh
        },
        tween(150),
        label = "Sheet field focus",
    )

    // Пульт (этап 6): ввод по ОК, как у поиска, — иначе панель открывалась сразу с клавиатурой.
    // Скругление — рамке: по высоте поле сошло бы за кнопку-пилюлю.
    val (row, input) = keyField(corner = 20.dp)
    // On a TV the link fields take no new lines either: Gboard's «Готово» put one into them (F-362).
    val done = tvDone(next)
    val flat = airEdge()
    val edge = when {
        floating != null -> null
        error -> BorderStroke(1.dp, scheme.error)
        air != null -> BorderStroke(1.dp, scheme.outline)
        else -> flat
    }
    val pane = LocalGlassBackdrop.current?.takeIf { flat == null }

    Row(
        modifier = Modifier.fillMaxWidth()
            .then(
                when {
                    pane != null -> Modifier.glass(pane, GlassMaterial.Control, shape).clip(shape)
                    floating != null -> Modifier.background(fieldFill, shape)
                    air != null -> Modifier.background(scheme.surfaceContainerHigh, shape)
                    else -> Modifier.then(if (flat == null) Modifier.cardShadow(shape) else Modifier).clip(shape).background(scheme.surface)
                },
            )
            .then(edge?.let { Modifier.border(it, shape) } ?: Modifier)
            .then(row)
            .padding(start = if (compactEdit) 14.dp else 16.dp, end = if (compactEdit) 14.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Подсказка — внутри поля, как у поиска узлов: TalkBack читает её названием поля.
        BasicTextField(
            value = value,
            // Edits are dropped while held, rather than read-only: a change of that restarts the keyboard's input.
            onValueChange = { if (enabled) onValue(it) },
            enabled = fieldEnabled,
            readOnly = readOnly,
            modifier = Modifier.weight(1f)
                .heightIn(min = if (compactEdit || compact) 48.dp else 56.dp)
                .onFocusChanged {
                    typing = it.isFocused
                    if (floating != null && !compactEdit) focused = it.isFocused
                }
                .then(input)
                .padding(vertical = when {
                    compactEdit -> 13.dp
                    compact -> 10.dp
                    else -> 14.dp
                }),
            singleLine = maxLines == 1,
            maxLines = maxLines,
            keyboardOptions = when {
                passwordVisible != null -> KeyboardOptions(keyboardType = KeyboardType.Password)
                done != null -> KeyboardOptions(imeAction = ImeAction.Done)
                else -> KeyboardOptions.Default
            },
            keyboardActions = done ?: KeyboardActions.Default,
            visualTransformation = if (passwordVisible == false) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface)
                .let { if (machine) it.machine() else if (named) it.named() else it },
            cursorBrush = SolidColor(scheme.onSurface),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        // Smaller rather than cut, as a button's label: «sberbank.ru или» under the largest font.
                        FitLabel(placeholder, MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                    }

                    field()
                }
            },
        )

        // Kept while the field is off (a download under way), only faded: dropped, it gave its room to the text, and a
        // long link wrapped anew and jumped (the owner, 01.12).
        val clearShown by animateFloatAsState(if (enabled) 1f else 0f, tween(150), label = "Field clear")
        val clearOff = if (enabled) Modifier else Modifier.clearAndSetSemantics {}
        if (trailing != null) {
            trailing()
        } else if (value.isNotEmpty() && compactEdit) {
            Box(
                Modifier.padding(start = 8.dp).size(24.dp).alpha(clearShown).then(clearOff).clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button) { onValue("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Symbols.Close, stringResource(R.string.clear), Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
            }
        } else if (value.isNotEmpty()) {
            // On the pane glass a small glass circle, as far from the field's end as from its top.
            PaneIconButton(
                onClick = { onValue("") },
                modifier = (if (glassPanesOn()) Modifier.padding(end = 6.dp) else Modifier).alpha(clearShown).then(clearOff),
                enabled = enabled,
                glassSize = GLASS_CLEAR_BUTTON,
            ) {
                Icon(
                    Symbols.Close,
                    contentDescription = stringResource(R.string.clear),
                    tint = scheme.onSurfaceVariant,
                    modifier = if (floating != null) Modifier.size(18.dp) else Modifier,
                )
            }
        }
    }
}

/**
 * Главная кнопка панели — чёрная пилюля, как кнопка на панели вкладок. Пока идёт загрузка,
 * кнопка не сереет, а показывает кольцо и [busyText]: провайдер может отдавать конфиг
 * и правила десятки секунд, и серое окно выглядело зависшим.
 */
/** Keeps the button moving between updates without delaying the operation. */
@Composable
internal fun SheetCreepingProgress(busy: Boolean, progress: Float? = null, content: @Composable (Float?) -> Unit) {
    val creep = remember { Animatable(0f) }
    LaunchedEffect(busy) {
        if (busy) creep.animateTo(0.88f, tween(14_000, easing = SheetCreepEasing)) else creep.snapTo(0f)
    }
    content(if (busy) maxOf(progress ?: 0f, creep.value) else progress)
}

private val SheetCreepEasing = CubicBezierEasing(0.15f, 0.55f, 0.3f, 1f)

@Composable
internal fun SheetButton(
    text: String,
    busyText: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    /** Необратимое действие — кнопка красная (удаление подписки, D-118). */
    danger: Boolean = false,
    /**
     * Доля сделанного, 0..1, когда она известна (загрузка подписки, D-212): кнопка светлеет, как
     * поле, и заливается своим цветом от начала к концу — вместо кольца. `null` — кольцо.
     */
    progress: Float? = null,
    /** Before the label, while not busy: «＋» of «Добавить правило». */
    icon: ImageVector? = null,
    tonal: Boolean = false,
    tonalColor: Color? = null,
    graphite: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    /**
     * While [busy], a round «×» of the button's height slides out beside it and calls this; the row keeps its
     * height, so nothing under it moves.
     */
    onCancel: (() -> Unit)? = null,
    /** The work is done — the button stays filled and says this after a check mark, until the sheet closes. */
    doneText: String? = null,
    /**
     * The fill's share, read while drawing, in place of the spring after [progress]: a probe moves it every frame at
     * its own pace (D-621), and the button is not recomposed for it. [progress] still says the share to TalkBack.
     */
    fill: (() -> Float)? = null,
    /** Air: the button stands on the page, not on a sheet: its light track and «×» take the cards' fill and shadow. */
    onPage: Boolean = false,
    indeterminateProgress: Boolean = false,
    cancelEnabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    // On a glass sheet a plain button is glass on it, as its other controls; a filling one keeps its fill. A red one is
    // glass too, with a red cast and a red label, on a frosted sheet as well: a solid red fill stood out of the glass
    // (the owner, 18.11).
    val backdrop = LocalGlassBackdrop.current?.takeIf { progress == null && doneText == null }
    val air = LocalAirPalette.current
    val floating = air?.takeIf { graphite || LocalFloatingSheet.current }
    val redGlass = danger && progress == null && (backdrop != null || LocalFrosted.current)
    val pane = backdrop?.takeIf { !danger }
    val container = when {
        danger && floating != null -> scheme.error.copy(alpha = 0.09f)
        danger -> scheme.error
        tonal && floating != null -> tonalColor ?: floating.sheetNestedSurface
        floating != null -> floating.powerOn.last()
        else -> scheme.primaryContainer
    }
    val content = when {
        danger && floating != null -> scheme.error
        redGlass -> scheme.error
        danger -> scheme.onError
        pane != null -> scheme.onSurface
        tonal && floating != null -> scheme.onSurface
        floating != null -> floating.onPowerOn
        else -> scheme.onPrimaryContainer
    }
    val red = scheme.error.copy(alpha = RED_GLASS)
    val done = doneText != null
    // Done keeps the full fill: had it left the filling state, the light track would show through for a moment.
    val filling = (busy && progress != null) || done
    // A busy spell that has shown a share keeps no ring to its end: when the share went first, the ring came back
    // beside the leaving label, a small «,» that also wrapped the label onto two lines (the owner's recordings, 01.12).
    val measured = remember(busy) { booleanArrayOf(false) }
    if (progress != null) measured[0] = true
    val ring = busy && !filling && !measured[0]

    // Доля приходит рывками — по файлу, а первая, под конфиг, сразу большим куском. Мягкая
    // пружина без отскока тянет заливку за ней ровно; последний шаг, до полной, — быстро.
    val filled by animateFloatAsState(
        targetValue = when {
            done -> 1f
            filling -> progress!!.coerceIn(0f, 1f)
            else -> 0f
        },
        animationSpec = if (done || progress != null && progress >= 1f) tween(FILL_UP_MS) else spring(stiffness = FILL_STIFFNESS),
        label = "sheetButtonFill",
    )
    val disabled = floating != null && !enabled && !busy && !done
    val back by animateColorAsState(
        when {
            disabled -> scheme.surfaceContainerHigh
            filling && onPage -> scheme.surfaceContainer
            filling -> floating?.sheetNestedSurface ?: scheme.surface
            // Match the resting tint so the solid track never starts from an opaque error color.
            redGlass -> red.copy(alpha = red.alpha * GlassMaterial.Control.tint).compositeOver(scheme.surface)
            else -> container
        },
        tween(FILL_FADE_MS),
        label = "sheetButtonBack",
    )
    val front by animateColorAsState(
        when {
            disabled -> scheme.onSurfaceVariant
            filling -> container
            else -> content
        },
        tween(FILL_FADE_MS),
        label = "sheetButtonFront",
    )
    val matte = floating?.takeUnless { danger || tonal }?.let { remember(it.powerOn) { Brush.verticalGradient(it.powerOn) } }
    val matteAlpha by animateFloatAsState(
        if (matte != null && !disabled && !filling) 1f else 0f,
        tween(FILL_FADE_MS),
        label = "Sheet button matte fill",
    )
    // Leaving the fill, the filled part stays on top while the track under it darkens back to the button's fill, then
    // goes: dropped at once, the light track showed for the colours' fade («мигает белым», the owner, 30.11).
    val leaving by animateFloatAsState(if (filling) 1f else 0f, tween(FILL_FADE_MS), label = "Sheet button fill leave")
    val overlay = filling || leaving > 0f
    val edge = airEdge(if (filling) scheme.surface else container)
    // The pane glass: a glass button swells under a finger as Home's do, without a ripple.
    val press = if (pane != null || (redGlass && backdrop != null)) rememberGlassPress() else null
    val height = if (compact) 48.dp else 56.dp
    val showDone = done && (fill != null || filled >= 1f)
    val labelBusy = !showDone && (busy || done)
    val shownText = if (showDone) doneText!! else text
    val shownIcon = if (showDone) Symbols.Check else icon
    // The light on the fill's leading edge: soft and wide, easing in and easing off just before the edge, so the nose
    // reads as a sheen rather than a whitish band (the owner, 01.12). It fades with the fill: left drawn while the fill
    // went after a cancel, it flashed on the dark button's start.
    val glint = if (LocalThemeDark.current) 0.07f else 0.10f
    val glow by animateFloatAsState(if (filling && !done) 1f else 0f, tween(GLINT_FADE_MS), label = "Sheet button glint")

    val pill: @Composable (Modifier) -> Unit = { pillModifier -> Box(
        modifier = pillModifier.fillMaxWidth()
            .heightIn(min = height)
            // Нечего отправлять — кнопка приглушена целиком, вместе с фоном.
            // Before the shadow, which would otherwise show through the faded button.
            .graphicsLayer {
                alpha = if (floating != null || enabled || busy || done) 1f else 0.4f
                outsets = DuckerShadowOutsets
            }
            .glassPress(press?.takeIf { enabled && !busy }, own = true)
            .then(if (air == null && edge == null && pane == null && !redGlass) Modifier.cardShadow(CircleShape) else Modifier)
            .then(if (onPage && air != null) Modifier.duckerSoftShadow(CircleShape) else Modifier)
            .clip(CircleShape)
            .then(
                when {
                    pane != null -> Modifier.glass(pane, GlassMaterial.Control, CircleShape, press = press)
                    redGlass && backdrop != null -> Modifier.glass(backdrop, GlassMaterial.Control, CircleShape, color = red, press = press)
                    redGlass -> Modifier.background(red.copy(alpha = red.alpha * GlassMaterial.Control.tint))
                        .border(1.dp, glassRim(scheme.background), CircleShape)
                    else -> Modifier.background(back)
                },
            )
            .then(if (matte != null) Modifier.drawBehind { drawRect(matte, alpha = matteAlpha) } else Modifier)
            .then(
                if (filling) {
                    (edge?.let { Modifier.border(it, CircleShape) } ?: Modifier)
                        .semantics {
                            progressBarRangeInfo = if (indeterminateProgress && !done) ProgressBarRangeInfo.Indeterminate
                            else ProgressBarRangeInfo(filled, 0f..1f)
                        }
                } else Modifier
            )
            .clickable(
                interactionSource = null,
                indication = if (press != null || busy || done) null else LocalIndication.current,
                enabled = enabled && !busy && !done, role = Role.Button, onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SheetButtonLabel(
            shownText, busyText, labelBusy, ring = ring, color = front, icon = shownIcon, compact = compact,
            finishing = showDone,
        )

        // Залитая часть — та же надпись другим цветом, обрезанная по доле: буквы на границе
        // заливки двухцветные и читаются по обе её стороны.
        if (overlay) {
            Box(
                modifier = Modifier.matchParentSize().drawWithContent {
                    val share = fill?.invoke() ?: filled
                    val edge = size.width * share

                    clipRect(
                        left = if (layoutDirection == LayoutDirection.Rtl) size.width - edge else 0f,
                        right = if (layoutDirection == LayoutDirection.Rtl) size.width else edge,
                    ) {
                        if (matte != null) drawRect(matte) else drawRect(container)
                        // Air: a soft light on the fill's leading edge while it moves.
                        if (floating != null && share > 0.001f && share < 0.999f && glow > 0f) {
                            val width = minOf(GLINT_WIDTH.toPx(), edge)
                            val rtl = layoutDirection == LayoutDirection.Rtl
                            val lead = if (rtl) size.width - edge else edge
                            val tail = if (rtl) lead + width else lead - width
                            val light = content.copy(alpha = glint * glow)
                            drawRect(
                                Brush.horizontalGradient(
                                    *GLINT_STOPS.map { (at, strength) -> at to light.copy(alpha = light.alpha * strength) }.toTypedArray(),
                                    startX = tail, endX = lead,
                                ),
                                topLeft = Offset(minOf(lead, tail), 0f),
                                size = Size(width, size.height),
                            )
                        }
                        this@drawWithContent.drawContent()
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                SheetButtonLabel(
                    shownText, busyText, labelBusy, ring = false, color = content, icon = shownIcon, compact = compact,
                    finishing = showDone,
                )
            }
        }
    } }

    if (onCancel == null) {
        pill(modifier)
        return
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        pill(Modifier.weight(1f))
        AnimatedVisibility(
            visible = busy && !done && cancelEnabled,
            enter = expandHorizontally(SplitSize, expandFrom = Alignment.Start) + fadeIn(tween(180, delayMillis = 60)),
            exit = shrinkHorizontally(SplitSize, shrinkTowards = Alignment.Start) + fadeOut(tween(120)),
            label = "Sheet button cancel",
        ) {
            // The gap is the circle's own padding, so it opens with it rather than at once.
            Box(
                Modifier.padding(start = 8.dp).size(height)
                    .then(if (onPage) Modifier.duckerSoftShadow(CircleShape) else Modifier)
                    .clip(CircleShape)
                    .then(
                        if (floating == null) Modifier.sheetSurface(CircleShape, raised = true)
                        else Modifier.background(if (onPage) scheme.surfaceContainer else scheme.surfaceContainerHigh),
                    )
                    .clickable(enabled = cancelEnabled, role = Role.Button, onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Symbols.Close, contentDescription = stringResource(R.string.cancel), modifier = Modifier.size(20.dp), tint = scheme.onSurface)
            }
        }
    }
}

private val SplitSize = tween<IntSize>(260, easing = FastOutSlowInEasing)

private val GLINT_WIDTH = 44.dp
private const val GLINT_FADE_MS = 150

/** The glint's shape along its width, tail to edge: a smooth rise, its peak a little before the edge, a soft fall-off. */
private val GLINT_STOPS = listOf(0f to 0f, 0.35f to 0.12f, 0.6f to 0.42f, 0.8f to 0.82f, 0.9f to 1f, 0.96f to 0.85f, 1f to 0.55f)

@Composable
private fun SheetButtonLabel(
    text: String,
    busyText: String,
    busy: Boolean,
    ring: Boolean,
    color: Color,
    icon: ImageVector? = null,
    compact: Boolean = false,
    finishing: Boolean = false,
) {
    // Надпись сменяется растворением, а не подменой: кнопка — то, куда человек
    // смотрит в момент нажатия. The idle label is part of the key, so «✓ Готово» dissolves into the next one too; the
    // busy one is not, so a count that changes while busy does not.
    // The ring belongs to its own busy label: read live, it came back on the label fading out once the work ended.
    AnimatedContent(
        targetState = if (busy) (if (ring) BusyWithRing else BusyPlain) else text to icon,
        modifier = Modifier.padding(horizontal = if (compact) 12.dp else 20.dp),
        // Без обрезки по ширине: иначе новая надпись проявляется по буквам, как печатается.
        transitionSpec = {
            val change = if (finishing) fadeIn(tween(160)) togetherWith fadeOut(tween(160))
            else fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120))
            change.using(SizeTransform(clip = false))
        },
        label = "sheetButton",
    ) { state ->
        @Suppress("UNCHECKED_CAST")
        val idle = state as? Pair<String, ImageVector?>
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state === BusyWithRing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = color,
                    strokeWidth = 2.dp,
                )

                Spacer(Modifier.width(12.dp))
            }

            idle?.second?.let {
                Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
            }

            Text(
                text = idle?.first ?: busyText,
                color = color,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                // One line always: a narrowed button (its «×» out) ends the label with «…» rather than a second line.
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private object BusyWithRing
private object BusyPlain

/** Мягкость пружины заливки: шаг в пятую часть кнопки она проходит секунды за две. */
private const val FILL_STIFFNESS = 12f

/** Доливка до конца, когда загрузка удалась. */
private const val FILL_UP_MS = 250

/** Смена цветов кнопки при входе в заливку и выходе из неё. */
private const val FILL_FADE_MS = 200

/** How red a red button's glass is, before the controls' tint. */
private const val RED_GLASS = 0.5f
