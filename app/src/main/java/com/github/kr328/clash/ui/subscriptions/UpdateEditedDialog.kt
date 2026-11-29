package com.github.kr328.clash.ui.subscriptions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet

/**
 * Перед обновлением подписки, чей конфиг правили вручную (D-125): обновление заменит его
 * конфигом провайдера, и правка пропадёт молча — поэтому спрашиваем и говорим, как её сберечь.
 */
@Composable
fun UpdateEditedDialog(
    open: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    DuckerConfirmSheet(
        open = open,
        title = stringResource(R.string.update_edited_title),
        description = stringResource(R.string.update_edited_hint),
        confirmLabel = stringResource(R.string.update_edited_confirm),
        isDestructive = true,
        onConfirm = onConfirm,
        onCancel = onDismiss,
        onClosed = onClosed,
    )
}
