package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.remote.BackupFailure
import java.io.RandomAccessFile
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupMemoryTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun `checks the combined size of primary and source YAML`() {
        val main = temp.newFile("config.yaml")
        val source = temp.newFile("source.yaml")
        val nextProfile = temp.newFile("another-config.yaml")
        val half = BackupCodec.MAX_JSON_BYTES / 2L
        RandomAccessFile(main, "rw").use { it.setLength(half) }
        RandomAccessFile(source, "rw").use { it.setLength(half) }
        nextProfile.writeText("a")

        checkBackupYamlSize(sequenceOf(main, source))
        val failure = assertFailsWith<BackupException> {
            checkBackupYamlSize(sequenceOf(main, source, nextProfile))
        }
        assertEquals(BackupError.PayloadTooLarge, failure.error)
    }

    @Test fun `the prepared copy keeps everything but the staged YAML`() = runBlocking {
        val profile = BackupProfile(
            id = "00000000-0000-0000-0000-000000000001", name = "Main", kind = BackupProfileKind.Url,
            yaml = "mode: rule", url = "https://example.invalid/sub", sourceYaml = "proxies: []",
            selections = listOf(BackupSelection("Main", "Node")), manuallyEdited = true,
        )
        val full = payload.copy(profiles = listOf(profile), activeProfile = profile.id)
        val requests = Mutex()
        val prepared = PreparedRestores(requests, this, { 0L })
        requests.withLock {
            prepared.replace("checked", temp.newFolder(), full)
            val kept = prepared.requireCopy("checked").payload
            assertEquals(full.copy(profiles = listOf(profile.copy(yaml = "", sourceYaml = null))), kept)
            prepared.discard()
        }
    }

    @Test fun `the timer drops an abandoned copy and removes its staging files`() {
        val dir = temp.newFolder()
        dir.resolve("staged.yaml").writeText("mode: rule")
        runBlocking {
            val requests = Mutex()
            val prepared = PreparedRestores(requests, this, { 0L }, lifetimeMs = 1L)
            requests.withLock { prepared.replace("abandoned", dir, payload) }
            // runBlocking joins its timer child before returning.
        }
        assertFalse(dir.exists())
    }

    @Test fun `confirmation at the deadline fails even before the timer cleans up`() = runBlocking {
        val dir = temp.newFolder()
        val requests = Mutex()
        var clock = 0L
        val prepared = PreparedRestores(requests, this, { clock })
        requests.withLock {
            prepared.replace("checked", dir, payload)
            clock = 599_999L
            assertEquals(payload, prepared.requireCopy("checked").payload)
            clock = 600_000L
            val failure = assertFailsWith<IllegalStateException> { prepared.requireCopy("checked") }
            assertEquals(BackupFailure.Expired, BackupFailure.from(failure))
            assertFalse(dir.exists())
        }
    }

    @Test fun `an old token cannot discard a replacement and confirmation keeps its files`() = runBlocking {
        val old = temp.newFolder()
        val next = temp.newFolder()
        val requests = Mutex()
        val prepared = PreparedRestores(requests, this, { 0L })
        requests.withLock {
            prepared.replace("old", old, payload)
            prepared.replace("new", next, payload)
            prepared.discard("old")
            assertFalse(old.exists())
            assertEquals(payload, prepared.requireCopy("new").payload)
            prepared.release()
            assertTrue(next.exists())
            val failure = assertFailsWith<IllegalStateException> { prepared.requireCopy("new") }
            assertEquals(BackupFailure.Expired, BackupFailure.from(failure))
        }
    }

    private val payload = BackupPayload(createdAt = 1L, profiles = emptyList())
}
