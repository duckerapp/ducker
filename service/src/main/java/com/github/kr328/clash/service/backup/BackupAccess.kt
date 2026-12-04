package com.github.kr328.clash.service.backup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

class BackupBusyException : CancellationException("Profile replacement is in progress")

/** Counts whole operations, including their work after a download or a Binder call returns. */
internal class BackupAccess {
    private var accepting = true
    private var active = 0
    private var drained = CompletableDeferred(Unit)

    @Synchronized
    fun enter(): Boolean {
        if (!accepting) return false
        if (active++ == 0) drained = CompletableDeferred()
        return true
    }

    @Synchronized
    fun leave() {
        check(active > 0)
        if (--active == 0) drained.complete(Unit)
    }

    @Synchronized
    fun freeze(): CompletableDeferred<Unit> {
        accepting = false
        return drained
    }

    @Synchronized
    fun open() {
        accepting = true
    }

    @Synchronized
    fun isOpen(): Boolean = accepting

    inline fun <T> use(block: () -> T): T {
        if (!enter()) throw BackupBusyException()
        try {
            return block()
        } finally {
            leave()
        }
    }
}
