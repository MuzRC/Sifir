package com.muzrc.sifir.data

import android.content.Context
import com.muzrc.sifir.crypto.VaultCrypto
import com.muzrc.sifir.model.VaultItem
import javax.crypto.Cipher

sealed class UnlockResult {
    data object Success : UnlockResult()
    data object WrongSecret : UnlockResult()
    data class LockedOut(val remainingSeconds: Long) : UnlockResult()
    data object BiometricInvalidated : UnlockResult()
}

class VaultSessionManager(context: Context) {

    val prefs = VaultPreferences(context)
    private val db = VaultDatabaseHelper(context)

    private var activeDek: ByteArray? = null
    private var cachedItems: MutableList<VaultItem> = mutableListOf()

    val isSetupComplete: Boolean
        get() = prefs.isSetupComplete

    val isUnlocked: Boolean
        get() = activeDek != null

    fun getItems(): List<VaultItem> = cachedItems.toList()

    fun getRemainingLockoutSeconds(): Long {
        val now = System.currentTimeMillis()
        val until = prefs.lockoutUntilMillis
        return if (until > now) ((until - now) + 999L) / 1000L else 0L
    }

    fun setupMaster(masterSecret: String): Boolean {
        if (masterSecret.length < 6) return false
        val dek = VaultCrypto.generateDek()
        val salt = VaultCrypto.generateSalt()
        val kek = VaultCrypto.deriveKek(masterSecret.toCharArray(), salt)
        return try {
            val wrapped = VaultCrypto.encryptAesGcm(kek, dek)
            prefs.saveMasterWrappedDek(salt, wrapped.iv, wrapped.ciphertext)
            prefs.failedAttempts = 0
            prefs.lockoutUntilMillis = 0L
            setActiveSession(dek)
            true
        } finally {
            VaultCrypto.wipe(kek)
        }
    }

    fun unlockWithMaster(masterSecret: String): UnlockResult {
        val remaining = getRemainingLockoutSeconds()
        if (remaining > 0) return UnlockResult.LockedOut(remaining)

        val salt = prefs.getMasterSalt() ?: return UnlockResult.WrongSecret
        val iv = prefs.getMasterIv() ?: return UnlockResult.WrongSecret
        val wrappedDek = prefs.getMasterWrappedDek() ?: return UnlockResult.WrongSecret

        val kek = VaultCrypto.deriveKek(masterSecret.toCharArray(), salt)
        return try {
            val dek = VaultCrypto.decryptAesGcm(kek, iv, wrappedDek)
            prefs.failedAttempts = 0
            prefs.lockoutUntilMillis = 0L
            setActiveSession(dek)
            UnlockResult.Success
        } catch (_: Exception) {
            recordFailedAttempt()
        } finally {
            VaultCrypto.wipe(kek)
        }
    }

    fun hasStrongBioKey(): Boolean =
        prefs.getStrongBioIv() != null && prefs.getStrongBioDek() != null

    fun hasFastBioKey(): Boolean =
        prefs.getFastBioIv() != null && prefs.getFastBioDek() != null

    fun prepareStrongDecryptCipher(): Cipher? {
        val iv = prefs.getStrongBioIv() ?: return null
        return VaultCrypto.initStrongDecryptCipher(iv)
    }

    fun unlockWithStrongCipher(cipher: Cipher): UnlockResult {
        val wrapped = prefs.getStrongBioDek() ?: return UnlockResult.BiometricInvalidated
        return try {
            val dek = cipher.doFinal(wrapped)
            prefs.failedAttempts = 0
            prefs.lockoutUntilMillis = 0L
            setActiveSession(dek)
            UnlockResult.Success
        } catch (_: Exception) {
            UnlockResult.BiometricInvalidated
        }
    }

    fun unlockWithFastBiometric(): UnlockResult {
        val iv = prefs.getFastBioIv() ?: return UnlockResult.BiometricInvalidated
        val wrapped = prefs.getFastBioDek() ?: return UnlockResult.BiometricInvalidated
        val dek = VaultCrypto.decryptWithFastKeystore(iv, wrapped)
            ?: return UnlockResult.BiometricInvalidated
        prefs.failedAttempts = 0
        prefs.lockoutUntilMillis = 0L
        setActiveSession(dek)
        return UnlockResult.Success
    }

