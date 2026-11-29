package com.github.kr328.clash.ui.home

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.Onest
import com.github.kr328.clash.util.Shortcut
import com.github.kr328.clash.util.Vendor
import com.github.kr328.clash.util.labelWith
import com.github.kr328.clash.util.shortcuts

/** Шаг панели «работа в фоне» (D-109). */
enum class BackgroundStep {
    /** Объяснить и попросить Android не усыплять ducker. */
    Allow,

    /** Android уже разрешил; осталось то, что оболочка телефона делает сама (D-107). */
    Vendor,
}

/**
 * Своя панель перед системным окном «Разрешить работу в фоне?» (D-109). Системное окно
 * говорит только о минусе — «может сократить время работы батареи», — и без объяснения
 * человек жмёт «Отказать». Панель показывается после первого удачного подключения: тогда
 * понятно, о чём речь.
 *
 * На телефонах, которые сами закрывают приложения в фоне, после разрешения в той же
 * панели идёт второй шаг — что включить в настройках оболочки.
 */
@Composable
fun BackgroundSheet(
    open: Boolean,
    step: BackgroundStep,
    vendor: Vendor?,
    /** MIUI's autostart for ducker; `null` — unknown (F-418). */
    autostart: Boolean?,
    onAllow: () -> Unit,
    /** Экран оболочки; `null` — страница приложения. */
    onOpen: (Shortcut?) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val vendorStep = vendor?.takeIf { step == BackgroundStep.Vendor }
    if (LocalAirPalette.current != null) {
        AirBackgroundSheet(open, vendorStep, autostart, onAllow, onOpen, onDismiss, onClosed)
        return
    }

    DuckerConfirmSheet(
        open = open,
        title = if (vendorStep != null) {
            stringResource(R.string.background_vendor_title, stringResource(vendorStep.names))
        } else stringResource(R.string.background_sheet_title),
        description = if (vendorStep != null) {
            stringResource(R.string.background_vendor_step) + " " + stringResource(vendorStep.steps)
        } else stringResource(R.string.background_sheet_text),
        confirmLabel = if (vendorStep == null) stringResource(R.string.background_allow) else null,
        cancelLabel = stringResource(if (vendorStep != null) R.string.done else R.string.not_now),
        onConfirm = onAllow,
        onCancel = onDismiss,
        onClosed = onClosed,
    ) {
        vendorStep?.shortcuts?.ifEmpty { listOf(null) }?.forEach { shortcut ->
            SheetButton(
                text = stringResource(shortcut.labelWith(autostart)),
                busyText = "",
                busy = false,
                enabled = true,
                onClick = { onOpen(shortcut) },
            )
        }
    }
}

/**
 * The Air phone's two steps: the reason under the title and the request on its own plate; the vendor's instructions as
 * numbered steps, one sentence each, with the menu names in bold. Each step's secondary action sits on the left of a
 * wider primary one (the owner, 29.11). The texts are the translated paragraphs, split at runtime.
 */
@Composable
private fun AirBackgroundSheet(
    open: Boolean,
    vendor: Vendor?,
    autostart: Boolean?,
    onAllow: () -> Unit,
    onOpen: (Shortcut?) -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    if (vendor == null) {
        val text = sentences(stringResource(R.string.background_sheet_text))
        DuckerConfirmSheet(
            open = open,
            title = stringResource(R.string.background_sheet_title),
            description = text.first(),
            confirmLabel = stringResource(R.string.background_allow),
            cancelLabel = stringResource(R.string.not_now),
            onConfirm = onAllow,
            onCancel = onDismiss,
            onClosed = onClosed,
            confirmWeight = CONFIRM_WEIGHT,
        ) {
            val request = text.drop(1).joinToString(" ")
            if (request.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape).padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Symbols.Shield, contentDescription = null, tint = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 1.dp).size(18.dp),
                    )
                    Text(request, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                }
            }
        }
        return
    }

    val shortcuts = vendor.shortcuts.ifEmpty { listOf(null) }
    val first = shortcuts.first()
    DuckerConfirmSheet(
        open = open,
        title = stringResource(R.string.background_vendor_title, stringResource(vendor.names)),
        description = stringResource(R.string.background_vendor_step),
        // The app's own settings page is the common case; its short label fits beside «Готово».
        confirmLabel = stringResource(if (first == null) R.string.settings_background_settings else first.labelWith(autostart)),
        cancelLabel = stringResource(R.string.done),
        onConfirm = { onOpen(first) },
        onCancel = onDismiss,
        onClosed = onClosed,
        confirmWeight = CONFIRM_WEIGHT,
    ) {
        // Languages without written steps keep their own translated paragraph, split into sentences.
        val steps = if (booleanResource(R.bool.background_steps_written)) stringArrayResource(vendor.stepList).toList()
        else sentences(stringResource(vendor.steps))
        VendorSteps(steps)
        shortcuts.drop(1).forEach { shortcut ->
            SheetButton(
                text = stringResource(shortcut.labelWith(autostart)),
                busyText = "",
                busy = false,
                enabled = true,
                onClick = { onOpen(shortcut) },
                tonal = true,
                tonalColor = scheme.surfaceContainerHigh,
                compact = true,
            )
        }
    }
}

@Composable
private fun VendorSteps(steps: List<String>) {
    val scheme = MaterialTheme.colorScheme
    val air = LocalAirPalette.current ?: return
    val divider = scheme.onSurface.copy(alpha = if (LocalThemeDark.current) 0.07f else 0.06f)

    Column(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
        steps.forEachIndexed { index, step ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = STEP_TEXT_START, end = 14.dp), color = divider)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // The badge is as tall as the text's centred first line, so their centres meet at the top.
                Box(
                    Modifier.size(STEP_LINE).background(air.selectedSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = StepNumber, color = scheme.onSurface)
                }
                Text(stepText(step, scheme.onSurface), style = StepText, color = scheme.onSurfaceVariant)
            }
        }
    }
}

private val STEP_LINE = 20.dp

/** Where a step's text starts: the row's inset, the badge and the gap. Dividers start there. */
private val STEP_TEXT_START = 14.dp + STEP_LINE + 12.dp

private val StepText = TextStyle(
    fontFamily = Onest,
    fontSize = 13.5.sp,
    lineHeight = 20.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private val StepNumber = TextStyle(
    fontFamily = Onest,
    fontSize = 11.sp,
    lineHeight = 11.sp,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum",
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)
private const val CONFIRM_WEIGHT = 1.6f

/** Sentence ends of the shipped languages; Chinese full stops take no space after them. */
private val SENTENCE_END = Regex("""(?<=[.!?؟])\s+|(?<=[。！？])\s*""")

/** A translated paragraph as its sentences: the vendor steps are one sentence each in every language. */
internal fun sentences(text: String): List<String> = text.split(SENTENCE_END).map { it.trim() }.filter { it.isNotEmpty() }

/**
 * `**…**` in the written steps, and «…», “…”, „…“, "…" and 「…」 in the translated paragraphs, around a menu name: the
 * name in bold without its marks.
 */
private val QUOTED = Regex("""\*\*(.+?)\*\*|«\s*([^»]+?)\s*»|“([^”]+)”|„([^“]+)“|"([^"]+)"|「([^」]+)」""")

internal fun stepText(step: String, strong: Color): AnnotatedString = buildAnnotatedString {
    var at = 0
    QUOTED.findAll(step).forEach { match ->
        append(step, at, match.range.first)
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strong)) {
            append(match.groupValues.drop(1).first { it.isNotEmpty() })
        }
        at = match.range.last + 1
    }
    append(step, at, step.length)
}
