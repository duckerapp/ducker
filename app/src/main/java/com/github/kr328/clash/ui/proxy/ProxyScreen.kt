package com.github.kr328.clash.ui.proxy

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.github.kr328.clash.ui.components.AirIconStroke
import com.github.kr328.clash.ui.theme.AirPalette
import com.github.kr328.clash.ui.theme.AirCardCorner
import com.github.kr328.clash.ui.theme.AirTravelColorSpring
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.AirProxyTileColors
import com.github.kr328.clash.ui.theme.AirProxyTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.proxyTiles

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import com.github.kr328.clash.ui.components.chosenGlassTint
import com.github.kr328.clash.ui.components.glassPress
import com.github.kr328.clash.ui.components.liquidGlass
import com.github.kr328.clash.ui.components.rememberGlassPress
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.theme.failureOn
import com.github.kr328.clash.ui.components.LocalGlassBackdrop
import com.github.kr328.clash.ui.components.GlassPanes
import com.github.kr328.clash.ui.components.PaneIconButton
import com.github.kr328.clash.ui.components.glassPanesOn
import com.github.kr328.clash.ui.components.paneIndication
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.tvScrollToStart
import com.github.kr328.clash.ui.components.TvLazyColumn
import com.github.kr328.clash.ui.components.tvKeys
import com.github.kr328.clash.ui.components.LocalTv
import com.github.kr328.clash.ui.components.ownLeft
import com.github.kr328.clash.ui.components.ringCorner
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import com.github.kr328.clash.ui.components.tabEntry
import com.github.kr328.clash.ui.components.keepFocus
import com.github.kr328.clash.ui.components.logoModel
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FastOutSlowInEasing
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.traversalIndex
import com.github.kr328.clash.ui.components.overscrollFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.core.model.TunnelState
import com.github.kr328.clash.R
import com.github.kr328.clash.store.DelayStore
import com.github.kr328.clash.ui.components.EmptyState
import com.github.kr328.clash.ui.components.drawDuckerSoftShadow
import com.github.kr328.clash.ui.components.PullToRefresh
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.HeaderAction
import com.github.kr328.clash.ui.components.HeaderPull
import com.github.kr328.clash.ui.components.HeaderStep
import com.github.kr328.clash.ui.components.FloatingSearch
import com.github.kr328.clash.ui.components.glassSourceOver
import com.github.kr328.clash.ui.components.rememberGlassBackdrop
import com.github.kr328.clash.ui.components.ProxySortToggle
import com.github.kr328.clash.ui.components.AirProxySortButton
import com.github.kr328.clash.ui.components.ProxyCheckButton
import com.github.kr328.clash.ui.components.SearchField
import com.github.kr328.clash.ui.components.Skeleton
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.DuckerCard as Card
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Вкладка «Прокси» (этап 4): режим работы, группы, выбор узла и проверка задержки.
 *
 * Список один, а не вкладка на группу: групп у провайдера обычно три-пять, и прокрутка
 * читается быстрее, чем переключение вкладок. Узлов при этом может быть много, поэтому
 * список ленивый.
 */
