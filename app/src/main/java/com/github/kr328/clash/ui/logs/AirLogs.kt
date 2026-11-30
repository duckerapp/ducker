package com.github.kr328.clash.ui.logs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.core.model.LogMessage
import com.github.kr328.clash.ui.components.AirChoiceTrack
import com.github.kr328.clash.ui.components.DuckerShadowOutsets
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.Icon
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.components.machine
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.overscrollFor
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.features.AirHelpButton
import com.github.kr328.clash.ui.features.FeatureGap
import com.github.kr328.clash.ui.features.SwitchCard
import com.github.kr328.clash.ui.features.featureCard
import com.github.kr328.clash.ui.settings.AirSettingsHelp
import com.github.kr328.clash.ui.settings.HelpItem
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airFieldNoticeColors
import com.github.kr328.clash.ui.theme.airHairline
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Air's «Журнал» (D-621): the «Подробный журнал» switch on one line, the four exports as tiles, and the log as a card
 * with its own controls — «Лента» (each event under its level and time, in the app's type) or «Текст» (the console,
 * monospaced, wrapped or scrolled sideways), «Все» or «Ошибки» (warnings and errors) in both. Privacy and the battery
 * are explained behind «?». The lines, their reading and the exports are [LogsScreen]'s (D-290, D-111).
 */
@Composable
internal fun AirLogsScreen(
    state: LogsState,
    verbose: Boolean,
    onVerbose: (Boolean) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    var helpOpen by remember { mutableStateOf(false) }
    var helpShown by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_MS)
            copied = false
        }
    }

    Column(
        modifier.fillMaxSize().screenInsets()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navigationRoom()),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
    ) {
        ScreenHeader(
            stringResource(R.string.logs), onBack = onBack,
            modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap),
        ) {
            AirHelpButton(stringResource(R.string.logs_help_title)) { helpOpen = true; helpShown = true }
        }

        // Always shown, on as off: otherwise it could be turned on and never off again.
        SwitchCard(
            stringResource(R.string.debug_log),
            stringResource(if (verbose) R.string.logs_verbose_on else R.string.logs_verbose_off),
            checked = verbose, enabled = true, onChange = onVerbose,
        )

        // Выгрузка доступна и с пустым экраном: в ней справка о телефоне и записи самописца (D-111).
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            ActionTile(Symbols.IosShare, stringResource(R.string.logs_share), onShare)
            ActionTile(
                if (copied) Symbols.Check else Symbols.ContentCopy, stringResource(R.string.logs_copy),
                { onCopy(); copied = true },
            )
            ActionTile(Symbols.FileDownload, stringResource(R.string.logs_save), onSave)
            ActionTile(Symbols.DeleteOutline, stringResource(R.string.logs_clear), onClear, enabled = state.lines.isNotEmpty(), danger = true)
        }

        LogCard(state, Modifier.weight(1f))
    }

    if (helpShown) AirSettingsHelp(
        open = helpOpen,
        title = stringResource(R.string.logs_help_title),
        items = listOf(
            HelpItem(Symbols.ShieldLock, R.string.logs_help_privacy, R.string.logs_help_privacy_text),
            HelpItem(Symbols.BugReport, R.string.debug_log, R.string.logs_level_on),
        ),
        onDismiss = { helpOpen = false },
        onClosed = { helpShown = false },
    )
}

/** An export as a tile: its icon over a short label; «Очистить» in the error's rose. */
@Composable
private fun RowScope.ActionTile(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true, danger: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (danger) airFieldNoticeColors(LocalThemeDark.current, warning = false).ink else scheme.onSurface
    Column(
        Modifier.weight(1f).fillMaxHeight()
            .graphicsLayer {
                alpha = if (enabled) 1f else DISABLED_ALPHA
                outsets = DuckerShadowOutsets
            }
            .featureCard(TileShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = TILE_HEIGHT)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = ink)
        // 11 sp, the toolbar's size below: at 12 the labels filled the tiles edge to edge (the owner, 30.11).
        FitLabel(label, MaterialTheme.typography.labelSmall.copy(textAlign = TextAlign.Center), color = ink)
    }
}

