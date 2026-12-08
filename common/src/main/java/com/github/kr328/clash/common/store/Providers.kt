package com.github.kr328.clash.common.store

import android.content.SharedPreferences
import androidx.core.content.edit

class SharedPreferenceProvider(private val preferences: SharedPreferences) : StoreProvider {
    override fun getInt(key: String, defaultValue: Int): Int {
        return preferences.getInt(key, defaultValue)
    }

    override fun setInt(key: String, value: Int) {
        preferences.edit {
            putInt(key, value)
        }
    }

    override fun getLong(key: String, defaultValue: Long): Long {
        return preferences.getLong(key, defaultValue)
    }

    override fun setLong(key: String, value: Long) {
        preferences.edit {
            putLong(key, value)
        }
    }

    override fun getString(key: String, defaultValue: String): String {
        return preferences.getString(key, defaultValue)!!
    }

    override fun setString(key: String, value: String) {
        preferences.edit {
            putString(key, value)
        }
    }

    override fun getStringSet(key: String, defaultValue: Set<String>): Set<String> {
        return preferences.getStringSet(key, defaultValue)!!
    }

    override fun setStringSet(key: String, value: Set<String>) {
        preferences.edit {
            putStringSet(key, value)
        }
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        return preferences.getBoolean(key, defaultValue)
    }

    override fun setBoolean(key: String, value: Boolean) {
        preferences.edit {
            putBoolean(key, value)
        }
    }

    override fun edit(block: (StoreProvider) -> Unit) {
        val editor = preferences.edit()
        block(EditorStoreProvider(preferences, editor))
        editor.apply()
    }
}

/** Runs the typed Store setters into one editor, without publishing any intermediate values: its owner commits. */
class EditorStoreProvider(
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
    override fun edit(block: (StoreProvider) -> Unit) = block(this)
}

fun SharedPreferences.asStoreProvider(): StoreProvider {
    return SharedPreferenceProvider(this)
}