package com.github.kr328.clash.service.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.encodeToStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal enum class BackupError {
    PasswordRequired,
    InvalidHeader,
    UnsupportedVersion,
    AuthenticationFailed,
    FileTooLarge,
    PayloadTooLarge,
    InvalidPayload,
}

internal class BackupException(val error: BackupError, val field: String? = null) : IOException(
    if (field == null) error.name else "${error.name} ($field)",
)

// D-655 amendment (D-661 item 5): 16 MiB of JSON holds the largest realistic set, and gzip shrinks YAML
// well below this file cap. Both bound the memory a restore check takes in the VPN process.
const val MAX_BACKUP_FILE_BYTES = 8 * 1024 * 1024

/**
 * DKB1 header (40 bytes): magic, KDF ID, cipher ID, compression ID, reserved byte,
 * big-endian iteration count, 16-byte salt, 12-byte nonce. The body is a GZIP JSON v1
 * payload sealed with AES-256-GCM. The 16-byte tag ends the file.
 *
 * Callers own the streams and password array. Calls run on the I/O dispatcher.
 */
@OptIn(ExperimentalSerializationApi::class)
internal object BackupCodec {
    const val WRITE_ITERATIONS = 600_000
    // Q-156: every file ever written uses the write count, so nothing weaker is accepted.
    const val MIN_ITERATIONS = WRITE_ITERATIONS
    const val MAX_ITERATIONS = 2_000_000
    const val MAX_FILE_BYTES = MAX_BACKUP_FILE_BYTES
    const val MAX_JSON_BYTES = 16 * 1024 * 1024

    private const val HEADER_BYTES = 40
    private const val TAG_BYTES = 16
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val ALGORITHMS = 0x01010100

    private val MAGIC = "DKB1".toByteArray(Charsets.US_ASCII)
    private val random = SecureRandom()
    // D-655 amendment «Unknown keys»: an optional new field keeps schema 1, so an older app skips it.
    // Unknown enum values still fail: they would change meaning, which bumps the schema.
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    suspend fun write(output: OutputStream, password: CharArray, payload: BackupPayload) = withContext(Dispatchers.IO) {
        checkPassword(password)
        payload.validate()

        val compressed = CipherBuffer()
        try {
            val capped = LimitedOutput(compressed, MAX_FILE_BYTES - HEADER_BYTES - TAG_BYTES, BackupError.FileTooLarge)
            GZIPOutputStream(capped).use { gzip ->
                json.encodeToStream(payload, LimitedOutput(gzip, MAX_JSON_BYTES, BackupError.PayloadTooLarge))
            }

            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
            val header = ByteBuffer.allocate(HEADER_BYTES)
                .put(MAGIC).putInt(ALGORITHMS).putInt(WRITE_ITERATIONS).put(salt).put(nonce).array()
            val cipher = cipher(Cipher.ENCRYPT_MODE, password, Header(WRITE_ITERATIONS, salt, nonce), header)
            val ciphertext = compressed.finish(cipher)
            output.write(header)
            output.write(ciphertext)
        } finally {
            compressed.clear()
        }
    }

