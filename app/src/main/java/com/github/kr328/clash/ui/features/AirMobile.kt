package com.github.kr328.clash.ui.features

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import com.github.kr328.clash.ui.proxy.ProxyTileCheck
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.NetworkKind
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.DuckerSheet
import com.github.kr328.clash.ui.components.DuckerSwitch
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.settings.AirSettingsHelp
import com.github.kr328.clash.ui.settings.HelpItem
import com.github.kr328.clash.ui.theme.AirProxyTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.proxyTiles

/**
 * Air's «Мобильная сеть» (D-608): the switch, the two networks side by side with the one in use marked, and the nodes
 * for the mobile network as a card; the rules of switching behind «?». The subscription and the nodes are picked in
 * floating sheets: a subscription applies at its tap, the nodes are numbered in the order they are ticked.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AirMobileScreen(
    state: MobilePage,
    onTurn: (Boolean) -> Unit,
    onProvider: (Boolean) -> Unit,
    onProfile: (String) -> Unit,
    onNodes: (List<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val settings = state.settings
    val scheme = MaterialTheme.colorScheme
    var profilesOpen by remember { mutableStateOf(false) }
    var profilesShown by remember { mutableStateOf(false) }
    var nodesOpen by remember { mutableStateOf(false) }
    var nodesShown by remember { mutableStateOf(false) }
    var helpOpen by remember { mutableStateOf(false) }
    var helpShown by remember { mutableStateOf(false) }
    val pickProfile = { profilesOpen = true; profilesShown = true }

    Column(
        modifier.fillMaxSize().screenInsets().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navigationRoom()),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
    ) {
        ScreenHeader(
            stringResource(R.string.mobile), onBack = onBack,
            modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap),
        ) {
            val label = stringResource(R.string.mobile_help_title)
            Box(
                Modifier.minimumInteractiveComponentSize().size(36.dp).duckerSoftShadow(CircleShape).clip(CircleShape)
                    .background(scheme.surfaceContainer)
                    .clickable(role = Role.Button) { helpOpen = true; helpShown = true }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Text("?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            }
        }

        // On with no subscription to switch to: the choice comes first, the switch follows it.
        SwitchCard(
            stringResource(R.string.mobile_switch), stringResource(R.string.mobile_switch_hint),
            checked = settings.on, enabled = state.loaded,
            onChange = { on -> if (on && state.profileName == null) pickProfile() else onTurn(on) },
        )

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(FeatureGap)) {
            NetworkTile(
                icon = Symbols.Wifi,
                label = stringResource(R.string.mobile_wifi),
                value = state.wifiName?.asName() ?: stringResource(R.string.mobile_wifi_none),
                now = settings.now == NetworkKind.Wifi,
                onClick = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            NetworkTile(
                icon = Symbols.SignalCellularAlt,
                label = stringResource(R.string.mobile),
                // One short word, so the tile stays one line like Wi-Fi beside it (the owner, 30.11).
                value = state.profileName?.asName() ?: stringResource(R.string.mobile_profile_choose),
                now = settings.now == NetworkKind.Mobile,
                onClick = if (state.loaded) pickProfile else null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        // Only when the chosen subscription brings a provider's list (D-534): an edit turns it off, a tap brings it back.
        if (settings.preset) SwitchCard(
            stringResource(R.string.mobile_provider),
            stringResource(if (settings.provider) R.string.mobile_provider_on else R.string.mobile_provider_off),
            checked = settings.provider, enabled = state.loaded, onChange = onProvider,
        )

        val nodesEnabled = state.profileName != null
        Row(
            Modifier.fillMaxWidth().featureCard()
                .clickable(enabled = nodesEnabled, role = Role.Button) { nodesOpen = true; nodesShown = true }
                .padding(horizontal = 16.dp, vertical = FeaturePadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.mobile_pick_nodes), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, color = if (nodesEnabled) scheme.onSurface else scheme.onSurfaceVariant,
                )
                if (settings.nodes.isEmpty()) {
                    Text(stringResource(R.string.mobile_nodes_default), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                } else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.nodes.forEachIndexed { index, name ->
                        val missing = state.members?.let { name !in it } == true
                        NodeChip(index + 1, name, missing)
                    }
                }
            }
            if (nodesEnabled) Icon(Symbols.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }

    if (helpShown) AirSettingsHelp(
        open = helpOpen,
        title = stringResource(R.string.mobile_help_title),
        items = listOf(
            HelpItem(Symbols.Checklist, R.string.mobile_help_manual, R.string.mobile_rule_pick),
            HelpItem(Symbols.Update, R.string.mobile_help_timing, R.string.mobile_rule_time),
            HelpItem(Symbols.FormatListNumbered, R.string.mobile_help_order, R.string.mobile_rule_order),
        ),
        onDismiss = { helpOpen = false },
        onClosed = { helpShown = false },
    )

    if (profilesShown) AirProfileSheet(
        open = profilesOpen, state = state, onPick = onProfile,
        onDismiss = { profilesOpen = false }, onClosed = { profilesShown = false },
    )

    if (nodesShown) AirNodesSheet(
        open = nodesOpen, state = state,
        onDone = { onNodes(it); nodesOpen = false },
        onClosed = { nodesShown = false },
    )
}

@Composable
private fun SwitchCard(title: String, subtitle: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().featureCard()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = FeaturePadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        DuckerSwitch(checked = checked, enabled = enabled)
    }
}

/** A network's tile: its icon, «сейчас» on the one in use, its name over the subscription it takes. */
@Composable
private fun NetworkTile(icon: ImageVector, label: String, value: String, now: Boolean, onClick: (() -> Unit)?, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.featureCard()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(FeaturePadding),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.weight(1f))
            if (now) StatusBadge(stringResource(R.string.mobile_now), on = true)
            else if (onClick != null) Icon(Symbols.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.heightIn(min = 16.dp).weight(1f))
        Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            value, style = MaterialTheme.typography.titleSmall.named(), fontWeight = FontWeight.SemiBold, color = scheme.onSurface,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NodeChip(number: Int, name: String, missing: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.background(scheme.surfaceContainerHigh, CircleShape).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text("$number", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant)
        Text(
            name.asName(), style = MaterialTheme.typography.labelMedium.named(),
            color = if (missing) scheme.onSurfaceVariant else scheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The close circle of a floating sheet's title row, as the language sheet's. */
@Composable
internal fun SheetCloseButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.minimumInteractiveComponentSize().size(34.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Symbols.Close, stringResource(R.string.config_result_close), Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
    }
}

/**
 * The subscription for the mobile network: a tap applies it and the sheet stays, closed by its ✕ or a swipe. The others
 * are the sheet's gray; the chosen one takes the check badge's dark fill with an inverted, bolder check (the owner,
 * 29.11: the white card read too faintly). A tap on the chosen one clears it.
 */
@Composable
private fun AirProfileSheet(open: Boolean, state: MobilePage, onPick: (String) -> Unit, onDismiss: () -> Unit, onClosed: () -> Unit) {
    val air = checkNotNull(LocalAirPalette.current)
    val scheme = MaterialTheme.colorScheme
    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.mobile),
        hint = if (state.profiles.isEmpty()) stringResource(R.string.mobile_no_profiles) else null,
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
        titleStyle = MaterialTheme.typography.titleLarge,
        softShadow = true,
        titleAction = { SheetCloseButton(onDismiss) },
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.profiles.forEach { profile ->
                val chosen = profile.uuid == state.settings.profile
                val shape = RoundedCornerShape(18.dp)
                val ink = if (chosen) air.onProxySelectionBadge else scheme.onSurface
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .clip(shape)
                        .background(if (chosen) air.proxySelectionBadge else scheme.surfaceContainerHigh)
                        .selectable(chosen, role = Role.RadioButton) { onPick(if (chosen) "" else profile.uuid) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                profile.name.asName(), modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.bodyLarge.named(),
                                fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                                color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            if (profile.favorite) Icon(
                                Symbols.Star, contentDescription = stringResource(R.string.favorite_marked),
                                tint = if (chosen) ink else air.graphite, modifier = Modifier.size(14.dp),
                            )
                        }
                        if (profile.active) Text(
                            stringResource(R.string.ducker_active), style = MaterialTheme.typography.bodySmall,
                            color = if (chosen) ink.copy(alpha = 0.7f) else scheme.onSurfaceVariant,
                        )
                    }
                    // Inverted on the dark card: a light circle, a dark check drawn twice as thick as Material's.
                    CheckBadge(chosen, air.onProxySelectionBadge) {
                        Icon(ProxyTileCheck, contentDescription = null, tint = air.proxySelectionBadge, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

/** Home's chosen-node badge: a dark circle that fades in on the chosen card; its content a check or a number. */
@Composable
private fun CheckBadge(shown: Boolean, fill: Color, size: Dp = 22.dp, content: @Composable () -> Unit) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.9f),
            exit = fadeOut(tween(110)),
            label = "Choice badge",
        ) {
            Box(Modifier.size(size).background(fill, CircleShape), contentAlignment = Alignment.Center) { content() }
        }
    }
}

