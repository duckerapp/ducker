package com.github.kr328.clash.service.backup

import android.content.Context
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.service.store.ConfigAppsStore
import com.github.kr328.clash.service.store.ConfigTemplateStore
import com.github.kr328.clash.service.store.SOURCE_FILE
import com.github.kr328.clash.service.store.UserRulesStore
import com.github.kr328.clash.service.util.ProviderInfo
import java.io.File
import java.io.IOException
import java.util.UUID

/** Old directories are moved aside with their original metadata, including edited config timestamps. */
internal class BackupFiles(private val context: Context, private val work: File) {
    private val stage = work.resolve("new-files")
    private val saved = work.resolve("old-files")
    private val originallyPresent = work.resolve("original-directories")
    private val names = listOf("imported", "pending", "user-rules", "config-template", "config-apps")

    fun stage(payload: BackupPayload) {
        names.forEach { check(stage.resolve(it).mkdirs()) }
        val rules = UserRulesStore(stage.resolve("user-rules"))
        val templates = ConfigTemplateStore(stage.resolve("config-template"))
        val apps = ConfigAppsStore(context, stage.resolve("config-apps"))

        for ((index, profile) in payload.profiles.withIndex()) {
            val uuid = UUID.fromString(profile.id)
            val dir = stage.resolve("imported").resolve(profile.id)
            check(dir.mkdir())
            writeAtomically(dir.resolve("config.yaml"), profile.yaml)
            val failure = Clash.validateConfig(dir.absolutePath)
            if (failure.isNotBlank()) throw BackupException(BackupError.InvalidPayload, "profiles[$index].yaml")

            profile.sourceYaml?.let { writeAtomically(dir.resolve(SOURCE_FILE), it) }
            val provider = profile.providerInfo()
            ProviderInfo.writeForRestore(dir, provider)
            rules.write(uuid, profile.userRules)
            templates.write(uuid, profile.templateChoice)
            if (!provider.appsLocked) apps.write(uuid, profile.appChanges.toSet())
        }
    }

    fun moveStageTo(destination: File) {
        move(stage, destination.resolve(stage.name))
    }

    fun prepare() {
        check(saved.mkdir())
        writeAtomically(originallyPresent, names.filter { context.filesDir.resolve(it).exists() }.joinToString("\n"))
    }

    fun publish() {
        for (name in names) {
            val live = context.filesDir.resolve(name)
            if (live.exists()) move(live, saved.resolve(name))
            move(stage.resolve(name), live)
        }
    }

    fun rollback() {
        val present = originallyPresent.readLines().toSet()
        for (name in names) {
            val live = context.filesDir.resolve(name)
            val old = saved.resolve(name)
            if (old.exists() || name !in present) {
                if (!live.deleteRecursively()) throw IOException("Could not remove replacement directory")
                if (old.exists()) move(old, live)
            }
        }
    }

    private fun move(from: File, to: File) {
        if (!from.renameTo(to)) throw IOException("Could not rename backup directory")
    }
}
