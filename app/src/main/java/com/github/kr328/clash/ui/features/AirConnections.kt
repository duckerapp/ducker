package com.github.kr328.clash.ui.features

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.Pill
import com.github.kr328.clash.ui.components.PillSegments
import com.github.kr328.clash.ui.components.ScreenHeader
import com.github.kr328.clash.ui.components.SearchField
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.TabHeaderGap
import com.github.kr328.clash.ui.components.formatBytes
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.navigationRoom
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airHairline

/** One app's connections on Air's page, the newest first; the group stands where its newest connection does. */
internal class AppConnections(val app: ConnectionApp, val rows: List<ConnectionRow>) {
    val total: Long get() = rows.sumOf(ConnectionRow::total)
    val closed: Boolean get() = rows.all(ConnectionRow::closed)
}

internal fun List<ConnectionRow>.byApp(): List<AppConnections> =
    groupBy { it.app.key }.values.map { AppConnections(it.first().app, it) }

/**
 * Air's «Подключения» (D-608): the search pill, the routes filter beside «Сбросить все», and one card of apps, each
 * app once with its connections under it. A connection's details and actions are in a floating sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AirConnectionsScreen(
    state: ConnectionsState,
    running: Boolean,
    onClearApp: () -> Unit,
    onClearSite: () -> Unit,
    onSearch: (String) -> Unit,
    onCloseAll: () -> Unit,
    onVia: (ConnectionVia) -> Unit,
    onOnly: (ConnectionRow, Boolean) -> Unit,
    onClose: (ConnectionRow) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    var expanded by rememberSaveable { mutableStateOf(setOf<String>()) }
    var details by remember { mutableStateOf<ConnectionRow?>(null) }
    var detailsOpen by remember { mutableStateOf(false) }
    val groups = remember(state.rows) { state.rows.byApp() }

    LazyColumn(
        state = list,
        modifier = modifier.fillMaxSize().screenInsets().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(FeatureGap),
        contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp + navigationRoom()),
    ) {
        item {
            // «Сбросить» in the header's corner, opposite the back arrow: the filter keeps its whole line (the owner, 29.11).
            ScreenHeader(stringResource(R.string.connections), onBack = onBack, modifier = Modifier.padding(bottom = TabHeaderGap - FeatureGap)) {
                if (running) {
                    val enabled = if (state.narrowed) state.rows.any { !it.closed } else state.count > 0
                    val label = stringResource(if (state.narrowed) R.string.connections_reset_shown else R.string.connections_reset)
                    Box(
                        Modifier.minimumInteractiveComponentSize().size(40.dp).duckerSoftShadow(CircleShape).clip(CircleShape)
                            .background(scheme.surfaceContainer)
                            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onCloseAll)
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Symbols.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp),
                            tint = if (enabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }

        if (!running) {
            item {
                Column(Modifier.fillMaxWidth().featureCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.connections_off_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.connections_off), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            return@LazyColumn
        }

        item {
            SearchField(
                value = state.query, onValue = onSearch, hint = stringResource(R.string.connections_search),
                modifier = Modifier.fillMaxWidth().height(48.dp), flatFill = scheme.surfaceContainer,
            )
        }

        item {
            val vias = ConnectionVia.entries
            PillSegments(
                labels = listOf(
                    stringResource(R.string.connections_filter_all),
                    stringResource(R.string.apps_mode_only),
                    stringResource(R.string.apps_mode_except),
                ),
                selected = vias.indexOf(state.via),
                onSelect = { onVia(vias[it]) },
            )
        }

        // What narrowed the list, with ✕: the way back.
        if (state.app != null) item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(text = appLabel(state.app).isolated(), onClick = onClearApp, selected = true, icon = Symbols.Close)
                state.site?.let { Pill(text = it.isolated(), onClick = onClearSite, selected = true, icon = Symbols.Close) }
            }
        }

        if (state.loaded && groups.isEmpty()) item {
            Text(
                stringResource(if (state.query.isBlank() && state.via == ConnectionVia.All) R.string.connections_empty else R.string.proxy_search_empty),
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        }

        if (groups.isNotEmpty()) item {
            val divider = airHairline(LocalThemeDark.current)
            Column(Modifier.fillMaxWidth().featureCard()) {
                groups.forEachIndexed { index, group ->
                    if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp, end = 16.dp), color = divider)
                    val key = group.app.key
                    val many = group.rows.size > 1
                    val open = many && key in expanded
                    AppRow(group, many, open) {
                        if (many) expanded = if (open) expanded - key else expanded + key
                        else { details = group.rows.first(); detailsOpen = true }
                    }
                    AnimatedVisibility(
                        visible = open,
                        enter = expandVertically(tween(220)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(100)),
                        label = "App connections",
                    ) {
                        Column {
                            group.rows.forEach { row ->
                                ConnectionLine(row) { details = row; detailsOpen = true }
                            }
                        }
                    }
                }
            }
        }
    }

    details?.let { row ->
        ConnectionSheet(
            row = row,
            open = detailsOpen,
            onOnly = { site -> onOnly(row, site); detailsOpen = false },
            onClose = { onClose(row); detailsOpen = false },
            onDismiss = { detailsOpen = false },
            onClosed = { details = null },
        )
    }
}

@Composable
private fun AppRow(group: AppConnections, many: Boolean, open: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val first = group.rows.first()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp).alpha(if (group.closed) CLOSED_ALPHA else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppMark(group.app)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(appLabel(group.app), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (many) pluralStringResource(R.plurals.connections_count, group.rows.size, formatCount(group.rows.size)) else siteOf(first),
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(formatBytes(group.total), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant)
                if (many) {
                    val turn by animateFloatAsState(if (open) 180f else 0f, tween(200), label = "App chevron")
                    Icon(
                        Symbols.KeyboardArrowDown, contentDescription = null, tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = turn },
                    )
                }
            }
            RouteChip(first)
        }
    }
}

/** A connection of an opened app: its site and where it went, under the app's name. */
@Composable
private fun ConnectionLine(row: ConnectionRow, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(start = 68.dp, end = 16.dp, top = 8.dp, bottom = 8.dp).alpha(if (row.closed) CLOSED_ALPHA else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(siteOf(row), style = MaterialTheme.typography.bodyMedium.named(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (row.closed) stringResource(R.string.connections_closed) else formatBytes(row.total),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant,
            )
        }
        RouteChip(row)
    }
}

