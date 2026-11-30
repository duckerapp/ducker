package com.github.kr328.clash.ui.probe

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerShadowOutsets
import com.github.kr328.clash.ui.components.DuckerSheet
import com.github.kr328.clash.ui.components.Icon
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.features.AirHelpButton
import com.github.kr328.clash.ui.features.CheckBadge
import com.github.kr328.clash.ui.features.FeatureGap
import com.github.kr328.clash.ui.features.FeaturePadding
import com.github.kr328.clash.ui.features.SheetCloseButton
import com.github.kr328.clash.ui.features.StatusBadge
import com.github.kr328.clash.ui.features.featureCard
import com.github.kr328.clash.ui.proxy.ProxyTileCheck
import com.github.kr328.clash.ui.settings.AirSettingsHelp
import com.github.kr328.clash.ui.settings.HelpItem
import com.github.kr328.clash.ui.theme.AirFieldNoticeColors
import com.github.kr328.clash.ui.theme.AirProxyTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airFieldNoticeColors
import com.github.kr328.clash.ui.theme.airHairline
import com.github.kr328.clash.ui.theme.proxyTiles
import com.github.kr328.clash.util.nodeFailure
import kotlinx.coroutines.delay
import kotlin.math.exp
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate

/** How a finished run reads, by the same numbers the report gives. */
internal enum class ProbeVerdict { Stable, Unstable, Loss }

/** No answer at all is a loss; a jitter of a quarter of the average (at least 20 ms) is a node that jumps. */
internal fun ProbeStats.verdict(): ProbeVerdict = when {
    lost > 0 -> ProbeVerdict.Loss
    jitter >= maxOf(JITTER_FLOOR_MS, average / 4) -> ProbeVerdict.Unstable
    else -> ProbeVerdict.Stable
}

/** A round far above the run's middle: half as long again as the median, and 30 ms over it at least. */
internal fun isSpike(delay: Int, median: Int): Boolean = median > 0 && delay * 2 >= median * 3 && delay - median >= SPIKE_FLOOR_MS

internal fun median(delays: List<Int>): Int = if (delays.isEmpty()) 0 else delays.sorted()[delays.size / 2]

/**
 * Air's «Замер узла» (D-621): the run as a live chart in one card — the average, a verdict, a bar for each of the
 * twenty rounds, the figures under them; the node in a card under it, picked in a floating sheet as Home's nodes;
 * the run's button at the bottom, which fills as the rounds go and splits off a round «×». The explanation is behind «?».
 */
@Composable
internal fun AirProbeScreen(
    state: ProbeState,
    onSelect: (String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onCopy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    var helpOpen by remember { mutableStateOf(false) }
    var helpShown by remember { mutableStateOf(false) }
    var pickOpen by remember { mutableStateOf(false) }
    var pickShown by remember { mutableStateOf(false) }
    val pick = { pickOpen = true; pickShown = true }

    // «✓ Готово» for a moment after all twenty rounds, then «Замерить снова»; a stopped run goes back at once. Shown in
    // the very frame the run ends: set by an effect, it came a frame late, and the button showed its light track
    // between the run and the beat. A run arms it; the effect ends it.
    var beatOver by remember { mutableStateOf(true) }
    val finished = !state.probing && state.done == state.planned
    LaunchedEffect(state.probing) {
        when {
            state.probing -> beatOver = false
            finished && !beatOver -> {
                delay(DONE_BEAT_MS)
                beatOver = true
            }
            else -> beatOver = true
        }
    }
    val beat = finished && !beatOver

    val fill = rememberProbeFill(state)

    Column(
        modifier.fillMaxSize().screenInsets().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navigationRoom()),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
    ) {
        ScreenHeader(
            stringResource(R.string.probe), onBack = onBack,
            // The chart card starts level with «Журнал»'s card on «Помощь и диагностика», which sits under its
            // «Диагностика» heading: 80 px lower at 480 dpi (the owner, 30.11).
            modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap + ProbeHeadingRoom),
        ) {
            AirHelpButton(stringResource(R.string.probe_help_title)) { helpOpen = true; helpShown = true }
        }

        Telemetry(state, onCopy)

        NodeCard(state, onClick = pick)

        SheetButton(
            text = stringResource(if (state.stats.total > 0) R.string.probe_again else R.string.probe_start),
            // The round under way, not the ones done: «Замер 0 из 20» read as nothing happening.
            busyText = stringResource(R.string.probe_progress, (state.done + 1).coerceAtMost(state.planned), state.planned),
            busy = state.probing,
            enabled = state.running,
            onClick = { if (state.selected.isEmpty()) pick() else onStart() },
            progress = if (state.probing) (state.done + 1f).coerceAtMost(state.planned.toFloat()) / state.planned else null,
            graphite = true,
            onCancel = onStop,
            doneText = if (beat) stringResource(R.string.done) else null,
            fill = fill,
            onPage = true,
            modifier = Modifier.padding(top = 4.dp),
        )
    }

    if (helpShown) AirSettingsHelp(
        open = helpOpen,
        title = stringResource(R.string.probe_help_title),
        items = listOf(
            HelpItem(Symbols.Speed, R.string.probe_help_delay, R.string.probe_help_delay_text),
            HelpItem(Symbols.Monitoring, R.string.probe_jitter_short, R.string.probe_help_jitter_text),
            HelpItem(Symbols.ErrorOutline, R.string.probe_loss, R.string.probe_help_loss_text),
        ),
        onDismiss = { helpOpen = false },
        onClosed = { helpShown = false },
    )

    if (pickShown) NodeSheet(
        open = pickOpen,
        state = state,
        onPick = { onSelect(it); pickOpen = false },
        onDismiss = { pickOpen = false },
        onClosed = { pickShown = false },
    )
}

