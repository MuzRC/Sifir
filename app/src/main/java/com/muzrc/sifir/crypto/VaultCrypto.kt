package com.muzrc.sifir.crypto

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
    val iv: ByteArray,
    val ciphertext: ByteArray
)

object VaultCrypto {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val DEK_BYTES = 32
    private const val PBKDF2_ITERATIONS = 210_000

    private const val KEYSTORE_ALIAS_STRONG = "sifir_biometric_strong_key"
    private const val KEYSTORE_ALIAS_FAST = "sifir_biometric_fast_key"
    private const val KEYSTORE_ALIAS_AUTOBACKUP = "sifir_autobackup_keystore_key"

    private val secureRandom = SecureRandom()

    fun generateDek(): ByteArray {
        val dek = ByteArray(DEK_BYTES)
        secureRandom.nextBytes(dek)
        return dek
    }

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return salt
    }

    fun deriveKek(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, PBKDF2_ITERATIONS, 256)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun encryptAesGcm(keyBytes: ByteArray, plaintext: ByteArray): EncryptedPayload {
        val iv = ByteArray(IV_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(AES_GCM)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedPayload(iv = iv, ciphertext = ciphertext)
    }

    fun decryptAesGcm(keyBytes: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun wipe(bytes: ByteArray?) {
        if (bytes != null) {
            Arrays.fill(bytes, 0.toByte())
        }
    }

    // --- Android Keystore (Mod Kebal Class 3 Strong dengan CryptoObject) ---

    fun getOrCreateStrongKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEYSTORE_ALIAS_STRONG, null) as? SecretKey
        if (existing != null) return existing
        return createStrongKey()
    }

    fun recreateStrongKey(): SecretKey {
        deleteKeystoreAlias(KEYSTORE_ALIAS_STRONG)
        return createStrongKey()
    }

    private fun createStrongKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS_STRONG,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    fun initStrongEncryptCipher(): Cipher {
        val key = getOrCreateStrongKey()
        return try {
            Cipher.getInstance(AES_GCM).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            val freshKey = recreateStrongKey()
            Cipher.getInstance(AES_GCM).apply {
                init(Cipher.ENCRYPT_MODE, freshKey)
            }
        }
    }

    fun initStrongDecryptCipher(iv: ByteArray): Cipher? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val key = ks.getKey(KEYSTORE_ALIAS_STRONG, null) as? SecretKey ?: return null
            Cipher.getInstance(AES_GCM).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            deleteKeystoreAlias(KEYSTORE_ALIAS_STRONG)
            null
        } catch (_: Exception) {
            null
        }
    }

    // --- Android Keystore (Mod Pantas untuk Cap Jari + Face 2D Class 2) ---

    private fun getOrCreateSimpleKey(alias: String): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encryptWithFastKeystore(plaintext: ByteArray): EncryptedPayload {
        val key = getOrCreateSimpleKey(KEYSTORE_ALIAS_FAST)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedPayload(iv = cipher.iv, ciphertext = ciphertext)
    }

    fun decryptWithFastKeystore(iv: ByteArray, ciphertext: ByteArray): ByteArray? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val key = ks.getKey(KEYSTORE_ALIAS_FAST, null) as? SecretKey ?: return null
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            null
        }
    }

    // --- Android Keystore (Kunci Auto-Backup Senyap) ---

    fun encryptWithAutoBackupKeystore(plaintext: ByteArray): EncryptedPayload {
        val key = getOrCreateSimpleKey(KEYSTORE_ALIAS_AUTOBACKUP)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedPayload(iv = cipher.iv, ciphertext = ciphertext)
    }

    fun decryptWithAutoBackupKeystore(iv: ByteArray, ciphertext: ByteArray): ByteArray? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val key = ks.getKey(KEYSTORE_ALIAS_AUTOBACKUP, null) as? SecretKey ?: return null
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            null
        }
    }

    fun clearAutoBackupKeystoreKey() {
        deleteKeystoreAlias(KEYSTORE_ALIAS_AUTOBACKUP)
    }

    fun clearAllKeystoreKeys() {
        deleteKeystoreAlias(KEYSTORE_ALIAS_STRONG)
        deleteKeystoreAlias(KEYSTORE_ALIAS_FAST)
        deleteKeystoreAlias(KEYSTORE_ALIAS_AUTOBACKUP)
    }

    private fun deleteKeystoreAlias(alias: String) {
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
            }
        } catch (_: Exception) {
        }
    }
}
