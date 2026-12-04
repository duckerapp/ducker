package com.github.kr328.clash.ui.settings

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.github.kr328.clash.R
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.remote.Remote
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.service.backup.MAX_BACKUP_FILE_BYTES
import com.github.kr328.clash.service.remote.BackupFailure
import com.github.kr328.clash.service.remote.BackupPreview
import com.github.kr328.clash.service.remote.IBackupManager
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface BackupState {
    data object Idle : BackupState
    data object ChooseSource : BackupState
    data object ChooseDestination : BackupState
    data class Password(val source: Uri?, @StringRes val error: Int? = null) : BackupState
    data class Working(val action: BackupAction, val preview: BackupPreview? = null) : BackupState
    data class Success(@StringRes val text: Int, val preview: BackupPreview? = null) : BackupState
    data class Preview(val backup: BackupPreview) : BackupState
    data class Message(@StringRes val text: Int) : BackupState
}

internal enum class BackupAction(
    @StringRes val title: Int,
    val cancellable: Boolean = false,
    val exporting: Boolean = false,
) {
    Export(R.string.backup_exporting, cancellable = true, exporting = true),
    Write(R.string.backup_writing, cancellable = true, exporting = true),
    CancelExport(R.string.backup_canceling, exporting = true),
    Read(R.string.backup_reading, cancellable = true),
    Check(R.string.backup_checking, cancellable = true),
    CancelCheck(R.string.backup_canceling),
    Restore(R.string.backup_restoring),
}