/**
 * The run button's fill, moved every frame at the run's own pace (D-621): a spring per round went in jerks, and a
 * tween per round stopped at each step whenever a round took longer than the ones before. The share heads for the
 * round under way at one round per measured round time, slows on a curve as it nears that round's end, so a slow
 * answer holds it back without a stop, and a smoothing lag takes in the step when the answer comes. It never goes
 * back. Read while drawing only: nothing recomposes for it.
 */
@Composable
private fun rememberProbeFill(state: ProbeState): () -> Float {
    val share = remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(state)
    LaunchedEffect(state.probing) {
        if (!state.probing) {
            // All twenty back: top up for «✓ Готово»; a stopped run leaves the fill as it is, the button leaves it.
            if (current.done == current.planned) animate(share.floatValue, 1f, animationSpec = tween(TOP_UP_MS)) { v, _ -> share.floatValue = v }
            return@LaunchedEffect
        }
        share.floatValue = 0f
        var last = withFrameNanos { it }
        val start = last
        var stepAt = last
        var done = current.done
        var round = ROUND_GUESS_MS
        while (true) {
            val now = withFrameNanos { it }
            val run = current
            if (run.done != done) {
                done = run.done
                stepAt = now
                if (done > 0) round = (now - start) / 1e6f / done
            }
            val into = (now - stepAt) / 1e6f / round
            // Even up to the knee, then easing towards the cap with the same speed at the knee.
            val lead = if (into < KNEE) into else KNEE + (CAP - KNEE) * (1f - exp(-(into - KNEE) / (CAP - KNEE)))
            val target = ((done + lead) / run.planned).coerceAtMost(1f)
            val dt = (now - last) / 1e6f
            last = now
            share.floatValue = maxOf(share.floatValue, share.floatValue + (target - share.floatValue) * (1f - exp(-dt / LAG_MS)))
        }
    }
    return remember { { share.floatValue } }
}