@Composable
private fun LogCard(state: LogsState, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    var feed by rememberSaveable { mutableStateOf(true) }
    var errorsOnly by rememberSaveable { mutableStateOf(false) }
    var wrap by rememberSaveable { mutableStateOf(true) }

    val lines = state.lines
    // The positions of the warnings and errors, or null for every line: a batch every 300 ms filters at most 2000.
    val shown = remember(lines, errorsOnly) {
        if (!errorsOnly) null else IntArray(lines.size).let { all ->
            var n = 0
            lines.forEachIndexed { i, line -> if (line.alert) all[n++] = i }
            all.copyOf(n)
        }
    }
    val count = shown?.size ?: lines.size
    val listState = rememberLazyListState()
    var follow by rememberLogFollow(listState, count - 1, state.first + lines.size, feed, wrap)
    val time = remember { SimpleDateFormat("HH:mm:ss", Locale.ROOT) }
    val hairline = airHairline(dark)
    val card = scheme.surfaceContainer

    Column(modifier.fillMaxWidth().featureCard()) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AirChoiceTrack(
                listOf(stringResource(R.string.logs_view_feed), stringResource(R.string.logs_view_text)),
                selected = if (feed) 0 else 1, onSelect = { feed = it == 0 }, modifier = Modifier.weight(1f), compact = true,
            )
            AirChoiceTrack(
                listOf(stringResource(R.string.logs_filter_all), stringResource(R.string.logs_filter_errors)),
                selected = if (errorsOnly) 1 else 0, onSelect = { errorsOnly = it == 1 }, modifier = Modifier.weight(1f), compact = true,
            )
        }
        HorizontalDivider(color = hairline)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (count == 0) {
                Text(
                    stringResource(if (lines.isEmpty()) R.string.logs_empty else R.string.logs_no_errors),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            LazyColumn(
                state = listState,
                overscrollEffect = overscrollFor(listState),
                // The edges fade into the card where there is more: painted over in the card's colour, no offscreen layer.
                modifier = Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    val fade = EDGE_FADE.toPx()
                    if (listState.canScrollBackward) drawRect(
                        Brush.verticalGradient(listOf(card, Color.Transparent), endY = fade), size = Size(size.width, fade),
                    )
                    if (listState.canScrollForward) drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, card), startY = size.height - fade, endY = size.height),
                        topLeft = Offset(0f, size.height - fade), size = Size(size.width, fade),
                    )
                },
                contentPadding = PaddingValues(top = 6.dp, bottom = if (feed) 6.dp else 64.dp),
            ) {
                // A key per line: at the cap every batch shifts the indices, and without keys the text ran away from
                // under the finger.
                items(count, key = { state.first + (shown?.get(it) ?: it) }, contentType = { if (feed) 0 else 1 }) { i ->
                    val line = lines[shown?.get(i) ?: i]
                    val at = time.format(line.time)
                    if (feed) FeedRow(line, at, divider = if (i > 0) hairline else null) else ConsoleRow(line, at, wrap)
                }
            }

            Row(
                Modifier.align(Alignment.BottomEnd).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(visible = !follow, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
                    // Dark as the wrap toggle beside it (the owner, 30.11).
                    RoundControl(Symbols.KeyboardArrowDown, stringResource(R.string.logs_follow), on = true) { follow = true }
                }
                // Wrapping only means something to the console (the owner's concept: it shows with «Текст»).
                AnimatedVisibility(visible = !feed, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
                    RoundControl(Symbols.WrapText, stringResource(R.string.logs_wrap), on = wrap, toggle = true) { wrap = !wrap }
                }
            }
        }
    }
}

