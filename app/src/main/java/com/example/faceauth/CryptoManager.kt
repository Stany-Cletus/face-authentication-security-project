package com.example.faceauth

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoManager {
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"

    private fun getCipher(mode: Int, keyString: String): Cipher {
        // Ensure key is 32 bytes for AES-256
        val keyBytes = keyString.padEnd(32, '0').take(32).toByteArray()
        val ivBytes = keyString.padEnd(16, '0').take(16).toByteArray()
        val key = SecretKeySpec(keyBytes, "AES")
        val iv = IvParameterSpec(ivBytes)
        return Cipher.getInstance(ALGORITHM).apply {
            init(mode, key, iv)
        }
    }

    fun encrypt(file: File, key: String) {
        val cipher = getCipher(Cipher.ENCRYPT_MODE, key)
        val encryptedFile = File(file.absolutePath + ".enc")
        FileInputStream(file).use { input ->
            CipherOutputStream(FileOutputStream(encryptedFile), cipher).use { output ->
                input.copyTo(output)
            }
        }
        file.delete()
    }

    fun decrypt(file: File, key: String) {
        val cipher = getCipher(Cipher.DECRYPT_MODE, key)
        val decryptedFile = File(file.absolutePath.removeSuffix(".enc"))
        FileInputStream(file).use { input ->
            CipherInputStream(input, cipher).use { output ->
                FileOutputStream(decryptedFile).use { finalOut ->
                    output.copyTo(finalOut)
                }
            }
        }
        file.delete()
    }
}