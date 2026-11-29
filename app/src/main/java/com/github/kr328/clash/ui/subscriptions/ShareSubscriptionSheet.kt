package com.github.kr328.clash.ui.subscriptions

import com.github.kr328.clash.ui.components.isolated
import com.github.kr328.clash.ui.components.LocalTv
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.LocalFloatingSheet
import com.github.kr328.clash.ui.components.cardShadow
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.theme.AirSheetGroupShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import io.nayuki.qrcodegen.QrCode

/**
 * QR-код ссылки подписки (этап 10): перенести подписку на второй телефон или телевизор, не
 * набирая ссылку. Сканер ducker (D-88) читает его как ссылку, введённую руками. With the provider's
 * mirrors the code is an `install-config` link carrying them (stage 21, package 3).
 */
@Composable
fun ShareSubscriptionSheet(
    open: Boolean,
    name: String,
    link: String,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    // Ссылку вписывал человек: слишком длинную для QR (больше ~2 КБ) не рисуем, а не падаем.
    val qr = remember(link) { runCatching { QrCode.encodeText(link, QrCode.Ecc.MEDIUM) }.getOrNull() }

    DuckerFloatingSheet(
        open = open,
        title = name.isolated(),
        busy = false,
        onDismiss = onDismiss,
        onClosed = onClosed,
        centerTitle = true,
    ) {
        val floating = LocalFloatingSheet.current
        val scheme = MaterialTheme.colorScheme
        if (qr != null) {
            val surface = if (floating) {
                val paper = LocalAirPalette.current?.sheetNestedSurface?.takeUnless { LocalThemeDark.current } ?: Color.White
                // Keep the code's quiet zone inside the rounded corners, even on dense codes.
                Modifier.clip(AirSheetGroupShape).background(paper).padding(16.dp).qr(qr, paper)
            } else {
                val shape = MaterialTheme.shapes.large
                Modifier.cardShadow(shape).clip(shape).qr(qr)
            }
            val qrWidth = when {
                floating -> 220.dp
                LocalTv.current -> 180.dp
                else -> 280.dp
            }
            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .widthIn(max = qrWidth)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .then(surface),
            )
        }

        if (floating) {
            val style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Paragraph)
            val compactCaption = LocalDensity.current.fontScale <= 1f && LocalConfiguration.current.screenWidthDp >= 320
            Text(
                text = stringResource(R.string.share_qr_caption),
                style = style,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                maxLines = if (compactCaption) 2 else Int.MAX_VALUE,
                autoSize = if (compactCaption) TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize) else null,
            )
        } else {
            Text(
                text = stringResource(R.string.share_qr_hint, stringResource(R.string.scan_qr)),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = stringResource(R.string.share_qr_warning),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SheetButton(
            text = stringResource(R.string.done),
            busyText = stringResource(R.string.done),
            busy = false,
            enabled = true,
            tonal = floating,
            tonalColor = scheme.surfaceContainerHigh,
            onClick = onDismiss,
        )
    }
}

/**
 * Чёрное на белом с полем в четыре клетки — и в тёмной теме: светлые клетки на тёмном фоне
 * читают не все сканеры. Клетка — целое число пикселей, иначе края клеток размываются.
 */
internal fun Modifier.qr(qr: QrCode, paper: Color = Color.White) = drawWithCache {
    val cells = qr.size + 8
    val cell = (size.width / cells).toInt().toFloat()
    val start = (size.width - cell * qr.size) / 2
    val path = Path()

    for (y in 0 until qr.size) for (x in 0 until qr.size) {
        if (qr.getModule(x, y)) {
            path.addRect(Rect(start + x * cell, start + y * cell, start + (x + 1) * cell, start + (y + 1) * cell))
        }
    }

    onDrawBehind {
        drawRect(paper)
        drawPath(path, Color.Black)
    }
}
