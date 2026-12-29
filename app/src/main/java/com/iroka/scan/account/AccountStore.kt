package com.iroka.scan.account

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

data class AccountProfile(
    val displayName: String,
    val email: String,
    val createdAt: Long,
)

class AccountStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "iroka_scan_account_v1",
        Context.MODE_PRIVATE,
    )

    fun currentProfile(): AccountProfile? = runCatching {
        val record = readRecord()
        if (!record.optBoolean("sessionActive", false)) return null
        record.toProfile()
    }.getOrNull()

    fun hasAccount(): Boolean = runCatching { readRecord().has("verifier") }.getOrDefault(false)

    fun register(displayName: String, email: String, password: CharArray): Result<AccountProfile> =
        runCatching {
            val name = displayName.trim()
            val normalizedEmail = email.trim().lowercase()
            require(name.length in 2..80) { "Enter a name between 2 and 80 characters." }
            require(normalizedEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
                "Enter a valid email address."
            }
            require(password.size >= 8) { "Use a passphrase with at least 8 characters." }
            require(!hasAccount()) { "A local account already exists on this device." }

            val salt = ByteArray(16).also(SecureRandom()::nextBytes)
            val verifier = derive(password, salt)
            val record = JSONObject()
                .put("displayName", name)
                .put("email", normalizedEmail)
                .put("createdAt", System.currentTimeMillis())
                .put("salt", encode(salt))
                .put("verifier", encode(verifier))
                .put("sessionActive", true)
            writeRecord(record)
            record.toProfile()
        }.also { password.fill('\u0000') }

    fun login(email: String, password: CharArray): Result<AccountProfile> = runCatching {
        val record = readRecord()
        require(email.trim().equals(record.getString("email"), ignoreCase = true)) {
            "Email or passphrase is incorrect."
        }
        val salt = decode(record.getString("salt"))
        val expected = decode(record.getString("verifier"))
        val actual = derive(password, salt)
        require(java.security.MessageDigest.isEqual(expected, actual)) {
            "Email or passphrase is incorrect."
        }
        record.put("sessionActive", true)
        writeRecord(record)
        record.toProfile()
    }.also { password.fill('\u0000') }

    fun updateProfile(displayName: String, email: String): Result<AccountProfile> = runCatching {
        val record = readRecord()
        require(record.optBoolean("sessionActive", false)) { "Sign in to edit your profile." }
        val name = displayName.trim()
        val normalizedEmail = email.trim().lowercase()
        require(name.length in 2..80) { "Enter a name between 2 and 80 characters." }
        require(normalizedEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Enter a valid email address."
        }
        record.put("displayName", name).put("email", normalizedEmail)
        writeRecord(record)
        record.toProfile()
    }

    fun changePassword(currentPassword: CharArray, newPassword: CharArray): Result<Unit> =
        runCatching {
            val record = readRecord()
            require(record.optBoolean("sessionActive", false)) { "Sign in to change your passphrase." }
            require(newPassword.size >= 8) { "Use a passphrase with at least 8 characters." }
            val salt = decode(record.getString("salt"))
            val actual = derive(currentPassword, salt)
            require(java.security.MessageDigest.isEqual(actual, decode(record.getString("verifier")))) {
                "Current passphrase is incorrect."
            }
            val newSalt = ByteArray(16).also(SecureRandom()::nextBytes)
            record.put("salt", encode(newSalt))
                .put("verifier", encode(derive(newPassword, newSalt)))
            writeRecord(record)
        }.also {
            currentPassword.fill('\u0000')
            newPassword.fill('\u0000')
        }

    fun logout(): Result<Unit> = runCatching {
        val record = readRecord()
        record.put("sessionActive", false)
        writeRecord(record)
    }

    private fun readRecord(): JSONObject {
        val packed = preferences.getString(RECORD_KEY, null)
            ?: error("No local account is registered on this device.")
        val bytes = decode(packed)
        val ivLength = bytes.first().toInt()
        require(ivLength in 12..16) { "Stored account data is invalid." }
        val iv = bytes.copyOfRange(1, 1 + ivLength)
        val encrypted = bytes.copyOfRange(1 + ivLength, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return JSONObject(String(cipher.doFinal(encrypted), Charsets.UTF_8))
    }

    private fun writeRecord(record: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(record.toString().toByteArray(Charsets.UTF_8))
        val packed = byteArrayOf(iv.size.toByte()) + iv + encrypted
        check(preferences.edit().putString(RECORD_KEY, encode(packed)).commit()) {
            "Could not save the local account."
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun derive(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun JSONObject.toProfile() = AccountProfile(
        displayName = getString("displayName"),
        email = getString("email"),
        createdAt = getLong("createdAt"),
    )

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)

    private companion object {
        const val RECORD_KEY = "encrypted_account_record"
        const val KEY_ALIAS = "iroka_scan_local_account_key_v1"
        const val PBKDF2_ITERATIONS = 120_000
    }
}
