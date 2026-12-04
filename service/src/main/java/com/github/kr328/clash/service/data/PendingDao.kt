package com.github.kr328.clash.service.data

import androidx.room3.*
import java.util.*

@Dao
@ColumnTypeConverters(Converters::class)
interface PendingDao {
    @Query("SELECT * FROM pending")
    suspend fun backupRows(): List<Pending>

    @Query("DELETE FROM pending")
    suspend fun clearForRestore()

    @Query("SELECT * FROM pending WHERE uuid = :uuid")
    suspend fun queryByUUID(uuid: UUID): Pending?

    @Query("DELETE FROM pending WHERE uuid = :uuid")
    suspend fun remove(uuid: UUID)

    @Query("SELECT EXISTS(SELECT 1 FROM pending WHERE uuid = :uuid)")
    suspend fun exists(uuid: UUID): Boolean

    @Query("SELECT uuid FROM pending ORDER BY createdAt")
    suspend fun queryAllUUIDs(): List<UUID>

    @Query("SELECT ageSecretKey FROM pending")
    suspend fun queryAgeSecretKeys(): List<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pending: Pending)

    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun update(pending: Pending)
}
