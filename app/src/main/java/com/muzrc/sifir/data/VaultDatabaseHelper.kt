package com.muzrc.sifir.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.muzrc.sifir.crypto.VaultCrypto
import com.muzrc.sifir.model.VaultCategory
import com.muzrc.sifir.model.VaultItem
import org.json.JSONObject

class VaultDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_VAULT (
                $COL_ID TEXT PRIMARY KEY,
                $COL_IV BLOB NOT NULL,
                $COL_CIPHERTEXT BLOB NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Migrasi selamat untuk versi akan datang
    }

    fun upsertItem(item: VaultItem, dek: ByteArray) {
        val json = JSONObject().apply {
            put("id", item.id)
            put("title", item.title)
            put("username", item.username)
            put("password", item.password)
            put("category", item.category.key)
            put("notes", item.notes)
            put("createdAtMillis", item.createdAtMillis)
        }.toString()

        val encrypted = VaultCrypto.encryptAesGcm(dek, json.toByteArray(Charsets.UTF_8))
        val values = ContentValues().apply {
            put(COL_ID, item.id)
            put(COL_IV, encrypted.iv)
            put(COL_CIPHERTEXT, encrypted.ciphertext)
            put(COL_UPDATED_AT, System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            TABLE_VAULT,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllDecrypted(dek: ByteArray): List<VaultItem> {
        val result = mutableListOf<VaultItem>()
        val cursor = readableDatabase.query(
            TABLE_VAULT,
            arrayOf(COL_ID, COL_IV, COL_CIPHERTEXT),
            null,
            null,
            null,
            null,
            "$COL_UPDATED_AT DESC"
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val iv = c.getBlob(1)
                val ciphertext = c.getBlob(2)
                try {
                    val plainBytes = VaultCrypto.decryptAesGcm(dek, iv, ciphertext)
                    val obj = JSONObject(String(plainBytes, Charsets.UTF_8))
                    val catKey = obj.optString("category", VaultCategory.OTHER.key)
                    val category = VaultCategory.entries.firstOrNull { it.key == catKey }
                        ?: VaultCategory.OTHER
                    result.add(
                        VaultItem(
                            id = obj.optString("id", id),
                            title = obj.optString("title", ""),
                            username = obj.optString("username", ""),
                            password = obj.optString("password", ""),
                            category = category,
                            notes = obj.optString("notes", ""),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                } catch (_: Exception) {
                    // Abaikan rekod rosak tanpa menjejaskan rekod lain
                }
            }
        }
        return result
    }

    fun deleteItem(id: String) {
        writableDatabase.delete(TABLE_VAULT, "$COL_ID = ?", arrayOf(id))
    }

    fun deleteAll() {
        writableDatabase.delete(TABLE_VAULT, null, null)
    }

    companion object {
        private const val DB_NAME = "sifir_vault.db"
        private const val DB_VERSION = 1
        private const val TABLE_VAULT = "vault_items"
        private const val COL_ID = "id"
        private const val COL_IV = "iv"
        private const val COL_CIPHERTEXT = "ciphertext"
        private const val COL_UPDATED_AT = "updated_at"
    }
}