@Composable
private fun Telemetry(state: ProbeState, onCopy: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    val stats = state.stats
    val answered = stats.delays.isNotEmpty()
    val figure = MaterialTheme.typography.titleSmall
    // The text, the running green, or a warning's amber and an error's rose in place of the gray.
    val status: Triple<String, Boolean, AirFieldNoticeColors?>? = when {
        state.probing -> Triple(stringResource(R.string.probe_status_running), false, null)
        stats.total == 0 -> null
        else -> when (stats.verdict()) {
            ProbeVerdict.Stable -> Triple(stringResource(R.string.probe_status_stable), true, null)
            ProbeVerdict.Unstable -> Triple(stringResource(R.string.probe_status_unstable), false, airFieldNoticeColors(dark, warning = true))
            ProbeVerdict.Loss -> Triple(stringResource(R.string.probe_status_loss, stats.lossPercent), false, airFieldNoticeColors(dark, warning = false))
        }
    }

    // Grows and shrinks on a curve when the reasons appear under the figures, the screen below moving with it.
    Column(Modifier.fillMaxWidth().featureCard().animateContentSize(tween(GROW_MS, easing = FastOutSlowInEasing)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (answered) stringResource(R.string.delay_ms, stats.average) else "—",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                    )
                    status?.let { (text, on, tint) -> StatusBadge(text, Modifier.weight(1f, fill = false), on = on, tint = tint) }
                }
                Text(
                    if (stats.total > 0) stringResource(R.string.probe_average_count, stats.total, state.planned)
                    else stringResource(R.string.probe_average),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (stats.total > 0 && !state.probing) CopyButton(onCopy)
        }

        Spacer(Modifier.height(18.dp))
        ProbeBars(stats.rounds, state.planned, stats.average, Modifier.fillMaxWidth().height(BARS_HEIGHT))
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = airHairline(dark))
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric(
                stringResource(R.string.probe_minmax),
                if (answered) stringResource(R.string.probe_minmax_value, stats.min, stats.max) else "—",
                figure, modifier = Modifier.weight(1f),
            )
            Metric(
                stringResource(R.string.probe_jitter_short),
                if (stats.delays.size >= 2) stringResource(R.string.delay_ms, stats.jitter) else "—",
                figure, modifier = Modifier.weight(1f),
            )
            Metric(
                stringResource(R.string.probe_loss),
                if (stats.total > 0) stringResource(R.string.probe_loss_short, stats.lost, stats.lossPercent) else "—",
                figure, alert = stats.lost > 0, modifier = Modifier.weight(1f),
            )
        }

        if (stats.failures.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.probe_failures), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            // Знакомые причины — словами (D-227); в отчёт для поддержки идёт текст ядра.
            stats.failures.map { raw -> nodeFailure(raw)?.let { stringResource(it) } ?: raw }
                .distinct().take(5).forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, style: TextStyle, modifier: Modifier, alert: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            value, style = style, fontWeight = FontWeight.SemiBold, maxLines = 1,
            color = if (alert) airFieldNoticeColors(LocalThemeDark.current, warning = false).ink else scheme.onSurface,
        )
    }
}

/** Copies the report; its icon turns into a check for a moment (the toast says it too, as before). */
@Composable
private fun CopyButton(onCopy: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_MS)
            copied = false
        }
    }
    val label = stringResource(R.string.probe_copy)
    Box(
        Modifier.minimumInteractiveComponentSize().size(36.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
            .clickable(role = Role.Button) { onCopy(); copied = true }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (copied) Symbols.Check else Symbols.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp), tint = scheme.onSurface)
    }
}

/**
 * A bar for each round, its height the delay against the run's longest; a spike in the warning's amber, a round with no
 * answer a short rose mark on the base, a round to come a gray dash. The dashed line is the average. Drawn in one
 * canvas: the bars' rise, the scale and the average animate in the draw phase alone, so a round recomposes nothing
 * but the figures. A new bar rises out of its dash: [grown] counts the bars drawn, behind the rounds by the rise, so
 * the first frame of a round still shows the dash (a rise started after it showed the bar whole for a frame, then
 * dropped it to the base and grew it again).
 */
@Composable
private fun ProbeBars(rounds: List<Int?>, planned: Int, average: Int, modifier: Modifier) {
    val air = checkNotNull(LocalAirPalette.current)
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    val bar = air.graphite
    // The notice hues at full strength: their ink read too close to the graphite.
    val spike = airFieldNoticeColors(dark, warning = true).fill.copy(alpha = 1f)
    val loss = airFieldNoticeColors(dark, warning = false).fill.copy(alpha = 1f)
    val pending = scheme.onSurfaceVariant.copy(alpha = 0.22f)
    val guide = scheme.onSurfaceVariant.copy(alpha = 0.5f)

    val delays = remember(rounds) { rounds.filterNotNull() }
    val middle = remember(delays) { median(delays) }
    val top by animateFloatAsState((delays.maxOrNull() ?: 0).toFloat(), tween(SCALE_MS, easing = FastOutSlowInEasing), label = "Probe scale")
    val mean by animateFloatAsState(average.toFloat(), tween(SCALE_MS, easing = FastOutSlowInEasing), label = "Probe average")
    val grown = remember { Animatable(rounds.size.toFloat()) }
    LaunchedEffect(rounds.size) {
        val target = rounds.size.toFloat()
        if (target < grown.value) grown.snapTo(target) else grown.animateTo(target, tween(RISE_MS, easing = FastOutSlowInEasing))
    }

    Canvas(modifier) {
        val gap = BAR_GAP.toPx()
        val width = (size.width - gap * (planned - 1)) / planned
        val dash = 3.dp.toPx()
        val mark = 5.dp.toPx()
        val scale = top.coerceAtLeast(1f)
        fun heightOf(delay: Float) = width + (size.height - width) * (delay / scale).coerceIn(0f, 1f)
        // Mirrored with the layout, so the run grows from the reading start.
        fun xOf(i: Int) = if (layoutDirection == LayoutDirection.Rtl) size.width - (i + 1) * width - i * gap else i * (width + gap)

        for (i in 0 until planned) {
            val x = xOf(i)
            val rise = (grown.value - i).coerceIn(0f, 1f)
            val round = rounds.getOrNull(i)
            val (color, full) = when {
                i >= rounds.size || rise == 0f -> pending to dash
                round == null -> loss to mark
                else -> (if (isSpike(round, middle)) spike else bar) to heightOf(round.toFloat())
            }
            val h = dash + (full - dash) * rise
            drawRoundRect(
                if (rise < 1f) lerp(pending, color, (rise * 3f).coerceAtMost(1f)) else color,
                Offset(x, size.height - h), Size(width, h), CornerRadius(minOf(width, h) / 2),
            )
        }

        if (delays.isNotEmpty()) {
            val y = size.height - heightOf(mean)
            drawLine(
                guide, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.75.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.5.dp.toPx())),
            )
        }
    }
}

