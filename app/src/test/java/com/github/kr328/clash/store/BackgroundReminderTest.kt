package com.github.kr328.clash.store

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class BackgroundReminderTest {
    private var now = 1_000L

    @Test
    fun firstLaunchSnoozesForSevenDays() {
        val reminder = BackgroundReminder().onRequestLaunched(now)

        assertEquals(1, reminder.attempts)
        assertFalse(reminder.canShow(now))
        assertFalse(reminder.canShow(now + WEEK - 1))
        assertTrue(reminder.canShow(now + WEEK))
    }

    @Test
    fun secondLaunchSuppressesWarningWhileReadingsStayFalse() {
        val first = BackgroundReminder().onRequestLaunched(now)
        now += WEEK
        val second = first.onRequestLaunched(now)
        now += 5 * WEEK
        val stillRestricted = read(second, allowed = false)

        assertEquals(2, stillRestricted.attempts)
        assertFalse(stillRestricted.canShow(now))
        assertEquals(stillRestricted, stillRestricted.onRequestLaunched(now))
    }

    @Test
    fun manualSnoozeDoesNotSpendAnAttempt() {
        val reminder = BackgroundReminder().snooze(now)

        assertEquals(0, reminder.attempts)
        assertFalse(reminder.canShow(now + WEEK - 1))
        assertTrue(reminder.canShow(now + WEEK))
    }

    @Test
    fun trueReadingsWithinOneForegroundEntryDoNotConfirm() {
        val initial = afterTwoRequests()
        assertEquals(initial, read(initial, allowed = true, newEntry = false))
        val first = read(initial, allowed = true)

        now += MINUTE
        assertEquals(first, read(first, allowed = true, newEntry = false))
        now += 30 * MINUTE
        assertEquals(first, read(first, allowed = true, newEntry = false))
    }

    @Test
    fun anotherEntryAtThirtyMinutesClearsAttemptsAndSnooze() {
        val first = read(afterTwoRequests(), allowed = true)
        now += 30 * MINUTE - 1
        val earlyEntry = read(first, allowed = true)
        assertEquals(first, earlyEntry)

        now += 1
        val confirmed = read(earlyEntry, allowed = true)
        assertEquals(BackgroundReminder(), confirmed)
        assertTrue(read(confirmed, allowed = false).canShow(now))
    }

    @Test
    fun falseBetweenEntriesCancelsFirstTrueEvenWithoutNewEntry() {
        val first = read(afterTwoRequests(), allowed = true)
        now += MINUTE
        val restricted = read(first, allowed = false, newEntry = false)
        assertNull(restricted.firstTrueAt)

        now += 30 * MINUTE
        val firstAgain = read(restricted, allowed = true)
        assertEquals(now, firstAgain.firstTrueAt)
        assertEquals(2, firstAgain.attempts)
        assertFalse(firstAgain.canShow(now))
    }

    @Test
    fun restoredStateContinuesConfirmationAfterProcessRestart() {
        val previous = read(afterTwoRequests(), allowed = true)
        val restored = BackgroundReminder(previous.attempts, previous.snoozedUntil, previous.firstTrueAt)

        now += 29 * MINUTE
        assertEquals(restored, read(restored, allowed = true))
        now += MINUTE
        assertEquals(BackgroundReminder(), read(restored, allowed = true))
    }

    private fun afterTwoRequests() =
        BackgroundReminder().onRequestLaunched(now).onRequestLaunched(now)

    private fun read(reminder: BackgroundReminder, allowed: Boolean, newEntry: Boolean = true) =
        reminder.onSystemReading(allowed, newEntry, now)

    private companion object {
        const val MINUTE = 60_000L
        const val WEEK = 7 * 24 * 60 * MINUTE
    }
}
