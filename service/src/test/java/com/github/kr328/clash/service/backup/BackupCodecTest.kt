package com.github.kr328.clash.service.backup

import com.github.kr328.clash.service.model.UserRule
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupCodecTest {
    private val password = "Кириллица 🔑".toCharArray()
    private val primary = "6d56ab53-cf85-4099-a4b3-e820111ed63f"
    private val secondary = "0607130a-e07b-4728-b04e-fd20d2bdaaa4"
    private val missing = "8dc723c8-bdcb-44f1-b7b9-08ca3ffe3253"
    private val minimal = BackupPayload(createdAt = 123, profiles = emptyList())
    private val profile = BackupProfile(
        id = primary,
        name = "Моя подписка",
        kind = BackupProfileKind.Url,
        url = "https://sub.example.test/profile",
        mirrors = listOf("https://mirror.example.test/profile"),
        ageSecretKey = "AGE-SECRET-KEY-PQ-1EXAMPLE",
        intervalMillis = 8 * 60 * 60 * 1000L,
        followProvider = true,
        yaml = "# Edited\nproxies: []\n",
        sourceYaml = "proxies: []\n",
        manuallyEdited = true,
        provider = BackupProvider(
            profileTitle = "Тест",
            overrideUser = true,
            globalHidden = true,
            shareOff = true,
            localProxyOff = true,
            mobileGroup = "Выбор",
            mobilePreset = listOf("Первый"),
            template = "ducker-ru",
            expire = 1234567,
        ),
        templateChoice = "ducker-ru",
        selections = listOf(BackupSelection("Выбор", "Первый")),
        userRules = listOf(UserRule(UserRule.Type.App, "test.app.absent", UserRule.Target.Direct)),
        appChanges = listOf("test.app.other"),
    )

    @Test
    fun `round trips portable data with a Cyrillic password and fragmented reads`() = runBlocking<Unit> {
        val payload = minimal.copy(
            sourceDevice = BackupDevice.Phone,
            profiles = listOf(profile, BackupProfile(secondary, "Локальный", BackupProfileKind.File, "rules: []\n")),
            activeProfile = primary,
            profileOrder = listOf(secondary, primary),
            favoriteProfiles = listOf(primary),
            favoriteNodes = listOf("Первый"),
            appearance = BackupAppearance(theme = "dark", palette = "lavender", configTextSize = 17f),
            vpn = BackupVpn(
                appFilterMode = BackupAppFilterMode.DenySelected,
                appFilterPackages = listOf("test.app.missing"),
                allowIpv6 = true,
                sendHwid = false,
            ),
            mobile = BackupMobile(enabled = true, profile = secondary, nodes = listOf("Мобильный"), configured = true),
        )
        val output = object : ByteArrayOutputStream() {
            override fun close() = error("Codec closed the caller's output stream")
        }
        BackupCodec.write(output, password, payload)
        val input = object : ByteArrayInputStream(output.toByteArray()) {
            override fun available() = 0
            override fun read(bytes: ByteArray, offset: Int, length: Int): Int =
                super.read(bytes, offset, minOf(length, 3))

            override fun close() = error("Codec closed the caller's input stream")
        }
        assertEquals(payload, BackupCodec.read(input, password))
        assertContentEquals("Кириллица 🔑".toCharArray(), password)
    }

    @Test
    fun `writes DKB1 with 600000 iterations fresh salt and nonce and the full header as AAD`() = runBlocking<Unit> {
        val payload = minimal.copy(sourceDevice = BackupDevice.Tv)
        val first = encode(payload)
        val second = encode(payload)
        assertContentEquals("DKB1".toByteArray(), first.copyOfRange(0, 4))
        assertEquals(600_000, ByteBuffer.wrap(first).getInt(8))
        assertFalse(first.copyOfRange(12, 28).contentEquals(second.copyOfRange(12, 28)))
        assertFalse(first.copyOfRange(28, 40).contentEquals(second.copyOfRange(28, 40)))

        val header = first.copyOfRange(0, 40)
        val compressed = testCipher(Cipher.DECRYPT_MODE, header).doFinal(first, 40, first.size - 40)
        val json = GZIPInputStream(compressed.inputStream()).bufferedReader().use { it.readText() }
        assertTrue("\"schemaVersion\":1" in json && "\"sourceDevice\":\"tv\"" in json)
        assertEquals(payload, decode(first))
    }

    @Test
    fun `reads independently generated UTF-8 PBKDF2 and GCM fixture`() = runBlocking<Unit> {
        // Python hashlib.pbkdf2_hmac, gzip and cryptography AESGCM, with salt 0..15 and nonce 16..27.
        val fixture = Base64.getDecoder().decode(
            "REtCMQEBAQAACSfAAAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaG9Y1osHGtj0S4GGAo9aWW160FYcnyNh073" +
                "UT/aTBeNY+CAg8Wpi/zkYDtzvjriMTZP/0bEWKWORkDFIqoQFW4MKoxuLywMOSL7V7gOCiCi4/aD+nOSg/rp25" +
                "fpMCoiokLm/te5onmD34AEYvdu4/zonBwqsTRf9d0EtJkeq6/5OTEIQ=",
        )
        assertEquals(
            minimal.copy(createdAt = 8, sourceDevice = BackupDevice.Tv, favoriteNodes = listOf("Узел")),
            decode(fixture),
        )
    }

    @Test
    fun `requires a password for reading and writing`() = runBlocking<Unit> {
        failsWith(BackupError.PasswordRequired) { BackupCodec.read(byteArrayOf().inputStream(), charArrayOf()) }
        failsWith(BackupError.PasswordRequired) { BackupCodec.write(ByteArrayOutputStream(), charArrayOf(), minimal) }
    }

    @Test
    fun `rejects invalid header fields before reading the body`() = runBlocking<Unit> {
        val header = header()
        failsWith(BackupError.InvalidHeader) { readHeaderOnly(header.copyOf().apply { this[0] = 0 }) }
        failsWith(BackupError.UnsupportedVersion) { readHeaderOnly(header.copyOf().apply { this[3] = '2'.code.toByte() }) }
        for (index in 4..7) {
            failsWith(BackupError.InvalidHeader) { readHeaderOnly(header.copyOf().apply { this[index] = 2 }) }
        }
        for (iterations in listOf(-1, 0, BackupCodec.MIN_ITERATIONS - 1, BackupCodec.MAX_ITERATIONS + 1, Int.MAX_VALUE)) {
            val invalid = header.copyOf().also { ByteBuffer.wrap(it).putInt(8, iterations) }
            failsWith(BackupError.InvalidHeader) { readHeaderOnly(invalid) }
        }
    }

    @Test
    fun `wrong password and authenticated header or body changes fail authentication`() = runBlocking<Unit> {
        val file = encode(minimal)
        failsWith(BackupError.AuthenticationFailed) { BackupCodec.read(file.inputStream(), "wrong".toCharArray()) }
        for (index in listOf(11, 12, 28, 40, file.lastIndex)) {
            val tampered = file.copyOf().apply { this[index] = (this[index].toInt() xor 1).toByte() }
            failsWith(BackupError.AuthenticationFailed) { decode(tampered) }
        }
        failsWith(BackupError.AuthenticationFailed) { decode(file + byteArrayOf(0)) }
    }

    @Test
    fun `rejects truncation at header body and tag boundaries`() = runBlocking<Unit> {
        val file = encode(minimal)
        for (length in listOf(0, 4, 39)) {
            failsWith(BackupError.InvalidHeader) { decode(file.copyOf(length)) }
        }
        for (length in listOf(40, 56, file.size - 16, file.size - 1)) {
            failsWith(BackupError.AuthenticationFailed) { decode(file.copyOf(length)) }
        }
    }

    @Test
    fun `authenticates before opening GZIP and rejects invalid GZIP when authenticated`() = runBlocking<Unit> {
        val invalidGzip = seal("plain text".toByteArray())
        val badTag = invalidGzip.copyOf().apply { this[lastIndex] = (last().toInt() xor 1).toByte() }
        failsWith(BackupError.AuthenticationFailed) { decode(badTag) }
        failsWith(BackupError.InvalidPayload) { decode(invalidGzip) }

        val gzip = gzip { it.write(MINIMAL_JSON.toByteArray()) }
        failsWith(BackupError.InvalidPayload) { decode(seal(gzip.copyOf(gzip.size - 1))) }
        gzip[gzip.size - 8] = (gzip[gzip.size - 8].toInt() xor 1).toByte()
        failsWith(BackupError.InvalidPayload) { decode(seal(gzip)) }
    }

    @Test
    fun `validates version UTF-8 and JSON without exposing input in errors`() = runBlocking<Unit> {
        failsWith(BackupError.UnsupportedVersion) { readJson(MINIMAL_JSON.replace(":1,", ":2,")) }
        // A newer schema is named before a changed field type can fail the decode.
        failsWith(BackupError.UnsupportedVersion) {
            readJson("""{"schemaVersion":2,"createdAt":"yesterday","profiles":{"id":"x"}}""")
        }
        for (json in listOf(
            """{"createdAt":123,"profiles":[]}""",
            MINIMAL_JSON.replace(":1,", ":\"1\","),
            MINIMAL_JSON.replace(":1,", ":\"next\","),
            MINIMAL_JSON.replace(":1,", ":null,"),
            MINIMAL_JSON.replace(":1,", ":1.5,"),
            MINIMAL_JSON.replace(":1,", ":0,"),
            """[$MINIMAL_JSON]""",
            "\"private input\"",
            "1",
            MINIMAL_JSON + "null",
            MINIMAL_JSON.dropLast(1) + ",\"profiles\":\"private input\"}",
            MINIMAL_JSON.dropLast(1) + ",\"sourceDevice\":\"unknown\"}",
        )) {
            val error = failsWith(BackupError.InvalidPayload) { readJson(json) }
            assertEquals("InvalidPayload", error.message)
            assertNull(error.cause)
        }
        val malformed = MINIMAL_JSON.dropLast(1).toByteArray() + ",\"favoriteNodes\":[\"".toByteArray() +
            byteArrayOf(0xC0.toByte(), 0xAF.toByte()) + "\"]}".toByteArray()
        failsWith(BackupError.InvalidPayload) { decode(seal(gzip { it.write(malformed) })) }
    }

    @Test
    fun `reads unknown keys from a newer app and does not keep them`() = runBlocking<Unit> {
        val json = MINIMAL_JSON.dropLast(1) +
            ",\"hwid\":\"private input\",\"vpn\":{\"allowIpv6\":true,\"futureList\":[{\"a\":[1]}]}}"
        // The typed model has no place for them, so equality also shows they are not kept.
        assertEquals(minimal.copy(vpn = BackupVpn(allowIpv6 = true)), readJson(json))
    }

    @Test
    fun `caps file bytes even if the source keeps returning data`() = runBlocking<Unit> {
        val header = header()
        var delivered = 0
        val input = object : InputStream() {
            override fun read(): Int {
                check(delivered <= BackupCodec.MAX_FILE_BYTES)
                return if (delivered < header.size) header[delivered++].toInt() and 0xff else {
                    delivered++
                    0
                }
            }
        }
        failsWith(BackupError.FileTooLarge) { BackupCodec.read(input, password) }
        assertEquals(BackupCodec.MAX_FILE_BYTES + 1, delivered)
    }

    @Test
    fun `caps expansion even after a complete JSON document`() = runBlocking<Unit> {
        val compressed = gzip { gzip ->
            gzip.write(MINIMAL_JSON.toByteArray())
            val spaces = ByteArray(8192) { ' '.code.toByte() }
            repeat(BackupCodec.MAX_JSON_BYTES / spaces.size) { gzip.write(spaces) }
        }
        failsWith(BackupError.PayloadTooLarge) { decode(seal(compressed)) }
    }

    @Test
    fun `oversized payload cannot produce a backup file`() = runBlocking<Unit> {
        val payload = minimal.copy(profiles = listOf(profile.copy(yaml = "a".repeat(BackupCodec.MAX_JSON_BYTES))))
        val output = ByteArrayOutputStream()
        failsWith(BackupError.PayloadTooLarge) { BackupCodec.write(output, password, payload) }
        assertEquals(0, output.size())
    }

    @Test
    fun `rejects malformed or duplicate profile IDs and dangling references on write and read`() = runBlocking<Unit> {
        val payload = minimal.copy(profiles = listOf(profile))
        val cases = listOf(
            payload.copy(profiles = listOf(profile.copy(id = "1-1-1-1-1"))) to "profiles.id",
            payload.copy(profiles = listOf(profile, profile)) to "profiles.id",
            payload.copy(activeProfile = missing) to "activeProfile",
            payload.copy(profileOrder = listOf(missing)) to "profileOrder",
            payload.copy(profileOrder = listOf(primary, primary)) to "profileOrder",
            payload.copy(favoriteProfiles = listOf(missing)) to "favoriteProfiles",
            payload.copy(mobile = BackupMobile(profile = missing)) to "mobile.profile",
        )
        for ((invalid, field) in cases) {
            val error = failsWith(BackupError.InvalidPayload) { encode(invalid) }
            assertEquals(field, error.field)
        }
        val invalid = MINIMAL_JSON.dropLast(1) + ",\"activeProfile\":\"$missing\"}"
        assertEquals("activeProfile", failsWith(BackupError.InvalidPayload) { readJson(invalid) }.field)
    }

    @Test
    fun `validates metadata but keeps opaque YAML for core preflight`() = runBlocking<Unit> {
        for ((invalid, field) in listOf(
            profile.copy(yaml = " ") to "profiles.yaml",
            profile.copy(url = "content://local/file") to "profiles.url",
            profile.copy(mirrors = listOf("http://mirror.example.test/profile")) to "profiles.mirrors",
            profile.copy(selections = listOf(BackupSelection("A", "first"), BackupSelection("A", "second"))) to
                "profiles.selections",
            profile.copy(appChanges = listOf("../app")) to "profiles.appChanges",
        )) {
            val error = failsWith(BackupError.InvalidPayload) { encode(minimal.copy(profiles = listOf(invalid))) }
            assertEquals(field, error.field)
        }
        val unchecked = minimal.copy(profiles = listOf(profile.copy(yaml = "invalid yaml: [")))
        assertEquals(unchecked, decode(encode(unchecked)))
    }

    private suspend fun encode(payload: BackupPayload): ByteArray = ByteArrayOutputStream().let { output ->
        BackupCodec.write(output, password, payload)
        output.toByteArray()
    }

    private suspend fun decode(bytes: ByteArray) = BackupCodec.read(bytes.inputStream(), password)

    private suspend fun readJson(text: String) = decode(seal(gzip { it.write(text.toByteArray()) }))

    private suspend fun readHeaderOnly(header: ByteArray) {
        val input = object : ByteArrayInputStream(header) {
            override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
                check(pos < count) { "Unexpected read of ciphertext" }
                return super.read(bytes, offset, length)
            }
        }
        BackupCodec.read(input, password)
    }

    private fun header(): ByteArray = ByteBuffer.allocate(40)
        .put("DKB1".toByteArray()).putInt(0x01010100).putInt(BackupCodec.WRITE_ITERATIONS)
        .put(ByteArray(28) { it.toByte() }).array()

    private fun seal(compressed: ByteArray): ByteArray {
        val header = header()
        return header + testCipher(Cipher.ENCRYPT_MODE, header).doFinal(compressed)
    }

    private fun testCipher(mode: Int, header: ByteArray): Cipher {
        val iterations = ByteBuffer.wrap(header).getInt(8)
        val spec = PBEKeySpec(password, header.copyOfRange(12, 28), iterations, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, header.copyOfRange(28, 40)))
            updateAAD(header)
        }
    }

    private fun gzip(write: (GZIPOutputStream) -> Unit): ByteArray = ByteArrayOutputStream().let { output ->
        GZIPOutputStream(output).use(write)
        output.toByteArray()
    }

    private inline fun failsWith(error: BackupError, block: () -> Unit): BackupException =
        assertFailsWith<BackupException>(block = block).also { assertEquals(error, it.error) }

    private companion object {
        const val MINIMAL_JSON = """{"schemaVersion":1,"createdAt":123,"profiles":[]}"""
    }
}
