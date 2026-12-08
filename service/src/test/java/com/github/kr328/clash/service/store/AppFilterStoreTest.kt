package com.github.kr328.clash.service.store

import com.github.kr328.clash.common.store.StoreProvider
import com.github.kr328.clash.service.backup.BackupAppFilterMode
import com.github.kr328.clash.service.backup.BackupVpn
import com.github.kr328.clash.service.backup.portableVpn
import com.github.kr328.clash.service.backup.replaceAppFilter
import com.github.kr328.clash.service.model.AccessControlMode.AcceptAll
import com.github.kr328.clash.service.model.AccessControlMode.AcceptSelected
import com.github.kr328.clash.service.model.AccessControlMode.DenySelected
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Each mode's own marks, kept beside the list older versions read (D-680). */
class AppFilterStoreTest {
    private val bank = "ru.bank"
    private val browser = "org.mozilla.firefox"
    private val messenger = "org.telegram.messenger"

    /** The values of a preference file; [writes] counts what a reader could see land, one per [edit]. */
    private class MemoryStore(val values: MutableMap<String, Any> = HashMap()) : StoreProvider {
        var writes = 0

        @Suppress("UNCHECKED_CAST")
        private fun <T> read(key: String, default: T) = (values[key] ?: default) as T
        private fun write(key: String, value: Any) { values[key] = value; writes++ }

        override fun getInt(key: String, defaultValue: Int) = read(key, defaultValue)
        override fun setInt(key: String, value: Int) = write(key, value)
        override fun getLong(key: String, defaultValue: Long) = read(key, defaultValue)
        override fun setLong(key: String, value: Long) = write(key, value)
        override fun getString(key: String, defaultValue: String) = read(key, defaultValue)
        override fun setString(key: String, value: String) = write(key, value)
        override fun getStringSet(key: String, defaultValue: Set<String>) = read(key, defaultValue)
        override fun setStringSet(key: String, value: Set<String>) = write(key, value)
        override fun getBoolean(key: String, defaultValue: Boolean) = read(key, defaultValue)
        override fun setBoolean(key: String, value: Boolean) = write(key, value)

        override fun edit(block: (StoreProvider) -> Unit) {
            val staged = MemoryStore(HashMap(values))
            block(staged)
            values.clear()
            values.putAll(staged.values)
            writes++
        }
    }

    /** What 1.2.0 left: one list, read by whichever mode is set. */
    private fun older(mode: String, packages: Set<String>) =
        MemoryStore(mutableMapOf("access_control_mode" to mode, "access_control_packages" to packages))

    @Test
    fun `the first upgrade keeps the marks in their mode and opens the other one empty`() {
        val store = ServiceStore(older("DenySelected", setOf(bank)))

        assertEquals(setOf(bank), store.marks(DenySelected))
        assertEquals(emptySet(), store.marks(AcceptSelected))
    }

    @Test
    fun `a switch saves the mode with its own list in one write and keeps the other`() {
        val memory = older("DenySelected", setOf(bank))
        val store = ServiceStore(memory)

        store.saveAppFilter(AcceptSelected, deny = setOf(bank), accept = setOf(browser))

        assertEquals(1, memory.writes)
        assertEquals(AcceptSelected, store.accessControlMode)
        assertEquals(setOf(browser), store.accessControlPackages)
        assertEquals(setOf(browser), store.marks(AcceptSelected))
        assertEquals(setOf(bank), store.marks(DenySelected))
    }

    @Test
    fun `an edit made by an older version counts in the mode it made it in`() {
        val store = ServiceStore(MemoryStore())
        store.saveAppFilter(DenySelected, deny = setOf(bank), accept = setOf(browser))

        // Rolled back: the older version knows the two old keys only, and changed both.
        store.accessControlPackages = setOf(bank, messenger)
        assertEquals(setOf(bank, messenger), store.marks(DenySelected))
        store.accessControlMode = AcceptSelected

        assertEquals(setOf(bank, messenger), store.marks(AcceptSelected))
        assertEquals(setOf(bank), store.marks(DenySelected))
    }

    @Test
    fun `leftover marks under «Все» reach neither mode`() {
        val memory = older("AcceptAll", setOf(bank))
        memory.values["access_control_deny_packages"] = setOf(browser)
        val store = ServiceStore(memory)

        assertEquals(emptySet(), store.marks(DenySelected))
        assertEquals(emptySet(), store.marks(AcceptSelected))
        assertEquals(emptySet(), store.marks(AcceptAll))
    }

    @Test
    fun `a backup of an empty «Только выбранные» keeps the mode and the other list`() {
        val source = ServiceStore(MemoryStore())
        source.saveAppFilter(AcceptSelected, deny = setOf(bank), accept = emptySet())

        val vpn = source.portableVpn()
        assertEquals(BackupAppFilterMode.AcceptSelected, vpn.appFilterMode)
        assertEquals(emptyList(), vpn.appFilterPackages)
        assertEquals(listOf(bank), vpn.appFilterOtherPackages)

        val restored = ServiceStore(MemoryStore())
        restored.replaceAppFilter(vpn)
        assertEquals(AcceptSelected, restored.accessControlMode)
        assertEquals(emptySet(), restored.marks(AcceptSelected))
        assertEquals(setOf(bank), restored.marks(DenySelected))
    }

    @Test
    fun `a backup without the other list restores that mode empty`() {
        val restored = ServiceStore(MemoryStore())
        restored.saveAppFilter(DenySelected, deny = setOf(messenger), accept = setOf(messenger))

        restored.replaceAppFilter(BackupVpn(appFilterMode = BackupAppFilterMode.DenySelected, appFilterPackages = listOf(bank)))

        assertEquals(setOf(bank), restored.marks(DenySelected))
        assertEquals(emptySet(), restored.marks(AcceptSelected))
    }

    @Test
    fun `the other list is written to a backup only when it has marks`() {
        // BackupCodec's settings: 1.2.0 refuses an unknown key, so a file without other marks must not name it.
        val json = Json { encodeDefaults = true }
        val plain = BackupVpn(appFilterMode = BackupAppFilterMode.DenySelected, appFilterPackages = listOf(bank))
        val both = plain.copy(appFilterOtherPackages = listOf(browser))

        assertFalse("appFilterOtherPackages" in json.encodeToString(plain))
        assertTrue("appFilterOtherPackages" in json.encodeToString(both))
        assertEquals(both, json.decodeFromString<BackupVpn>(json.encodeToString(both)))
    }
}
