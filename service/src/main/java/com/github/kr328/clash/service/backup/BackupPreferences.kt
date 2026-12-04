package com.github.kr328.clash.service.backup

import android.content.SharedPreferences
import com.github.kr328.clash.common.store.StoreProvider
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Retains value types and absent keys when restoring a preference file. */
@Serializable
data class BackupPreferenceValues(
    val missing: Set<String> = emptySet(),
    val ints: Map<String, Int> = emptyMap(),
    val longs: Map<String, Long> = emptyMap(),
    val floats: Map<String, Float> = emptyMap(),
    val strings: Map<String, String> = emptyMap(),
    val sets: Map<String, Set<String>> = emptyMap(),
    val booleans: Map<String, Boolean> = emptyMap(),
) {
    fun commit(preferences: SharedPreferences) {
        val editor = preferences.edit()
        missing.forEach(editor::remove)
        ints.forEach(editor::putInt)
        longs.forEach(editor::putLong)
        floats.forEach(editor::putFloat)
        strings.forEach(editor::putString)
        sets.forEach(editor::putStringSet)
        booleans.forEach(editor::putBoolean)
        check(editor.commit()) { "Could not write restore preferences" }
    }

    fun save(file: File) = writeAtomically(file, Json.encodeToString(this))

    companion object {
        fun read(file: File): BackupPreferenceValues = Json.decodeFromString(file.readText())

        fun capture(preferences: SharedPreferences, keys: Set<String>): BackupPreferenceValues {
            val all = preferences.all
            val ints = mutableMapOf<String, Int>()
            val longs = mutableMapOf<String, Long>()
            val floats = mutableMapOf<String, Float>()
            val strings = mutableMapOf<String, String>()
            val sets = mutableMapOf<String, Set<String>>()
            val booleans = mutableMapOf<String, Boolean>()
            for (key in keys) {
                when (val value = all[key]) {
                    is Int -> ints[key] = value
                    is Long -> longs[key] = value
                    is Float -> floats[key] = value
                    is String -> strings[key] = value
                    is Set<*> -> sets[key] = value.filterIsInstance<String>().toSet()
                    is Boolean -> booleans[key] = value
                    null -> Unit
                    else -> error("Unsupported preference value type")
                }
            }
            return BackupPreferenceValues(keys - all.keys, ints, longs, floats, strings, sets, booleans)
        }
    }
}

/** Runs the existing typed Store setters into one editor, without publishing any intermediate values. */
internal class BackupPreferenceEditor(
    private val preferences: SharedPreferences,
    private val editor: SharedPreferences.Editor,
) : StoreProvider {
    override fun getInt(key: String, defaultValue: Int) = preferences.getInt(key, defaultValue)
    override fun getLong(key: String, defaultValue: Long) = preferences.getLong(key, defaultValue)
    override fun getString(key: String, defaultValue: String) = preferences.getString(key, defaultValue)!!
    override fun getStringSet(key: String, defaultValue: Set<String>) = preferences.getStringSet(key, defaultValue)!!
    override fun getBoolean(key: String, defaultValue: Boolean) = preferences.getBoolean(key, defaultValue)
    override fun setInt(key: String, value: Int) { editor.putInt(key, value) }
    override fun setLong(key: String, value: Long) { editor.putLong(key, value) }
    override fun setString(key: String, value: String) { editor.putString(key, value) }
    override fun setStringSet(key: String, value: Set<String>) { editor.putStringSet(key, value) }
    override fun setBoolean(key: String, value: Boolean) { editor.putBoolean(key, value) }
}
