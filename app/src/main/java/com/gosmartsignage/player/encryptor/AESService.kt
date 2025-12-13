package com.gosmartsignage.player.encryptor

import android.util.Base64
import java.nio.charset.Charset
import java.security.InvalidKeyException
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class AESService {
    val IV_LENGTH = 16
    fun generateIV(): ByteArray {
        val iv = ByteArray(IV_LENGTH)
        val prng = SecureRandom()
        prng.nextBytes(iv)
        return iv
    }

    @Throws(Exception::class)
    fun encrypt(
        strSecretKey: String, text: String, iv: ByteArray?
    ): ByteArray {
        val encodedKey = strSecretKey.toByteArray()
        val secretKey: SecretKey = SecretKeySpec(encodedKey, 0, encodedKey.size, "AES")
        val aesCipherForEncryption = Cipher.getInstance("AES/CTR/NoPadding")
        aesCipherForEncryption.init(
            Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(iv)
        )
        val byteDataToEncrypt = text.toByteArray(charset("UTF-8"))
        return aesCipherForEncryption.doFinal(byteDataToEncrypt)
    }

    fun decrypt(key: String, str: String?): String? {
        try {
            val allEncryptByte = Base64.decode(str, Base64.NO_WRAP)
            val iv = ByteArray(16)
            System.arraycopy(allEncryptByte, 0, iv, 0, iv.size)

            val dataByte = ByteArray(allEncryptByte.size - 16)
            System.arraycopy(allEncryptByte, iv.size, dataByte, 0, dataByte.size)

            val encodedKey = Base64.decode(key, Base64.NO_WRAP)
            val secretKey: SecretKey = SecretKeySpec(encodedKey, 0, encodedKey.size, "AES")

            val aesCipherForDecryption = Cipher.getInstance("AES/CBC/PKCS5Padding")
            aesCipherForDecryption.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))

            val byteCipherText = aesCipherForDecryption.doFinal(dataByte)

            return String(byteCipherText)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    @Throws(Exception::class)
    fun encryptByte(
        strSecretKey: String, byteDataToEncrypt: String, iv: ByteArray?
    ): ByteArray {
        val encodedKey = strSecretKey.toByteArray()
        val secretKey: SecretKey = SecretKeySpec(encodedKey, 0, encodedKey.size, "AES")
        val aesCipherForEncryption = Cipher.getInstance("AES/CTR/NoPadding")
        aesCipherForEncryption.init(
            Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(iv)
        )
        return aesCipherForEncryption.doFinal(byteDataToEncrypt.toByteArray(charset("UTF-8")))
    }

    @Throws(Exception::class)
    fun encryptByte(
        strSecretKey: String, byteDataToEncrypt: ByteArray?, iv: ByteArray?
    ): ByteArray {
        val encodedKey = strSecretKey.toByteArray()
        val secretKey: SecretKey = SecretKeySpec(encodedKey, 0, encodedKey.size, "AES")
        val aesCipherForEncryption = Cipher.getInstance("AES/CTR/NoPadding")
        aesCipherForEncryption.init(
            Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(iv)
        )
        return aesCipherForEncryption.doFinal(byteDataToEncrypt)
    }

    @Throws(Exception::class)
    fun decrypt(
        strSecretKey: String, textByte: ByteArray?, iv: ByteArray?
    ): String {
        val encodedKey = strSecretKey.toByteArray()
        val secretKey: SecretKey = SecretKeySpec(encodedKey, 0, encodedKey.size, "AES")
        val aesCipherForDecryption = Cipher.getInstance("AES/CTR/NoPadding")
        aesCipherForDecryption.init(
            Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv)
        )
        val byteCipherText = aesCipherForDecryption.doFinal(textByte)
        return String(byteCipherText)
    }

    @Throws(NoSuchAlgorithmException::class, InvalidKeyException::class)
    fun createMac(bData: ByteArray?, keybyte: ByteArray?): ByteArray {
        val mac = Mac.getInstance(ALGORITHM)
        val key: SecretKey = SecretKeySpec(keybyte, ALGORITHM)
        mac.init(key)
        mac.update(bData)
        return mac.doFinal()
    }

    @Throws(Exception::class)
    fun encryptUrlData(plainText: String, key: String): ByteArray {
        val clean = plainText.toByteArray()

        // Generating IV.
        val ivSize = 16
        val iv = ByteArray(ivSize)
        val random = SecureRandom()
        random.nextBytes(iv)
        val ivParameterSpec = IvParameterSpec(iv)

        // Hashing key.
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(key.toByteArray(charset("UTF-8")))
        val keyBytes = ByteArray(16)
        System.arraycopy(digest.digest(), 0, keyBytes, 0, keyBytes.size)
        val secretKeySpec = SecretKeySpec(keyBytes, "AES")

        // Encrypt.
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec)
        val encrypted = cipher.doFinal(clean)

        // Combine IV and encrypted part.
        val encryptedIVAndText = ByteArray(ivSize + encrypted.size)
        System.arraycopy(iv, 0, encryptedIVAndText, 0, ivSize)
        System.arraycopy(encrypted, 0, encryptedIVAndText, ivSize, encrypted.size)
        return encryptedIVAndText
    }

    @Throws(Exception::class)
    fun decryptUrlData(encryptedIvTextBytes: ByteArray, key: String): String {
        val ivSize = 16
        val keySize = 16

        // Extract IV.
        val iv = ByteArray(ivSize)
        System.arraycopy(encryptedIvTextBytes, 0, iv, 0, iv.size)
        val ivParameterSpec = IvParameterSpec(iv)

        // Extract encrypted part.
        val encryptedSize = encryptedIvTextBytes.size - ivSize
        val encryptedBytes = ByteArray(encryptedSize)
        System.arraycopy(encryptedIvTextBytes, ivSize, encryptedBytes, 0, encryptedSize)

        // Hash key.
        val keyBytes = ByteArray(keySize)
        val md = MessageDigest.getInstance("SHA-256")
        md.update(key.toByteArray(charset("UTF-8")))
        System.arraycopy(md.digest(), 0, keyBytes, 0, keyBytes.size)
        val secretKeySpec = SecretKeySpec(keyBytes, "AES")

        // Decrypt.
        val cipherDecrypt = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipherDecrypt.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec)
        val decrypted = cipherDecrypt.doFinal(encryptedBytes)
        return String(decrypted)
    }

    companion object {
        var instance: AESService? = null
            get() {
                if (field == null) field = AESService()
                return field
            }
            private set
        private const val ALGORITHM = "HmacSHA256"
    }
}