package com.github.kr328.clash.ui.subscriptions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.labelWeights
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.segments
import com.github.kr328.clash.ui.components.drawAirSegmentPill
import com.github.kr328.clash.ui.components.drawAirSegmentTrack

@Composable
internal fun AirSubscriptionEditActions(
    showInterval: Boolean,
    interval: Long,
    follow: Boolean,
    providerInterval: Long,
    enabled: Boolean,
    onInterval: (Long) -> Unit,
    onFollow: () -> Unit,
    personalRules: String,
    onRules: () -> Unit,
    config: String,
    onConfig: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
        if (showInterval) {
            AirAutoUpdate(interval, follow, providerInterval, enabled, onInterval, onFollow)
            EditActionsDivider()
        }
        SubscriptionSheetRow(Symbols.Tune, personalRules, onRules, enabled = enabled)
        EditActionsDivider()
        SubscriptionSheetRow(Symbols.Code, config, onConfig, enabled = enabled)
    }
}

@Composable
internal fun AirSubscriptionAddresses(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
        SubscriptionSheetRow(Symbols.AltRoute, label, onClick, enabled = enabled)
    }
}

@Composable
private fun EditActionsDivider() {
    HorizontalDivider(
        Modifier.padding(horizontal = 14.dp),
        color = if (LocalThemeDark.current) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f),
    )
}

private enum class AutoUpdateMode(val label: Int) {
    Manual(R.string.interval_manual),
    Custom(R.string.interval_own),
    Provider(R.string.air_interval_auto),
}

@Composable
private fun AirAutoUpdate(
    interval: Long,
    follow: Boolean,
    providerInterval: Long,
    enabled: Boolean,
    onInterval: (Long) -> Unit,
    onFollow: () -> Unit,
) {
    val mode = when {
        follow && providerInterval > 0 -> AutoUpdateMode.Provider
        interval > 0 -> AutoUpdateMode.Custom
        else -> AutoUpdateMode.Manual
    }
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    var lastOwn by remember { mutableLongStateOf(OWN_START) }
    val rotation by animateFloatAsState(
        if (expanded) 180f else 0f,
        tween(220, easing = FastOutSlowInEasing),
        label = "Auto-update chevron",
    )
    val modeLabel = stringResource(mode.label)
    val detail = when (mode) {
        AutoUpdateMode.Manual -> modeLabel
        AutoUpdateMode.Custom -> modeLabel + stringResource(R.string.separator) + hoursLabel(interval)
        AutoUpdateMode.Provider -> modeLabel + stringResource(R.string.separator) + hoursLabel(providerInterval)
    }

    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(if (expanded) R.string.ducker_collapse_group else R.string.ducker_expand_group),
            ) { expanded = !expanded }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (enabled) scheme.onSurface else scheme.onSurfaceVariant
        Icon(Symbols.Refresh, null, Modifier.size(20.dp), tint = ink)
        Text(
            stringResource(R.string.subscription_interval),
            style = MaterialTheme.typography.bodyLarge,
            color = ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            detail,
            modifier = Modifier.widthIn(max = 118.dp),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Symbols.KeyboardArrowDown, null,
            Modifier.size(16.dp).graphicsLayer { rotationZ = rotation },
            tint = scheme.onSurfaceVariant,
        )
    }

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(240, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
            fadeIn(tween(180, delayMillis = 40)),
        exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) +
            fadeOut(tween(100)),
        label = "Auto-update settings",
    ) {
        // The segments draw their own track; the slider sits under them on the group's surface.
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            IntervalSegments(mode, providerInterval > 0, enabled) {
                when (it) {
                    AutoUpdateMode.Manual -> {
                        if (interval > 0) lastOwn = interval
                        onInterval(0)
                    }
                    AutoUpdateMode.Custom -> onInterval(if (interval > 0) interval else lastOwn)
                    AutoUpdateMode.Provider -> onFollow()
                }
            }
            AnimatedVisibility(
                visible = mode == AutoUpdateMode.Custom,
                enter = expandVertically(
                    tween(220, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top,
                    clip = true,
                ) + fadeIn(tween(160, delayMillis = 40)),
                exit = shrinkVertically(
                    tween(200, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top,
                    clip = true,
                ) + fadeOut(tween(90)),
                label = "Custom auto-update interval",
            ) {
                OwnSlider(
                    interval = if (interval > 0) interval else lastOwn,
                    enabled = enabled,
                    onInterval = onInterval,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
                        .height(48.dp),
                )
            }
        }
    }
}

@Composable
private fun IntervalSegments(
    mode: AutoUpdateMode,
    hasProvider: Boolean,
    enabled: Boolean,
    onSelect: (AutoUpdateMode) -> Unit,
) {
    val modes = if (hasProvider) AutoUpdateMode.entries else AutoUpdateMode.entries.take(2)
    val labels = modes.map { stringResource(it.label) }
    val type = MaterialTheme.typography.labelLarge
    val scheme = MaterialTheme.colorScheme
    val air = checkNotNull(LocalAirPalette.current)
    val dark = LocalThemeDark.current
    val colors = air.segments(dark)
    val horizontalPadding = 8.dp
    val widths = labelWeights(labels, type, horizontalPadding * 2)
    val totalWidth = widths.sum()
    val active = modes.indexOf(mode)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .drawBehind { drawAirSegmentTrack(colors, air.oled, Offset.Zero, size) }
            .padding(4.dp),
    ) {
        val start by animateDpAsState(
            maxWidth * (widths.take(active).sum() / totalWidth),
            tween(220, easing = FastOutSlowInEasing),
            label = "Auto-update selection position",
        )
        val width by animateDpAsState(
            maxWidth * (widths[active] / totalWidth),
            tween(220, easing = FastOutSlowInEasing),
            label = "Auto-update selection width",
        )

        Box(
            Modifier.matchParentSize().drawBehind {
                val left = if (rtl) size.width - start.toPx() - width.toPx() else start.toPx()
                drawAirSegmentPill(colors, dark, Offset(left, 0f), Size(width.toPx(), size.height))
            },
        )
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            modes.forEachIndexed { index, item ->
                val selected = mode == item
                Box(
                    Modifier.weight(widths[index]).heightIn(min = 38.dp)
                        .selectable(selected, interactionSource = null, indication = null, enabled = enabled, role = Role.RadioButton) {
                            onSelect(item)
                        }
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FitLabel(
                        labels[index],
                        type.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (selected && enabled) scheme.onSurface else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