/** Where it went: the node, or «Мимо VPN». */
@Composable
private fun RouteChip(row: ConnectionRow) {
    val scheme = MaterialTheme.colorScheme
    val text = if (row.direct) stringResource(R.string.rule_direct) else row.node
    if (text.isEmpty()) return
    Text(
        text.isolated(),
        style = MaterialTheme.typography.labelSmall.named(),
        fontWeight = FontWeight.Medium,
        color = scheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 150.dp).background(scheme.surfaceContainerHigh, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

private fun siteOf(row: ConnectionRow) = if (row.port == 443 || row.port == 80 || row.port == 0) row.site else "${row.site}:${row.port}"

/** A connection's details and what can be done with it. */
@Composable
private fun ConnectionSheet(
    row: ConnectionRow,
    open: Boolean,
    onOnly: (site: Boolean) -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    DuckerFloatingSheet(
        open = open,
        title = appLabel(row.app),
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
        titleStyle = MaterialTheme.typography.titleLarge,
        softShadow = true,
        titleAction = { SheetCloseButton(onDismiss) },
    ) {
        val divider = airHairline(LocalThemeDark.current)
        val facts = listOfNotNull(
            stringResource(R.string.rule_site) to "${row.site}:${row.port}",
            row.address.takeIf { it.isNotEmpty() && it != row.site }?.let { "IP" to it },
            stringResource(R.string.connection_protocol) to if (row.udp) "UDP" else "TCP",
            row.rule.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.connection_rule) to it },
            stringResource(R.string.probe_report_node) to if (row.direct) stringResource(R.string.rule_direct) else row.node,
            stringResource(R.string.connection_traffic) to formatBytes(row.total),
        )
        Column(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
            facts.forEachIndexed { index, (label, value) ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = divider)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Text(
                        value.isolated(), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum").named(),
                        fontWeight = FontWeight.Medium, color = scheme.onSurface,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetButton(
                text = stringResource(R.string.connection_only_app), busyText = "", busy = false, enabled = true,
                onClick = { onOnly(false) }, tonal = true, tonalColor = scheme.surfaceContainerHigh, compact = true,
                modifier = Modifier.weight(1f),
            )
            SheetButton(
                text = stringResource(R.string.connection_only_site), busyText = "", busy = false, enabled = true,
                onClick = { onOnly(true) }, tonal = true, tonalColor = scheme.surfaceContainerHigh, compact = true,
                modifier = Modifier.weight(1f),
            )
        }
        SheetButton(
            text = stringResource(R.string.connection_close), busyText = "", busy = false, enabled = !row.closed,
            onClick = onClose, danger = true, compact = true, icon = Symbols.Close,
        )
    }
}

private const val CLOSED_ALPHA = 0.5f
