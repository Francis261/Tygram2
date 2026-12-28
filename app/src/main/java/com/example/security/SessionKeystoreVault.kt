package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts serialized gotd/td MTProto session blobs at rest using an AES-256-GCM key
 * protected by the hardware-backed Android Keystore where available.
 * Never logs session bytes, keys, or IVs.
 */
class SessionKeystoreVault(context: Context) {
    private val keyAlias = "tygram_mtproto_session_key_v1"
    private val keyStoreType = "AndroidKeyStore"
    private val transformation = "AES/GCM/NoPadding"
    private val gcmTagLengthBits = 128
    private val ivLengthBytes = 12

    private val sessionFile = File(context.noBackupFilesDir, "mtproto/session.enc")

    fun hasEncryptedSession(): Boolean = sessionFile.exists() && sessionFile.length() > ivLengthBytes

    fun sessionDirectoryPath(): String = sessionFile.parentFile?.absolutePath.orEmpty()

    fun isKeystoreReady(): Boolean = runCatching {
        getOrCreateKey()
        true
    }.getOrDefault(false)

    fun saveSessionBytes(plainBytes: ByteArray): Result<Unit> = runCatching {
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)

        sessionFile.parentFile?.mkdirs()
        val tmp = File(sessionFile.parentFile, "session.enc.tmp")
        tmp.outputStream().use { out ->
            out.write(iv)
            out.write(ciphertext)
        }
        if (!tmp.renameTo(sessionFile)) {
            sessionFile.delete()
            check(tmp.renameTo(sessionFile)) { "Failed to persist encrypted session blob" }
        }
    }

    fun loadSessionBytes(): Result<ByteArray?> = runCatching {
        if (!sessionFile.exists()) return@runCatching null
        val blob = sessionFile.readBytes()
        if (blob.size <= ivLengthBytes) return@runCatching null

        val iv = blob.copyOfRange(0, ivLengthBytes)
        val ciphertext = blob.copyOfRange(ivLengthBytes, blob.size)
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(gcmTagLengthBits, iv))
        cipher.doFinal(ciphertext)
    }

    fun wipeSession() {
        if (sessionFile.exists()) {
            sessionFile.delete()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(keyStoreType).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreType)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
