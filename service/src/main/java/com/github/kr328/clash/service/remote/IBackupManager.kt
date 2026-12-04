package com.github.kr328.clash.service.remote

import com.github.kr328.kaidl.BinderInterface

/** Files are private to the app. A successful preflight supplies a single-use confirmation token. */
@BinderInterface
interface IBackupManager {
    suspend fun exportBackup(path: String, password: CharArray)
    suspend fun prepareRestore(path: String, password: CharArray): String
    suspend fun confirmRestore(token: String)
    suspend fun cancelRestore(token: String)
}
