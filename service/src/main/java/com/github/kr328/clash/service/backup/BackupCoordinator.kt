package com.github.kr328.clash.service.backup

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import com.github.kr328.clash.common.store.asStoreProvider
import com.github.kr328.clash.common.util.backgroundScope
import com.github.kr328.clash.service.PreferenceProvider
import com.github.kr328.clash.service.ProfileReceiver
import com.github.kr328.clash.service.TunService
import com.github.kr328.clash.service.data.Database
import com.github.kr328.clash.service.data.Selection
import com.github.kr328.clash.service.clash.module.configLoadLock
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.remote.BackupFailure
import com.github.kr328.clash.service.remote.BackupPreview
import com.github.kr328.clash.service.remote.IBackupManager
import com.github.kr328.clash.service.store.ConfigAppsStore
import com.github.kr328.clash.service.store.ConfigTemplateStore
import com.github.kr328.clash.service.store.SOURCE_FILE
import com.github.kr328.clash.common.store.EditorStoreProvider
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.store.UserRulesStore
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.util.sendBroadcastSelf
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal class BackupCoordinator(private val context: Context, private val unloadPreview: () -> Unit) : IBackupManager {
    private val stageRoot = context.noBackupFilesDir.resolve("backup-preflight")
    private val journal = BackupRuntime.journal(context)
    private data class WifiBackup(val active: UUID?, val backProfile: UUID?, val group: String, val node: String)

    override suspend fun exportBackup(path: String, password: CharArray) = onIo(password) {
        val payload = journal.exclusive {
            val record = start()
            try {
                drain(record.id)
                ui("capture", record.id)
                val ui = BackupUiSnapshot.read(journal.work.resolve("ui-portable"))
                makeSnapshot(ui)
            } finally {
                withContext(NonCancellable) {
                    try {
                        recoverService(context, journal)
                        journal.finish(RestoreOwner.Ui)
                    } catch (failure: Exception) {
                        // An export changes nothing and the VPN is still running: reopen instead of restarting.
                        journal.afterFailedCompletion()
                        throw failure
                    } finally {
                        end()
                    }
                }
            }
        } ?: throw BackupBusyException()

        transfer(path).outputStream().use { BackupCodec.write(it, password, payload) }
    }

    override suspend fun prepareRestore(path: String, password: CharArray): BackupPreview = onIo(password) {
        prepared.discard()
        val payload = transfer(path).inputStream().use { BackupCodec.read(it, password) }
        val token = UUID.randomUUID().toString()
        val dir = stageRoot.resolve(token)
        check(dir.mkdirs())
        try {
            BackupFiles(context, dir).stage(payload)
            currentCoroutineContext().ensureActive()
            prepared.replace(token, dir, payload)
            BackupPreview(token, payload.createdAt, payload.profiles.size)
        } catch (failure: Throwable) {
            dir.deleteRecursively()
            throw failure
        }
    }

    override suspend fun confirmRestore(token: String): Unit = runBackup {
        requests.withLock {
            val selected = prepared.requireCopy(token)
            val result = journal.exclusive {
                val record = start()
                prepared.release()

                try {
                    drain(record.id)
                    withTimeoutOrNull(STOP_TIMEOUT_MS) { TunService.stopForBackup() }
                        ?: throw BackupFailure.VpnStop.exception()
                    unloadPreview()
                    withContext(NonCancellable) { publish(record, selected) }
                } finally {
                    withContext(NonCancellable) {
                        selected.dir.deleteRecursively()
                        try {
                            complete(record)
                        } catch (failure: Exception) {
                            // Past publication the VPN is already stopped. Startup recovery
                            // (MainApplication → BackupRuntime.recoverService) retries the rollback.
                            if (journal.afterFailedCompletion()) restartForRecovery()
                            throw failure
                        } finally {
                            end()
                        }
                    }
                }
            }
            if (result == null) throw BackupBusyException()
        }
    }

    override suspend fun cancelRestore(token: String): Unit = withContext(Dispatchers.IO) {
        requests.withLock {
            prepared.discard(token)
        }
    }

    private fun start(): RestoreRecord {
        if (journal.record != null) throw BackupBusyException()
        return journal.begin()
    }

    private suspend fun drain(id: String) {
        ui("drain", id)
        withTimeout(STOP_TIMEOUT_MS) { BackupRuntime.serviceAccess.freeze().await() }
    }

    private suspend fun publish(record: RestoreRecord, selected: PreparedRestores.Copy) {
        val payload = selected.payload
        val files = BackupFiles(context, journal.work)
        BackupFiles(context, selected.dir).moveStageTo(journal.work)
        files.prepare()

        val previous = BackupRoom.capture(Database.database)
        writeAtomically(journal.work.resolve("room-old"), Json.encodeToString(previous))
        val preferences = PreferenceProvider.ownerPreferences(context)
        BackupPreferenceValues.capture(preferences, replacedServiceKeys).save(journal.work.resolve("service-old"))

        val portableUi = BackupUiSnapshot(
            payload.appearance, payload.profileOrder, payload.favoriteProfiles, payload.favoriteNodes,
            payload.profiles.filter { it.manuallyEdited }.associate { it.id to 0L },
        )
        portableUi.save(journal.work.resolve("ui-portable"))
        ui("prepare", record.id)
        journal.write(record.copy(phase = RestorePhase.Prepared))

        files.publish()
        val current = BackupRoom(payload.profiles.map { it.imported() }, selections = payload.profiles.flatMap { profile ->
            profile.selections.map { Selection(UUID.fromString(profile.id), it.group, it.node) }
        })
        current.replace(Database.database)
        val editor = preferences.edit()
        ServiceStore(EditorStoreProvider(preferences, editor)).replacePortable(payload)
        check(editor.commit()) { "Could not write service settings" }

        ui("publish", record.id)
        journal.write(record.copy(phase = RestorePhase.Committed))
    }

    private suspend fun complete(record: RestoreRecord) {
        // If a peer is gone, retain its record. Startup in that process completes its own half.
        recoverService(context, journal)
        if (journal.record?.uiDone == false) {
            try {
                ui("complete", record.id)
                journal.finish(RestoreOwner.Ui)
            } catch (failure: Exception) {
                if (journal.record?.phase != RestorePhase.Committed) throw failure
            }
        }
    }

    private fun end() {
        val record = journal.record
        if (record == null || record.serviceDone) BackupRuntime.serviceAccess.open()
        if (record == null) context.sendBroadcastSelf(Intent(BackupRuntime.DATA_CHANGED))
    }

    // ponytail: a fixed delay lets the failure reach the UI before the process ends; the UI's
    // BIND_AUTO_CREATE binding brings `:background` back. A reply callback from kaidl would make it exact.
    private fun restartForRecovery() {
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, RESTART_DELAY_MS)
    }

    private suspend fun makeSnapshot(ui: BackupUiSnapshot): BackupPayload {
        val store = ServiceStore(PreferenceProvider.ownerPreferences(context).asStoreProvider())
        val (room, wifi) = configLoadLock.withLock {
            BackupRoom.capture(Database.database) to WifiBackup(
                store.activeProfile, store.mobileBackProfile, store.mobileBackGroup, store.mobileBackNode,
            )
        }
        val ids = room.imported.mapTo(HashSet()) { it.uuid.toString() }
        val back = wifi.backProfile?.takeIf { it.toString() in ids }
        val active = (back ?: wifi.active)?.toString()?.takeIf { it in ids }
        val mobile = store.mobileProfile?.toString()?.takeIf { it in ids }
        val selections = room.selections.groupBy { it.uuid }
        val rules = UserRulesStore(context)
        val apps = ConfigAppsStore(context)
        val templates = ConfigTemplateStore(context)
        val yamlFiles = room.imported.associate { row ->
            val dir = context.importedDir.resolve(row.uuid.toString())
            row.uuid to (dir.resolve("config.yaml") to dir.resolve(SOURCE_FILE).takeIf { it.isFile })
        }
        checkBackupYamlSize(yamlFiles.values.asSequence().flatMap { (config, source) ->
            sequenceOf(config, source).filterNotNull()
        })

        val profiles = room.imported.sortedBy { it.createdAt }.map { row ->
            val id = row.uuid.toString()
            val dir = context.importedDir.resolve(id)
            val (config, source) = yamlFiles.getValue(row.uuid)
            val isFile = row.type == Profile.Type.File
            val provider = ProviderInfo.read(dir)
            BackupProfile(
                id = id, name = row.name, kind = if (isFile) BackupProfileKind.File else BackupProfileKind.Url,
                yaml = readConfig(config), url = if (isFile) null else row.source,
                mirrors = if (isFile) emptyList() else row.portableMirrors(provider),
                ageSecretKey = row.ageSecretKey, intervalMillis = row.interval, followProvider = row.followProvider,
                createdAt = row.createdAt, manuallyEdited = !isFile && ui.edited[id] == config.lastModified(),
                sourceYaml = source?.let(::readConfig),
                provider = row.portableProvider(provider), templateChoice = templates.read(row.uuid),
                selections = wifiSelections(selections[row.uuid].orEmpty(), row.uuid, back, wifi.group, wifi.node),
                userRules = rules.read(row.uuid), appChanges = if (provider.appsLocked) emptyList() else apps.read(row.uuid).sorted(),
            )
        }

        return BackupPayload(
            createdAt = System.currentTimeMillis(),
            sourceDevice = if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) BackupDevice.Tv else BackupDevice.Phone,
            profiles = profiles, activeProfile = active, profileOrder = ui.profileOrder.filter { it in ids }.distinct(),
            favoriteProfiles = ui.favoriteProfiles.filter { it in ids }.distinct(), favoriteNodes = ui.favoriteNodes,
            appearance = ui.appearance, vpn = store.portableVpn(),
            mobile = BackupMobile(store.mobileOn && mobile != null, mobile, store.mobileNodes, store.mobileProvider, store.mobileSetUp),
        )
    }

    private fun ui(method: String, id: String) {
        val client = context.contentResolver.acquireUnstableContentProviderClient(BackupRuntime.uiProvider(context))
            ?: error("UI backup provider is unavailable")
        client.use { check(it.call(method, id, null)?.getBoolean("ok") == true) { "UI backup operation failed" } }
    }

    private fun transfer(path: String): File {
        val dir = context.cacheDir.resolve("backup-transfer").canonicalFile
        return File(path).canonicalFile.also { require(it.parentFile == dir) }
    }

    private suspend fun <T> onIo(password: CharArray, block: suspend () -> T): T = try {
        runBackup { requests.withLock { block() } }
    } finally {
        password.fill('\u0000')
    }

    private suspend fun <T> runBackup(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (_: BackupBusyException) {
            throw BackupFailure.Busy.exception()
        } catch (failure: BackupException) {
            throw when (failure.error) {
                BackupError.InvalidHeader -> BackupFailure.InvalidFile
                BackupError.UnsupportedVersion -> BackupFailure.Incompatible
                BackupError.AuthenticationFailed -> BackupFailure.Authentication
                BackupError.FileTooLarge, BackupError.PayloadTooLarge -> BackupFailure.TooLarge
                BackupError.InvalidPayload -> BackupFailure.InvalidContents
                BackupError.PasswordRequired -> BackupFailure.OperationFailed
            }.exception()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            throw if (BackupFailure.from(failure) != null) failure else BackupFailure.OperationFailed.exception()
        }
    }

    companion object {
        // A validated copy belongs to :background even when the last RemoteService client unbinds.
        private val requests = Mutex()
        private val prepared = PreparedRestores(requests, backgroundScope("PreparedRestore"), SystemClock::elapsedRealtime)
        private const val STOP_TIMEOUT_MS = 60_000L
        private const val RESTART_DELAY_MS = 1_000L

        suspend fun recoverService(context: Context, journal: BackupJournal) {
            val record = journal.record ?: return
            if (record.serviceDone) {
                journal.cleanIfFinished()
                return
            }

            if (record.phase != RestorePhase.Freezing) {
                val old = Json.decodeFromString<BackupRoom>(journal.work.resolve("room-old").readText())
                if (record.phase == RestorePhase.Prepared) {
                    BackupFiles(context, journal.work).rollback()
                    old.replace(Database.database)
                    BackupPreferenceValues.read(journal.work.resolve("service-old"))
                        .commit(PreferenceProvider.ownerPreferences(context))
                }
                ProfileReceiver.replaceUpdateAlarms(context, old.imported)
            } else {
                ProfileReceiver.replaceUpdateAlarms(context, emptyList())
            }
            journal.finish(RestoreOwner.Service)
        }

        private fun readConfig(file: File): String {
            if (file.length() > BackupCodec.MAX_JSON_BYTES) throw BackupException(BackupError.PayloadTooLarge)
            return file.readText()
        }
    }
}

internal fun checkBackupYamlSize(files: Sequence<File>) {
    var remaining = BackupCodec.MAX_JSON_BYTES.toLong()
    for (file in files) {
        remaining -= file.length()
        if (remaining < 0) throw BackupException(BackupError.PayloadTooLarge)
    }
}
