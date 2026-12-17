package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class SaltedHash(
    val hashBase64: String,
    val saltBase64: String
)

object CryptoSecurityHelper {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()
    private val recoveryAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun hashSecret(secret: String): SaltedHash {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return SaltedHash(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifySecret(candidate: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        if (candidate.isEmpty() || storedHashBase64.isBlank() || storedSaltBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val candidateHash = pbkdf2(candidate.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            MessageDigest.isEqual(candidateHash, expectedHash)
        }.getOrDefault(false)
    }

    fun generateRecoveryKey(): String {
        fun chunk(length: Int): String = buildString(length) {
            repeat(length) {
                append(recoveryAlphabet[secureRandom.nextInt(recoveryAlphabet.length)])
            }
        }
        return "MLD-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    fun normalizeRecoveryInput(input: String): String {
        return input.trim().lowercase().replace(Regex("\\s+"), " ")
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    data class EncryptedPayload(
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String
    )

    fun encryptAesGcm(plainBytes: ByteArray, password: String): EncryptedPayload {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val keyBytes = pbkdf2(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainBytes)
        return EncryptedPayload(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
    }

    fun decryptAesGcm(
        saltBase64: String,
        ivBase64: String,
        ciphertextBase64: String,
        password: String
    ): ByteArray {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val keyBytes = pbkdf2(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int, keyLengthBits: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyLengthBits)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
