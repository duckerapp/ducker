package com.github.kr328.clash.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetCreepingProgress
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.service.remote.BackupPreview
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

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
        Text(
            text = stringResource(R.string.backup_intro),
            style = settingsSupportingStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        if (state is BackupState.Message) {
            Text(
                text = stringResource(state.text),
                style = settingsSupportingStyle(),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
internal fun BackupDialogs(
    state: BackupState,
    model: BackupViewModel,
    onPassword: () -> Unit,
) {
    var closing by remember { mutableStateOf<BackupState?>(null) }
    val visible = state is BackupState.Password || state == BackupState.ChooseDestination ||
        state is BackupState.Preview || state is BackupState.Working || state is BackupState.Success
    if (visible) SideEffect { closing = state }

    val displayed = if (visible) state else closing ?: return
    val password = displayed as? BackupState.Password
    val working = displayed as? BackupState.Working
    val success = displayed as? BackupState.Success
    val preview = when (displayed) {
        is BackupState.Preview -> displayed.backup
        is BackupState.Working -> displayed.preview
        is BackupState.Success -> displayed.preview
        else -> null
    }
    val exporting = when (displayed) {
        is BackupState.Password -> displayed.source == null
        is BackupState.Working -> displayed.action.exporting
        else -> preview == null && (displayed == BackupState.ChooseDestination || success != null)
    }
    val idle = password != null || displayed is BackupState.Preview
    val canCancel = idle || working?.action?.cancellable == true
    val title = when {
        preview != null -> R.string.backup_preview
        exporting -> R.string.backup_create
        else -> R.string.backup_import
    }

    DuckerFloatingSheet(
        open = visible,
        title = stringResource(title),
        busy = !canCancel,
        hint = preview?.let { backupSummary(it) },
        onDismiss = model::cancel,
        onClosed = { closing = null },
    ) {
        if (preview != null) {
            SettingsHelpCard(
                listOf(
                    HelpItem(Symbols.Checklist, R.string.backup_replace_title, R.string.backup_replace_warning),
                    HelpItem(Symbols.VpnLock, R.string.backup_vpn_title, R.string.backup_vpn_warning),
                    HelpItem(Symbols.Fingerprint, R.string.backup_hwid_title, R.string.backup_hwid_warning),
                ),
            )
        } else {
            if (exporting) BackupHint(stringResource(R.string.backup_password_hint))
            BackupPasswordField(model.password, repeated = false, enabled = visible && idle, onValue = model::editPassword)
            if (exporting) BackupPasswordField(model.repeatedPassword, repeated = true, enabled = visible && idle, onValue = model::editPassword)
            password?.error?.let {
                Text(
                    stringResource(it),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        val confirm = stringResource(
            when {
                preview != null -> R.string.backup_replace
                exporting -> R.string.backup_choose_location
                else -> R.string.backup_check
            },
        )
        val status = when {
            working != null -> stringResource(working.action.title)
            success != null -> stringResource(if (preview != null) R.string.backup_restoring else R.string.backup_writing)
            else -> ""
        }
        val doneText = success?.let { stringResource(it.text) }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val cancelWidth = (maxWidth - gap).coerceAtLeast(0.dp) / 2.3f
            SheetCreepingProgress(busy = working != null, progress = if (success != null) 1f else null) { progress ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(
                        visible = idle,
                        enter = expandHorizontally(tween(260), expandFrom = Alignment.Start) + fadeIn(tween(180)),
                        exit = shrinkHorizontally(tween(260), shrinkTowards = Alignment.Start) + fadeOut(tween(180)),
                        label = "Backup cancel",
                    ) {
                        SheetButton(
                            text = stringResource(R.string.cancel),
                            busyText = "", busy = false, enabled = visible && idle, onClick = model::cancel,
                            tonal = true, compact = true, modifier = Modifier.width(cancelWidth + gap).padding(end = gap),
                        )
                    }
                    SheetButton(
                        text = confirm,
                        busyText = status,
                        busy = working != null,
                        enabled = visible && idle,
                        onClick = if (preview != null) model::confirm else onPassword,
                        danger = preview != null && idle,
                        compact = true,
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        progress = progress,
                        onCancel = if (preview == null) model::cancel else null,
                        cancelEnabled = visible && canCancel,
                        doneText = doneText,
                        indeterminateProgress = true,
                    )
                }
            }
        }
        if (visible && success != null) {
            LaunchedEffect(success) {
                delay(750)
                model.finishSuccess(success)
            }
        }
    }
}

@Composable
private fun backupSummary(preview: BackupPreview): String {
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale, preview.createdAt) {
        DateFormat.getDateInstance(DateFormat.SHORT, locale).format(Date(preview.createdAt))
    }
    val count = preview.profileCount
    return pluralStringResource(R.plurals.backup_summary, count, date, formatCount(count))
}

@Composable
private fun BackupPasswordField(
    value: String,
    repeated: Boolean,
    enabled: Boolean,
    onValue: (String, Boolean) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    SheetField(
        value = value,
        onValue = { onValue(it, repeated) },
        placeholder = stringResource(if (repeated) R.string.backup_repeat_password else R.string.backup_password),
        enabled = enabled,
        compact = true,
        passwordVisible = visible,
        trailing = {
            TextButton(enabled = enabled, onClick = { visible = !visible }) {
                Text(stringResource(if (visible) R.string.backup_hide_password else R.string.backup_show_password))
            }
        },
    )
}

@Composable
private fun BackupHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