    fun saveStrongBiometricWithCipher(cipher: Cipher): Boolean {
        val dek = activeDek ?: return false
        return try {
            val wrapped = cipher.doFinal(dek)
            prefs.saveStrongBioDek(cipher.iv, wrapped)
            prefs.biometricEnabled = true
            prefs.biometricFastMode = false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun enableFastBiometric(): Boolean {
        val dek = activeDek ?: return false
        return try {
            val wrapped = VaultCrypto.encryptWithFastKeystore(dek)
            prefs.saveFastBioDek(wrapped.iv, wrapped.ciphertext)
            prefs.biometricEnabled = true
            prefs.biometricFastMode = true
            true
        } catch (_: Exception) {
            false
        }
    }

    fun disableBiometrics() {
        prefs.clearBiometricData()
        VaultCrypto.clearAllKeystoreKeys()
    }

    fun changeMasterSecret(currentSecret: String, newSecret: String): Boolean {
        if (newSecret.length < 6) return false
        val salt = prefs.getMasterSalt() ?: return false
        val iv = prefs.getMasterIv() ?: return false
        val wrappedDek = prefs.getMasterWrappedDek() ?: return false

        val oldKek = VaultCrypto.deriveKek(currentSecret.toCharArray(), salt)
        val dek = try {
            VaultCrypto.decryptAesGcm(oldKek, iv, wrappedDek)
        } catch (_: Exception) {
            return false
        } finally {
            VaultCrypto.wipe(oldKek)
        }

        val newSalt = VaultCrypto.generateSalt()
        val newKek = VaultCrypto.deriveKek(newSecret.toCharArray(), newSalt)
        return try {
            val newWrapped = VaultCrypto.encryptAesGcm(newKek, dek)
            prefs.saveMasterWrappedDek(newSalt, newWrapped.iv, newWrapped.ciphertext)
            true
        } finally {
            VaultCrypto.wipe(newKek)
            VaultCrypto.wipe(dek)
        }
    }

    fun upsertItem(item: VaultItem): List<VaultItem> {
        val dek = activeDek ?: return cachedItems.toList()
        db.upsertItem(item, dek)
        cachedItems.removeAll { it.id == item.id }
        cachedItems.add(0, item)
        return cachedItems.toList()
    }

    fun importItems(imported: List<VaultItem>, replaceAll: Boolean): List<VaultItem> {
        val dek = activeDek ?: return cachedItems.toList()
        if (replaceAll) {
            db.deleteAll()
            cachedItems.clear()
        }
        imported.forEach { item ->
            db.upsertItem(item, dek)
        }
        cachedItems = db.getAllDecrypted(dek).toMutableList()
        return cachedItems.toList()
    }

    fun deleteItem(id: String): List<VaultItem> {
        if (activeDek == null) return cachedItems.toList()
        db.deleteItem(id)
        cachedItems.removeAll { it.id == id }
        return cachedItems.toList()
    }

    fun lock() {
        VaultCrypto.wipe(activeDek)
        activeDek = null
        cachedItems.clear()
    }

    fun wipeAllData() {
        lock()
        db.deleteAll()
        prefs.clearAllVaultSecurity()
        VaultCrypto.clearAllKeystoreKeys()
    }

    private fun setActiveSession(dek: ByteArray) {
        VaultCrypto.wipe(activeDek)
        activeDek = dek
        cachedItems = db.getAllDecrypted(dek).toMutableList()
    }

    private fun recordFailedAttempt(): UnlockResult {
        val fails = prefs.failedAttempts + 1
        prefs.failedAttempts = fails
        val lockSeconds = when {
            fails >= 8 -> 300L
            fails == 7 -> 120L
            fails == 6 -> 60L
            fails >= 5 -> 30L
            else -> 0L
        }
        return if (lockSeconds > 0L) {
            prefs.lockoutUntilMillis = System.currentTimeMillis() + (lockSeconds * 1000L)
            UnlockResult.LockedOut(lockSeconds)
        } else {
            UnlockResult.WrongSecret
        }
    }
}