@Composable
fun ProxyScreen(
    state: ProxyState,
    onSelect: (group: String, name: String) -> Unit,
    onFavorite: (name: String) -> Unit,
    onHealthCheck: (group: String) -> Unit,
    onMode: (TunnelState.Mode) -> Unit,
    onSort: (ProxySort) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    /**
     * Группы, у которых раскрытие отличается от умолчания. Список, а не карта состояний:
     * так он переживает и уничтожение страницы, и смерть процесса, а умолчание
     * («раскрыта только первая») остаётся одним правилом ниже.
     */
    flipped: MutableList<String>,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    /** Идёт то, что запустило «потянуть, чтобы обновить» (D-92). */
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    /**
     * Whether the page is on screen, read where it is used (F-590). Off it a running check does not spin its circle: the
     * tab is composed beside home, and the circle drew a frame 60 times a second on any tab for as long as a check ran
     * (F-393).
     */
    shown: () -> Boolean = { true },
) {
    val air = LocalAirPalette.current
    val light = !LocalThemeDark.current
    val columns = if (LocalDensity.current.fontScale > 1.15f) 1 else 2
    val tv = LocalTv.current
    val scope = rememberCoroutineScope()
    // The groups unrolling or rolling up now ([Fold]), their jobs, and the rows' measured height.
    val folds = remember { mutableStateMapOf<String, Fold>() }
    val foldJobs = remember { mutableMapOf<String, Job>() }
    val rowMeasure = remember { RowMeasure() }
    // Пульт (этап 6): строка поиска висит над списком, и список целиком охватывает её — стрелка
    // вниз его не находила. Вниз из поиска — на первую группу, а если она уехала — в список.
    val listFocus = remember { FocusRequester() }
    val firstGroup = remember { FocusRequester() }
    // «Готово» of the search on a TV takes the frame to the first node found (D-377).
    val firstRow = remember { FocusRequester() }
    // The search hangs over the list, outside it: the remote looked for a neighbour inside the list first, Up from
    // the first group went to the header's sort and Down from there back to the group, so the search never took the
    // frame (D-377). Both are sent to it, and Up from it goes to the header.
    val searchFocus = remember { FocusRequester() }
    val headerFocus = remember { FocusRequester() }

    // Поиск идёт по узлам, а не по группам: человек помнит имя города, а не то,
    // в какой группе оно лежит. Группа без совпадений просто исчезает из списка.
    // Ищется и протокол — тот, что написан на карточке: «vless», «hysteria2».
    val groups = remember(state.groups, query) {
        val needle = query.trim()

        if (needle.isEmpty()) state.groups
        else state.groups.mapNotNull { group ->
            group.proxies.filter {
                it.name.contains(needle, ignoreCase = true) || it.type.contains(needle, ignoreCase = true)
            }
                .takeIf { it.isNotEmpty() }
                ?.let { group.copy(proxies = it) }
        }
    }

    val searchable = state.loaded && state.groups.isNotEmpty()
    val showMode = state.running && state.modeSwitch
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    if (air != null) {
        BackHandler(enabled = shown() && (searchFocused || query.isNotEmpty())) {
            onQuery("")
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    val start = 16.dp + contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val end = 16.dp + contentPadding.calculateEndPadding(LocalLayoutDirection.current)

    // Строка поиска всплывает над списком: в длинном списке за ней приходилось листать в
    // самый верх. В списке на её месте пусто, а сама строка рисуется поверх — одно поле, а не
    // две копии, которые делили бы фокус и клавиатуру. Пока её место в списке видно, строка
    // стоит на нём; ушло за край — выезжает при прокрутке вверх и уезжает при прокрутке вниз.
    val density = LocalDensity.current
    var viewportHeight by remember { mutableIntStateOf(0) }
    // 16 dp to the dock, as on «Подписки», whose last card carries its own 12 dp gap: the dock floats 12 dp above
    // the room the scaffold keeps for it (`DuckerScaffold`), and 16 alone left 4 dp.
    val bottomPadding = 28.dp + contentPadding.calculateBottomPadding()
    val listTop = 16.dp + contentPadding.calculateTopPadding()
    // While a group folds, a screen's height of space below the list's end, so Compose never cuts its scroll short
    // as the content shrinks: the list's own travel ([foldGroup]) brings it where it ends. Read as the list is measured,
    // so it comes and goes without recomposing the screen.
    val listPadding = remember(start, end, listTop, bottomPadding, density) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                if (layoutDirection == LayoutDirection.Ltr) start else end
            override fun calculateTopPadding() = listTop
            override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                if (layoutDirection == LayoutDirection.Ltr) end else start
            override fun calculateBottomPadding() =
                bottomPadding + if (folds.isNotEmpty()) with(density) { viewportHeight.toDp() } else 0.dp
        }
    }

    /**
     * Unrolls a group's [total] rows under its header, or rolls them up into it ([closing]): one motion of [Fold.shown]
     * that every row and everything below follow in the same layout pass. Opening, the list scrolls with it as far as
     * the rows go below the screen, up to the header. Rolling up at the list's end, the list itself brings the items
     * above down as the content shrinks. Tapped again midway, the same fold turns back from where it is.
     */
    /**
     * How far the list must come down as [name]'s [shown] rows roll up ([first]), and how far it can ([second]): its end
     * would rise above the screen's, the items beyond the screen counted at their measured heights (the headers are
     * alike, and so are the rows); no further than the list is scrolled.
     */
    fun backAfterFold(name: String, shown: Float): Pair<Float, Float> {
        val info = listState.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull() ?: return 0f to 0f
        val header = rowMeasure.header
        val row = rowMeasure.height
        if (shown <= 0f || header <= 0 || row <= 0 || rowMeasure.title <= 0) return 0f to 0f
        // Include the title and search slot, even after both have scrolled above the viewport.
        val heights = buildList {
            add(rowMeasure.title.toFloat())
            if (air != null || searchable) add(rowMeasure.search.toFloat())
            groups.forEachIndexed { index, group ->
                val fold = if (query.isBlank()) folds[group.name] else null
                // Phones start with every group closed (the owner, 01.12); the TV keeps the first open for the remote's way down.
                val open = query.isNotBlank() || ((index == 0 && tv) != (group.name in flipped))
                val rows = fold?.rows ?: if (open) (group.proxies.size + columns - 1) / columns else 0
                add((rowMeasure.headers[group.name] ?: header).toFloat())
                for (i in 0 until rows) add(fold?.let { (it.shown - i * row).coerceIn(0f, row.toFloat()) } ?: row.toFloat())
            }
        }
        if (heights.size != info.totalItemsCount) return 0f to 0f
        val below = heights.drop(last.index + 1).sum()
        // The list's own bottom padding, not the reserve a fold adds to it ([listPadding]).
        val end = info.viewportEndOffset - with(density) { bottomPadding.roundToPx() }
        val short = end - (last.offset + last.size + below - shown)
        if (short <= 0f) return 0f to 0f
        val scrolled = heights.take(listState.firstVisibleItemIndex).sum() + listState.firstVisibleItemScrollOffset
        return short to scrolled
    }

    fun foldGroup(name: String, total: Int, closing: Boolean) {
        if (total == 0) return
        val estimate = rowMeasure.height.takeIf { it > 0 } ?: with(density) {
            if (air == null) ROW_ESTIMATE.roundToPx() else (AirTileMinHeight + GroupInset).roundToPx()
        }
        val fold = folds[name] ?: run {
            // The rows a screen can show, and two more: a big group's hundreds stay out of the list meanwhile.
            val cap = minOf(total, viewportHeight / estimate + 2)
            Fold(if (closing) (cap * estimate).toFloat() else 0f, cap).also { folds[name] = it }
        }
        foldJobs.remove(name)?.cancel()
        foldJobs[name] = scope.launch {
            // The motion starts a frame after the tap: in that frame the list takes the new rows or lets them go
            // (composed, laid out and drawn for the first time when opening, 15–20 ms), and a time-based motion begun in
            // it leapt ahead by that frame's length. The rows are measured in it too.
            withFrameNanos {}
            withFrameNanos {}
            val height = rowMeasure.height.takeIf { it > 0 } ?: estimate
            val from = fold.shown
            val target = if (closing) 0f else (fold.rows * height).toFloat()
            // How far the list travels meanwhile, worked out now and gone over on the rows' own curve, so the title,
            // the search and the groups above move as smoothly as the rows (the owner, 24.11: «резковато падает
            // шапка»): rolling up, down by as much as its end would rise above the screen's; unrolling, up by as much as
            // the rows go below it, but never the header past the top. The reserve below ([listPadding]) keeps Compose
            // from cutting the scroll short meanwhile, with the keyboard up too.
            val travel = if (closing) {
                val (short, room) = backAfterFold(name, fold.shown)
                -minOf(short, room)
            } else {
                listState.layoutInfo.let { info ->
                    val head = info.visibleItemsInfo.firstOrNull { it.key == "header-$name" }
                    val end = info.viewportEndOffset - with(density) { bottomPadding.roundToPx() }
                    if (head == null) 0f
                    else (head.offset + head.size + total.toFloat() * height - end).coerceIn(0f, head.offset.toFloat().coerceAtLeast(0f))
                }
            }
            // The rows and the list's travel on one curve over one time, in whole pixels taken from it: the list moves by
            // [travel] of it, the items below the group by the rest; each of the two rounded alone, both only ever go one
            // way. A travel longer than the rows' left the items below going back a little at the end; rounded apart,
            // they went a pixel back.
            val rest = target - from - travel
            // A long travel takes longer: the last group's unrolled the list 317 px in the same 400 ms as a middle one's
            // 90, three times as fast, and the open group's nodes read as a jerk (the owner, 30.11; F-719).
            val duration = foldDuration(with(density) { abs(travel).toDp() })
            // The rows' own curve, whatever the scroll took: from what it took, the rows stopped short where the list met
            // its top, and the rest snapped away at the end.
            fun shownAt(progress: Float) = FoldEasing.transform(progress).let { from + (travel * it).roundToInt() + (rest * it).roundToInt() }
            var progress = 0f
            var moved = 0
            if (travel != 0f) {
                // In a job of its own: a finger takes the scroll from it, and the rows finish below.
                launch {
                    listState.scroll {
                        animate(0f, 1f, animationSpec = tween(duration, easing = LinearEasing)) { value, _ ->
                            progress = value
                            // Unrolling, the rows grow before the list scrolls: at the list's end the scroll had no room
                            // yet and stood a frame, then caught up with a double step (F-719). Rolling up, the list
                            // scrolls first: shrunk first, the end would pull it down by itself on top of the step.
                            if (!closing) fold.shown = shownAt(value)
                            val step = (travel * FoldEasing.transform(value)).roundToInt() - moved
                            if (step != 0) moved += scrollBy(step.toFloat()).roundToInt()
                            if (closing) fold.shown = shownAt(value)
                        }
                    }
                }.join()
            }
            if (progress < 1f) {
                // Without a travel, or after a finger took the scroll: the rows alone, on from where they are.
                val all = target - from
                animate(progress, 1f, animationSpec = tween((duration * (1f - progress)).roundToInt(), easing = LinearEasing)) { value, _ ->
                    fold.shown = if (travel == 0f) from + (all * FoldEasing.transform(value)).roundToInt() else shownAt(value)
                }
            }
            fold.shown = target
            folds.remove(name)
            foldJobs.remove(name)
        }
    }
    val search = remember(density) { FloatingSearch(with(density) { 8.dp.toPx() }) }
    var searchHeight by remember { mutableFloatStateOf(with(density) { 48.dp.toPx() }) }
    // Анимация читается только при раскладке и отрисовке строки: смена «показать/спрятать»
    // не пересобирает весь экран.
    val keepSearchOpen by rememberUpdatedState(query.isNotEmpty() || (air != null && searchFocused))
    val reveal = remember { Animatable(0f) }
    // С пульта строка не выезжает (D-158): только путала бы, пока ходишь по узлам. Стоит на своём
    // месте в начале списка; фокус пришёл на неё — список сам доезжает до начала.
    val keys by rememberUpdatedState(tvKeys())
    // Столбец, по которому пульт идёт вниз и вверх (D-161): из правого — по правому, из левого —
    // по левому. С шапки группы и с ряда на ряд (вправо с последней звёздочки) — в левый.
    val column = remember { intArrayOf(0) }

    LaunchedEffect(search) {
        snapshotFlow { !keys && (search.shown || keepSearchOpen) }.collectLatest {
            reveal.animateTo(if (it) 1f else 0f, tween(SEARCH_MS))
        }
    }
    val searchTop = 12.dp + contentPadding.calculateTopPadding()
    val searchSlotGap = if (air != null) 0.dp else ITEM_GAP

    val overscroll = overscrollFor(listState)

    /** Место строки в списке (за верхним краем — нет места) и где она была бы, выехав сверху. */
    fun Density.searchPlace(): Pair<Int, Int> {
        val info = listState.layoutInfo
        // Пружина на краю сдвигает список слоем, мимо раскладки, — строка едет вместе с ним.
        val slot = info.visibleItemsInfo.firstOrNull { it.key == SEARCH_KEY }
            ?.let { it.offset + searchSlotGap.roundToPx() + info.beforeContentPadding + (overscroll?.offset ?: 0f).toInt() }
            ?: Int.MIN_VALUE
        val hidden = -searchHeight - 1f

        return slot to (hidden + (searchTop.roundToPx() - hidden) * reveal.value).toInt()
    }

    fun Modifier.placeSearch(): Modifier = onSizeChanged { searchHeight = it.height.toFloat() }
        .offset {
            val (slot, floating) = searchPlace()
            IntOffset(0, maxOf(slot, floating))
        }
        .semantics { traversalIndex = -1f }

    // The pane glass, as on Home (F-550).
    GlassPanes {
        PullToRefresh(
            refreshing = refreshing,
            onRefresh = onRefresh,
            top = contentPadding.calculateTopPadding(),
            modifier = modifier.fillMaxSize(),
        ) {
            // The glass style: the floating search shows the list under it on the screen's backdrop: with the backdrop
            // alone its glass stood still as the cards moved beneath (the owner, 19.11).
            val tabBackdrop = LocalGlassBackdrop.current
            val listBackdrop = rememberGlassBackdrop()
            // Live only while it floats off its place: there cards pass under it. At its place, or hidden, it shows the
            // backdrop's still picture, cheaper while it rests (F-552).
            val floating by remember(density) {
                derivedStateOf { reveal.value > 0f && with(density) { searchPlace().let { (slot, floating) -> floating > slot } } }
            }

            Box(Modifier.fillMaxSize().nestedScroll(search)) {
                TvLazyColumn(
                    state = listState,
                    overscrollEffect = overscroll,
                    modifier = Modifier.fillMaxSize().glassSourceOver(listBackdrop, tabBackdrop).screenInsets().focusRequester(listFocus)
                        .onSizeChanged { viewportHeight = it.height }
                        .then(
                            if (air != null) Modifier.airGroupPanels(air, listState, listPadding, light) { overscroll?.offset ?: 0f }
                            else Modifier,
                        ),
                    // The 12 dp between the items lies inside each but the first ([ITEM_GAP]): a folding row takes its
                    // gap with it to nothing.
                    // Отступы списка, а не самого экрана: тогда карточки уходят под плавающую
                    // панель вкладок и видны в просветах по её бокам (D-74).
                    contentPadding = listPadding,
                ) {
                    item {
                        ScreenHeader(
                            stringResource(R.string.proxies_tab),
                            stackActionsWhenNeeded = air != null,
                            modifier = Modifier.onSizeChanged { rowMeasure.title = it.height }
                                .then(if (air != null) Modifier.padding(bottom = TabHeaderGap) else Modifier)
                                .then(
                                    if (tv && searchable) {
                                        Modifier.focusRequester(headerFocus).focusProperties { down = searchFocus }
                                    } else Modifier,
                                ),
                        ) {
                            if (showMode) {
                                if (air != null) {
                                    Box(Modifier.clip(CircleShape).background(air.scheme.surfaceContainer)) {
                                        GlobalChip(state.mode, onMode)
                                    }
                                } else {
                                    GlobalChip(state.mode, onMode)
                                }
                            }
                            if (air != null) {
                                AirProxySortButton(state.sort, enabled = searchable, onSort = onSort)
                            } else {
                                ProxySortToggle(state.sort, onSort)
                            }
                        }
                    }

                    if (air != null || searchable) {
                        item(key = SEARCH_KEY) {
                            Spacer(
                                Modifier.onSizeChanged { rowMeasure.search = it.height }
                                    .padding(top = searchSlotGap)
                                    .fillMaxWidth()
                                    .height(with(density) { searchHeight.toDp() }),
                            )
                        }
                    }

                    // Заглушки, а не бесконечная полоска (D-92): так же, как на главной, и ничего не
                    // крутится на невидимой странице — лента держит её собранной рядом с главной (D-91).
                    if (!state.loaded) {
                        item { Box(Modifier.padding(top = ITEM_GAP)) { ProxySkeleton() } }
                    }

                    if (state.loaded && state.groups.isEmpty()) {
                        item {
                            Box(Modifier.padding(top = ITEM_GAP)) {
                                EmptyState(
                                    icon = Symbols.Language,
                                    title = stringResource(R.string.ducker_no_proxies),
                                    message = stringResource(
                                        if (state.running) R.string.proxies_empty_direct else R.string.proxies_empty_stopped
                                    ),
                                )
                            }
                        }
                    }

                    if (state.loaded && groups.isEmpty() && state.groups.isNotEmpty()) {
                        item {
                            Box(Modifier.padding(top = ITEM_GAP)) {
                                EmptyState(
                                    icon = Symbols.Language,
                                    title = stringResource(R.string.proxy_search_empty),
                                    message = stringResource(R.string.proxy_search_empty_hint),
                                )
                            }
                        }
                    }

                    groups.forEachIndexed { index, group ->
                        // Свёрнуто по умолчанию, кроме первой группы: у провайдера их бывает пять,
                        // а узлов в каждой под десяток — развёрнутый список не помещается на экран.
                        // При поиске группы раскрыты: свёрнутый список прятал бы найденное.
                        val open = query.isNotBlank() || ((index == 0 && tv) != (group.name in flipped))
                        val rows = group.proxies.chunked(columns)
                        val fold = if (query.isBlank()) folds[group.name] else null
                        val visibleRows = when {
                            fold != null -> rows.take(fold.rows)
                            open -> rows
                            else -> emptyList()
                        }

                        item(
                            key = "header-${group.name}",
                            contentType = if (air == null) null else if (visibleRows.isEmpty()) AirGroupPart.Header else AirGroupPart.OpenHeader,
                        ) {
                            GroupHeader(
                                group = group,
                                open = open,
                                checking = shown() && state.checking == group.name,
                                checkEnabled = state.checking == null,
                                canCheck = state.canCheck,
                                onExpand = {
                                    if (group.name in flipped) flipped -= group.name else flipped += group.name
                                    if (query.isBlank()) foldGroup(group.name, rows.size, closing = open)
                                },
                                onHealthCheck = { onHealthCheck(group.name) },
                                // Пульт входит на «Прокси» на шапку первой группы: дальше вправо — замер,
                                // вниз — узлы (этап 6).
                                modifier = Modifier.onSizeChanged {
                                    rowMeasure.header = it.height
                                    rowMeasure.headers[group.name] = it.height
                                }
                                    .padding(top = ITEM_GAP)
                                    .then(if (tv) Modifier.onFocusChanged { if (it.hasFocus) column[0] = 0 } else Modifier)
                                    .then(if (index == 0) Modifier.tabEntry().focusRequester(firstGroup) else Modifier)
                                    .then(
                                        if (index == 0 && tv) Modifier.focusProperties {
                                            onExit = { if (requestedFocusDirection == FocusDirection.Up) searchFocus.requestFocus() }
                                        } else Modifier,
                                    ),
                            )
                        }

                        // Rows are keyed by position: a starred node moving up changes the cards in place
                        // rather than crossfading every row below it (D-359). While the group unrolls or rolls up,
                        // only the rows that can be seen stay in the list ([Fold.rows]).
                        itemsIndexed(
                            visibleRows,
                            // Its own prefix: "${name}-$i" of a group named "header-a" was the header key of "a-0".
                            key = { i, _ -> "row-${group.name}-$i" },
                            contentType = { i, _ ->
                                if (air == null) null else if (i == visibleRows.lastIndex) AirGroupPart.LastRow else AirGroupPart.Row
                            },
                        ) { row, proxies ->
                            val rowFold = if (query.isBlank()) folds[group.name] else null
                            ProxyRow(
                                group = group, proxies = proxies, columns = columns, column = column,
                                onSelect = onSelect, onFavorite = onFavorite,
                                narrow = if (air == null) rowFold?.let { fold ->
                                    { with(density) { fold.narrowing(row, rowMeasure, ITEM_GAP.toPx(), FOLD_NARROW.toPx()) } }
                                } else null,
                                modifier = Modifier.foldRow(rowFold, row, rowMeasure, nested = air != null)
                                    .then(
                                        if (air == null) Modifier.padding(top = ITEM_GAP)
                                        else Modifier.padding(start = GroupInset, end = GroupInset, bottom = GroupInset),
                                    )
                                    .then(if (index == 0 && row == 0) Modifier.focusRequester(firstRow) else Modifier),
                            )
                        }
                    }
                }

                if (air != null) {
                    AirProxySearch(
                        query = query,
                        onQuery = onQuery,
                        onSearchFocus = { searchFocused = it },
                        modifier = Modifier.screenInsets().padding(start = start, end = end).placeSearch(),
                    )
                } else if (searchable) {
                    SearchField(
                        value = query,
                        onValue = onQuery,
                        hint = stringResource(R.string.proxy_search),
                        next = firstRow,
                        glass = if (floating || tabBackdrop == null) listBackdrop else tabBackdrop,
                        shadowLift = {
                            with(density) {
                                val (slot, floating) = searchPlace()
                                ((floating - slot.toFloat()) / 12.dp.toPx()).coerceIn(0f, 1f)
                            }
                        },
                        modifier = Modifier.screenInsets()
                            .padding(start = start, end = end)
                            .focusRequester(searchFocus)
                            .focusProperties {
                                if (!tv) return@focusProperties

                                up = headerFocus
                                val first = groups.firstOrNull()?.let { "header-${it.name}" }
                                down = if (listState.layoutInfo.visibleItemsInfo.any { it.key == first }) firstGroup else listFocus
                            }
                            .onFocusChanged {
                                if (!it.hasFocus || !keys) return@onFocusChanged
                                // The first node found is the left one, as from a group's header.
                                column[0] = 0
                                scope.launch { listState.tvScrollToStart() }
                            }
                            .placeSearch(),
                    )
                }
            }
        }
    }
}


