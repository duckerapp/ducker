package com.github.kr328.clash.service.backup

import java.io.File
import java.io.FileOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.RandomAccessFile
import java.util.UUID
import kotlinx.coroutines.sync.Mutex

/** While locked, only the live coordinator may change the decision. A dead process releases the OS lock. */
internal class BackupJournal(private val root: File) {
    private val lock = Mutex()

    val record: RestoreRecord?
        get() = root.resolve("restore").readIfPresent()?.let(RestoreRecord::parse)

    val work: File get() = root.resolve("work")
    val generation: String get() = root.resolve("generation").readIfPresent().orEmpty()

    private fun File.readIfPresent(): String? {
        if (!exists()) return null
        return try {
            readText()
        } catch (failure: FileNotFoundException) {
            if (exists()) throw failure
            null
        }
    }

    suspend fun <T> exclusive(block: suspend () -> T): T? {
        if (!lock.tryLock()) return null
        try {
            root.mkdirs()
            return RandomAccessFile(root.resolve("lock"), "rw").use { file ->
                val claim = file.channel.tryLock() ?: return null
                claim.use { block() }
            }
        } finally {
            lock.unlock()
        }
    }

    fun begin(): RestoreRecord {
        check(record == null)
        check(work.deleteRecursively())
        check(work.mkdirs())
        return RestoreRecord(UUID.randomUUID().toString(), RestorePhase.Freezing).also(::write)
    }

    fun write(record: RestoreRecord) {
        writeAtomically(root.resolve("restore"), record.encode())
    }

    fun finish(owner: RestoreOwner) {
        val current = checkNotNull(record)
        val next = when (owner) {
            RestoreOwner.Service -> current.copy(serviceDone = true)
            RestoreOwner.Ui -> current.copy(uiDone = true)
        }
        write(next)
        cleanIfFinished()
    }

    fun cleanIfFinished() {
        val current = record ?: return
        if (!current.serviceDone || !current.uiDone) return
        if (current.phase == RestorePhase.Committed) writeAtomically(root.resolve("generation"), current.id)
        check(root.resolve("restore").delete())
        work.deleteRecursively()
    }

    /**
     * After a completion threw. A record still freezing published nothing, so it goes and the gates can reopen.
     * True: a replacement that reached publication and whose service half is unfinished; only startup recovery
     * may finish it, so `:background` has to restart.
     */
    fun afterFailedCompletion(): Boolean {
        val current = record ?: return false
        if (current.phase != RestorePhase.Freezing) return !current.serviceDone
        check(root.resolve("restore").delete())
        work.deleteRecursively()
        return false
    }
}

internal enum class RestoreOwner { Service, Ui }
internal enum class RestorePhase { Freezing, Prepared, Committed }

internal data class RestoreRecord(
    val id: String,
    val phase: RestorePhase,
    val serviceDone: Boolean = false,
    val uiDone: Boolean = false,
) {
    fun encode(): String = listOf(id, phase.name, serviceDone, uiDone).joinToString("\n")

    companion object {
        fun parse(text: String): RestoreRecord {
            val (id, phase, serviceDone, uiDone) = text.split('\n').also { check(it.size == 4) }
            check(UUID.fromString(id).toString() == id)
            return RestoreRecord(id, RestorePhase.valueOf(phase), serviceDone.toBooleanStrict(), uiDone.toBooleanStrict())
        }
    }
}

/** A single writer uses a sibling temporary file. Readers only ever open the published name. */
internal fun writeAtomically(target: File, value: String) {
    val staged = File(target.parentFile, "${target.name}.tmp")
    FileOutputStream(staged).use {
        it.write(value.toByteArray(Charsets.UTF_8))
        it.fd.sync()
    }
    if (!staged.renameTo(target)) throw IOException("Could not publish ${target.name}")
}
