package com.github.kr328.clash.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.SecureWindow
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.formatCount
import java.text.DateFormat
import java.util.Date

@Composable
internal fun BackupActions(state: BackupState, compact: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    val enabled = state == BackupState.Idle || state is BackupState.Message
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsNavigationGroup(title = null, compact = compact) {
            SettingsNavigationRow(
                title = stringResource(R.string.backup_create),
                icon = Symbols.FileDownload,
                compact = compact,
                enabled = enabled,
                onClick = onExport,
            )
            SettingsNavigationDivider(compact)
            SettingsNavigationRow(
                title = stringResource(R.string.backup_import),
                icon = Symbols.FileOpen,
                compact = compact,
                enabled = enabled,
                onClick = onImport,
            )
        }
        val message = state as? BackupState.Message
        Text(
            text = stringResource(message?.text ?: R.string.backup_intro),
            style = settingsSupportingStyle(),
            color = if (message?.error == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
internal fun BackupDialogs(
    state: BackupState,
    model: BackupViewModel,
    running: Boolean,
    onPassword: () -> Unit,
) {
    var closing by remember { mutableStateOf<BackupState?>(null) }
    val visible = state is BackupState.Password || state is BackupState.Preview || state is BackupState.Working
    if (visible) SideEffect { closing = state }
    val displayed = if (visible) state else closing ?: return
    val canCancel = displayed !is BackupState.Working || displayed.action == BackupAction.Check
    val title = when (displayed) {
        is BackupState.Password -> if (displayed.source == null) R.string.backup_create else R.string.backup_import
        is BackupState.Preview -> R.string.backup_preview
        is BackupState.Working -> R.string.backup_title
        else -> return
    }

    DuckerFloatingSheet(
        open = visible,
        title = stringResource(title),
        busy = !canCancel,
        onDismiss = model::cancel,
        onClosed = { closing = null },
    ) {
        when (displayed) {
            is BackupState.Password -> {
                SecureWindow(true)
                val exporting = displayed.source == null
                if (exporting) BackupHint(stringResource(R.string.backup_password_hint))
                BackupPasswordField(model.password, repeated = false, onValue = model::editPassword)
                if (exporting) BackupPasswordField(model.repeatedPassword, repeated = true, onValue = model::editPassword)
                displayed.error?.let {
                    Text(
                        stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                BackupSheetButtons(stringResource(if (exporting) R.string.backup_choose_location else R.string.backup_check), model::cancel, onPassword)
            }
            is BackupState.Preview -> {
                val locale = LocalConfiguration.current.locales[0]
                val date = remember(locale, displayed.backup.createdAt) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
                        .format(Date(displayed.backup.createdAt))
                }
                BackupHint(stringResource(R.string.backup_summary, date, formatCount(displayed.backup.profileCount)))
                BackupHint(stringResource(R.string.backup_replace_warning))
                if (running) BackupHint(stringResource(R.string.backup_vpn_warning))
                BackupHint(stringResource(R.string.backup_hwid_warning))
                BackupSheetButtons(
                    stringResource(R.string.backup_replace),
                    model::cancel,
                    model::confirm,
                    destructive = true,
                )
            }
            is BackupState.Working -> {
                val progress = stringResource(displayed.action.title)
                if (canCancel) {
                    BackupSheetButtons(
                        progress, model::cancel, {}, busy = true,
                    )
                } else {
                    SheetButton(
                        text = "", busyText = progress, busy = true,
                        enabled = false, onClick = {}, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun BackupPasswordField(value: String, repeated: Boolean, onValue: (String, Boolean) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    SheetField(
        value = value,
        onValue = { onValue(it, repeated) },
        placeholder = stringResource(if (repeated) R.string.backup_repeat_password else R.string.backup_password),
        enabled = true,
        compact = true,
        passwordVisible = visible,
        trailing = {
            TextButton(onClick = { visible = !visible }) {
                Text(stringResource(if (visible) R.string.backup_hide_password else R.string.backup_show_password))
            }
        },
    )
}

@Composable
private fun BackupHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BackupSheetButtons(
    confirm: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
    busy: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetButton(
            text = stringResource(R.string.cancel),
            busyText = "", busy = false, enabled = true, onClick = onCancel,
            tonal = true, compact = true, modifier = Modifier.weight(1f),
        )
        SheetButton(
            text = confirm, busyText = confirm, busy = busy, enabled = !busy, onClick = onConfirm,
            danger = destructive, compact = true, modifier = Modifier.weight(1.3f),
        )
    }
}