@Composable
private fun ProxyRow(
    group: ProxyGroupState,
    proxies: List<NodeState>,
    columns: Int,
    column: IntArray,
    onSelect: (String, String) -> Unit,
    onFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** While the row folds: how far each card stands in from its sides, in pixels ([Fold.narrowing]). */
    narrow: (() -> Float)? = null,
) {
    val tv = LocalTv.current
    // Пульт (D-158) идёт по группе строго: карточка, её звёздочка, следующая
    // карточка — и так до конца группы, с ряда на ряд. Вниз и вверх — на карточку
    // того же столбца в соседнем ряду, а нет такой — на последнюю (D-161).
    // Звёздочку стрелки сами не находят: она внутри карточки, а внутрь
    // нажимаемого Compose не водит (F-187).
    val cards = remember(proxies.size) { List(proxies.size) { FocusRequester() } }
    val stars = remember(proxies.size) { List(proxies.size) { FocusRequester() } }
    val more = proxies.last() !== group.proxies.last()
    // The name, not the group: a group is a new object whenever one of its nodes changes, and every card
    // on screen recomposed with a new tap handler during a check (F-393).
    val name = group.name

    Row(
        modifier = modifier.fillMaxWidth()
            // Высоту больше не подгоняем: имя занимает ровно две строки,
            // а тип и задержка рисуются всегда, поэтому карточки и так
            // одинаковые. С IntrinsicSize.Min при minLines нижняя строка
            // обрезалась — задержка просто пропадала.
            .selectableGroup()
            .then(
                if (tv) {
                    Modifier.focusProperties {
                        onEnter = { cards[column[0].coerceAtMost(cards.lastIndex)].requestFocus() }
                    }.focusGroup()
                } else Modifier.focusGroup(),
            ),
        horizontalArrangement = Arrangement.spacedBy(if (LocalAirPalette.current != null) GroupInset else 10.dp),
    ) {
        proxies.forEachIndexed { i, proxy ->
            ProxyOption(
                proxy = proxy,
                selected = proxy.name == group.now,
                enabled = group.selectable,
                onSelect = { onSelect(name, proxy.name) },
                onFavorite = { onFavorite(proxy.name) },
                card = cards[i],
                star = stars[i],
                previous = stars.getOrNull(i - 1),
                next = cards.getOrNull(i + 1),
                // Вправо с последней звёздочки ряда — на следующий ряд группы.
                wrap = more && i == proxies.lastIndex,
                onFocused = { column[0] = i },
                onWrap = { column[0] = 0 },
                modifier = Modifier.weight(1f).fillMaxHeight().then(
                    // Narrowed about its own middle as it goes under the card above, so its edges stay inside that
                    // card's: drawn behind it at full width, they showed past its round corners and sides.
                    if (narrow != null) Modifier.graphicsLayer {
                        val inset = narrow()
                        scaleX = if (inset > 0f && size.width > 0f) 1f - 2f * inset / size.width else 1f
                    } else Modifier,
                ),
            )
        }
        if (proxies.size < columns) Spacer(Modifier.weight(1f))
    }
}

