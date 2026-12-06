package com.github.kr328.clash.service.backup

import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Base64

/**
 * The DKB1 fixture from `BackupCodecTest`, read on a real Android runtime (D-655): its Cyrillic and
 * emoji password must reach PBKDF2 as the same UTF-8 bytes on Android 8 and 9 as on the JVM. The
 * fixture uses the write count (600,000), so the logged times are the KDF cost of every export and
 * import on that device; D-655's reference is 0.3–0.7 s on the Redmi Note 9S.
 *
 *     ./gradlew :service:assembleMetaDebugAndroidTest -Pabi=x86,arm64-v8a
 *     adb -s SERIAL install -r service/build/outputs/apk/androidTest/meta/debug/service-meta-debug-androidTest.apk
 *     adb -s SERIAL logcat -c
 *     adb -s SERIAL shell am instrument -w -e class com.github.kr328.clash.service.backup.BackupCodecDeviceTest \
 *         com.github.kr328.clash.service.test/androidx.test.runner.AndroidJUnitRunner
 *     adb -s SERIAL logcat -d -s BackupKdf:I
 */
class BackupCodecDeviceTest {
    @Test
    fun readsCyrillicPasswordFixture() = runBlocking {
        val fixture = Base64.getDecoder().decode(
            "REtCMQEBAQAACSfAAAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaG9Y1osHGtj0S4GGAo9aWW160FYcnyNh073" +
                "UT/aTBeNY+CAg8Wpi/zkYDtzvjriMTZP/0bEWKWORkDFIqoQFW4MKoxuLywMOSL7V7gOCiCi4/aD+nOSg/rp25" +
                "fpMCoiokLm/te5onmD34AEYvdu4/zonBwqsTRf9d0EtJkeq6/5OTEIQ=",
        )
        val expected = BackupPayload(
            createdAt = 8,
            sourceDevice = BackupDevice.Tv,
            profiles = emptyList(),
            favoriteNodes = listOf("Узел"),
        )
        repeat(3) { run ->
            val started = SystemClock.elapsedRealtime()
            val payload = BackupCodec.read(fixture.inputStream(), "Кириллица 🔑".toCharArray())
            Log.i("BackupKdf", "read ${run + 1}: ${SystemClock.elapsedRealtime() - started} ms")
            assertEquals(expected, payload)
        }
    }
}
