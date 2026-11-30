package com.github.kr328.clash.ui.config

import com.github.kr328.clash.ui.subscriptions.SubscriptionSheetDivider
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.AirShadow
import com.github.kr328.clash.ui.components.BackButton
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.asName
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.machine
import com.github.kr328.clash.ui.components.named
import com.github.kr328.clash.ui.components.sheetButton
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.AirOledEdge
import com.github.kr328.clash.ui.theme.AirSheetGroupShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airHairline
import com.github.kr328.clash.ui.theme.segments

/*
 * The Air config editor (D-637): the owner's concept of 01.12.2026 in the parts the other Air screens use — the round
 * back button, cards in the cards' fill and soft shadow, a floating pill as the dock, sheets with nested tiles as the
 * active subscription's «⋯». TV and the glass style keep the screen of D-124.
 */

/** A card of the screen: the cards' fill, their soft shadow on the light theme and their edge on OLED. */
@Composable
internal fun Modifier.airConfigCard(shape: Shape, shadow: AirShadow = AirShadow.Card): Modifier {
    val oled = LocalAirPalette.current?.oled == true
    return duckerSoftShadow(shape, shadow).clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
        .then(if (oled) Modifier.border(1.dp, AirOledEdge, shape) else Modifier)
}

/** Back, whose config it is and what kind, and «Сохранить»: graphite once there is something to save. */
@Composable
internal fun AirConfigHeader(
    kind: String,
    name: String,
    dirty: Boolean,
    busy: Boolean,
    enabled: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit,
    back: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BackButton(onBack, back)
        Column(Modifier.weight(1f).padding(start = 8.dp, end = 12.dp)) {
            Text(
                name.asName(),
                // A step under the page titles: «Утка в инвизе» did not fit beside «Сохранить» (the owner, 01.12).
                style = MaterialTheme.typography.titleMedium.named(),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(kind, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
        }
        AirSavePill(stringResource(R.string.save), dirty, busy, enabled, onSave)
    }
}

@Composable
private fun AirSavePill(label: String, dirty: Boolean, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val air = LocalAirPalette.current ?: return
    val scheme = MaterialTheme.colorScheme
    // Clean: the page's deeper track, as a quiet button; with edits: the graphite of the other main buttons.
    val fill = if (dirty) air.powerOn.last() else air.segments(LocalThemeDark.current, onPage = true).track
    val ink = if (dirty) air.onPowerOn else scheme.onSurfaceVariant
    Box(
        // The back button's 40 dp circle high, so the header's two ends match (the owner, 01.12).
        Modifier.height(40.dp).widthIn(min = 92.dp).clip(CircleShape).background(fill)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        // The label stays under the ring, so the pill keeps its width while saving.
        FitLabel(label, MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), Modifier.alpha(if (busy) 0f else 1f), color = ink)
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = ink)
    }
}

/** The note on what Save does here, closed by its «×» for the rest of this visit. */
@Composable
internal fun AirConfigBanner(text: String, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().airConfigCard(AirCompactTileShape).padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Symbols.Info, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(
            text,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AirIconButton(Symbols.Close, stringResource(R.string.config_result_close), size = 40.dp, iconSize = 18.dp, onClick = onClose)
    }
}

/** A plain round icon button: a ripple in its circle, no fill of its own. */
@Composable
internal fun AirIconButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    Box(
        Modifier.size(size).clip(CircleShape)
            .then(if (active && air != null) Modifier.background(air.segments(LocalThemeDark.current).track) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = scheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(iconSize))
    }
}

/**
 * The floating tools, as Air's dock: «Разделы» with its word, search, check and «⋯». Undo and redo slide in while
 * there is something to undo — not in the concept, but typing needs them at hand, and the pill rides the keyboard.
 */
