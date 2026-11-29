package com.github.kr328.clash.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.SheetButton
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
