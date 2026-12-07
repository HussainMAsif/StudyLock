package com.studylock.app.data

import org.junit.Assert.*
import org.junit.Test

class BackupCryptoTest {
    @Test fun encryptedBackupRoundTrips() {
        val plaintext = "study records and debt".toByteArray()
        val encrypted = BackupCrypto.encrypt(plaintext, "long-safe-pass".toCharArray())
        assertFalse(plaintext.contentEquals(encrypted))
        assertArrayEquals(plaintext, BackupCrypto.decrypt(encrypted, "long-safe-pass".toCharArray()))
    }

    @Test fun wrongPasswordIsRejected() {
        val encrypted = BackupCrypto.encrypt(byteArrayOf(1, 2, 3), "correct-horse".toCharArray())
        try { BackupCrypto.decrypt(encrypted, "incorrect-pass".toCharArray()); fail("Expected authentication failure") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun modifiedCiphertextIsRejected() {
        val encrypted = BackupCrypto.encrypt(byteArrayOf(1, 2, 3), "correct-horse".toCharArray())
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        try { BackupCrypto.decrypt(encrypted, "correct-horse".toCharArray()); fail("Expected authentication failure") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun malformedAndUnsupportedFilesAreRejected() {
        try { BackupCrypto.decrypt(byteArrayOf(1, 2, 3), "correct-horse".toCharArray()); fail("Expected malformed file failure") }
        catch (_: IllegalArgumentException) { }
        val encrypted = BackupCrypto.encrypt(byteArrayOf(9), "correct-horse".toCharArray())
        encrypted[4] = 99
        try { BackupCrypto.decrypt(encrypted, "correct-horse".toCharArray()); fail("Expected version failure") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun shortPasswordRejected() {
        try { BackupCrypto.encrypt(byteArrayOf(0), "short".toCharArray()); fail("Expected password validation") }
        catch (_: IllegalArgumentException) { }
    }
}