    suspend fun read(input: InputStream, password: CharArray): BackupPayload = withContext(Dispatchers.IO) {
        checkPassword(password)

        val headerBytes = ByteArray(HEADER_BYTES)
        try {
            DataInputStream(input).readFully(headerBytes)
        } catch (_: EOFException) {
            throw BackupException(BackupError.InvalidHeader)
        }
        val header = parseHeader(headerBytes)

        val ciphertext = CipherBuffer()
        LimitedInput(input, MAX_FILE_BYTES - HEADER_BYTES, BackupError.FileTooLarge).copyTo(ciphertext)
        if (ciphertext.size() <= TAG_BYTES) throw BackupException(BackupError.AuthenticationFailed)
        val cipher = cipher(Cipher.DECRYPT_MODE, password, header, headerBytes)
        val compressed = try {
            ciphertext.finish(cipher)
        } catch (_: BadPaddingException) {
            throw BackupException(BackupError.AuthenticationFailed)
        }

        // Decrypt in one authenticated operation: a provider may expose plaintext from update().
        try {
            GZIPInputStream(compressed.inputStream()).use { gzip ->
                val capped = LimitedInput(gzip, MAX_JSON_BYTES, BackupError.PayloadTooLarge)
                // The stream JSON decoder replaces malformed UTF-8, which could change saved YAML.
                val text = InputStreamReader(capped, Charsets.UTF_8.newDecoder()).readText()
                val root = json.parseToJsonElement(text) as? JsonObject
                    ?: throw BackupException(BackupError.InvalidPayload)
                // A newer schema may change a field's type, so its version is checked before the full decode.
                val version = (root["schemaVersion"] as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull
                if (version == null || version < 1) throw BackupException(BackupError.InvalidPayload)
                if (version > 1) throw BackupException(BackupError.UnsupportedVersion)
                json.decodeFromJsonElement<BackupPayload>(root)
                    .also { it.validate() }
            }
        } catch (_: SerializationException) {
            // JSON parser diagnostics can include YAML, subscription links and keys.
            throw BackupException(BackupError.InvalidPayload)
        } catch (_: ZipException) {
            throw BackupException(BackupError.InvalidPayload)
        } catch (_: EOFException) {
            throw BackupException(BackupError.InvalidPayload)
        } catch (_: CharacterCodingException) {
            throw BackupException(BackupError.InvalidPayload)
        } finally {
            compressed.fill(0)
        }
    }

    private data class Header(val iterations: Int, val salt: ByteArray, val nonce: ByteArray)

    private fun parseHeader(bytes: ByteArray): Header {
        if (!MAGIC.indices.all { bytes[it] == MAGIC[it] }) {
            val reason = if (MAGIC.indices.take(3).all { bytes[it] == MAGIC[it] }) BackupError.UnsupportedVersion
            else BackupError.InvalidHeader
            throw BackupException(reason)
        }
        val data = ByteBuffer.wrap(bytes, MAGIC.size, HEADER_BYTES - MAGIC.size)
        if (data.int != ALGORITHMS) throw BackupException(BackupError.InvalidHeader)
        val iterations = data.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) throw BackupException(BackupError.InvalidHeader)
        val salt = ByteArray(SALT_BYTES).also { data.get(it) }
        val nonce = ByteArray(NONCE_BYTES).also { data.get(it) }
        return Header(iterations, salt, nonce)
    }

    private fun checkPassword(password: CharArray) {
        if (password.isEmpty()) throw BackupException(BackupError.PasswordRequired)
    }

    private fun cipher(mode: Int, password: CharArray, header: Header, headerBytes: ByteArray): Cipher {
        val spec = PBEKeySpec(password, header.salt, header.iterations, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        try {
            return Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BYTES * Byte.SIZE_BITS, header.nonce))
                updateAAD(headerBytes)
            }
        } finally {
            key.fill(0)
        }
    }
}

private class CipherBuffer : ByteArrayOutputStream() {
    fun finish(cipher: Cipher): ByteArray = cipher.doFinal(buf, 0, count)

    fun clear() = buf.fill(0)
}

private class LimitedInput(
    private val source: InputStream,
    private var remaining: Int,
    private val error: BackupError,
) : InputStream() {
    override fun read(): Int {
        val value = source.read()
        if (value != -1) consume(1)
        return value
    }

    override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
        // Read at most one byte past the limit to distinguish EOF at the limit from excess data.
        val count = source.read(bytes, offset, minOf(length, remaining + 1))
        if (count > 0) consume(count)
        return count
    }

    private fun consume(count: Int) {
        if (count > remaining) throw BackupException(error)
        remaining -= count
    }
}

private class LimitedOutput(
    private val target: OutputStream,
    private var remaining: Int,
    private val error: BackupError,
) : OutputStream() {
    override fun write(value: Int) {
        consume(1)
        target.write(value)
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        consume(length)
        target.write(bytes, offset, length)
    }

    private fun consume(count: Int) {
        if (count > remaining) throw BackupException(error)
        remaining -= count
    }
}