internal class BackupViewModel(private val app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow<BackupState>(BackupState.Idle)
    val state = _state.asStateFlow()

    var password by mutableStateOf("")
        private set
    var repeatedPassword by mutableStateOf("")
        private set
    private var exportPassword: CharArray? = null
    private class Prepared(val manager: IBackupManager, val backup: BackupPreview)
    private var prepared: Prepared? = null

    fun startExport() {
        if (canStart()) _state.value = BackupState.Password(source = null)
    }

    fun startImport(): Boolean {
        if (!canStart()) return false
        _state.value = BackupState.ChooseSource
        return true
    }

    private fun canStart() = _state.value.let { it == BackupState.Idle || it is BackupState.Message }

    fun sourceChosen(source: Uri?) {
        if (_state.value != BackupState.ChooseSource) return
        _state.value = source?.let { BackupState.Password(it) } ?: BackupState.Idle
    }

    fun pickerUnavailable() {
        if (_state.value != BackupState.ChooseDestination && _state.value != BackupState.ChooseSource) return
        clearPasswords()
        _state.value = BackupState.Message(R.string.backup_no_picker)
    }

    fun editPassword(value: String, repeated: Boolean) {
        val current = _state.value as? BackupState.Password ?: return
        if (repeated) repeatedPassword = value else password = value
        if (current.error != null) _state.value = current.copy(error = null)
    }

    /** A filename is returned only when the validated password requires a destination picker. */
    fun submitPassword(): String? {
        val current = _state.value as? BackupState.Password ?: return null
        val error = when {
            password.isEmpty() -> R.string.backup_enter_password
            current.source == null && password != repeatedPassword -> R.string.backup_password_mismatch
            else -> null
        }
        if (error != null) {
            _state.value = current.copy(error = error)
            return null
        }
        val secret = password.toCharArray()
        clearPasswords()
        if (current.source != null) {
            checkCopy(current.source, secret)
            return null
        }
        exportPassword = secret
        _state.value = BackupState.ChooseDestination
        return "ducker-backup-${LocalDate.now()}.ducker"
    }

    fun destinationChosen(destination: Uri?) {
        if (_state.value != BackupState.ChooseDestination) return
        val secret = exportPassword
        exportPassword = null
        if (destination == null || secret == null) {
            secret?.fill('\u0000')
            _state.value = BackupState.Idle
            return
        }

        val exporting = BackupState.Working(BackupAction.Export)
        _state.value = exporting
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            var written = false
            val error = try {
                withTransferFile { file ->
                    val service = manager()
                    if (canceling(BackupAction.CancelExport)) return@withTransferFile
                    // Keep the transfer file alive until the service releases it, including on disposal.
                    withContext(NonCancellable) {
                        service.exportBackup(file.path, secret)
                    }
                    val writing = BackupState.Working(BackupAction.Write)
                    if (!_state.compareAndSet(exporting, writing)) return@withTransferFile
                    try {
                        val output = app.contentResolver.openOutputStream(destination, "w") ?: throw IOException()
                        output.use { file.inputStream().use { input -> copy(input, it, BackupAction.CancelExport) } }
                    } catch (failure: IOException) {
                        throw DocumentFailure(R.string.backup_write_failed)
                    } catch (failure: SecurityException) {
                        throw DocumentFailure(R.string.backup_write_failed)
                    }
                }
                written = !canceling(BackupAction.CancelExport)
                null
            } catch (failure: Exception) {
                messageFor(failure)
            } finally {
                secret.fill('\u0000')
                if (!written) withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { DocumentsContract.deleteDocument(app.contentResolver, destination) }
                }
            }
            _state.value = when {
                canceling(BackupAction.CancelExport) -> BackupState.Idle
                written -> BackupState.Success(R.string.backup_saved)
                else -> BackupState.Message(checkNotNull(error))
            }
        }
    }

    private fun checkCopy(source: Uri, secret: CharArray) {
        val reading = BackupState.Working(BackupAction.Read)
        _state.value = reading
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            var validated: Prepared? = null
            try {
                withTransferFile { file ->
                    try {
                        val input = app.contentResolver.openInputStream(source) ?: throw IOException()
                        input.use { file.outputStream().use { output -> copy(it, output, BackupAction.CancelCheck) } }
                    } catch (failure: DocumentFailure) {
                        throw failure
                    } catch (failure: IOException) {
                        throw DocumentFailure(R.string.backup_read_failed)
                    } catch (failure: SecurityException) {
                        throw DocumentFailure(R.string.backup_read_failed)
                    }
                    if (canceling(BackupAction.CancelCheck)) return@withTransferFile
                    val service = manager()
                    if (!_state.compareAndSet(reading, BackupState.Working(BackupAction.Check))) return@withTransferFile
                    // If the activity finishes during validation, keep the token long enough to discard it.
                    withContext(NonCancellable) {
                        validated = Prepared(service, service.prepareRestore(file.path, secret))
                    }
                }
                currentCoroutineContext().ensureActive()
                val copy = validated
                if (canceling(BackupAction.CancelCheck) || copy == null) {
                    _state.value = BackupState.Idle
                } else {
                    prepared = copy
                    _state.value = BackupState.Preview(copy.backup)
                }
            } catch (failure: Exception) {
                val message = messageFor(failure)
                _state.value = when {
                    canceling(BackupAction.CancelCheck) -> BackupState.Idle
                    message == R.string.backup_auth_failed -> BackupState.Password(source, message)
                    else -> BackupState.Message(message)
                }
            } finally {
                secret.fill('\u0000')
                validated?.takeUnless { it === prepared }?.let { discard(it) }
            }
        }
    }

    private fun canceling(action: BackupAction) = (_state.value as? BackupState.Working)?.action == action

    fun cancel() {
        when (val current = _state.value) {
            is BackupState.Password -> {
                clearPasswords()
                _state.value = BackupState.Idle
            }
            is BackupState.Preview -> {
                val copy = prepared ?: return
                prepared = null
                _state.value = BackupState.Working(BackupAction.CancelCheck, current.backup)
                viewModelScope.launch {
                    discard(copy)
                    _state.value = BackupState.Idle
                }
            }
            is BackupState.Working -> if (current.action.cancellable) {
                val action = if (current.action.exporting) BackupAction.CancelExport else BackupAction.CancelCheck
                _state.value = BackupState.Working(action)
            }
            else -> Unit
        }
    }

    fun finishSuccess(success: BackupState.Success) {
        _state.compareAndSet(success, BackupState.Idle)
    }

    fun confirm() {
        if (_state.value !is BackupState.Preview) return
        val copy = prepared ?: return
        _state.value = BackupState.Working(BackupAction.Restore, copy.backup)
        prepared = null
        viewModelScope.launch {
            val generation = withContext(Dispatchers.IO) { BackupRuntime.generation(app) }
            try {
                copy.manager.confirmRestore(copy.backup.token)
                _state.value = BackupState.Success(R.string.backup_restored, copy.backup)
            } catch (failure: Exception) {
                val message = messageFor(failure)
                val restored = withContext(Dispatchers.IO) {
                    BackupRuntime.crossProcessReady(app) && BackupRuntime.generation(app) != generation
                }
                _state.value = if (restored) BackupState.Success(R.string.backup_restored, copy.backup)
                else BackupState.Message(message)
            } finally {
                discard(copy)
            }
        }
    }

    private suspend fun manager(): IBackupManager = Remote.service.remote.get().backup()

    private suspend fun <T> withTransferFile(block: suspend (File) -> T): T = withContext(Dispatchers.IO) {
        val dir = app.cacheDir.resolve("backup-transfer")
        if (!dir.mkdirs() && !dir.isDirectory) throw IOException()
        val file = File.createTempFile("backup-", ".ducker", dir)
        try {
            block(file)
        } finally {
            file.delete()
        }
    }

    private suspend fun copy(input: InputStream, output: OutputStream, canceled: BackupAction) {
        var remaining = MAX_BACKUP_FILE_BYTES
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (!canceling(canceled)) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) return
            remaining -= read
            if (remaining < 0) throw DocumentFailure(R.string.backup_too_large)
            output.write(buffer, 0, read)
        }
    }

    private suspend fun discard(copy: Prepared) = withContext(NonCancellable + Dispatchers.IO) {
        runCatching { copy.manager.cancelRestore(copy.backup.token) }
        Unit
    }

    private fun clearPasswords() {
        password = ""
        repeatedPassword = ""
        exportPassword?.fill('\u0000')
        exportPassword = null
    }

    private suspend fun messageFor(failure: Exception): Int {
        currentCoroutineContext().ensureActive()
        if (failure is DocumentFailure) return failure.messageId
        return when (BackupFailure.from(failure)) {
            BackupFailure.InvalidFile -> R.string.backup_invalid_file
            BackupFailure.Incompatible -> R.string.backup_incompatible
            BackupFailure.Authentication -> R.string.backup_auth_failed
            BackupFailure.TooLarge -> R.string.backup_too_large
            BackupFailure.InvalidContents -> R.string.backup_invalid_contents
            BackupFailure.Busy -> R.string.backup_busy
            BackupFailure.Expired -> R.string.backup_expired
            BackupFailure.VpnStop -> R.string.backup_vpn_stop_failed
            BackupFailure.OperationFailed, null -> R.string.backup_failed
        }
    }

    override fun onCleared() {
        clearPasswords()
        prepared?.let { copy -> Global.launch { discard(copy) } }
        prepared = null
        super.onCleared()
    }

    private class DocumentFailure(@StringRes val messageId: Int) : IOException()
}
