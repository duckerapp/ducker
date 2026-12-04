package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.remote.BackupFailure
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Callers hold the coordinator's request mutex while accessing the prepared copy. */
internal class PreparedRestores(
    private val requests: Mutex,
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val lifetimeMs: Long = 10 * 60 * 1000L,
) {
    class Copy(val token: String, val dir: File, val payload: BackupPayload, val expiresAt: Long)

    private var current: Copy? = null
    private var expiry: Job? = null

    fun replace(token: String, dir: File, payload: BackupPayload) {
        discard()
        val expiresAt = now() + lifetimeMs
        current = Copy(token, dir, payload, expiresAt)
        expiry = scope.launch {
            delay((expiresAt - now()).coerceAtLeast(0))
            requests.withLock { discard(token) }
        }
    }

    fun requireCopy(token: String): Copy {
        val copy = current?.takeIf { it.token == token } ?: throw BackupFailure.Expired.exception()
        // The confirmation may arrive while the timer is still waiting for the request mutex.
        if (now() >= copy.expiresAt) {
            discard(token)
            throw BackupFailure.Expired.exception()
        }
        return copy
    }

    fun discard(token: String? = null) {
        val copy = current ?: return
        if (token != null && copy.token != token) return
        release()
        copy.dir.deleteRecursively()
    }

    /** A confirmed restore takes ownership of its staging files. */
    fun release() {
        current = null
        expiry?.cancel()
        expiry = null
    }
}