private val GroupInset = 10.dp
private val AirTileMinHeight = 94.dp

private enum class AirGroupPart { Header, OpenHeader, Row, LastRow }

/**
 * Draws each visible group's panel behind its header and rows, as round rects the GPU fills itself. The list was once
 * clipped to the union of the panels: an arbitrary path, its mask redrawn in software and uploaded at the list's size
 * (984 × 2112 px) on every frame of a scroll or a fold, 9–12.5 ms of the render thread at 120 Hz (F-720). The rows
 * sit inside their panels; only a folding row is cut, by [foldRow], at its panel's round bottom corners.
 */
private fun Modifier.airGroupPanels(
    air: AirPalette,
    list: LazyListState,
    padding: PaddingValues,
    shadow: Boolean,
    overscroll: () -> Float,
): Modifier = drawWithCache {
    val panels = ArrayList<Rect>()
    val left = padding.calculateLeftPadding(layoutDirection).roundToPx().toFloat()
    val width = size.width - left - padding.calculateRightPadding(layoutDirection).roundToPx()
    val corner = AirCardCorner.toPx()
    val headerGap = ITEM_GAP.roundToPx()

    onDrawWithContent {
        val info = list.layoutInfo
        if (width <= 0f || info.visibleItemsInfo.isEmpty()) {
            drawContent()
            return@onDrawWithContent
        }

        panels.clear()
        val origin = info.beforeContentPadding + overscroll()
        var top = Float.NaN
        var bottom = 0f

        fun finishPanel() {
            if (top.isNaN()) return
            if (bottom > top) {
                val rect = Rect(left, top, left + width, bottom)
                if (shadow) drawDuckerSoftShadow(rect, corner)
                panels += rect
            }
            top = Float.NaN
        }

        for (item in info.visibleItemsInfo) {
            val y = item.offset + origin
            when (item.contentType) {
                AirGroupPart.Header, AirGroupPart.OpenHeader -> {
                    finishPanel()
                    top = y + headerGap
                    bottom = y + item.size
                    if (item.contentType == AirGroupPart.Header) finishPanel()
                }
                AirGroupPart.Row, AirGroupPart.LastRow -> {
                    // A visible middle row has no top corner in this viewport.
                    if (top.isNaN()) top = minOf(y, -corner)
                    bottom = y + item.size
                    if (item.contentType == AirGroupPart.LastRow) finishPanel()
                }
                else -> finishPanel()
            }
        }
        // The final visible item can precede the group's real bottom.
        if (!top.isNaN()) {
            bottom = maxOf(bottom, size.height + corner)
            finishPanel()
        }

        val fill = air.scheme.surfaceContainer
        val radius = CornerRadius(corner)
        for (rect in panels) drawRoundRect(fill, rect.topLeft, rect.size, radius)
        drawContent()
    }
}

