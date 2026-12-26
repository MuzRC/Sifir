package com.muzrc.sifir.crypto

import android.util.Base64
import com.muzrc.sifir.model.VaultCategory
import com.muzrc.sifir.model.VaultItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object VaultBackupManager {

    private const val FORMAT_ID = "sifir-vault"
    private const val FORMAT_VERSION = 1
    private const val KDF_ALGO = "PBKDF2WithHmacSHA256"
    private const val KDF_ITERATIONS = 210_000

    fun exportToEncryptedVault(items: List<VaultItem>, backupSecret: String): ByteArray {
        val salt = VaultCrypto.generateSalt()
        val key = VaultCrypto.deriveKek(backupSecret.toCharArray(), salt)
        return try {
            exportWithDerivedKey(items, key, salt)
        } finally {
            VaultCrypto.wipe(key)
        }
    }

    fun exportWithDerivedKey(
        items: List<VaultItem>,
        derivedKey: ByteArray,
        salt: ByteArray
    ): ByteArray {
        val itemsArray = JSONArray()
        items.forEach { item ->
            itemsArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("username", item.username)
                    put("password", item.password)
                    put("category", item.category.key)
                    put("notes", item.notes)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        val plainJson = JSONObject().apply {
            put("exportedAtMillis", System.currentTimeMillis())
            put("items", itemsArray)
        }.toString().toByteArray(Charsets.UTF_8)

        return try {
            val encrypted = VaultCrypto.encryptAesGcm(derivedKey, plainJson)
            val envelope = JSONObject().apply {
                put("format", FORMAT_ID)
                put("version", FORMAT_VERSION)
                put("kdf", KDF_ALGO)
                put("iterations", KDF_ITERATIONS)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(encrypted.iv, Base64.NO_WRAP))
                put("ciphertext", Base64.encodeToString(encrypted.ciphertext, Base64.NO_WRAP))
            }
            envelope.toString(2).toByteArray(Charsets.UTF_8)
        } finally {
            VaultCrypto.wipe(plainJson)
        }
    }

    fun importFromEncryptedVault(rawBytes: ByteArray, backupSecret: String): List<VaultItem> {
        val envelope = JSONObject(String(rawBytes, Charsets.UTF_8))
        val format = envelope.optString("format", "")
        if (format != FORMAT_ID) {
            throw IllegalArgumentException("Format fail bukan sandaran Sifir (.vault)")
        }

        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)

        val key = VaultCrypto.deriveKek(backupSecret.toCharArray(), salt)
        val decrypted = try {
            VaultCrypto.decryptAesGcm(key, iv, ciphertext)
        } finally {
            VaultCrypto.wipe(key)
        }

        return try {
            val root = JSONObject(String(decrypted, Charsets.UTF_8))
            val arr = root.getJSONArray("items")
            val result = mutableListOf<VaultItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val catKey = obj.optString("category", VaultCategory.OTHER.key)
                val category = VaultCategory.entries.firstOrNull { it.key == catKey }
                    ?: VaultCategory.OTHER
                val title = obj.optString("title", "").trim()
                val password = obj.optString("password", "")
                if (title.isNotEmpty() && password.isNotEmpty()) {
                    result.add(
                        VaultItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            title = title,
                            username = obj.optString("username", ""),
                            password = password,
                            category = category,
                            notes = obj.optString("notes", ""),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            result
        } finally {
            VaultCrypto.wipe(decrypted)
        }
    }
}
