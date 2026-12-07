package com.studylock.app.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Password-based AES-256-GCM container for user-exported backups. */
object BackupCrypto {
    private val MAGIC = byteArrayOf(0x53, 0x4c, 0x42, 0x4b) // SLBK
    private const val VERSION: Byte = 1
    private const val SALT_SIZE = 16
    private const val NONCE_SIZE = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256

    fun encrypt(plainText: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8) { "Backup password must contain at least 8 characters." }
        val salt = ByteArray(SALT_SIZE).also(SecureRandom()::nextBytes)
        val nonce = ByteArray(NONCE_SIZE).also(SecureRandom()::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(MAGIC + byteArrayOf(VERSION))
        val encrypted = cipher.doFinal(plainText)
        return ByteBuffer.allocate(MAGIC.size + 1 + salt.size + nonce.size + encrypted.size)
            .put(MAGIC).put(VERSION).put(salt).put(nonce).put(encrypted).array()
    }

    fun decrypt(container: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8) { "Enter the backup password (at least 8 characters)." }
        val headerSize = MAGIC.size + 1 + SALT_SIZE + NONCE_SIZE
        require(container.size >= headerSize + 16) { "This file is not a valid StudyLock backup." }
        val buffer = ByteBuffer.wrap(container)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        require(magic.contentEquals(MAGIC)) { "This file is not a StudyLock backup." }
        val version = buffer.get()
        require(version == VERSION) { "This backup format is newer than this version of StudyLock." }
        val salt = ByteArray(SALT_SIZE).also(buffer::get)
        val nonce = ByteArray(NONCE_SIZE).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(MAGIC + byteArrayOf(VERSION))
        return try { cipher.doFinal(encrypted) } catch (e: AEADBadTagException) {
            throw IllegalArgumentException("Wrong password or damaged backup file.", e)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        } finally { spec.clearPassword() }
    }
}
