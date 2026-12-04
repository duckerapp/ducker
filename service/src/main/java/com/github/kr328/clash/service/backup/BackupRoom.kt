package com.github.kr328.clash.service.backup

import androidx.room3.Transactor.SQLiteTransactionType
import androidx.room3.useWriterConnection
import com.github.kr328.clash.service.data.Database
import com.github.kr328.clash.service.data.Imported
import com.github.kr328.clash.service.data.Pending
import com.github.kr328.clash.service.data.Selection
import java.util.UUID
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

internal object BackupUuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("Restore UUID", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
}

@Serializable
internal data class BackupRoom(
    val imported: List<Imported>,
    val pending: List<Pending> = emptyList(),
    val selections: List<Selection>,
) {
    companion object {
        suspend fun capture(db: Database): BackupRoom = BackupRoom(
            db.openImportedDao().backupRows(),
            db.openPendingDao().backupRows(),
            db.openSelectionProxyDao().backupRows(),
        )
    }

    suspend fun replace(db: Database) = db.useWriterConnection { writer ->
        writer.withTransaction(SQLiteTransactionType.IMMEDIATE) {
            val importedDao = db.openImportedDao()
            val pendingDao = db.openPendingDao()
            val selectionDao = db.openSelectionProxyDao()
            selectionDao.clearForRestore()
            pendingDao.clearForRestore()
            importedDao.clearForRestore()

            imported.forEach { importedDao.insert(it) }
            pending.forEach { pendingDao.insert(it) }
            selections.forEach { selectionDao.setSelected(it) }
        }
    }
}
