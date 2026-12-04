package com.github.kr328.clash.ui.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.DuckerFloatingSheet
import com.github.kr328.clash.ui.components.SecureWindow
import com.github.kr328.clash.ui.components.SheetButton
import com.github.kr328.clash.ui.components.SheetField
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.formatCount
import com.github.kr328.clash.ui.components.sheetSurface
import com.github.kr328.clash.ui.theme.AirCompactTileShape
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.airHairline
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
    onPassword: () -> Unit,
) {
    var closing by remember { mutableStateOf<BackupState?>(null) }
    val visible = state is BackupState.Password || state is BackupState.Preview ||
        state is BackupState.Working || state is BackupState.Success
    if (visible) SideEffect { closing = state }
    val displayed = if (visible) state else closing ?: return
    val canCancel = displayed !is BackupState.Working || displayed.action.cancellable
    val title = when (displayed) {
        is BackupState.Password -> if (displayed.source == null) R.string.backup_create else R.string.backup_import
        is BackupState.Preview -> R.string.backup_preview
        is BackupState.Working, is BackupState.Success -> R.string.backup_title
        else -> return
    }

    DuckerFloatingSheet(
        open = visible,
        title = stringResource(title),
        busy = !canCancel,
        hint = (displayed as? BackupState.Preview)?.let { backupSummary(it) },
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
                BackupRestoreDetails()
                BackupSheetButtons(
                    stringResource(R.string.backup_replace),
                    model::cancel,
                    model::confirm,
                    destructive = true,
                )
            }
            is BackupState.Working, is BackupState.Success -> {
                val success = displayed as? BackupState.Success
                BackupProgress(
                    status = stringResource(success?.text ?: (displayed as BackupState.Working).action.title),
                    success = success != null,
                    action = when {
                        success != null -> stringResource(R.string.done)
                        canCancel -> stringResource(R.string.cancel)
                        else -> null
                    },
                    onAction = model::cancel,
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun backupSummary(preview: BackupState.Preview): String {
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale, preview.backup.createdAt) {
        DateFormat.getDateInstance(DateFormat.SHORT, locale).format(Date(preview.backup.createdAt))
    }
    val count = preview.backup.profileCount
    return pluralStringResource(R.plurals.backup_summary, count, date, formatCount(count))
}

@Composable
private fun BackupRestoreDetails() {
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    val divider = if (air != null) airHairline(LocalThemeDark.current) else scheme.outlineVariant
    Column(Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape)) {
        BackupRestoreDetail(Symbols.Checklist, stringResource(R.string.backup_replace_title), stringResource(R.string.backup_replace_warning))
        HorizontalDivider(Modifier.padding(start = 54.dp, end = 14.dp), color = divider)
        BackupRestoreDetail(Symbols.VpnLock, stringResource(R.string.backup_vpn_title), stringResource(R.string.backup_vpn_warning))
        HorizontalDivider(Modifier.padding(start = 54.dp, end = 14.dp), color = divider)
        BackupRestoreDetail(Symbols.Fingerprint, stringResource(R.string.backup_hwid_title), stringResource(R.string.backup_hwid_warning))
    }
}

@Composable
private fun BackupRestoreDetail(icon: ImageVector, title: String, description: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(28.dp).background(LocalAirPalette.current?.selectedSurface ?: scheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BackupProgress(status: String, success: Boolean, action: String?, onAction: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().sheetSurface(AirCompactTileShape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Crossfade(success, animationSpec = tween(220), label = "Backup indicator") { done ->
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    if (done) {
                        Icon(Symbols.Check, contentDescription = null, tint = scheme.primary)
                    } else {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            }
            Box(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                Crossfade(status, animationSpec = tween(220), label = "Backup status") { label ->
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (action != null) {
            SheetButton(
                text = action, busyText = "", busy = false, enabled = true, onClick = onAction,
                tonal = !success, compact = true, modifier = Modifier.fillMaxWidth(),
            )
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
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetButton(
            text = stringResource(R.string.cancel),
            busyText = "", busy = false, enabled = true, onClick = onCancel,
            tonal = true, compact = true, modifier = Modifier.weight(1f),
        )
        SheetButton(
            text = confirm, busyText = "", busy = false, enabled = true, onClick = onConfirm,
            danger = destructive, compact = true, modifier = Modifier.weight(1.3f),
        )
    }
}