/** The node: a card that opens the sheet; dimmed and still while a run goes, and saying why when the VPN is off. */
@Composable
private fun NodeCard(state: ProbeState, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val enabled = state.running && !state.probing
    val fade by animateFloatAsState(if (state.probing) 0.55f else 1f, tween(200), label = "Probe node card")
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                alpha = fade
                outsets = DuckerShadowOutsets
            }
            .featureCard()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = FeaturePadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.probe_report_node), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            when {
                !state.running -> Text(
                    stringResource(R.string.probe_needs_connection), style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurfaceVariant,
                )
                state.selected.isEmpty() -> Text(
                    stringResource(R.string.probe_node_choose), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, color = scheme.onSurface,
                )
                else -> Text(
                    state.selected.asName(), style = MaterialTheme.typography.titleSmall.named(),
                    fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (state.running) Icon(Symbols.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

/** The nodes as «Мобильная сеть»'s grid (D-618): two columns of tiles, the chosen one with Home's check; a tap picks and closes. */
@Composable
private fun NodeSheet(open: Boolean, state: ProbeState, onPick: (String) -> Unit, onDismiss: () -> Unit, onClosed: () -> Unit) {
    val colors = checkNotNull(LocalAirPalette.current).proxyTiles(LocalThemeDark.current)
    DuckerSheet(
        open = open,
        title = stringResource(R.string.probe_pick_title),
        hint = if (state.nodes.isEmpty()) stringResource(R.string.probe_needs_connection) else null,
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
        scrollable = false,
        maxHeightFraction = 0.78f,
        floating = true,
        floatingShadow = true,
        titleStyle = MaterialTheme.typography.titleLarge,
        titleAction = { SheetCloseButton(onDismiss) },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            overscrollEffect = null,
        ) {
            items(state.nodes, key = { it }) { name ->
                val chosen = name == state.selected
                Box(
                    Modifier.fillMaxWidth().height(NODE_TILE).clip(AirProxyTileShape)
                        .background(if (chosen) colors.selectedSurface else colors.surface)
                        .selectable(chosen, role = Role.RadioButton) { onPick(name) },
                ) {
                    Text(
                        name.asName(),
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp, end = 30.dp),
                        style = MaterialTheme.typography.bodyLarge.named().copy(fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = (-0.2).sp),
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (chosen) colors.selectedName else colors.name,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 10.dp)) {
                        CheckBadge(chosen, colors.badge, size = 18.dp) {
                            Icon(ProxyTileCheck, contentDescription = null, modifier = Modifier.size(11.dp), tint = colors.check)
                        }
                    }
                }
            }
        }
    }
}

private val BARS_HEIGHT = 72.dp
private val BAR_GAP = 4.dp

/** «Мобильная сеть»'s tile: two 18 sp lines and 10 dp above and below them. */
private val NODE_TILE = 56.dp

private const val JITTER_FLOOR_MS = 20
private const val SPIKE_FLOOR_MS = 30
private const val DONE_BEAT_MS = 600L
private const val COPIED_MS = 1500L
private const val RISE_MS = 320
private const val SCALE_MS = 420
private const val GROW_MS = 280

/** A round before the first one comes back: the core's answer and the 1 s pause after it. */
private const val ROUND_GUESS_MS = 1500f

/** Shares of a round: the fill goes evenly to the knee, then eases towards the cap and waits there for the answer. */
private const val KNEE = 0.8f
private const val CAP = 0.97f

/** How quickly the fill takes in a step, ms: long enough to hide it, short enough not to trail. */
private const val LAG_MS = 220f
private const val TOP_UP_MS = 200

private val ProbeHeadingRoom = 26.67.dp
