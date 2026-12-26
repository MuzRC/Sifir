package com.muzrc.sifir.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.muzrc.sifir.crypto.VaultBackupManager
import com.muzrc.sifir.crypto.VaultCrypto
import com.muzrc.sifir.model.VaultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class AutoBackupOutcome {
    data class Success(val timestampMillis: Long) : AutoBackupOutcome()
    data class Error(val message: String) : AutoBackupOutcome()
}

object AutoBackupManager {

    private const val SINGLE_FILE_NAME = "Sifir_AutoBackup.vault"
    private const val ROLLING_PREFIX = "Sifir_Auto_"
    private const val VAULT_EXT = ".vault"

    fun setupAutoBackupKey(prefs: VaultPreferences, backupPassword: String): Boolean {
        if (backupPassword.length < 6) return false
        val salt = VaultCrypto.generateSalt()
        val derivedKey = VaultCrypto.deriveKek(backupPassword.toCharArray(), salt)
        return try {
            val wrapped = VaultCrypto.encryptWithAutoBackupKeystore(derivedKey)
            prefs.saveAutoBackupKey(salt, wrapped.iv, wrapped.ciphertext)
            true
        } catch (_: Exception) {
            false
        } finally {
            VaultCrypto.wipe(derivedKey)
        }
    }

    fun disableAutoBackup(prefs: VaultPreferences) {
        prefs.clearAutoBackupConfig()
        VaultCrypto.clearAutoBackupKeystoreKey()
    }

    fun resolveFolderDisplayName(context: Context, treeUri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val docName = doc?.name?.trim()
        if (!docName.isNullOrEmpty()) return docName
        val lastSeg = treeUri.lastPathSegment ?: return "Folder SAF"
        return lastSeg.substringAfterLast(':').ifBlank { lastSeg }
    }

    suspend fun performAutoBackup(
        context: Context,
        prefs: VaultPreferences,
        items: List<VaultItem>
    ): AutoBackupOutcome = withContext(Dispatchers.IO) {
        if (!prefs.autoBackupEnabled) {
            return@withContext AutoBackupOutcome.Error("Auto-Backup tidak aktif")
        }

        val uriStr = prefs.autoBackupTreeUri
            ?: return@withContext AutoBackupOutcome.Error("Folder sandaran belum dipilih")
        val salt = prefs.getAutoBackupSalt()
            ?: return@withContext AutoBackupOutcome.Error("Kunci sandaran tiada")
        val ksIv = prefs.getAutoBackupKsIv()
            ?: return@withContext AutoBackupOutcome.Error("Kunci sandaran tiada")
        val wrappedKey = prefs.getAutoBackupWrappedKey()
            ?: return@withContext AutoBackupOutcome.Error("Kunci sandaran tiada")

        val derivedKey = VaultCrypto.decryptWithAutoBackupKeystore(ksIv, wrappedKey)
            ?: return@withContext AutoBackupOutcome.Error("Kunci Keystore sandaran tidak sah")

        val encryptedBytes = try {
            VaultBackupManager.exportWithDerivedKey(items, derivedKey, salt)
        } catch (e: Exception) {
            return@withContext AutoBackupOutcome.Error(e.localizedMessage ?: "Gagal enkripsi sandaran")
        } finally {
            VaultCrypto.wipe(derivedKey)
        }

        try {
            val treeUri = Uri.parse(uriStr)
            val rootDir = DocumentFile.fromTreeUri(context.applicationContext, treeUri)
            if (rootDir == null || !rootDir.exists() || !rootDir.canWrite()) {
                return@withContext AutoBackupOutcome.Error("Akses folder SAF terputus. Sila pilih semula folder.")
            }

            val retention = prefs.autoBackupRetention.coerceIn(1, 5)
            val targetDoc = if (retention <= 1) {
                val existing = rootDir.listFiles().firstOrNull { f ->
                    val n = f.name.orEmpty()
                    f.isFile && (n == SINGLE_FILE_NAME || n.startsWith("Sifir_AutoBackup"))
                }
                existing ?: rootDir.createFile("application/octet-stream", SINGLE_FILE_NAME)
            } else {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val fileName = "$ROLLING_PREFIX$stamp$VAULT_EXT"
                rootDir.createFile("application/octet-stream", fileName)
            } ?: return@withContext AutoBackupOutcome.Error("Gagal mencipta fail .vault dalam folder")

            context.applicationContext.contentResolver
                .openOutputStream(targetDoc.uri, "wt")
                ?.use { out ->
                    out.write(encryptedBytes)
                    out.flush()
                } ?: return@withContext AutoBackupOutcome.Error("Gagal menulis data sandaran")

            // Bersihkan fail lama jika guna mod 3 Terkini / 5 Terkini
            if (retention > 1) {
                val rollingFiles = rootDir.listFiles()
                    .filter { f ->
                        val n = f.name.orEmpty()
                        f.isFile && n.startsWith(ROLLING_PREFIX) && n.contains(VAULT_EXT)
                    }
                    .sortedByDescending { it.name.orEmpty() }

                if (rollingFiles.size > retention) {
                    rollingFiles.drop(retention).forEach { oldFile ->
                        try {
                            oldFile.delete()
                        } catch (_: Exception) {
                        }
                    }
                }
            }

            val now = System.currentTimeMillis()
            prefs.autoBackupLastMillis = now
            AutoBackupOutcome.Success(now)
        } catch (e: Exception) {
            AutoBackupOutcome.Error(e.localizedMessage ?: "Ralat tulis fail SAF")
        }
    }
}