@Composable
internal fun AirConfigToolbar(
    ready: Boolean,
    canCheck: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    searching: Boolean,
    onSections: () -> Unit,
    onSearch: () -> Unit,
    onCheck: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        // A faint hairline: white on the white code card, the pill merged into it (the owner, 01.12).
        modifier.airConfigCard(CircleShape, AirShadow.Floating)
            .then(if (LocalAirPalette.current?.oled == true) Modifier else Modifier.border(1.dp, airHairline(LocalThemeDark.current), CircleShape))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.heightIn(min = TOOL).clip(CircleShape)
                .clickable(enabled = ready, role = Role.Button, onClick = onSections)
                .padding(start = 12.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Symbols.List, contentDescription = null, modifier = Modifier.size(20.dp), tint = scheme.onSurface.copy(alpha = if (ready) 1f else 0.3f))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.config_sections),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface.copy(alpha = if (ready) 1f else 0.3f),
                maxLines = 1,
            )
        }
        // 40 dp: with undo and redo out the pill must still fit a 360 dp phone.
        AirIconButton(Symbols.Search, stringResource(R.string.config_search), ready, size = TOOL, active = searching, onClick = onSearch)
        AirIconButton(Symbols.TaskAlt, stringResource(R.string.config_format), canCheck, size = TOOL, onClick = onCheck)
        AnimatedVisibility(
            visible = canUndo || canRedo,
            enter = expandHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180, delayMillis = 60)),
            exit = shrinkHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(120)),
        ) {
            Row {
                AirIconButton(Symbols.Undo, stringResource(R.string.config_undo), canUndo, size = TOOL, onClick = onUndo)
                AirIconButton(Symbols.Redo, stringResource(R.string.config_redo), canRedo, size = TOOL, onClick = onRedo)
            }
        }
        AirIconButton(Symbols.MoreHoriz, stringResource(R.string.config_save_as), ready, size = TOOL, iconSize = 24.dp, onClick = onMore)
    }
}

private val TOOL = 40.dp

/**
 * Search in the banner's place: the query in a card with its «1/3», previous, next, the replace row and close. The
 * replacement unfolds under it; an empty «Заменить на…» deletes what was found.
 */
@Composable
internal fun AirConfigSearch(
    query: String,
    onQuery: (String) -> Unit,
    matches: Int,
    current: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    replacement: String,
    onReplacement: (String) -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var replacing by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AirConfigField(
                value = query,
                onValue = onQuery,
                placeholder = stringResource(R.string.config_search),
                icon = Symbols.Search,
                modifier = Modifier.weight(1f).focusRequester(focus),
            ) {
                if (query.isNotEmpty()) {
                    Text(
                        if (matches > 0) "${formatCount((current + 1).coerceAtLeast(1))}/${formatCount(matches)}"
                        else stringResource(R.string.config_search_none),
                        style = MaterialTheme.typography.labelMedium.machine(),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            AirIconButton(Symbols.KeyboardArrowUp, stringResource(R.string.config_search_previous), matches > 0, size = 40.dp, onClick = onPrevious)
            AirIconButton(Symbols.KeyboardArrowDown, stringResource(R.string.config_search_next), matches > 0, size = 40.dp, onClick = onNext)
            AirIconButton(Symbols.FindReplace, stringResource(R.string.config_replace), size = 40.dp, active = replacing) { replacing = !replacing }
            AirIconButton(Symbols.Close, stringResource(R.string.config_search_close), size = 40.dp, onClick = onClose)
        }
        AnimatedVisibility(
            visible = replacing,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow), expandFrom = Alignment.Top) + fadeIn(tween(200, delayMillis = 60)),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AirConfigField(
                    value = replacement,
                    onValue = onReplacement,
                    placeholder = stringResource(R.string.config_replace_with),
                    icon = Symbols.FindReplace,
                    modifier = Modifier.weight(1f),
                )
                AirTextPill(stringResource(if (replacement.isEmpty()) R.string.config_delete_one else R.string.config_replace_one), matches > 0, onReplaceOne)
                AirTextPill(stringResource(R.string.config_replace_all), matches > 0, onReplaceAll)
            }
        }
    }
}

/** A one-line field in a card: its icon, the text left to right in every language, and an end of its own. */
@Composable
private fun AirConfigField(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    end: @Composable RowScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge.machine().copy(color = scheme.onSurface)
    BasicTextField(
        value = value,
        onValueChange = onValue,
        modifier = modifier,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(scheme.onSurface),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(48.dp).airConfigCard(CircleShape).padding(start = 14.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = scheme.onSurfaceVariant, maxLines = 1)
                    inner()
                }
                end()
            }
        },
    )
}