/**
 * The nodes for the mobile network as Home's «Все узлы» grid: two columns of 78 dp tiles in a sheet as tall as they
 * are, up to 78 % of the screen. A tick numbers the node after the ticked ones; an untick takes it out and the
 * others close up. Closed any way, by ✕, back or a swipe, the ticks are kept.
 */
@Composable
private fun AirNodesSheet(open: Boolean, state: MobilePage, onDone: (List<String>) -> Unit, onClosed: () -> Unit) {
    val picked = remember { mutableStateListOf<String>().apply { addAll(state.settings.nodes) } }
    val members = state.members
    val done = { onDone(picked.toList()) }
    val colors = checkNotNull(LocalAirPalette.current).proxyTiles(LocalThemeDark.current)

    DuckerSheet(
        open = open,
        title = stringResource(R.string.mobile_pick_nodes_title),
        // The subscription's name alone; how the ticks work is in the page's «?» (the owner, 30.11).
        hint = when {
            members == null -> null
            members.isEmpty() -> stringResource(R.string.mobile_pick_nodes_empty)
            else -> state.profileName.orEmpty().asName()
        },
        busy = false,
        onDismiss = done,
        onClosed = onClosed,
        scrollable = false,
        // The subscription sheet's insets and gaps (20 and 16 dp), not the Home picker's 12 and 8 (the owner, 30.11).
        maxHeightFraction = 0.78f,
        floating = true,
        floatingShadow = true,
        // Home's «Все узлы» title.
        titleStyle = MaterialTheme.typography.titleLarge,
        titleAction = { SheetCloseButton(done) },
    ) {
        // A list entry the subscription no longer has stays here, so it can be unticked too.
        val shown = members.orEmpty() + picked.filter { it !in members.orEmpty() }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            overscrollEffect = null,
        ) {
            items(shown, key = { it }) { name ->
                val number = picked.indexOf(name) + 1
                val ticked = number > 0
                val missing = members != null && name !in members
                // Two lines of name and no more (the owner, 29.11): the number sits in the corner, as Home's check.
                Box(
                    Modifier.fillMaxWidth().height(NODE_TILE).clip(AirProxyTileShape)
                        .background(if (ticked) colors.selectedSurface else colors.surface)
                        .toggleable(value = ticked, role = Role.Checkbox) { on -> if (on) picked.add(name) else picked.remove(name) },
                ) {
                    Text(
                        name.asName(),
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp, end = 30.dp)
                            .alpha(if (missing) 0.5f else 1f),
                        style = MaterialTheme.typography.bodyLarge.named().copy(fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = (-0.2).sp),
                        fontWeight = if (ticked) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (ticked) colors.selectedName else colors.name,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 10.dp)) {
                        CheckBadge(ticked, colors.badge, size = 18.dp) {
                            Text(
                                "$number",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.check,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A node tile: two 18 sp lines and 10 dp above and below them. */
private val NODE_TILE = 56.dp
