package com.github.kr328.clash.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.airHairline
import com.github.kr328.clash.ui.theme.LocalThemeDark

internal class HelpItem(val icon: ImageVector, @StringRes val title: Int, @StringRes val text: Int)

/**
 * Air's explanation of a settings page, laid out as the vendor steps (D-604): one group, each setting by its row's icon
 * and name over one or two short sentences, and «Понятно» under it.
 */
@Composable
internal fun AirSettingsHelp(open: Boolean, title: String, items: List<HelpItem>, onDismiss: () -> Unit, onClosed: () -> Unit) {
    DuckerConfirmSheet(
        open = open,
        title = title,
        confirmLabel = null,
        cancelLabel = stringResource(R.string.dismiss),
        onConfirm = onDismiss,
        onCancel = onDismiss,
        onClosed = onClosed,
    ) {
        val scheme = MaterialTheme.colorScheme
        val air = LocalAirPalette.current ?: return@DuckerConfirmSheet
        val divider = airHairline(LocalThemeDark.current)
        // The baseline's depth under the circle's top: the capitals' height less the 1 dp the circle sits below them.
        val capFromTop = with(LocalDensity.current) { (TitleStyle.fontSize.toPx() * ONEST_CAP_HEIGHT - 1.dp.toPx()).roundToInt() }
        Column(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
            items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = TEXT_START, end = 14.dp), color = divider)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(ICON_GAP),
                ) {
                    // The circle's top 1 dp under the top of the title's capitals, whatever the font size: aligned to
                    // the title's baseline by the font's cap height (the owner, 29.11: higher, it read as above the title).
                    Box(
                        Modifier.alignBy { capFromTop }.size(ICON_CIRCLE).background(air.selectedSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(16.dp))
                    }
                    Column(Modifier.weight(1f).alignBy(FirstBaseline), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(item.title),
                            modifier = Modifier.semantics { heading() },
                            style = TitleStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Text(
                            stringResource(item.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private val ICON_CIRCLE = 28.dp

/** Onest's capitals, a share of the font size (OS/2 sCapHeight 707 of 1000 units). */
private const val ONEST_CAP_HEIGHT = 0.707f

private val TitleStyle @Composable get() = MaterialTheme.typography.bodyMedium
private val ICON_GAP = 12.dp

/** Where an item's text starts: the row's inset, the icon's circle and the gap. Dividers start there. */
private val TEXT_START = 14.dp + ICON_CIRCLE + ICON_GAP
