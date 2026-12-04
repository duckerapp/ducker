package com.github.kr328.clash.service.remote

import com.github.kr328.kaidl.BinderInterface

/** Files are private to the app. A successful preflight supplies a preview of the single-use copy. */
@BinderInterface
interface IBackupManager {
    suspend fun exportBackup(path: String, password: CharArray)
    suspend fun prepareRestore(path: String, password: CharArray): BackupPreview
    suspend fun confirmRestore(token: String)
    suspend fun cancelRestore(token: String)
}
