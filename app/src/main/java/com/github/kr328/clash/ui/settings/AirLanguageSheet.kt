package com.github.kr328.clash.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.theme.AirNestedShape
import com.github.kr328.clash.ui.theme.AirPalette
import com.github.kr328.clash.ui.theme.LocalAirPalette
import java.util.Locale

/**
 * Air's language sheet: the system's language on a plate of its own, the languages as tiles two to a row, a lone last
 * one across both. The tiles carry no flags: a language is not a country.
 */
@Composable
internal fun AirLanguageSheet(
    open: Boolean,
    selected: String,
    /** The languages by their tags, without the system's choice. */
    languages: List<Pair<String, String>>,
    systemName: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val air = checkNotNull(LocalAirPalette.current)
    val scheme = MaterialTheme.colorScheme
    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.language),
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
        titleStyle = MaterialTheme.typography.titleLarge,
        softShadow = true,
        titleAction = {
            Box(
                Modifier.minimumInteractiveComponentSize().size(34.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Symbols.Close, stringResource(R.string.config_result_close), Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
            }
        },
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LanguageTile(
                air, stringResource(R.string.settings_language_system), stringResource(R.string.settings_system_language, systemName),
                selected = selected.isEmpty(), onClick = { onSelect("") }, plate = true, modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                languages.chunked(2).forEach { row ->
                    // A lone last tile takes the whole row, so the grid ends even.
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                        row.forEach { (tag, name) ->
                            LanguageTile(
                                air, name, tag.substringBefore('-').uppercase(Locale.ROOT),
                                selected = selected == tag, onClick = { onSelect(tag) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.settings_language_immediate),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/** A language's tile, or the system's plate: the name over a short line, the chosen one marked as Proxies' chosen node. */
@Composable
private fun LanguageTile(
    air: AirPalette,
    name: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    plate: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.heightIn(min = TILE_HEIGHT).clip(AirNestedShape)
            .background(if (selected) air.proxySelectedSurface else air.sheetNestedSurface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = if (plate) 16.dp else 14.dp, vertical = if (plate) 14.dp else 12.dp),
    ) {
        Column(
            // The mark's room, so that the chosen name never runs under it.
            Modifier.align(Alignment.CenterStart).padding(end = if (selected) BADGE + 6.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val weight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            val nameStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = weight)
            // A long name shrinks to fit its tile rather than losing its end: «Bahasa Indonesia» on a narrow phone. One
            // line's height for every script: Chinese, Persian and Arabic fonts stand taller and made their rows taller.
            Box(Modifier.height(NAME_LINE), contentAlignment = Alignment.CenterStart) {
                val line = Modifier.wrapContentHeight(unbounded = true)
                if (plate) Text(name, line, style = nameStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else FitLabel(name, nameStyle, line)
            }
            Text(
                detail,
                style = if (plate) MaterialTheme.typography.bodySmall
                else MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) Box(
            Modifier.align(Alignment.TopEnd).size(BADGE).background(air.proxySelectionBadge, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Symbols.Check, null, Modifier.size(14.dp), tint = air.onProxySelectionBadge)
        }
    }
}

private val TILE_HEIGHT = 60.dp
private val NAME_LINE = 20.dp
private val TILE_GAP = 8.dp
private val BADGE = 20.dp
