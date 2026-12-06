package com.github.kr328.clash.ui.subscriptions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet
import com.github.kr328.clash.ui.components.isolated

/**
 * Вопрос перед удалением подписки.
 *
 * Нужен потому, что удаление необратимо и уносит с собой ссылку — а она у человека
 * часто только здесь. Одно случайное касание по кнопке рядом с «Обновить» стоило бы
 * ему доступа, и восстановить его можно только через поддержку провайдера.
 *
 * Панелью снизу, как добавление и правка (D-118): стандартное окно было последним
 * местом в стиле CMFA на этой вкладке.
 */
@Composable
fun DeleteSubscriptionDialog(
    open: Boolean,
    name: String,
    busy: Boolean,
    /** A local config (D-664): it has no link to lose. */
    local: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    DuckerConfirmSheet(
        open = open,
        title = stringResource(R.string.delete_subscription, name.isolated()),
        description = stringResource(if (local) R.string.delete_local_hint else R.string.delete_subscription_hint),
        confirmLabel = stringResource(R.string.delete),
        busyLabel = stringResource(R.string.deleting),
        busy = busy,
        isDestructive = true,
        onConfirm = onConfirm,
        onCancel = onDismiss,
        onClosed = onClosed,
    )
}
