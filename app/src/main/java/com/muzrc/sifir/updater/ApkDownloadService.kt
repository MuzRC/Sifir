package com.muzrc.sifir.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.sifir.MainActivity
import com.muzrc.sifir.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class ApkDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val downloadUrl = intent?.getStringExtra(EXTRA_URL).orEmpty()
        val versionName = intent?.getStringExtra(EXTRA_VERSION).orEmpty()

        if (downloadUrl.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (downloadJob?.isActive == true) {
            return START_STICKY
        }

        ensureChannel()
        val initialNotif = buildProgressNotification(
            title = "Memuat turun Sifir v$versionName",
            text = "Menyambung ke GitHub...",
            progress = 0,
            indeterminate = true
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIF_ID, initialNotif)
        }

        acquireWakeLock()

        _downloadState.value = DownloadState(
            phase = DownloadPhase.DOWNLOADING,
            progressPercent = 0,
            targetVersion = versionName
        )

        downloadJob = serviceScope.launch {
            runDownload(downloadUrl, versionName)
        }

        return START_STICKY
    }

    private fun runDownload(downloadUrl: String, versionName: String) {
        var conn: HttpURLConnection? = null
        val targetFileName = "Sifir-v$versionName-signed.apk"
        val updatesDir = UpdateManager.getUpdatesDir(applicationContext)
        val tempFile = File(updatesDir, "$targetFileName.part")
        val finalFile = File(updatesDir, targetFileName)

        try {
            if (tempFile.exists()) tempFile.delete()

            val url = URL(downloadUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("HTTP $responseCode")
            }

            val totalBytes = conn.contentLengthLong
            var downloadedBytes = 0L
            var lastNotifTime = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val percent = if (totalBytes > 0L) {
                            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }

                        val now = System.currentTimeMillis()
                        if (percent != lastPercent || now - lastNotifTime > 700L) {
                            lastPercent = percent
                            lastNotifTime = now
                            _downloadState.value = DownloadState(
                                phase = DownloadPhase.DOWNLOADING,
                                progressPercent = percent,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes,
                                targetVersion = versionName
                            )
                            val mbDone = String.format("%.1f", downloadedBytes / (1024f * 1024f))
                            val text = if (totalBytes > 0L) {
                                val mbTotal = String.format("%.1f", totalBytes / (1024f * 1024f))
                                "$percent% ($mbDone MB / $mbTotal MB)"
                            } else {
                                "$mbDone MB dimuat turun..."
                            }
                            updateNotification(
                                buildProgressNotification(
                                    title = "Memuat turun Sifir v$versionName",
                                    text = text,
                                    progress = percent,
                                    indeterminate = totalBytes <= 0L
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            UpdateManager.cleanOldApks(applicationContext, keepFileName = finalFile.name)

            _downloadState.value = DownloadState(
                phase = DownloadPhase.COMPLETED,
                progressPercent = 100,
                downloadedBytes = finalFile.length(),
                totalBytes = finalFile.length(),
                targetVersion = versionName,
                savedApkPath = finalFile.absolutePath,
                autoInstallPending = true
            )

            showCompletedNotification(versionName)

            // Auto-install satu kali secara bersih sebaik muat turun selesai
            ApkInstaller.tryAutoInstallOnce(applicationContext, finalFile.absolutePath)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            _downloadState.value = DownloadState(
                phase = DownloadPhase.FAILED,
                targetVersion = versionName,
                errorMessage = e.localizedMessage ?: "Muat turun gagal"
            )
            showFailedNotification(versionName)
        } finally {
            conn?.disconnect()
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Sifir:ApkDownloadWakeLock").apply {
                setReferenceCounted(false)
                acquire(15 * 60 * 1000L) // Maksimum 15 minit
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun buildProgressNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, progress, indeterminate)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun showCompletedNotification(versionName: String) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            202,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sifir v$versionName sedia dipasang")
            .setContentText("Muat turun selesai. Ketik untuk pasang jika pemasangan belum bermula.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        updateNotification(notif)
    }

    private fun showFailedNotification(versionName: String) {
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Muat turun Sifir v$versionName gagal")
            .setContentText("Sila cuba muat turun semula dalam Tetapan.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        updateNotification(notif)
    }

    private fun updateNotification(notification: Notification) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, notification)
        } catch (_: Exception) {
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Sifir App Updater",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Kemajuan muat turun kemas kini APK Sifir"
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "sifir_apk_updater"
        private const val NOTIF_ID = 4001
        private const val EXTRA_URL = "extra_url"
        private const val EXTRA_VERSION = "extra_version"

        private val _downloadState = MutableStateFlow(DownloadState())
        val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

        fun startDownload(context: Context, release: ReleaseInfo) {
            val intent = Intent(context.applicationContext, ApkDownloadService::class.java).apply {
                putExtra(EXTRA_URL, release.downloadUrl)
                putExtra(EXTRA_VERSION, release.latestVersion)
            }
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun consumeAutoInstallFlag() {
            val current = _downloadState.value
            if (current.autoInstallPending) {
                _downloadState.value = current.copy(autoInstallPending = false)
            }
        }
    }
}
