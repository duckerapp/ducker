package com.github.kr328.clash.service.backup

import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupUiSnapshot(
    val appearance: BackupAppearance = BackupAppearance(),
    val profileOrder: List<String> = emptyList(),
    val favoriteProfiles: List<String> = emptyList(),
    val favoriteNodes: List<String> = emptyList(),
    val edited: Map<String, Long> = emptyMap(),
) {
    fun save(file: File) = writeAtomically(file, Json.encodeToString(this))

    companion object {
        fun read(file: File): BackupUiSnapshot = Json.decodeFromString(file.readText())
    }
}
