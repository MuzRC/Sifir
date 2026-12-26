package com.muzrc.sifir.data

import android.content.Context
import android.util.Base64
import com.muzrc.sifir.i18n.AppLanguage

class VaultPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("sifir_vault_prefs", Context.MODE_PRIVATE)

    var isSetupComplete: Boolean
        get() = prefs.getBoolean(KEY_SETUP_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(KEY_SETUP_COMPLETE, value).apply()

    var language: AppLanguage
        get() = if (prefs.getString(KEY_LANGUAGE, "BM") == "EN") AppLanguage.EN else AppLanguage.BM
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    var flagSecureEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLAG_SECURE, true)
        set(value) = prefs.edit().putBoolean(KEY_FLAG_SECURE, value).apply()

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIO_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_BIO_ENABLED, value).apply()

    // false = Mod Kebal (Class 3 Strong), true = Mod Pantas (Class 3 + Class 2 Face 2D)
    var biometricFastMode: Boolean
        get() = prefs.getBoolean(KEY_BIO_FAST_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_BIO_FAST_MODE, value).apply()

    // 0 = Serta-merta, 60 = 1 minit, 180 = 3 minit
    var autoLockSeconds: Int
        get() = prefs.getInt(KEY_AUTO_LOCK_SECONDS, 60)
        set(value) = prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, value).apply()

    // 30 = 30 saat, 60 = 60 saat, 0 = Matikan
    var clipboardClearSeconds: Int
        get() = prefs.getInt(KEY_CLIPBOARD_CLEAR_SECONDS, 30)
        set(value) = prefs.edit().putInt(KEY_CLIPBOARD_CLEAR_SECONDS, value).apply()

    var failedAttempts: Int
        get() = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
        set(value) = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, value).apply()

    var lockoutUntilMillis: Long
        get() = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        set(value) = prefs.edit().putLong(KEY_LOCKOUT_UNTIL, value).apply()

    fun saveMasterWrappedDek(salt: ByteArray, iv: ByteArray, wrappedDek: ByteArray) {
        prefs.edit()
            .putString(KEY_MASTER_SALT, encode(salt))
            .putString(KEY_MASTER_IV, encode(iv))
            .putString(KEY_MASTER_WRAPPED_DEK, encode(wrappedDek))
            .putBoolean(KEY_SETUP_COMPLETE, true)
            .apply()
    }

    fun getMasterSalt(): ByteArray? = decode(prefs.getString(KEY_MASTER_SALT, null))
    fun getMasterIv(): ByteArray? = decode(prefs.getString(KEY_MASTER_IV, null))
    fun getMasterWrappedDek(): ByteArray? = decode(prefs.getString(KEY_MASTER_WRAPPED_DEK, null))

    fun saveStrongBioDek(iv: ByteArray, wrappedDek: ByteArray) {
        prefs.edit()
            .putString(KEY_BIO_STRONG_IV, encode(iv))
            .putString(KEY_BIO_STRONG_DEK, encode(wrappedDek))
            .apply()
    }

    fun getStrongBioIv(): ByteArray? = decode(prefs.getString(KEY_BIO_STRONG_IV, null))
    fun getStrongBioDek(): ByteArray? = decode(prefs.getString(KEY_BIO_STRONG_DEK, null))

    fun saveFastBioDek(iv: ByteArray, wrappedDek: ByteArray) {
        prefs.edit()
            .putString(KEY_BIO_FAST_IV, encode(iv))
            .putString(KEY_BIO_FAST_DEK, encode(wrappedDek))
            .apply()
    }

    fun getFastBioIv(): ByteArray? = decode(prefs.getString(KEY_BIO_FAST_IV, null))
    fun getFastBioDek(): ByteArray? = decode(prefs.getString(KEY_BIO_FAST_DEK, null))

    fun clearBiometricData() {
        prefs.edit()
            .putBoolean(KEY_BIO_ENABLED, false)
            .remove(KEY_BIO_STRONG_IV)
            .remove(KEY_BIO_STRONG_DEK)
            .remove(KEY_BIO_FAST_IV)
            .remove(KEY_BIO_FAST_DEK)
            .apply()
    }

    fun clearAllVaultSecurity() {
        val lang = language
        val secure = flagSecureEnabled
        val autoLock = autoLockSeconds
        val clipSec = clipboardClearSeconds
        prefs.edit().clear().apply()
        language = lang
        flagSecureEnabled = secure
        autoLockSeconds = autoLock
        clipboardClearSeconds = clipSec
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(value: String?): ByteArray? =
        if (value.isNullOrEmpty()) null else Base64.decode(value, Base64.NO_WRAP)

    companion object {
        private const val KEY_SETUP_COMPLETE = "setup_complete"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_FLAG_SECURE = "flag_secure"
        private const val KEY_BIO_ENABLED = "bio_enabled"
        private const val KEY_BIO_FAST_MODE = "bio_fast_mode"
        private const val KEY_AUTO_LOCK_SECONDS = "auto_lock_seconds"
        private const val KEY_CLIPBOARD_CLEAR_SECONDS = "clipboard_clear_seconds"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val KEY_MASTER_SALT = "master_salt"
        private const val KEY_MASTER_IV = "master_iv"
        private const val KEY_MASTER_WRAPPED_DEK = "master_wrapped_dek"
        private const val KEY_BIO_STRONG_IV = "bio_strong_iv"
        private const val KEY_BIO_STRONG_DEK = "bio_strong_dek"
        private const val KEY_BIO_FAST_IV = "bio_fast_iv"
        private const val KEY_BIO_FAST_DEK = "bio_fast_dek"
    }
}
