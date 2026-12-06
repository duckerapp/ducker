package com.github.kr328.clash.service.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.ColumnTypeConverters
import java.util.*
import kotlinx.serialization.Serializable
import com.github.kr328.clash.service.backup.BackupUuidSerializer

@Entity(
    tableName = "selections",
    foreignKeys = [ForeignKey(
        entity = Imported::class,
        childColumns = ["uuid"],
        parentColumns = ["uuid"],
        onDelete = ForeignKey.CASCADE,
        onUpdate = ForeignKey.CASCADE
    )],
    primaryKeys = ["uuid", "proxy"]
)
@ColumnTypeConverters(Converters::class)
@Serializable
data class Selection(
    @Serializable(with = BackupUuidSerializer::class) @ColumnInfo(name = "uuid") val uuid: UUID,
    @ColumnInfo(name = "proxy") val proxy: String,
    @ColumnInfo(name = "selected") val selected: String,
)
/** D-658 renamed the built-in template's groups; the old name of each, to the new one. */
private val renamedGroups = mapOf("Основной профиль" to "Основной сервер", "⚡ AUTO" to "⚡ Auto")

/**
 * Saved picks are keyed by group name (D-661 item 1). A pick under an old D-658 name moves to the new one
 * only when [groups], the config's groups, has the new group and not the old: a YAML that really names
 * a group «Основной профиль» keeps its own. A pick already saved under the new name wins.
 */
fun List<Selection>.renamedFor(groups: Set<String>): List<Selection> = map { saved ->
    val proxy = renamedGroups[saved.proxy]

    if (proxy == null || proxy !in groups || saved.proxy in groups || any { it.proxy == proxy }) saved
    else saved.copy(proxy = proxy, selected = renamedGroups[saved.selected] ?: saved.selected)
}

/** The picks of [uuid] for a loaded config with [groups], the rows [renamedFor] moved rewritten under their new names. */
suspend fun SelectionDao.carriedSelections(uuid: UUID, groups: Set<String>): List<Selection> {
    val saved = querySelections(uuid)
    val carried = saved.renamedFor(groups)

    saved.zip(carried).filter { (old, new) -> old != new }.forEach { (old, new) ->
        removeSelections(uuid, listOf(old.proxy))
        setSelected(new)
    }

    return carried
}