@Composable
private fun AirTextPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(48.dp).airConfigCard(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** «Разделы»: the top-level keys in one nested card, as the subscription sheet's rows; a tap goes to the line. */
@Composable
internal fun AirSectionsSheet(text: String, onPick: (Int) -> Unit, onClosed: () -> Unit) {
    val sections = remember(text) { sections(text) }
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(true) }
    var picked by remember { mutableStateOf<Int?>(null) }

    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.config_sections),
        busy = false,
        onDismiss = { open = false },
        // The jump once the sheet is gone: under it the scroll is not seen.
        onClosed = {
            picked?.let(onPick)
            onClosed()
        },
    ) {
        if (sections.isEmpty()) {
            Text(stringResource(R.string.config_sections_none), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            return@DuckerFloatingSheet
        }
        // One nested group with hairlines between the rows, as the active subscription's «⋯».
        Column(Modifier.fillMaxWidth().sheetSurface(AirSheetGroupShape)) {
            sections.forEachIndexed { index, (key, line) ->
                if (index > 0) SubscriptionSheetDivider()
                val known = SECTION_NAMES[key]
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 50.dp)
                        .clickable(role = Role.Button) {
                            picked = line
                            open = false
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        if (key.isEmpty()) {
                            Text(stringResource(R.string.config_section_settings), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        } else {
                            Text(key, style = MaterialTheme.typography.bodyMedium.machine(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        }
                        if (known != null) {
                            Text(stringResource(known), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        stringResource(R.string.config_section_line, line + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * «⋯»: the concept's «Сохранить как» — the text size, full screen, and the three ways to save, each a nested tile with
 * its icon in a raised circle, as the subscription sheet's actions.
 */
@Composable
internal fun AirMoreSheet(
    file: Boolean,
    textSize: Int,
    canSmaller: Boolean,
    canLarger: Boolean,
    onSmaller: () -> Unit,
    onLarger: () -> Unit,
    /** In full screen: the row leads back to the normal view. */
    full: Boolean,
    onFull: () -> Unit,
    onPick: (SaveAs) -> Unit,
    onClosed: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(true) }
    var picked by remember { mutableStateOf<SaveAs?>(null) }
    var toggle by remember { mutableStateOf(false) }

    DuckerFloatingSheet(
        open = open,
        title = stringResource(R.string.config_save_as),
        busy = false,
        onDismiss = { open = false },
        // The file picker and full screen once the sheet is gone, not under it.
        onClosed = {
            picked?.let(onPick)
            if (toggle) onFull()
            onClosed()
        },
    ) {
        // The subscription sheet's measures: nested groups 13 dp apart, its rows' type.
        Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(
                Modifier.fillMaxWidth().sheetSurface(AirSheetGroupShape).padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.config_text_size), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                AirRoundTextButton("A-", stringResource(R.string.config_text_smaller), canSmaller, onSmaller)
                Text(
                    formatCount(textSize),
                    modifier = Modifier.widthIn(min = 40.dp).padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.titleMedium.machine(),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                AirRoundTextButton("A+", stringResource(R.string.config_text_larger), canLarger, onLarger)
            }
            AirSheetOption(Symbols.Fullscreen, stringResource(if (full) R.string.config_fullscreen_exit else R.string.config_fullscreen), null) {
                toggle = true
                open = false
            }
            AirSheetOption(
                Symbols.AddCircleOutline,
                stringResource(if (file) R.string.config_add_profile else R.string.config_save_profile),
                stringResource(R.string.config_save_profile_hint_short),
            ) {
                picked = SaveAs.Profile
                open = false
            }
            AirSheetOption(Symbols.FileDownload, stringResource(R.string.config_save_file), stringResource(R.string.config_save_file_hint_short)) {
                picked = SaveAs.File
                open = false
            }
            AirSheetOption(Symbols.VisibilityOff, stringResource(R.string.config_save_bare), stringResource(R.string.config_save_bare_hint_short)) {
                picked = SaveAs.Bare
                open = false
            }
        }
    }
}

@Composable
private fun AirRoundTextButton(text: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.machine(),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
        )
    }
}

@Composable
private fun AirSheetOption(icon: ImageVector, title: String, hint: String?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current
    Row(
        Modifier.fillMaxWidth().sheetButton(AirSheetGroupShape, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // The icon on the sheet's own fill, a circle cut out of the nested tile.
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(air?.scheme?.surfaceContainer ?: scheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** Air's code colours (the concept): blue keys, violet numbers and booleans, green comments, on the card's fill. */
internal object AirCodeColors {
    fun key(dark: Boolean) = Color(if (dark) 0xFF9DBCE3 else 0xFF2F5B8C)
    fun number(dark: Boolean) = Color(if (dark) 0xFFCBA8EA else 0xFF7A4C9E)
    fun comment(dark: Boolean) = Color(if (dark) 0xFF93B48D else 0xFF5B7F55)
    fun text(dark: Boolean) = Color(if (dark) 0xFF8CCBC4 else 0xFF2D7570)
    fun anchor(dark: Boolean) = Color(if (dark) 0xFFE8AE77 else 0xFF9C5A22)
    fun match(dark: Boolean) = Color(if (dark) 0x66E7B654 else 0x73EFB43C)
}
