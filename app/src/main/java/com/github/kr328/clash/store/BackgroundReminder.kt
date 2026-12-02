package com.github.kr328.clash.store

internal data class BackgroundReminder(
    val attempts: Int = 0,
    val snoozedUntil: Long = 0,
    val firstTrueAt: Long? = null,
) {
    fun canShow(now: Long): Boolean =
        attempts < REQUEST_LIMIT && now >= snoozedUntil

    fun snooze(now: Long): BackgroundReminder =
        copy(snoozedUntil = maxOf(snoozedUntil, now + SNOOZE_DURATION))

    fun onRequestLaunched(now: Long): BackgroundReminder = when (attempts) {
        0 -> snooze(now).copy(attempts = 1)
        1 -> copy(attempts = REQUEST_LIMIT)
        else -> this
    }

    fun onSystemReading(allowed: Boolean, newForegroundEntry: Boolean, now: Long): BackgroundReminder {
        if (!allowed) return copy(firstTrueAt = null)
        if (!newForegroundEntry) return this

        val first = firstTrueAt ?: return copy(firstTrueAt = now)
        return if (now - first >= CONFIRMATION_INTERVAL) BackgroundReminder() else this
    }

    private companion object {
        const val REQUEST_LIMIT = 2
        const val SNOOZE_DURATION = 7L * 24 * 60 * 60 * 1000
        const val CONFIRMATION_INTERVAL = 30L * 60 * 1000
    }
}
