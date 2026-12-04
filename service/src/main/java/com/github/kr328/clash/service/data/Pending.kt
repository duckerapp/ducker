package com.github.kr328.clash.service.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ColumnTypeConverters
import com.github.kr328.clash.service.model.Profile
import java.util.*
import kotlinx.serialization.Serializable
import com.github.kr328.clash.service.backup.BackupUuidSerializer

@Entity(tableName = "pending", primaryKeys = ["uuid"])
@ColumnTypeConverters(Converters::class)
@Serializable
data class Pending(
    @Serializable(with = BackupUuidSerializer::class) @ColumnInfo(name = "uuid") val uuid: UUID,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "type") val type: Profile.Type,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "interval") val interval: Long,
    @ColumnInfo(name = "upload") val upload: Long,
    @ColumnInfo(name = "download") val download: Long,
    @ColumnInfo(name = "total") val total: Long,
    @ColumnInfo(name = "expire") val expire: Long,
    @ColumnInfo(name = "createdAt") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "ageSecretKey") val ageSecretKey: String? = null,
    /** Update on the provider's `profile-update-interval` when it sends one; [interval] otherwise (D-311). */
    @ColumnInfo(name = "followProvider", defaultValue = "0") val followProvider: Boolean = false,
)