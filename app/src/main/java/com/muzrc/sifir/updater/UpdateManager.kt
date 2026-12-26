package com.muzrc.sifir.updater

import android.content.Context
import com.muzrc.sifir.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object UpdateManager {

    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/MuzRC/Sifir/main/version.json"

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Accept", "application/json")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)

            val latestVersion = json.optString("latestVersion", "").trim()
            val versionCode = json.optInt("versionCode", 0)
            val releaseNotes = json.optString("releaseNotes", "").trim()
            val downloadUrl = json.optString("downloadUrl", "").trim()

            if (latestVersion.isEmpty() || downloadUrl.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Format version.json tidak sah")
            }

            val release = ReleaseInfo(
                latestVersion = latestVersion,
                versionCode = versionCode,
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl
            )

            if (versionCode > BuildConfig.VERSION_CODE ||
                (versionCode == 0 && latestVersion != BuildConfig.VERSION_NAME)
            ) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Ralat rangkaian")
        } finally {
            conn?.disconnect()
        }
    }

    fun getUpdatesDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "updates").apply { if (!exists()) mkdirs() }
    }

    fun findLatestSavedApk(context: Context): File? {
        val dir = getUpdatesDir(context)
        val apks = dir.listFiles { f -> f.isFile && f.name.endsWith(".apk") && f.length() > 1024L }
            ?: return null
        return apks.maxByOrNull { it.lastModified() }
    }

    fun cleanOldApks(context: Context, keepFileName: String? = null) {
        val dir = getUpdatesDir(context)
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.endsWith(".apk") && f.name != keepFileName) {
                f.delete()
            }
        }
    }
}
