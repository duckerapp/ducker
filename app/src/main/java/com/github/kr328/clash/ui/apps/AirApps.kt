package com.github.kr328.clash.ui.apps

import com.github.kr328.clash.ui.components.switchTicked
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.ui.components.AlertSeverity
import com.github.kr328.clash.ui.components.DuckerAlertCard
import com.github.kr328.clash.ui.components.DuckerSwitch
import com.github.kr328.clash.ui.components.Icon
import com.github.kr328.clash.ui.components.PillSegments
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.SearchField
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.TvLazyColumn
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.features.featureCardPart
import com.github.kr328.clash.ui.settings.ScrollFade
import com.github.kr328.clash.ui.settings.settingsHeadingStyle
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airHairline

/**
 * Air's «Приложения» (the owner, 30.11): the mode on the page's track with its rule under it, the provider's choice as
 * Air's tip card, the search, one quiet line of the count and its two actions, and the apps as one card of rows, as
 * «Подключения» has them. Phone only: Air never runs on a TV.
 */
@Composable
internal fun AirAppsScreen(
    state: AppsState,
    onMode: (AccessControlMode) -> Unit,
    onToggle: (String) -> Unit,
    onQuery: (String) -> Unit,
    onShowSystem: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val mode = state.mode

    // The header stays at the top and the page scrolls under it, fading there, as Settings' pages (the owner, 30.11).
    // The cards' soft shadows need the list's full width, so its side margins are inside it.
    Column(modifier.fillMaxSize().screenInsets()) {
    ScreenHeader(stringResource(R.string.access_control), Modifier.padding(start = 16.dp, top = 10.dp, end = 16.dp), onBack = onBack)
    Box(Modifier.weight(1f)) {
    TvLazyColumn(
        state = list,
        overscrollEffect = null,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = TabHeaderGap, bottom = 16.dp + navigationRoom()),
    ) {
        // The switch waits for the stored mode, or its pill would ride from the first segment as the screen opens (D-326).
        if (mode == null) return@TvLazyColumn

        item {
            val modes = listOf(AccessControlMode.DenySelected, AccessControlMode.AcceptSelected)
            Column {
                Text(
                    stringResource(R.string.apps_route_heading),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
                )
                PillSegments(
                    labels = listOf(stringResource(R.string.apps_segment_except), stringResource(R.string.apps_segment_only)),
                    selected = modes.indexOf(mode),
                    onSelect = { onMode(modes[it]) },
                    onPage = true,
                )
                Text(
                    appsModeHint(mode, state.selected.isEmpty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp),
                )
            }
        }

        if (state.profileExcluded > 0 || state.profileIncluded > 0) item {
            DuckerAlertCard(
                severity = AlertSeverity.Info,
                title = stringResource(R.string.apps_provider_choice),
                text = if (state.profileIncluded > 0) {
                    stringResource(R.string.apps_profile_include, state.profileIncluded, state.profileInstalled)
                } else stringResource(
                    if (state.providerLock) R.string.apps_profile_exclude else R.string.apps_profile_exclude_open,
                    state.profileExcluded, state.profileInstalled,
                ),
                modifier = Modifier.padding(top = 14.dp),
            )
        }

        item {
            SearchField(
                value = state.query, onValue = onQuery, hint = stringResource(R.string.apps_search),
                modifier = Modifier.padding(top = 14.dp).fillMaxWidth().height(48.dp), flatFill = scheme.surfaceContainer,
            )
        }

        // One quiet line over the card, as Settings' group headings: the count, and the bulk action as words.
        item {
            val marked = state.apps.any { !it.locked && !it.provider && it.packageName in state.selected }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    appsCount(state),
                    style = settingsHeadingStyle(), color = scheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                TextAction(
                    stringResource(if (marked) R.string.apps_select_none else R.string.apps_select_all),
                    enabled = state.apps.isNotEmpty(),
                    onClick = if (marked) onSelectNone else onSelectAll,
                )
            }
        }

        // «Системные» heads the card as a row with Air's switch: a filter of this list, not a button beside it.
        item {
            SystemRow(state.showSystem, last = state.apps.isEmpty()) { onShowSystem(!state.showSystem) }
        }

        if (state.loading) item {
            Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
        } else if (state.apps.isEmpty()) item {
            Text(
                stringResource(R.string.proxy_search_empty),
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
            )
        }

        itemsIndexed(state.apps, key = { _, app -> app.packageName }) { index, app ->
            AppLine(
                app = app,
                // A config row's mark tells where it goes, in the mode's sense (D-471).
                checked = if (app.provider) app.inTunnel == (mode == AccessControlMode.AcceptSelected)
                else app.packageName in state.selected,
                first = false,
                last = index == state.apps.lastIndex,
                onToggle = { onToggle(app.packageName) },
            )
        }
    }
    ScrollFade(list)
    }
    }
}

/** An app's row in the card: icon, name and what decides it, the round mark or the config's lock. */
@Composable
private fun AppLine(app: AppRow, checked: Boolean, first: Boolean, last: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current ?: return
    Column(Modifier.fillMaxWidth().featureCardPart(first, last)) {
        if (!first) HorizontalDivider(Modifier.padding(start = 64.dp, end = 16.dp), color = airHairline(LocalThemeDark.current))
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = checked, enabled = !app.locked, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIcon(app.packageName, 36.dp, Modifier.clip(RoundedCornerShape(10.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    app.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        app.ruled -> stringResource(R.string.apps_ruled)
                        app.changed -> stringResource(R.string.apps_changed_by_you)
                        app.provider -> stringResource(R.string.apps_provider_choice)
                        else -> app.packageName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (app.changed) FontWeight.Medium else null,
                    color = if (app.changed) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (app.locked) {
                // What the config decided, in place of a mark that would do nothing.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Symbols.Lock, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(
                        stringResource(if (app.inTunnel) R.string.apps_locked_tunnel else R.string.apps_locked_direct),
                        style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant,
                    )
                }
            } else if (checked) {
                // The selection badge of Air's other lists: graphite with a check.
                Box(Modifier.size(22.dp).background(air.proxySelectionBadge, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Symbols.Check, contentDescription = null, tint = air.onProxySelectionBadge, modifier = Modifier.size(14.dp))
                }
            } else {
                Box(Modifier.size(22.dp).border(1.5.dp, scheme.onSurfaceVariant.copy(alpha = 0.35f), CircleShape))
            }
        }
    }
}

/** «Системные» at the head of the apps card: a tile in the icons' column, the name, Air's switch. */
@Composable
private fun SystemRow(on: Boolean, last: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().featureCardPart(first = true, last = last)
            .toggleable(value = on, role = Role.Switch, onValueChange = switchTicked { onClick() })
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Symbols.Settings, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Text(
            stringResource(R.string.apps_system_short), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        DuckerSwitch(on)
    }
}

/** «Отметить все» / «Снять все»: an action, so words alone, without a button's backing. */
@Composable
private fun TextAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text,
        style = settingsHeadingStyle(),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
