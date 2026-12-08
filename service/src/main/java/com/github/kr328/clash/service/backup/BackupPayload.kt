package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.model.UserRule
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class BackupPayload(
    @Required val schemaVersion: Int = 1,
    val createdAt: Long,
    val sourceDevice: BackupDevice? = null,
    val profiles: List<BackupProfile>,
    // Export resolves the Wi-Fi baseline into the active profile and saved selections.
    val activeProfile: String? = null,
    val profileOrder: List<String> = emptyList(),
    val favoriteProfiles: List<String> = emptyList(),
    val favoriteNodes: List<String> = emptyList(),
    val appearance: BackupAppearance = BackupAppearance(),
    val vpn: BackupVpn = BackupVpn(),
    val mobile: BackupMobile = BackupMobile(),
) {
    override fun toString() = "BackupPayload"
}

@Serializable
internal enum class BackupDevice {
    @SerialName("phone") Phone,
    @SerialName("tv") Tv,
}

@Serializable
internal data class BackupProfile(
    val id: String,
    val name: String,
    val kind: BackupProfileKind,
    val yaml: String,
    val url: String? = null,
    val mirrors: List<String> = emptyList(),
    val ageSecretKey: String? = null,
    val intervalMillis: Long = 0,
    val followProvider: Boolean = false,
    val createdAt: Long = 0,
    val manuallyEdited: Boolean = false,
    val sourceYaml: String? = null,
    val provider: BackupProvider = BackupProvider(),
    val templateChoice: String = "",
    val selections: List<BackupSelection> = emptyList(),
    val userRules: List<UserRule> = emptyList(),
    val appChanges: List<String> = emptyList(),
) {
    override fun toString() = "BackupProfile"
}

@Serializable
internal enum class BackupProfileKind {
    @SerialName("file") File,
    @SerialName("url") Url,
}

// Metadata for the saved config. Update history and device-limit responses are installation-specific.
@Serializable
internal data class BackupProvider(
    val profileTitle: String = "",
    val linkName: String = "",
    val announce: String = "",
    val supportUrl: String = "",
    val profileWebPageUrl: String = "",
    val brandName: String = "",
    val brandLogo: String = "",
    val buyUrl: String = "",
    val overrideUser: Boolean = false,
    val globalHidden: Boolean = false,
    val localProxyOff: Boolean = false,
    val shareOff: Boolean = false,
    val wordmarkHidden: Boolean = false,
    val mobileGroup: String = "",
    val mobilePreset: List<String> = emptyList(),
    val updateIntervalHours: Int = 0,
    val upload: Long = 0,
    val download: Long = 0,
    val total: Long = 0,
    val expire: Long = 0,
    val refillAt: Long = 0,
    val template: String = "",
    val usedTemplate: Boolean = false,
    val templateFromConfig: Boolean = false,
) {
    override fun toString() = "BackupProvider"
}

@Serializable
internal data class BackupSelection(val group: String, val node: String)

@Serializable
data class BackupAppearance(
    val theme: String = "system",
    val oled: Boolean = false,
    val palette: String = "neutral",
    val paletteButton: Boolean = true,
    val trafficWave: Boolean = false,
    val wordmark: Boolean = true,
    val style: String = "air",
    val glassBackdrop: String = "liquid",
    val glassBlurBoost: Int = 0,
    val configTextSize: Float = 13f,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class BackupVpn(
    val bypassPrivateNetwork: Boolean = true,
    val dnsHijacking: Boolean = true,
    val systemProxy: Boolean = false,
    val allowBypass: Boolean = false,
    val allowIpv6: Boolean = false,
    val tunStackMode: String = "",
    val dynamicNotification: Boolean = false,
    val sendHwid: Boolean = true,
    val appFilterMode: BackupAppFilterMode = BackupAppFilterMode.AcceptAll,
    val appFilterPackages: List<String> = emptyList(),
    /** The other mode's marks (D-680). Left out when empty: 1.2.0 refuses a key it does not know. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val appFilterOtherPackages: List<String> = emptyList(),
)

@Serializable
internal enum class BackupAppFilterMode {
    @SerialName("acceptAll") AcceptAll,
    @SerialName("acceptSelected") AcceptSelected,
    @SerialName("denySelected") DenySelected,
}

@Serializable
internal data class BackupMobile(
    val enabled: Boolean = false,
    val profile: String? = null,
    val nodes: List<String> = emptyList(),
    val followProvider: Boolean = false,
    val configured: Boolean = false,
)
