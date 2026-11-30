package com.github.kr328.clash.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.UserRule
import com.github.kr328.clash.ui.apps.AppIcon
import com.github.kr328.clash.ui.components.DuckerCard
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.components.machine
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.overscrollFor
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.theme.AirSheetGroupShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.Onest

@Composable
internal fun AirRulesScreen(
    name: String,
    rules: List<UserRule>,
    list: LazyListState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier,
    row: @Composable (UserRule) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    // With no rules the whole page is the card's white, its few words in the middle: a lone card on the gray page
    // stood out of the style (the owner, 30.11).
    val empty = rules.isEmpty()
    Column(modifier.fillMaxSize().then(if (empty) Modifier.background(scheme.surfaceContainer) else Modifier).screenInsets()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RuleIconButton(
                Symbols.ArrowBack, stringResource(R.string.back), onBack,
                background = if (empty) scheme.surfaceContainerHigh else scheme.surfaceContainer,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.rules_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    name.isolated(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (rules.isEmpty()) {
            EmptyRules(onAdd)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().ruleScrollFade(list, scheme.background, fadeBottom = false),
                state = list,
                overscrollEffect = overscrollFor(list),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navigationRoom()),
            ) {
                item {
                    Text(
                        stringResource(R.string.rules_air_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                item {
                    DuckerCard(Modifier.fillMaxWidth(), shape = AirSheetGroupShape) {
                        rules.forEachIndexed { index, rule ->
                            key(rule) {
                                if (index > 0) HorizontalDivider(
                                    Modifier.padding(start = 60.dp, end = 14.dp),
                                    color = scheme.onSurface.copy(alpha = 0.06f),
                                )
                                row(rule)
                            }
                        }
                    }
                }
                item { AddRuleButton(onAdd) }
            }
        }
    }
}

@Composable
private fun EmptyRules(onAdd: () -> Unit) {
    val air = checkNotNull(LocalAirPalette.current)
    val bottom = 16.dp + navigationRoom()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.8f))
            Column(Modifier.widthIn(max = 400.dp).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(52.dp).background(air.sheetNestedSurface, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Symbols.Tune, null, Modifier.size(24.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.rules_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.rules_air_empty),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                    color = air.scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                AddRuleButton(onAdd)
            }
            Spacer(Modifier.weight(1.2f))
        }
    }
}

@Composable
private fun AddRuleButton(onClick: () -> Unit) {
    SheetButton(
        text = stringResource(R.string.rules_add),
        busyText = "",
        busy = false,
        enabled = true,
        onClick = onClick,
        graphite = true,
    )
}

