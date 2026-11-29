package com.github.kr328.clash.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.theme.AirShapes
import com.github.kr328.clash.ui.theme.AirTypography
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airPalette

/** Use for a one-off choice whose consequence should start after the sheet has left. */
@Composable
internal fun DuckerConfirmSheet(
    title: String,
    description: String? = null,
    confirmLabel: String,
    cancelLabel: String = stringResource(R.string.cancel),
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    var confirmed by remember { mutableStateOf<Boolean?>(null) }
    DuckerConfirmSheet(
        open = confirmed == null,
        title = title,
        description = description,
        confirmLabel = confirmLabel,
        cancelLabel = cancelLabel,
        isDestructive = isDestructive,
        onConfirm = { if (confirmed == null) confirmed = true },
        onCancel = { if (confirmed == null) confirmed = false },
        onClosed = { if (confirmed == true) onConfirm() else onCancel() },
    )
}

/** Use for an open state or work in progress owned by the caller. */
@Composable
internal fun DuckerConfirmSheet(
    open: Boolean,
    title: String,
    confirmLabel: String?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onClosed: () -> Unit,
    description: String? = null,
    cancelLabel: String = stringResource(R.string.cancel),
    isDestructive: Boolean = false,
    busy: Boolean = false,
    busyLabel: String = confirmLabel.orEmpty(),
    progress: Float? = null,
    cancelWhileBusy: Boolean = false,
    /** Back can dismiss without selecting a visible answer, for example the update preference. */
    onDismiss: () -> Unit = onCancel,
    /** The confirm button's share of the row against the cancel button's 1. */
    confirmWeight: Float = 1f,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val dark = LocalThemeDark.current
    val oled = dark && MaterialTheme.colorScheme.background == Color.Black
    val air = LocalAirPalette.current ?: remember(dark, oled) { airPalette(dark, oled, wallpaper = null) }
    val safe = remember { FocusRequester() }

    MaterialTheme(colorScheme = air.scheme, typography = AirTypography, shapes = AirShapes) {
        CompositionLocalProvider(LocalAirPalette provides air) {
            DuckerFloatingSheet(
                open = open,
                title = title,
                busy = busy && !cancelWhileBusy,
                start = safe,
                onDismiss = onDismiss,
                onClosed = onClosed,
                titleStyle = MaterialTheme.typography.titleLarge,
            ) {
                if (description != null) Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = air.scheme.onSurfaceVariant,
                )
                content()

                val cancel: @Composable (Modifier) -> Unit = { modifier ->
                    SheetButton(
                        text = cancelLabel,
                        busyText = "",
                        busy = false,
                        enabled = !busy || cancelWhileBusy,
                        onClick = onCancel,
                        tonal = true,
                        tonalColor = air.scheme.surfaceContainerHigh,
                        // Alone it is the sheet's main button, the size of «Сохранить»; beside «confirm» both stay compact.
                        compact = confirmLabel != null,
                        modifier = modifier.focusRequester(safe),
                    )
                }
                if (confirmLabel == null) {
                    cancel(Modifier)
                } else {
                    val confirm: @Composable (Modifier) -> Unit = { modifier ->
                        SheetButton(
                            text = confirmLabel,
                            busyText = busyLabel,
                            busy = busy,
                            enabled = true,
                            onClick = onConfirm,
                            danger = isDestructive,
                            progress = progress,
                            compact = true,
                            modifier = modifier,
                        )
                    }
                    val gap = 10.dp
                    val labels = listOf(cancelLabel, confirmLabel, busyLabel)
                    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                    val widths = labelWeights(labels, style, 12.dp)
                    val density = LocalDensity.current
                    val (cancelWidth, confirmWidth) = with(density) {
                        val workingWidth = if (busy || busyLabel != confirmLabel) widths[2] + 32.dp.toPx() else 0f
                        widths[0].toDp() to maxOf(widths[1], workingWidth).toDp()
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val share = (maxWidth - gap) / (1f + confirmWeight)
                        if (cancelWidth <= share && confirmWidth <= share * confirmWeight) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                cancel(Modifier.weight(1f))
                                confirm(Modifier.weight(confirmWeight))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                cancel(Modifier)
                                confirm(Modifier)
                            }
                        }
                    }
                }
            }
        }
    }
}
