@file:UseSerializers(UUIDSerializer::class)

package com.github.kr328.clash.service.model

import android.os.Parcel
import android.os.Parcelable
import com.github.kr328.clash.core.util.Parcelizer
import com.github.kr328.clash.service.util.UUIDSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.util.UUID

/**
 * The config in the core: the subscription it is of, none while the core is empty, and [load], which grows with every
 * config the core takes or drops. What a screen reads between two equal ones comes from one config.
 */
@Serializable
data class CoreConfig(val profile: UUID? = null, val load: Long = 0) : Parcelable {
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        Parcelizer.encodeToParcel(serializer(), parcel, this)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<CoreConfig> {
        override fun createFromParcel(parcel: Parcel): CoreConfig {
            return Parcelizer.decodeFromParcel(serializer(), parcel)
        }

        override fun newArray(size: Int): Array<CoreConfig?> {
            return arrayOfNulls(size)
        }
    }
}
