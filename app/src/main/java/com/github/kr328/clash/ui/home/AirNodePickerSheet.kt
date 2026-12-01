package com.github.kr328.clash.ui.home

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.derivedStateOf
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.overlay
import com.github.kr328.clash.ui.components.FloatingSheetShown
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.store.DelayStore
import com.github.kr328.clash.ui.components.ArrowUpDown
import com.github.kr328.clash.ui.components.DuckerSheet
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.proxy.NodeState
import com.github.kr328.clash.ui.proxy.ProxyGroupState
import com.github.kr328.clash.ui.proxy.ProxyState
import com.github.kr328.clash.ui.proxy.PingSymbol
import com.github.kr328.clash.ui.proxy.ProxyTileCheck
import com.github.kr328.clash.ui.theme.AirProxyTileShape
import com.github.kr328.clash.ui.theme.AirPalette
import com.github.kr328.clash.ui.theme.AirProxyTileColors
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.proxyTiles
import kotlinx.coroutines.delay

@Composable
internal fun AirNodePickerSheet(
    open: Boolean,
    state: ProxyState,
    group: ProxyGroupState?,
    air: AirPalette,
    onPick: (String, String) -> Unit,
    onSort: (ProxySort) -> Unit,
    onCheck: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var showSortFeedback by remember { mutableStateOf(false) }
    var sortFeedbackTick by remember { mutableIntStateOf(0) }
    val grid = rememberLazyGridState()
    val nodes = remember(group?.proxies, query) {
        val needle = query.trim()
        val all = group?.proxies.orEmpty()
        if (needle.isEmpty()) all else all.filter { it.name.contains(needle, true) || it.type.contains(needle, true) }
    }

    val firstNode = nodes.firstOrNull()?.name
    var previousFirstNode by remember { mutableStateOf(firstNode) }
    if (firstNode != previousFirstNode) {
        SideEffect {
            previousFirstNode = firstNode
            // A grid at the top should reveal the new first row when sorting or starring a node.
            if (grid.firstVisibleItemIndex == 0 && grid.firstVisibleItemScrollOffset == 0) {
                grid.requestScrollToItem(0)
            }
        }
    }
    LaunchedEffect(group?.name, query) { grid.requestScrollToItem(0) }
    // Kept composed while closed: the dock steps away from its opening to the end of its exit, as under other sheets.
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) leaving = true }
    FloatingSheetShown(open || leaving)
    LaunchedEffect(sortFeedbackTick) {
        if (sortFeedbackTick != 0) {
            delay(1600)
            showSortFeedback = false
        }
    }

    DuckerSheet(
        open = open,
        title = null,
        busy = false,
        onDismiss = onDismiss,
        onClosed = {
            leaving = false
            isSearchOpen = false
            query = ""
            showSortFeedback = false
            grid.requestScrollToItem(0)
            onClosed()
        },
        scrollable = false,
        compact = true,
        maxHeightFraction = 0.78f,
        keep = true,
        floating = true,
        floatingShadow = true,
    ) {
        val checking = open && group != null && state.checking == group.name
        PickerHeader(
            searchOpen = isSearchOpen,
            query = query,
            onQuery = { query = it },
            onOpenSearch = { isSearchOpen = true },
            onCloseSearch = {
                isSearchOpen = false
                query = ""
            },
            sort = state.sort,
            sortFeedback = state.sort.takeIf { showSortFeedback },
            onSort = {
                onSort(if (state.sort == ProxySort.Delay) ProxySort.Default else ProxySort.Delay)
                showSortFeedback = true
                sortFeedbackTick++
            },
            checking = checking,
            canCheck = group != null && state.canCheck && state.checking == null,
            onCheck = { group?.let { onCheck(it.name) } },
        )

        val colors = air.proxyTiles(LocalThemeDark.current)
        val fill = MaterialTheme.colorScheme.surfaceContainer
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = grid,
            modifier = Modifier.fillMaxWidth()
                .selectableGroup()
                .drawWithCache {
                    val edge = 18.dp.toPx().coerceAtMost(size.height)
                    if (edge == 0f) return@drawWithCache onDrawWithContent { drawContent() }

                    val fadeTop = size.height - edge
                    val brush = Brush.verticalGradient(
                        listOf(fill.copy(alpha = 0f), fill),
                        startY = fadeTop,
                        endY = size.height,
                    )
                    onDrawWithContent {
                        drawContent()
                        if (grid.canScrollForward) {
                            val info = grid.layoutInfo
                            val last = info.visibleItemsInfo.lastOrNull()
                            val remaining = if (last?.index == info.totalItemsCount - 1) {
                                (last.offset.y + last.size.height + info.afterContentPadding - info.viewportEndOffset).toFloat()
                            } else edge
                            drawRect(
                                brush, topLeft = Offset(0f, fadeTop), size = Size(size.width, edge),
                                alpha = (remaining / edge).coerceIn(0f, 1f),
                            )
                        }
                    }
                },
            contentPadding = PaddingValues(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            overscrollEffect = null,
        ) {
            if (nodes.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 64.dp), contentAlignment = Alignment.Center) {
                        if (state.loaded) {
                            Text(
                                stringResource(R.string.proxy_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            } else {
                items(nodes, key = { "node-${it.name}" }) { node ->
                    PickerTile(
                        node = node,
                        selected = node.name == group?.now,
                        enabled = group?.selectable == true,
                        colors = colors,
                        onClick = { group?.let { onPick(it.name, node.name) } },
                        onFavorite = { onFavorite(node.name) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerHeader(
    searchOpen: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    sort: ProxySort,
    sortFeedback: ProxySort?,
    onSort: () -> Unit,
    checking: Boolean,
    canCheck: Boolean,
    onCheck: () -> Unit,
) {
    val control = 38.dp
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val requester = remember { FocusRequester() }

    // «×» folds the search at once, but the field keeps its focus until the keyboard has gone: let go together, Gboard
    // changed its height mid-move, stopped 96 px short of the bottom and its top bar vanished in one frame (F-730).
    // Back, which hides the keyboard first, never showed it.
    val imeUp by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    fun closeSearch() {
        if (imeUp) keyboard?.hide() else focus.clearFocus(force = true)
        onCloseSearch()
    }
    LaunchedEffect(searchOpen) {
        if (searchOpen) return@LaunchedEffect
        withTimeoutOrNull(700) { snapshotFlow { imeUp }.first { !it } }
        focus.clearFocus(force = true)
    }
    val fieldShown = searchOpen || imeUp

    BackHandler(enabled = searchOpen) { closeSearch() }
    LaunchedEffect(searchOpen, ime, density) {
        if (!searchOpen) return@LaunchedEffect

        // Android gives Back to a visible IME first. Fold search when that IME retreats.
        var sawIme = false
        snapshotFlow { ime.getBottom(density) > 0 }.collect { visible ->
            if (visible) sawIme = true
            else if (sawIme) closeSearch()
        }
    }

    val baseMotion = if (searchOpen) tween<Float>(140, easing = FastOutSlowInEasing)
    else tween(180, delayMillis = 90, easing = FastOutSlowInEasing)
    val baseAlpha by animateFloatAsState(if (searchOpen) 0f else 1f, baseMotion, label = "Picker header opacity")
    val baseScale by animateFloatAsState(if (searchOpen) 0.96f else 1f, baseMotion, label = "Picker header scale")

    BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp)) {
        val searchWidth by animateDpAsState(
            if (searchOpen) maxWidth else control,
            tween(if (searchOpen) 260 else 240, easing = FastOutSlowInEasing),
            label = "Picker search width",
        )
        Row(
            Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = 46.dp)
                .graphicsLayer {
                    alpha = baseAlpha
                    scaleX = baseScale
                    scaleY = baseScale
                }
                .then(if (searchOpen) Modifier.semantics { hideFromAccessibility() } else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                AnimatedContent(
                    targetState = sortFeedback,
                    transitionSpec = {
                        (
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) + slideInVertically(tween(180)) { it / 5 })
                                togetherWith
                                (fadeOut(tween(160, easing = FastOutSlowInEasing)) + slideOutVertically(tween(160)) { -it / 5 })
                        ).using(SizeTransform(clip = false))
                    },
                    label = "Picker title and sort feedback",
                ) { status ->
                    Text(
                        stringResource(
                            when (status) {
                                ProxySort.Delay -> R.string.node_picker_sort_ping
                                ProxySort.Default -> R.string.sort_default
                                else -> R.string.all_nodes
                            },
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                Modifier.height(control).clip(CircleShape).background(scheme.surfaceContainerHigh),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pulse = if (checking) {
                    rememberInfiniteTransition(label = "Picker ping").animateFloat(
                        initialValue = 1f, targetValue = 0.35f,
                        animationSpec = infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "Ping icon opacity",
                    )
                } else null
                PickerIconButton(
                    icon = PingSymbol,
                    label = stringResource(if (checking) R.string.checking else R.string.node_picker_ping),
                    enabled = canCheck && !searchOpen,
                    onClick = onCheck,
                    tint = scheme.onSurfaceVariant.copy(alpha = if (canCheck || checking) 1f else 0.4f),
                    iconOpacity = { pulse?.value ?: 1f },
                )
                VerticalDivider(
                    Modifier.height(16.dp),
                    thickness = 1.dp,
                    color = LocalAirPalette.current.overlay(dark, if (dark) 0.10f else 0.08f),
                )
                PickerIconButton(
                    ArrowUpDown, stringResource(R.string.node_picker_sort), !searchOpen, onSort,
                    tint = if (sort == ProxySort.Delay) scheme.onSurface else scheme.onSurfaceVariant,
                )
            }
        }

        Box(
            Modifier.align(Alignment.CenterEnd).width(searchWidth).height(control)
                .clip(CircleShape).background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.CenterEnd,
        ) {
            AnimatedVisibility(
                visible = !searchOpen,
                enter = fadeIn(tween(150, delayMillis = 90)),
                exit = fadeOut(tween(90)),
                label = "Picker search button",
            ) {
                PickerIconButton(
                    Symbols.Search, stringResource(R.string.proxy_search), !searchOpen, onOpenSearch,
                    tint = scheme.onSurfaceVariant,
                )
            }
            val fieldAlpha by animateFloatAsState(if (searchOpen) 1f else 0f, tween(90), label = "Picker search field opacity")
            AnimatedVisibility(
                visible = fieldShown,
                enter = fadeIn(tween(150, delayMillis = 90)),
                exit = fadeOut(tween(90)),
                label = "Picker search input",
            ) {
                Row(
                    Modifier.fillMaxSize().graphicsLayer { alpha = fieldAlpha }.padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hint = stringResource(R.string.proxy_search)
                    BasicTextField(
                        value = query,
                        onValueChange = { if (searchOpen) onQuery(it) },
                        modifier = Modifier.weight(1f).focusRequester(requester).semantics { contentDescription = hint },
                        // Not read-only while held: a change of it restarts the keyboard's input, as bad as letting go.
                        enabled = fieldShown,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                        cursorBrush = SolidColor(scheme.onSurface),
                        decorationBox = { field ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) Text(
                                    hint,
                                    modifier = Modifier.clearAndSetSemantics {},
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                )
                                field()
                            }
                        },
                    )
                    PickerIconButton(
                        Symbols.Close,
                        stringResource(if (query.isEmpty()) R.string.config_result_close else R.string.search_clear),
                        searchOpen,
                        { if (query.isEmpty()) closeSearch() else onQuery("") },
                        tint = scheme.onSurfaceVariant,
                    )
                }
                LaunchedEffect(searchOpen) {
                    if (searchOpen) {
                        delay(90)
                        withFrameNanos { }
                        requester.requestFocus()
                        keyboard?.show()
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerIconButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tint: Color,
    iconOpacity: () -> Float = { 1f },
) {
    Box(
        Modifier.size(38.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(18.dp).graphicsLayer { alpha = iconOpacity() }, tint)
    }
}

@Composable
private fun PickerTile(
    node: NodeState,
    selected: Boolean,
    enabled: Boolean,
    colors: AirProxyTileColors,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val delay = when {
        node.delay >= DelayStore.SLOW -> stringResource(R.string.delay_slow, node.delay / 1000)
        node.delay > 0 -> stringResource(R.string.delay_ms, node.delay)
        node.delay == DelayStore.NO_ANSWER -> stringResource(R.string.delay_failed)
        else -> stringResource(R.string.value_unknown)
    }

    Box(
        modifier.fillMaxWidth().height(78.dp).clip(AirProxyTileShape)
            .background(if (selected) colors.selectedSurface else colors.surface)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                node.name.asName(),
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).padding(end = 20.dp),
                style = MaterialTheme.typography.bodyLarge.named().copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    letterSpacing = (-0.2).sp,
                ),
                // As on the Proxies tiles: Medium, the chosen node SemiBold.
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.selectedName else colors.name,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth().height(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    delay,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PickerSelectionBadge(selected, colors)
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(width = 38.dp, height = 42.dp)
                // No ripple, as the star on «Прокси»'s tiles (the owner, 30.11).
                .toggleable(
                    value = node.favorite, interactionSource = null, indication = null, role = Role.Checkbox,
                    onValueChange = { onFavorite() },
                )
                .padding(top = 10.dp, end = 12.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Icon(
                if (node.favorite) Symbols.Star else Symbols.StarOutline,
                stringResource(if (node.favorite) R.string.unfavorite else R.string.favorite),
                Modifier.size(16.dp),
                tint = if (node.favorite) colors.favorite else colors.favoriteOutline,
            )
        }
    }
}

@Composable
private fun PickerSelectionBadge(selected: Boolean, colors: AirProxyTileColors) {
    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.9f),
            exit = fadeOut(tween(110)),
            label = "Picker selected check",
        ) {
            Box(
                Modifier.size(18.dp).background(colors.badge, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ProxyTileCheck, null, Modifier.size(11.dp), tint = colors.check)
            }
        }
    }
}
