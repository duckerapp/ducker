package com.github.kr328.clash.service.backup

import com.github.kr328.clash.common.util.providerLink
import com.github.kr328.clash.service.model.UserRule
import com.github.kr328.clash.service.store.ConfigTemplate
import com.github.kr328.clash.service.util.SubscriptionMirrors
import java.util.UUID
import java.util.concurrent.TimeUnit

private val packageName = Regex("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)*")
private val ageKey = Regex("AGE-SECRET-KEY-[0-9A-Z-]{1,113}")
private val themes = setOf("system", "light", "dark")
private val palettes = setOf("neutral", "chocolate", "sage", "mist", "lavender")
private val styles = setOf("air", "glass")
private val backdrops = setOf("liquid", "fern")
private val tunStacks = setOf("", "system", "gvisor", "mixed", "mips")

internal fun BackupPayload.validate() {
    if (schemaVersion != 1) throw BackupException(BackupError.UnsupportedVersion)
    valid(createdAt >= 0, "createdAt")

    val ids = HashSet<String>()
    for (profile in profiles) {
        val uuid = runCatching { UUID.fromString(profile.id) }.getOrNull()
        valid(uuid?.toString() == profile.id && ids.add(profile.id), "profiles.id")
        profile.validate()
    }
    valid(activeProfile == null || activeProfile in ids, "activeProfile")
    valid(mobile.profile == null || mobile.profile in ids, "mobile.profile")
    validateDistinct(profileOrder, "profileOrder") { it in ids }
    validateDistinct(favoriteProfiles, "favoriteProfiles") { it in ids }
    validateDistinct(favoriteNodes, "favoriteNodes", ::label)
    validateDistinct(mobile.nodes, "mobile.nodes", ::label)
    validateDistinct(vpn.appFilterPackages, "vpn.appFilterPackages", ::isPackage)
    validateDistinct(vpn.appFilterOtherPackages, "vpn.appFilterOtherPackages", ::isPackage)

    valid(appearance.theme in themes, "appearance.theme")
    valid(appearance.palette in palettes, "appearance.palette")
    valid(appearance.style in styles, "appearance.style")
    valid(appearance.glassBackdrop in backdrops, "appearance.glassBackdrop")
    valid(appearance.glassBlurBoost in 0..30, "appearance.glassBlurBoost")
    valid(appearance.configTextSize in 9f..22f, "appearance.configTextSize")
    valid(vpn.tunStackMode in tunStacks, "vpn.tunStackMode")
}

private fun BackupProfile.validate() {
    valid(label(name), "profiles.name")
    valid(yaml.isNotBlank() && '\u0000' !in yaml, "profiles.yaml")
    valid(sourceYaml == null || (sourceYaml.isNotBlank() && '\u0000' !in sourceYaml), "profiles.sourceYaml")
    valid(createdAt >= 0, "profiles.createdAt")
    valid(intervalMillis == 0L || intervalMillis >= TimeUnit.MINUTES.toMillis(15), "profiles.intervalMillis")
    valid(ageSecretKey == null || ageKey.matches(ageSecretKey), "profiles.ageSecretKey")
    valid(templateChoice.isEmpty() || ConfigTemplate.byId(templateChoice) != null, "profiles.templateChoice")
    valid(provider.template.isEmpty() || ConfigTemplate.byId(provider.template) != null, "profiles.provider.template")
    validateDistinct(provider.mobilePreset, "profiles.provider.mobilePreset", ::label)

    when (kind) {
        BackupProfileKind.File -> valid(url == null && mirrors.isEmpty(), "profiles.url")
        BackupProfileKind.Url -> {
            val source = url?.takeIf(::isHttpUrl) ?: throw BackupException(BackupError.InvalidPayload, "profiles.url")
            valid(mirrors.size <= SubscriptionMirrors.MAX, "profiles.mirrors")
            validateDistinct(mirrors, "profiles.mirrors") {
                SubscriptionMirrors.moveTarget(source, it, "") == it
            }
        }
    }

    val groups = HashSet<String>()
    for ((group, node) in selections) {
        valid(label(group) && label(node) && groups.add(group), "profiles.selections")
    }
    for (rule in userRules) {
        val allowed = if (rule.type == UserRule.Type.App) isPackage(rule.value) else label(rule.value)
        valid(allowed, "profiles.userRules")
    }
    validateDistinct(appChanges, "profiles.appChanges", ::isPackage)
}

private fun isHttpUrl(value: String): Boolean = providerLink(value).let {
    it != null && (it.startsWith("https://") || it.startsWith("http://"))
}

private fun isPackage(value: String) = value.length <= 255 && packageName.matches(value)

private fun label(value: String) = value.isNotBlank() && '\u0000' !in value

private inline fun validateDistinct(values: List<String>, field: String, allowed: (String) -> Boolean) {
    val seen = HashSet<String>()
    for (value in values) valid(allowed(value) && seen.add(value), field)
}

private fun valid(condition: Boolean, field: String) {
    if (!condition) throw BackupException(BackupError.InvalidPayload, field)
}
