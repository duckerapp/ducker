package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.data.Selection
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupRestoreTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun preparedRecordSurvivesOnlyOneOwnerRecovering() = runBlocking {
        val root = temp.newFolder()
        val coordinator = BackupJournal(root)
        val id = coordinator.begin().id
        File(coordinator.work, "undo").writeText("previous")
        coordinator.write(RestoreRecord(id, RestorePhase.Prepared))

        val serviceRestart = BackupJournal(root)
        serviceRestart.finish(RestoreOwner.Service)
        assertEquals(RestoreRecord(id, RestorePhase.Prepared, serviceDone = true), serviceRestart.record)
        assertEquals("previous", File(serviceRestart.work, "undo").readText())

        val uiRestart = BackupJournal(root)
        uiRestart.finish(RestoreOwner.Ui)
        assertNull(uiRestart.record)
        assertEquals("", uiRestart.generation)
        assertFalse(uiRestart.work.exists())
    }

    @Test fun committedDecisionStaysUntilBothOwnersFinishInEitherOrder() {
        for (first in RestoreOwner.entries) {
            val root = temp.newFolder()
            val coordinator = BackupJournal(root)
            val committed = coordinator.begin().copy(phase = RestorePhase.Committed)
            coordinator.write(committed)

            val restart = BackupJournal(root)
            restart.finish(first)
            assertEquals(RestorePhase.Committed, restart.record?.phase)
            restart.finish(RestoreOwner.entries.single { it != first })
            assertEquals(committed.id, restart.generation)
            assertNull(restart.record)
        }
    }

    @Test fun aFailedRollbackKeepsItsRecordForStartupRecovery() {
        val root = temp.newFolder()
        val journal = BackupJournal(root)
        val prepared = journal.begin().copy(phase = RestorePhase.Prepared)
        journal.write(prepared)
        File(journal.work, "room-old").writeText("previous")

        // recoverService threw before finishing the service half: only a restart may retry the rollback.
        assertTrue(journal.afterFailedCompletion())
        assertEquals(prepared, journal.record)
        assertEquals("previous", File(journal.work, "room-old").readText())

        // The service half is done, the UI's is not: its own watcher finishes it, nothing restarts.
        journal.write(prepared.copy(serviceDone = true))
        assertFalse(journal.afterFailedCompletion())
        assertNotNull(journal.record)
    }

    @Test fun aFailureBeforePublicationReopensWithoutRestart() {
        val root = temp.newFolder()
        val journal = BackupJournal(root)
        journal.begin()
        File(journal.work, "ui-portable").writeText("{}")

        assertFalse(journal.afterFailedCompletion())
        assertNull(journal.record)
        assertFalse(journal.work.exists())
        assertFalse(journal.afterFailedCompletion())
    }

    @Test fun drainWaitsForEveryInFlightOperationAndRejectsLateEntries() {
        val access = BackupAccess()
        assertTrue(access.enter())
        assertTrue(access.enter())
        val drained = access.freeze()
        assertFalse(drained.isCompleted)
        assertFalse(access.enter())
        access.leave()
        assertFalse(drained.isCompleted)
        access.leave()
        assertTrue(drained.isCompleted)
        access.open()
        assertTrue(access.enter())
        access.leave()
    }

    @Test fun anExceptionReleasesTheOperation() {
        val access = BackupAccess()
        assertThrows(IllegalArgumentException::class.java) {
            access.use { throw IllegalArgumentException() }
        }
        assertTrue(access.freeze().isCompleted)
        assertThrows(BackupBusyException::class.java) { access.use { error("must stay closed") } }
    }

    @Test fun wifiSelectionIsRestoredOnlyInTheBaselineProfile() {
        val wifi = UUID.randomUUID()
        val mobile = UUID.randomUUID()
        assertEquals(
            listOf(BackupSelection("Main", "Home"), BackupSelection("Other", "Keep")),
            wifiSelections(listOf(Selection(wifi, "Main", "LTE"), Selection(wifi, "Other", "Keep")), wifi, wifi, "Main", "Home"),
        )
        assertEquals(
            listOf(BackupSelection("Main", "LTE")),
            wifiSelections(listOf(Selection(mobile, "Main", "LTE")), mobile, wifi, "Main", "Home"),
        )
        assertEquals(listOf(BackupSelection("Main", "Home")), wifiSelections(emptyList(), wifi, wifi, "Main", "Home"))
    }

    @Test fun preferenceUndoRetainsTypesAndAbsentKeys() {
        val values = BackupPreferenceValues(
            missing = setOf("missing"), ints = mapOf("i" to 0), longs = mapOf("l" to 5L),
            floats = mapOf("f" to 13.5F), strings = mapOf("s" to ""), sets = mapOf("packages" to setOf("test.missing.app")),
            booleans = mapOf("b" to false),
        )
        val target = temp.newFile()
        values.save(target)
        assertEquals(values, BackupPreferenceValues.read(target))
    }
}