@Composable
internal fun AirRuleRow(
    rule: UserRule,
    label: String,
    type: String,
    outside: String?,
    onRemove: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val air = checkNotNull(LocalAirPalette.current)
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).background(air.sheetNestedSurface, CircleShape), contentAlignment = Alignment.Center) {
            if (rule.type == UserRule.Type.App) AppIcon(rule.value, 32.dp, Modifier.clip(CircleShape))
            else Icon(typeIcon(rule.type), null, Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val style = MaterialTheme.typography.titleSmall
            Text(
                label,
                style = if (rule.type == UserRule.Type.App) style else style.machine(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(type, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            if (outside != null) Text(outside, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
        if (outside == null) {
            RuleActionBadge(rule.target)
        } else {
            Icon(Symbols.Lock, null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
        }
        RuleIconButton(Symbols.Close, stringResource(R.string.rule_remove), onRemove, size = 32)
    }
}

@Composable
private fun RuleActionBadge(target: UserRule.Target) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeDark.current
    val fill = when (target) {
        UserRule.Target.Direct -> if (dark) Color(0xFF2A2A2A) else Color(0xFFEFEFEF)
        UserRule.Target.Proxy -> if (dark) Color(0xFF343434) else Color(0xFFE2E2E2)
        UserRule.Target.Block -> scheme.error.copy(alpha = 0.10f)
    }
    val ink = when (target) {
        UserRule.Target.Direct -> scheme.onSurfaceVariant
        UserRule.Target.Proxy -> scheme.onSurface
        UserRule.Target.Block -> scheme.error
    }
    FitLabel(
        stringResource(targetLabel(target)),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
        modifier = Modifier.widthIn(max = 112.dp).background(fill, CircleShape).padding(horizontal = 9.dp, vertical = 4.dp),
        color = ink,
    )
}

@Composable
private fun RuleIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    background: Color = Color.Transparent,
    size: Int = 40,
) {
    Box(
        Modifier.minimumInteractiveComponentSize().size(size.dp).clip(CircleShape)
            .background(background).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(if (size == 40) 20.dp else 18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun RuleKindGrid(selected: UserRule.Type, onSelect: (UserRule.Type) -> Unit) {
    val air = checkNotNull(LocalAirPalette.current)
    val rows = listOf(
        listOf(UserRule.Type.Site, UserRule.Type.App, UserRule.Type.Ip),
        listOf(UserRule.Type.Keyword, UserRule.Type.Geosite, UserRule.Type.Geoip),
    )
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            RuleGridRow {
                row.forEach { type ->
                    val active = type == selected
                    Column(
                        Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (active) air.proxySelectedSurface else air.sheetNestedSurface)
                            .selectable(active, role = Role.RadioButton, onClick = { onSelect(type) })
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(typeIcon(type), null, Modifier.size(19.dp))
                        FitLabel(
                            stringResource(typeLabel(type)),
                            MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleGridRow(firstSpan: Int = 1, content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth()) { children, constraints ->
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx().coerceAtMost(width / 2)
        val available = width - 2 * gap
        fun columnEdge(column: Int): Int = (available * column + 1) / 3 + column * gap

        val tiles = children.mapIndexed { index, child ->
            val start = if (index == 0) 0 else firstSpan + index - 1
            val span = if (index == 0) firstSpan else 1
            val x = columnEdge(start)
            val tileWidth = columnEdge(start + span) - x - gap
            x to child.measure(Constraints.fixedWidth(tileWidth))
        }
        layout(width, tiles.maxOfOrNull { it.second.height } ?: 0) {
            tiles.forEach { (x, tile) -> tile.placeRelative(x, 0) }
        }
    }
}

@Composable
internal fun RulePresetGrid(
    options: List<Pair<String, String>>,
    selected: String?,
    wideFirstPreset: Boolean = false,
    onPick: (String) -> Unit,
) {
    val dark = LocalThemeDark.current
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val firstRowSize = if (wideFirstPreset) 2 else 3
        val rows = listOf(options.take(firstRowSize)) + options.drop(firstRowSize).chunked(3)
        rows.forEachIndexed { index, row ->
            RuleGridRow(firstSpan = if (index == 0 && wideFirstPreset) 2 else 1) {
                row.forEach { (code, label) ->
                    val active = code == selected
                    val fill = when {
                        active && dark -> Color(0xFF383838)
                        active -> Color(0xFFDCDCDC)
                        dark -> Color(0xFF242424)
                        else -> Color(0xFFF5F5F5)
                    }
                    Box(
                        Modifier.height(40.dp).clip(RoundedCornerShape(14.dp)).background(fill)
                            .selectable(active, role = Role.RadioButton, onClick = { onPick(code) })
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = Onest,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RuleSystemFilter(text: String, selected: Boolean, onClick: () -> Unit) {
    val air = checkNotNull(LocalAirPalette.current)
    val dark = LocalThemeDark.current
    // Swap the inverted filter's ink and fill together to keep the label legible.
    val fill = when {
        selected -> if (dark) Color(0xFFE6E6E6) else Color(0xFF2C2C2C)
        dark -> Color(0xFF242424)
        else -> air.sheetNestedSurface
    }
    val ink = if (selected) air.onPowerOn else air.scheme.onSurfaceVariant
    Box(
        // The search field's corner beside it, not a lone oval (the owner, 30.11).
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(18.dp)).background(fill)
            .toggleable(selected, role = Role.Switch) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitLabel(text, MaterialTheme.typography.labelMedium, color = ink)
    }
}

internal fun Modifier.ruleScrollFade(state: LazyListState, fill: Color, fadeBottom: Boolean = true): Modifier =
    drawWithCache {
        val depth = minOf(14.dp.toPx(), size.height / 2f)
        val clear = fill.copy(alpha = 0f)
        val top = Brush.verticalGradient(listOf(fill, clear), endY = depth)
        val bottom = Brush.verticalGradient(listOf(clear, fill), startY = size.height - depth, endY = size.height)
        onDrawWithContent {
            drawContent()
            if (depth > 0 && state.canScrollBackward) drawRect(top, size = Size(size.width, depth))
            if (depth > 0 && fadeBottom && state.canScrollForward) {
                drawRect(bottom, topLeft = Offset(0f, size.height - depth), size = Size(size.width, depth))
            }
        }
    }
