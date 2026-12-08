package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.data.Imported
import com.github.kr328.clash.service.data.Selection
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.SubscriptionMirrors
import java.util.UUID

internal fun Imported.portableProvider(info: ProviderInfo): BackupProvider = BackupProvider(
    profileTitle = info.profileTitle, linkName = info.linkName, announce = info.announce,
    supportUrl = info.supportUrl, profileWebPageUrl = info.profileWebPageUrl,
    brandName = info.brandName, brandLogo = info.brandLogo, buyUrl = info.buyUrl,
    overrideUser = info.overrideUser, globalHidden = info.globalHidden, localProxyOff = info.localProxyOff,
    shareOff = info.shareOff, wordmarkHidden = info.wordmarkHidden, mobileGroup = info.mobileGroup,
    mobilePreset = info.mobilePreset, updateIntervalHours = info.updateIntervalHours,
    upload = upload, download = download, total = total, expire = expire, refillAt = info.refillAt,
    template = info.template, usedTemplate = info.usedTemplate, templateFromConfig = info.templateFromConfig,
)

internal fun BackupProfile.providerInfo(): ProviderInfo = with(provider) {
    ProviderInfo(
        profileTitle = profileTitle, linkName = linkName, announce = announce,
        supportUrl = supportUrl, profileWebPageUrl = profileWebPageUrl,
        brandName = brandName, brandLogo = brandLogo, buyUrl = buyUrl,
        overrideUser = overrideUser, globalHidden = globalHidden, localProxyOff = localProxyOff,
        shareOff = shareOff, wordmarkHidden = wordmarkHidden, mobileGroup = mobileGroup,
        mobilePreset = mobilePreset, updateIntervalHours = updateIntervalHours,
        refillAt = refillAt, template = template, usedTemplate = usedTemplate,
        templateFromConfig = templateFromConfig, source = url.orEmpty(), mirrors = mirrors,
    )
}

internal fun BackupProfile.imported(): Imported = Imported(
    uuid = UUID.fromString(id), name = name,
    type = if (kind == BackupProfileKind.File) Profile.Type.File else Profile.Type.Url,
    source = url.orEmpty(), interval = intervalMillis,
    upload = provider.upload, download = provider.download, total = provider.total, expire = provider.expire,
    createdAt = createdAt, ageSecretKey = ageSecretKey, followProvider = followProvider,
)

internal fun Imported.portableMirrors(info: ProviderInfo): List<String> =
    info.mirrorsFor(source).mapNotNull { SubscriptionMirrors.moveTarget(source, it, "") }
        .distinct().take(SubscriptionMirrors.MAX)

internal fun wifiSelections(
    selections: List<Selection>, profile: UUID, backProfile: UUID?, group: String, node: String,
): List<BackupSelection> {
    val result = selections.associate { it.proxy to it.selected }.toMutableMap()
    if (profile == backProfile && group.isNotBlank() && node.isNotBlank()) result[group] = node
    return result.map { (name, selected) -> BackupSelection(name, selected) }
}

internal fun ServiceStore.portableVpn() = accessControlMode.let { mode ->
    BackupVpn(
        bypassPrivateNetwork, dnsHijacking, systemProxy, allowBypass, allowIpv6, tunStackMode,
        dynamicNotification, sendHwid, BackupAppFilterMode.valueOf(mode.name),
        accessControlPackages.sorted(), marks(mode.other(), mode).sorted(),
    )
}

/** The mode whose marks a backup carries beside the ones in use (D-680); «Все» has none. */
private fun AccessControlMode.other() = when (this) {
    AccessControlMode.DenySelected -> AccessControlMode.AcceptSelected
    AccessControlMode.AcceptSelected -> AccessControlMode.DenySelected
    AccessControlMode.AcceptAll -> AccessControlMode.AcceptAll
}

internal fun ServiceStore.replacePortable(payload: BackupPayload) {
    val vpn = payload.vpn
    activeProfile = payload.activeProfile?.let(UUID::fromString)
    bypassPrivateNetwork = vpn.bypassPrivateNetwork
    dnsHijacking = vpn.dnsHijacking
    systemProxy = vpn.systemProxy
    allowBypass = vpn.allowBypass
    allowIpv6 = vpn.allowIpv6
    tunStackMode = vpn.tunStackMode
    dynamicNotification = vpn.dynamicNotification
    sendHwid = vpn.sendHwid
    replaceAppFilter(vpn)
    mobileOn = payload.mobile.enabled
    mobileProfile = payload.mobile.profile?.let(UUID::fromString)
    mobileNodes = payload.mobile.nodes
    mobileProvider = payload.mobile.followProvider
    mobileSetUp = payload.mobile.configured
    mobileBackProfile = null
    mobileBackGroup = ""
    mobileBackNode = ""
    mobileSettled = 0
    mobileShown = 0
}

internal fun ServiceStore.replaceAppFilter(vpn: BackupVpn) {
    val mode = AccessControlMode.valueOf(vpn.appFilterMode.name)
    val marks = vpn.appFilterPackages.toSet()
    val other = vpn.appFilterOtherPackages.toSet()
    when (mode) {
        AccessControlMode.DenySelected -> saveAppFilter(mode, deny = marks, accept = other)
        AccessControlMode.AcceptSelected -> saveAppFilter(mode, deny = other, accept = marks)
        AccessControlMode.AcceptAll -> saveAppFilter(mode, emptySet(), emptySet())
    }
}

internal val replacedServiceKeys = setOf(
    "active_profile", "bypass_private_network", "dns_hijacking", "system_proxy", "allow_bypass",
    "allow_ipv6", "tun_stack_mode", "speed_notification", "send_hwid", "access_control_mode",
    "access_control_packages", "access_control_deny_packages", "access_control_accept_packages", "mobile_on", "mobile_profile", "mobile_nodes", "mobile_provider",
    "mobile_set_up", "mobile_back_profile", "mobile_back_group", "mobile_back_node", "mobile_settled", "mobile_shown",
)
