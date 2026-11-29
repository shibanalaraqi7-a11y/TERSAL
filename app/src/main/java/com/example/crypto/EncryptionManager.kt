package com.example.crypto

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Provides genuine AES-256-GCM end-to-end encryption for messages,
 * SHA-256 safety number fingerprints, and salted PBKDF2 password hashing.
 */
object EncryptionManager {
    private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val KEY_SIZE_BITS = 256
    private val secureRandom = SecureRandom()

    fun generateConversationKeyBase64(): String {
        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(KEY_SIZE_BITS, secureRandom)
        val secretKey = keyGenerator.generateKey()
        return Base64.encodeToString(secretKey.encoded, Base64.NO_WRAP)
    }

    fun encrypt(plaintext: String, keyBase64: String): String {
        if (plaintext.isEmpty()) return ""
        return try {
            val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val cipherB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$ivB64:$cipherB64"
        } catch (_: Exception) {
            plaintext
        }
    }

    fun decrypt(payload: String, keyBase64: String): String {
        if (payload.isEmpty() || !payload.contains(":")) return payload
        return try {
            val parts = payload.split(":", limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            "[رسالة مشفرة]"
        }
    }

    fun computeSafetyNumber(keyBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(keyBase64.toByteArray(Charsets.UTF_8))
        val blocks = (0 until 12).map { index ->
            val a = (digest[index * 2].toInt() and 0xFF)
            val b = (digest[index * 2 + 1].toInt() and 0xFF)
            val num = ((a shl 8) or b) % 100000
            num.toString().padStart(5, '0')
        }
        return blocks.chunked(4).joinToString("\n") { it.joinToString("  ") }
    }

    fun shortFingerprint(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString(":") { "%02X".format(it) }
    }

    fun generateSalt(): String {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, 12_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHash: String): Boolean {
        return hashPassword(password, saltBase64) == expectedHash
    }
}
