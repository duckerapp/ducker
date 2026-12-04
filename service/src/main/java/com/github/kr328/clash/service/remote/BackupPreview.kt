package com.github.kr328.clash.service.remote

import android.os.Parcel
import android.os.Parcelable
import com.github.kr328.clash.core.util.Parcelizer
import kotlinx.serialization.Serializable

@Serializable
data class BackupPreview(val token: String, val createdAt: Long, val profileCount: Int) : Parcelable {
    override fun writeToParcel(parcel: Parcel, flags: Int) = Parcelizer.encodeToParcel(serializer(), parcel, this)

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<BackupPreview> {
        override fun createFromParcel(parcel: Parcel): BackupPreview = Parcelizer.decodeFromParcel(serializer(), parcel)

        override fun newArray(size: Int): Array<BackupPreview?> = arrayOfNulls(size)
    }
}

enum class BackupFailure {
    InvalidFile,
    Incompatible,
    Authentication,
    TooLarge,
    InvalidContents,
    Busy,
    Expired,
    VpnStop,
    OperationFailed;

    internal fun exception() = IllegalStateException("Backup:$name")

    companion object {
        fun from(failure: Exception): BackupFailure? =
            if (failure is IllegalStateException) entries.firstOrNull { failure.message == "Backup:${it.name}" } else null
    }
}