/** An event of «Лента»: its level and time over the message in the app's type, wrapped. */
@Composable
private fun FeedRow(line: LogMessage, time: String, divider: Color?) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        if (divider != null) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = divider)
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LevelTag(line.level)
                Text(time, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
            Text(
                line.message,
                style = MaterialTheme.typography.bodySmall.machine(),
                color = if (line.level == LogMessage.Level.Debug) scheme.onSurfaceVariant else scheme.onSurface,
            )
        }
    }
}

/**
 * A line of «Текст»: time, level and the message, monospaced. Wrapped, the message hangs beside the time; unwrapped, the
 * line scrolls sideways on its own. Left to right in every language: in a right-to-left one «[TCP] dial …» showed as
 * «… [TCP]», and the sideways scroll opened on the line's end.
 */
@Composable
private fun ConsoleRow(line: LogMessage, time: String, wrap: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val color = if (line.level == LogMessage.Level.Debug) scheme.onSurfaceVariant else scheme.onSurface
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val row = if (wrap) Modifier else Modifier.horizontalScroll(rememberScrollState())
        Row(Modifier.fillMaxWidth().then(row).padding(horizontal = 14.dp, vertical = 3.dp)) {
            Text(time, style = Console, color = scheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            LevelTag(line.level)
            Spacer(Modifier.width(8.dp))
            Text(line.message, modifier = if (wrap) Modifier.weight(1f) else Modifier, style = Console, color = color, softWrap = wrap)
        }
    }
}

/** The level as the core abbreviates it, on its hue: errors rose, warnings amber, the rest gray. */
@Composable
private fun LevelTag(level: LogMessage.Level) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    val (fill, ink) = when (level) {
        LogMessage.Level.Error -> airFieldNoticeColors(dark, warning = false).let { it.fill to it.ink }
        LogMessage.Level.Warning -> airFieldNoticeColors(dark, warning = true).let { it.fill to it.ink }
        LogMessage.Level.Debug -> Color.Transparent to scheme.onSurfaceVariant
        else -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
    }
    Text(
        when (level) {
            LogMessage.Level.Error -> "ERR"
            LogMessage.Level.Warning -> "WRN"
            LogMessage.Level.Info -> "INF"
            LogMessage.Level.Debug -> "DBG"
            else -> "LOG"
        },
        modifier = Modifier.background(fill, TagShape).padding(horizontal = 5.dp),
        style = Console.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        color = ink,
    )
}

/** A round control over the log's corner: «к новым строкам», dark, and the console's wrapping, dark while on. */
@Composable
private fun RoundControl(icon: ImageVector, label: String, on: Boolean, toggle: Boolean = false, onClick: () -> Unit) {
    val air = checkNotNull(LocalAirPalette.current)
    val scheme = MaterialTheme.colorScheme
    val action = if (toggle) {
        Modifier.toggleable(value = on, role = Role.Switch, onValueChange = { onClick() })
    } else Modifier.clickable(role = Role.Button, onClick = onClick)
    Box(
        Modifier.size(40.dp).duckerSoftShadow(CircleShape).clip(CircleShape)
            .background(if (on) air.proxySelectionBadge else scheme.surfaceContainer)
            .then(action)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (on) air.onProxySelectionBadge else scheme.onSurface)
    }
}

private val LogMessage.alert: Boolean get() = level == LogMessage.Level.Error || level == LogMessage.Level.Warning

/** The console's type: 12 on 17 sp, as a terminal at a phone's size. */
private val Console = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)

private val TagShape = RoundedCornerShape(5.dp)

/** The export tiles as the owner's concept (30.11): 50 dp tall, a 16 dp corner, 10 dp apart (12 was a little wide). */
private val TileShape = RoundedCornerShape(16.dp)
private val TILE_HEIGHT = 50.dp
private val TILE_GAP = 10.dp
private val EDGE_FADE = 20.dp
private const val COPIED_MS = 1500L
private const val DISABLED_ALPHA = 0.4f
