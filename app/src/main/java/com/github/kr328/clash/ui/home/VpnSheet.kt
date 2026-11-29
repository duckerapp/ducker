package com.github.kr328.clash.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerConfirmSheet

/**
 * Своя панель перед системным окном VPN при первом подключении. Системное окно пишет только,
 * что приложение «сможет отслеживать трафик», и человек жмёт «Отмена». Панель говорит, что
 * сейчас спросят и зачем; «Продолжить» — системное окно. Показывается один раз, как панель
 * «работа в фоне» (D-109).
 */
@Composable
fun VpnSheet(
    open: Boolean,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    DuckerConfirmSheet(
        open = open,
        title = stringResource(R.string.vpn_sheet_title),
        description = stringResource(R.string.vpn_sheet_text),
        confirmLabel = stringResource(R.string.vpn_sheet_continue),
        onConfirm = onContinue,
        onCancel = onDismiss,
        onClosed = onClosed,
    )
}
