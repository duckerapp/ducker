package com.github.kr328.clash.core.bridge

import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.common.log.Log
import kotlinx.coroutines.CompletableDeferred

@Keep
object Bridge {
    external fun nativeReset()
    external fun nativeForceGc()
    external fun nativeSuspend(suspend: Boolean)
    external fun nativeQueryTunnelState(): String
    external fun nativeSetTunnelMode(mode: String): Int
    external fun nativeQueryTrafficNow(): Long
    external fun nativeQueryTrafficTotal(): Long
    external fun nativeNotifyDnsChanged(dnsList: String)
    external fun nativeNotifyTimeZoneChanged(name: String, offset: Int)
    external fun nativeNotifyInstalledAppChanged(uidList: String)
    external fun nativeStartTun(descriptor: ParcelFileDescriptor, stack: String, congestion: String, gateway: String, portal: String, dns: String, cb: TunInterface): Int
    external fun nativeProtectTun(cb: TunInterface)
    external fun nativePauseTunListenerRecovery(paused: Boolean)
    external fun nativeStopTun()
    external fun nativeStartHttp(listenAt: String): String?
    external fun nativeStopHttp()
    external fun nativeStartShare(network: String, port: Int, user: String, pass: String): Int
    external fun nativeStopShare()
    external fun nativeQueryConnections(): String
    external fun nativeCloseAllConnections()
    external fun nativeCloseStaleConnections()
    external fun nativeCloseConnections(ids: String)
    external fun nativeHealthCheckAuto()
    external fun nativeResetMux()
    external fun nativeProbeMux(force: Boolean)
    external fun nativeRestartWireGuard()

    external fun nativeProbeProxy(name: String, url: String, timeout: Int): String

    external fun nativeQueryProfileNetwork(path: String): String

    external fun nativeQueryProfileGroups(path: String): String
    external fun nativeQueryMobilePreset(path: String, header: String): String

    external fun nativeFetchMissingProviders(path: String): Int

    external fun nativeQueryGroupNames(excludeNotSelectable: Boolean): String
    external fun nativeQueryGroup(name: String, sort: String): String?
    external fun nativeHealthCheck(completable: CompletableDeferred<Unit>, name: String)
    external fun nativeHealthCheckChosen(completable: CompletableDeferred<Unit>, name: String)
    external fun nativeHealthCheckAll()
    external fun nativePatchSelector(selector: String, name: String): Boolean
    external fun nativeFetchAndValid(
        completable: FetchCallback,
        path: String,
        url: String,
        force: Boolean
    )

    external fun nativeLoad(completable: CompletableDeferred<Unit>, path: String)
    external fun nativePrepareLoad(path: String, sessionOverride: String, userRules: String): Long
    external fun nativeApplyPreparedLoad(handle: Long)
    external fun nativeDiscardPreparedLoad(handle: Long)
    external fun nativeQueryProviders(): String
    external fun nativeUpdateProvider(
        completable: CompletableDeferred<Unit>,
        type: String,
        name: String
    )

    external fun nativeReadOverride(slot: Int): String
    external fun nativeWriteOverride(slot: Int, content: String)
    external fun nativeClearOverride(slot: Int)
    external fun nativeSubscribeLogcat(callback: LogcatInterface)
    external fun nativeSubscribeRecorder(callback: LogcatInterface)
    external fun nativeCoreVersion(): String

    external fun nativeSetSubscriptionHeaders(headers: String?)
    external fun nativeSetSubscriptionMirrors(plan: String?)
    external fun nativeConvertAndApplyTemplate(content: String, template: String, directHost: String): String
    external fun nativeConvertWithSources(source: String, template: String, directHost: String): String
    external fun nativeConvertWireGuard(content: String): String
    external fun nativeConvertOpenVPN(content: String, username: String, password: String): String
    external fun nativeSetAgeSecretKey(key: String?)
    external fun nativeSetUserRules(rules: String): Int
    external fun nativeValidateConfig(path: String): String
    external fun nativeGenX25519KeyPair(): String?
    external fun nativeGenHybridKeyPair(): String?
    external fun nativeSetLogLevel(level: String): Int

    external fun nativeVeritySecretKeys(secretKeys: String): Boolean
    external fun nativeToPublicKeys(secretKeys: String): String?
    external fun nativeVerityPublicKeys(publicKeys: String): Boolean

    private external fun nativeInit(home: String, versionName: String, sdkVersion: Int)

    init {
        System.loadLibrary("bridge")

        val ctx = Global.application

        val home = ctx.filesDir.resolve("clash").apply { mkdirs() }.absolutePath
        val versionName = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "unknown"
        val sdkVersion = Build.VERSION.SDK_INT

        Log.d("Home = $home")

        nativeInit(home, versionName, sdkVersion)
    }
}