private const val SEARCH_KEY = "search"
private const val SEARCH_MS = 180

/**
 * Global/Rules в шапке (D-136, D-143): всегда залит и показывает текущий режим. Нажатие
 * переключает режим, надпись сменяется плавно — без заливки «выключено» было непонятно, что
 * сейчас включено.
 */
@Composable
private fun GlobalChip(mode: TunnelState.Mode?, onMode: (TunnelState.Mode) -> Unit) {
    val global = mode == TunnelState.Mode.Global
    val air = LocalAirPalette.current
    val toggle = { onMode(if (global) TunnelState.Mode.Rule else TunnelState.Mode.Global) }
    val label: @Composable () -> Unit = {
        AnimatedContent(
            targetState = global,
            transitionSpec = {
                fadeIn(tween(MODE_IN_MS, delayMillis = MODE_OUT_MS)) togetherWith fadeOut(tween(MODE_OUT_MS))
            },
            label = "mode",
        ) {
            val title = stringResource(if (it) R.string.mode_global else R.string.mode_rule)
            if (air != null) {
                FitLabel(
                    title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = air.graphite,
                )
            } else {
                Text(title)
            }
        }
    }

    if (air != null) {
        // The bare word, as the sort icon beside it: the round icon button squeezed «Rules» into an oval (the owner,
        // 01.12: «убери круг»). A press still lights a pill as wide as the word.
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier.height(48.dp)
                .clickable(interaction, indication = null, enabled = mode != null, role = Role.Button, onClick = toggle),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.height(32.dp).clip(CircleShape)
                    .indication(interaction, LocalIndication.current).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { label() }
        }
        return
    }

    // On the pane glass in the chosen card's glass, as the bell (F-579): the solid accent pill stood out of the glass
    // (the owner, 23.11). It swells under a finger, without a ripple.
    val backdrop = LocalGlassBackdrop.current
    if (backdrop != null && glassPanesOn()) {
        val scheme = MaterialTheme.colorScheme
        val press = rememberGlassPress()
        Box(
            Modifier.minimumInteractiveComponentSize()
                .height(32.dp)
                .graphicsLayer { alpha = if (mode != null) 1f else 0.38f }
                .glassPress(press?.takeIf { mode != null }, own = true)
                .liquidGlass(backdrop, base = scheme.background, tint = chosenGlassTint(), shape = CircleShape, press = press, fixedTint = true)
                .clip(CircleShape)
                .clickable(enabled = mode != null, role = Role.Button, interactionSource = null, indication = null) {
                    toggle()
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides scheme.onPrimaryContainer,
                LocalTextStyle provides MaterialTheme.typography.labelLarge,
            ) { label() }
        }
        return
    }

    AssistChip(
        enabled = mode != null,
        onClick = toggle,
        label = label,
        shape = MaterialTheme.shapes.extraLarge,
        border = null,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primary,
            labelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

private const val MODE_OUT_MS = 90
private const val MODE_IN_MS = 150

@Composable
private fun GroupHeader(
    group: ProxyGroupState,
    open: Boolean,
    checking: Boolean,
    checkEnabled: Boolean,
    canCheck: Boolean,
    onExpand: () -> Unit,
    onHealthCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Пульт (этап 6): кружок замера лежит внутри нажимаемой шапки, а внутрь нажимаемого стрелки
    // не заходят (F-187), — вправо на него и обратно ведём явно.
    val head = remember { FocusRequester() }
    val ping = remember { FocusRequester() }
    val tv = LocalTv.current

    val expandLabel = stringResource(if (open) R.string.ducker_collapse_group else R.string.ducker_expand_group)
    val air = LocalAirPalette.current
    val softControl = air != null && !tv
    val shape = if (air != null) RectangleShape else MaterialTheme.shapes.large
    val press = if (air != null) remember { MutableInteractionSource() } else null

    // The header is the card's own click, so under the pane glass the card swells for it but not for the check's.
    Card(
        modifier.fillMaxWidth().focusGroup(),
        colors = if (air != null) CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = air.scheme.onSurface,
        ) else CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = shape,
        surfaceModifier = Modifier.clip(shape)
            // The card's 24 dp: by its size the frame took the usual 20 and stood off the card's corners.
            .then(if (tv) Modifier.ringCorner(24.dp) else Modifier)
            .focusRequester(head)
            .focusProperties { if (tv && canCheck) end = ping }
            .clickable(
                interactionSource = press,
                indication = if (air == null) paneIndication() else null,
                role = Role.Button,
                onClickLabel = expandLabel,
                onClick = onExpand,
            ),
        ownClick = true,
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Без подложки: картинку группы задаёт провайдер, её поля и форму мы не
                // знаем, и любая плашка под ней вылезает по краям. Не загрузилась — глобус,
                // а не пустое место.
                var failed by remember(group.icon) { mutableStateOf(false) }
                val icon = remember(group.icon) { logoModel(group.icon) }

                if (icon != null && !failed) {
                    // Air: 30 dp keeps the picture's top level with the name's capitals (the owner, 30.11).
                    AsyncImage(model = icon, contentDescription = null,
                        modifier = Modifier.size(if (air != null) 30.dp else 34.dp), onError = { failed = true })
                } else {
                    Icon(Symbols.Language, contentDescription = null,
                        modifier = Modifier.size(28.dp), tint = air?.graphite ?: MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    val title = MaterialTheme.typography.titleMedium

                    // A name on two lines with the style's leading (1.5) read as two separate lines; tighter here,
                    // while one line keeps its old height and place. The old line is the font size times the style's
                    // ratio, as text lays it out: under a larger font `lineHeight.toDp()` scales 24 sp less than 16.
                    val line = with(LocalDensity.current) {
                        (title.fontSize.toPx() * title.lineHeight.value / title.fontSize.value).toDp()
                    }

                    Text(
                        group.name.isolated(),
                        modifier = Modifier.heightIn(min = line).wrapContentHeight(),
                        style = title.copy(lineHeight = 1.25.em),
                        // Air: a touch firmer than Medium (the owner, 30.11).
                        fontWeight = if (air != null) FontWeight(550) else FontWeight.Medium,
                        maxLines = if (softControl) 2 else Int.MAX_VALUE,
                        overflow = if (softControl) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                    Text(
                        group.now.isolated(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (softControl) 1 else Int.MAX_VALUE,
                        overflow = if (softControl) TextOverflow.Ellipsis else TextOverflow.Clip,
                    )
                    // У групп, которые выбирают сами, узлы не нажимаются — говорим об
                    // этом здесь, иначе выглядит как сломанное нажатие. A plain group's node count said nothing useful
                    // (the owner, 19.11).
                    if (!group.selectable) {
                        Text(
                            text = stringResource(R.string.group_auto, group.proxies.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (softControl) {
                    AirProxyGroupControl(
                        open = open,
                        checking = checking,
                        checkEnabled = canCheck && checkEnabled,
                        onExpand = onExpand,
                        onCheck = onHealthCheck,
                    )
                } else {
                    // The check and the arrow closer, 8 dp between their glass circles: the name took two lines. Air's too (the owner,
                    // 23.11).
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Замер — кружком рядом со стрелкой, а не кнопкой во всю ширину (D-120): та
                        // занимала строку в каждой раскрытой группе. Замерять нечем, пока ядро не работает.
                        if (canCheck) {
                            ProxyCheckButton(
                                checking = checking,
                                enabled = checkEnabled,
                                onClick = onHealthCheck,
                                // Its own Left: the header holds it, and the page sent Left to the dock.
                                modifier = Modifier.focusRequester(ping).then(if (tv) Modifier.ownLeft(head) else Modifier),
                            )
                        }
                        // On the pane glass a round glass button beside the check, as Home's buttons on its cards; else the bare arrow
                        // of the header's own click.
                        val arrow = if (open) Symbols.KeyboardArrowUp else Symbols.KeyboardArrowDown
                        if (glassPanesOn()) {
                            PaneIconButton(onClick = onExpand) { Icon(arrow, contentDescription = expandLabel) }
                        } else {
                            Icon(arrow, contentDescription = null, tint = air?.graphite ?: MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            if (press != null) {
                Box(
                    Modifier.matchParentSize().padding(horizontal = 6.dp, vertical = 4.dp)
                        .clip(CircleShape)
                        .indication(press, ripple()),
                )
            }
        }
    }
}

/**
 * Раскрытие групп (D-120), with [ProxyScreen]'s `foldGroup`: a group's rows unroll under its header and roll up into it,
 * the rows below following in the same layout pass (the owner, 24.11: the rows faded in and out where they stood while
 * the headers below slid over them on springs of their own, items from beyond the screen came in at other times, and the
 * list then scrolled after them by itself; F-591). [shown] — the pixels of the rows that show, one row after another
 * from the top; [rows] — how many rows the list keeps meanwhile.
 */
private class Fold(shown: Float, val rows: Int) {
    var shown by mutableFloatStateOf(shown)

    /**
     * How far [row]'s cards stand in from their sides: [most] once they are [NARROW_BY] of their height under the item
     * above, eased in from none as they go under, and out again as they come out (the owner's idea, 24.11).
     */
    fun narrowing(row: Int, measure: RowMeasure, gap: Float, most: Float): Float {
        val full = measure.height.toFloat()
        val card = full - gap
        if (card <= 0f) return 0f
        val out = (shown - row * full).coerceIn(0f, full).coerceAtMost(card)
        val under = ((1f - out / card) / NARROW_BY).coerceIn(0f, 1f)
        return most * under * under * (3f - 2f * under)
    }
}

/**
 * The rows' and the group headers' heights with their gap, as last measured: all rows are alike (two lines of name, the
 * type and the delay); [header] is the last header's, for one not measured yet.
 */
private class RowMeasure {
    var height = 0
    var header = 0
    /**
     * Each group's header as measured: not all alike — a group that picks by itself carries a line more («Узлов: 8 ·
     * автовыбор»), a long name two lines. Counted as one, a group's travel below it fell short by that line, and the
     * title and the search snapped the rest down as the fold ended (the owner, 24.11).
     */
    val headers = HashMap<String, Int>()
    /** The screen's title and the search's slot, the items above the groups. */
    var title = 0
    var search = 0
}

/**
 * A row of a folding group takes only its share of [Fold.shown] of the list, one row after another, and slides out from
 * behind the item above, drawn under it ([zIndex]) and whole — its round corners and its shadow — but where that item's
 * card covers it: cut straight along the slot's top, the rows had sharp torn edges and lay over the header's shadow
 * (the owner, 24.11). Without a fold, the row as it is.
 */
private fun Modifier.foldRow(fold: Fold?, row: Int, measure: RowMeasure, nested: Boolean): Modifier =
    (if (fold == null) this else if (nested) drawWithCache {
        // The slot, its bottom corners the panel's: the row cut at the slot's bottom is the panel's bottom while it
        // unrolls. One round rect, which the GPU clips itself; its top corners stand above the slot.
        val corner = AirCardCorner.toPx()
        val slot = Path().apply {
            addRoundRect(RoundRect(Rect(0f, -corner, size.width, size.height), CornerRadius(corner)))
        }
        onDrawWithContent { if (size.height > 0f) clipPath(slot) { this@onDrawWithContent.drawContent() } }
    } else zIndex(-1f - row).drawWithContent {
        // A row not out yet is not drawn at all: cut to nothing, its glass panes still rendered their layers, and a
        // fold on glass took twice the GPU of a scroll.
        if (size.height <= 0f) return@drawWithContent
        // The card above: the group's header over the first row, the row before over the others. Cut a corner's
        // height below its top, so nothing shows past it; its own corners at the bottom show the row behind.
        val gap = ITEM_GAP.toPx()
        val above = if (row == 0) measure.header else measure.height
        val room = 16.dp.toPx()
        val top = if (above > 0) -(above - gap) + FOLD_CORNER.toPx() else 0f
        clipRect(left = -room, top = top, right = size.width + room, bottom = size.height + room) {
            this@drawWithContent.drawContent()
        }
    }).layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val full = placeable.height
        measure.height = full
        val shown = if (fold == null) full else (fold.shown - row * full).coerceIn(0f, full.toFloat()).roundToInt()
        layout(placeable.width, shown) { placeable.place(0, if (nested) 0 else shown - full) }
    }

/**
 * How far each card of a folding row narrows on either side as it goes under the card above, and how much of its height
 * must be under by then.
 */
private val FOLD_NARROW = 6.dp
// 0.4 narrowed a lone row (a group of two nodes) in the quick middle of its fold, too sharply (the owner, 24.11).
private const val NARROW_BY = 0.75f

/** A group's unroll and roll-up, and the list's travel with it: 320 ms moved the title too fast (the owner, 24.11). */
private const val FOLD_MS = 400

/** [FOLD_MS] while the list travels up to 40 dp, then 3 ms more for each dp beyond, at most 650 ms. */
private fun foldDuration(travel: Dp): Int = FOLD_MS + ((travel.value - 40f) * 3f).roundToInt().coerceIn(0, 250)
private val FoldEasing = FastOutSlowInEasing

/** Below the top of the card above a folding row, how far it is cut: past the card's round corners. */
private val FOLD_CORNER = 24.dp

/** A row's height before any was measured: a card of two lines of name, the type and the delay, and the gap. */
private val ROW_ESTIMATE = 96.dp

/** The space above each item of «Прокси»'s list but the first, inside the item. */
private val ITEM_GAP = 12.dp

// One message at a time: OK pressed again replaces it instead of queuing the same text for seconds.
private var groupToast: Toast? = null

private fun groupPicks(context: Context) {
    groupToast?.cancel()
    groupToast = Toast.makeText(context.applicationContext, R.string.group_picks_itself, Toast.LENGTH_SHORT).apply { show() }
}

private val FavoriteCornerShape = GenericShape { size, direction ->
    val end = if (direction == LayoutDirection.Ltr) size.width else 0f
    moveTo(end, 0f)
    lineTo(size.width - end, 0f)
    arcTo(
        rect = Rect(end - size.width, -size.height, end + size.width, size.height),
        startAngleDegrees = if (direction == LayoutDirection.Ltr) 180f else 0f,
        sweepAngleDegrees = if (direction == LayoutDirection.Ltr) -90f else 90f,
        forceMoveTo = false,
    )
    close()
}

private val ProxyTileText = PlatformTextStyle(includeFontPadding = false)
internal val ProxyTileCheck = ImageVector.Builder("Proxy tile check", 11.dp, 11.dp, 11f, 11f)
    .path(
        stroke = SolidColor(Color.Black),
        // Air's icon stroke at 11 dp (D-611), was 2.3 dp: «галочка … жирновато» (the owner, 30.11).
        strokeLineWidth = AirIconStroke.value,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(1.5f, 5.2f)
        lineTo(4.4f, 8.25f)
        lineTo(9.5f, 2.75f)
    }.build()

@Composable
private fun ProxyOption(
    proxy: NodeState,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onFavorite: () -> Unit,
    /** Пульт: сама карточка и её звёздочка, звёздочка слева и карточка справа в том же ряду. */
    card: FocusRequester,
    star: FocusRequester,
    previous: FocusRequester?,
    next: FocusRequester?,
    /** Вправо со звёздочки — на следующий ряд: карточка последняя в ряду, но не в группе. */
    wrap: Boolean,
    /** Фокус на карточке или её звёздочке; переход на следующий ряд вот-вот случится. */
    onFocused: () -> Unit,
    onWrap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val tv = LocalTv.current
    val air = LocalAirPalette.current
    val tile = air?.proxyTiles(LocalThemeDark.current)
    val scheme = MaterialTheme.colorScheme
    val shape = if (tile != null) AirProxyTileShape else MaterialTheme.shapes.medium
    val glyph = if (tile != null) 15.dp else 20.dp
    val horizontalPad = 12.dp
    val verticalPad = if (tile != null) 10.dp else 12.dp
    val starTarget = if (tile != null) 48.dp else 56.dp
    val starStart = starTarget - glyph - horizontalPad
    val starBottom = starTarget - glyph - verticalPad
    val starIndication = if (tile == null) LocalIndication.current else null
    val context = LocalContext.current
    // Along the row: to the left in a right-to-left language.
    val onward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight

    Card(
        modifier = modifier,
        surfaceModifier = Modifier.clip(shape)
            .then(if (tv) Modifier.onFocusChanged { if (it.hasFocus) onFocused() } else Modifier)
            .focusRequester(card)
            .focusProperties {
                if (!tv) return@focusProperties

                // Start and end: the star and the neighbours change sides in a right-to-left language.
                end = star
                if (previous != null) start = previous
            }
            // В группе, которая выбирает сама, узлы не нажимаются — но с пульта фокус берут, иначе
            // он проваливался сквозь них на звёздочки (D-158). OK on one says why nothing happens:
            // silence read as a broken button.
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = paneIndication(),
                enabled = keepFocus(enabled),
                role = Role.RadioButton,
                onClick = { if (enabled) onSelect() else groupPicks(context) },
            ),
        shape = shape,
        border = null,
        // Swells for a touch on the card, not on its star.
        ownClick = true,
        colors = if (tile != null) CardDefaults.cardColors(
            containerColor = animateColorAsState(
                if (selected) tile.selectedSurface else tile.surface,
                AirTravelColorSpring,
                label = "Proxy tile fill",
            ).value,
            contentColor = scheme.onSurface,
        ) else CardDefaults.cardColors(
            containerColor = if (selected) scheme.primaryContainer else scheme.surface,
        ),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (tile != null) Modifier.defaultMinSize(minHeight = AirTileMinHeight) else Modifier)
                .padding(horizontal = horizontalPad, vertical = verticalPad),
            verticalArrangement = if (tile != null) Arrangement.SpaceBetween else Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val nameStyle = MaterialTheme.typography.bodyMedium.named()
                Text(
                    text = proxy.name.asName(),
                    modifier = Modifier.weight(1f),
                    style = if (tile != null) nameStyle.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        platformStyle = ProxyTileText,
                    ) else nameStyle,
                    fontWeight = when {
                        selected && tile != null -> FontWeight.SemiBold
                        selected || tile != null -> FontWeight.Medium
                        else -> FontWeight.Normal
                    },
                    color = if (tile != null) animateColorAsState(
                        if (selected) tile.selectedName else tile.name,
                        AirTravelColorSpring,
                        label = "Proxy tile name",
                    ).value else Color.Unspecified,
                    // A fixed number of lines keeps the lazy rows at one height.
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Keep the favorite action in a fixed slot beside the name.
                Icon(
                    imageVector = if (proxy.favorite) Symbols.Star else Symbols.StarOutline,
                    contentDescription = stringResource(if (proxy.favorite) R.string.unfavorite else R.string.favorite),
                    modifier = Modifier.size(glyph)
                        // Anchor the larger sector to the card's top/end without growing the icon slot.
                        // The real clipped target also keeps surrounding star taps off the card.
                        .then(if (tv) Modifier else Modifier.layout { measurable, _ ->
                            val icon = glyph.roundToPx()
                            val placeable = measurable.measure(
                                Constraints.fixed(
                                    icon + starStart.roundToPx() + horizontalPad.roundToPx(),
                                    icon + verticalPad.roundToPx() + starBottom.roundToPx(),
                                ),
                            )
                            layout(icon, icon) {
                                placeable.placeRelative(-starStart.roundToPx(), -verticalPad.roundToPx())
                            }
                        })
                        .focusRequester(star)
                        // Left to its own card, as the subscription row's «⋯»: the first column's card holds the
                        // star, and the page sent Left to the dock.
                        .then(if (tv) Modifier.ownLeft(card) else Modifier)
                        .focusProperties {
                            if (!tv) return@focusProperties

                            if (next != null) end = next
                        }
                        .onPreviewKeyEvent {
                            if (!tv || !wrap || it.key != onward || it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                            // Ряд ниже может быть ещё не собран — туда ведёт обычный поиск вниз,
                            // а вход в ряд ставит на его левую карточку.
                            onWrap()
                            focusManager.moveFocus(FocusDirection.Down)
                            true
                        }
                        .clip(if (tv) MaterialTheme.shapes.small else FavoriteCornerShape)
                        .toggleable(
                            value = proxy.favorite,
                            interactionSource = null,
                            indication = starIndication,
                            role = Role.Checkbox,
                            onValueChange = { onFavorite() },
                        )
                        .then(
                            if (tv) Modifier else Modifier.padding(
                                start = starStart, top = verticalPad, end = horizontalPad, bottom = starBottom,
                            ),
                        ),
                    tint = if (tile != null) animateColorAsState(
                        if (proxy.favorite) tile.favorite else tile.favoriteOutline,
                        AirTravelColorSpring,
                        label = "Proxy favorite",
                    ).value else if (proxy.favorite) LocalContentColor.current
                    else LocalContentColor.current.copy(alpha = 0.4f),
                )
            }
            val protocol = proxy.type.ifEmpty { stringResource(R.string.value_unknown) }
            val failed = proxy.delay == DelayStore.NO_ANSWER
            val delay = when {
                proxy.delay >= DelayStore.SLOW -> stringResource(R.string.delay_slow, proxy.delay / 1000)
                proxy.delay > 0 -> stringResource(R.string.delay_ms, proxy.delay)
                failed -> stringResource(R.string.delay_failed)
                else -> stringResource(R.string.value_unknown)
            }
            if (tile != null) {
                Spacer(Modifier.height(8.dp))
                AirProxyTileDetails(protocol, delay, selected, tile)
            } else {
                Text(
                    text = protocol,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = delay,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (failed) failureOn(LocalContentColor.current) else LocalContentColor.current,
                    )
                }
            }
        }
    }
}

@Composable
private fun AirProxyTileDetails(protocol: String, delay: String, selected: Boolean, colors: AirProxyTileColors) {
    val badgeColor by animateColorAsState(colors.badge, AirTravelColorSpring, label = "Proxy selection circle")
    val checkColor by animateColorAsState(colors.check, AirTravelColorSpring, label = "Proxy selection check")

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = protocol,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 10.sp,
                platformStyle = ProxyTileText,
            ),
            fontWeight = FontWeight.Normal,
            color = animateColorAsState(colors.protocol, AirTravelColorSpring, label = "Proxy protocol").value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier.fillMaxWidth().height(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = delay,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    platformStyle = ProxyTileText,
                ),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = animateColorAsState(
                    if (selected) colors.selectedDelay else colors.delay,
                    AirTravelColorSpring,
                    label = "Proxy delay",
                ).value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier.size(18.dp).background(if (selected) badgeColor else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        ProxyTileCheck,
                        contentDescription = null,
                        modifier = Modifier.size(11.dp),
                        tint = checkColor,
                    )
                }
            }
        }
    }
}

/** Заглушка списка узлов: поиск, карточка группы и пара рядов узлов (D-92). */
@Composable
private fun ProxySkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Skeleton(height = 48.dp)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Skeleton(height = 40.dp, width = 40.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Skeleton(height = 18.dp, width = 170.dp)
                        Skeleton(height = 12.dp, width = 110.dp)
                    }
                }

                Skeleton(height = 36.dp)
            }
        }

        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Skeleton(height = 16.dp, width = 110.dp)
                            Skeleton(height = 12.dp, width = 50.dp)
                            Skeleton(height = 18.dp, width = 60.dp)
                        }
                    }
                }
            }
        }
    }
}

