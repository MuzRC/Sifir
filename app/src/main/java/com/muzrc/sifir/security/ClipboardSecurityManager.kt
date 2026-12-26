package com.muzrc.sifir.security

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.muzrc.sifir.R

object ClipboardSecurityManager {

    const val ACTION_CLEAR_NOW = "com.muzrc.sifir.ACTION_CLEAR_CLIPBOARD_NOW"
    private const val CHANNEL_ID = "sifir_clipboard_timer"
    private const val NOTIFICATION_ID = 3001

    private val handler = Handler(Looper.getMainLooper())
    private var clearRunnable: Runnable? = null
    private var tickRunnable: Runnable? = null
    private var clipChangedListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    private var activeCopyToken: Long = 0L
    private var clearDeadlineElapsed: Long = 0L
    private var pendingFallbackClear: Boolean = false
    private var ignoreNextClipChange: Boolean = false

    fun copySecret(
        context: Context,
        secret: String,
        clearAfterSeconds: Int,
        notifTitle: String,
        notifBodyTemplate: String,
        clearNowLabel: String
    ) {
        val appCtx = context.applicationContext
        val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        cancelTimersOnly(appCtx)

        val clip = ClipData.newPlainText("Sifir", secret)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }

        ignoreNextClipChange = true
        clipboard.setPrimaryClip(clip)
        handler.postDelayed({ ignoreNextClipChange = false }, 250L)

        if (clearAfterSeconds <= 0) {
            pendingFallbackClear = false
            clearDeadlineElapsed = 0L
            return
        }

        val token = SystemClock.elapsedRealtimeNanos()
        activeCopyToken = token
        clearDeadlineElapsed = SystemClock.elapsedRealtime() + (clearAfterSeconds * 1000L)
        pendingFallbackClear = true

        registerClipChangeWatcher(appCtx, clipboard, token)
        ensureChannel(appCtx)
        startCountdownNotification(appCtx, clearAfterSeconds, notifTitle, notifBodyTemplate, clearNowLabel, token)

        val runnable = Runnable {
            if (activeCopyToken == token) {
                clearNow(appCtx)
            }
        }
        clearRunnable = runnable
        handler.postDelayed(runnable, clearAfterSeconds * 1000L)
    }

    fun onAppResumed(context: Context) {
        if (pendingFallbackClear && clearDeadlineElapsed > 0L &&
            SystemClock.elapsedRealtime() >= clearDeadlineElapsed
        ) {
            clearNow(context.applicationContext)
        }
    }

    fun clearNow(context: Context) {
        val appCtx = context.applicationContext
        val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cancelTimersOnly(appCtx)
        pendingFallbackClear = false
        clearDeadlineElapsed = 0L

        try {
            ignoreNextClipChange = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: Exception) {
            // Sesetengah peranti Android 10+ sekat akses clipboard di background;
            // tandakan fallback supaya dikosongkan sebaik app dibuka semula.
            pendingFallbackClear = true
        } finally {
            handler.postDelayed({ ignoreNextClipChange = false }, 250L)
        }
    }

    private fun registerClipChangeWatcher(
        appCtx: Context,
        clipboard: ClipboardManager,
        token: Long
    ) {
        unregisterClipChangeWatcher(clipboard)
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            if (!ignoreNextClipChange && activeCopyToken == token) {
                // Pengguna salin teks lain — batalkan pemasa supaya tidak terpadam teks baru
                cancelTimersOnly(appCtx)
                pendingFallbackClear = false
                clearDeadlineElapsed = 0L
            }
        }
        clipChangedListener = listener
        clipboard.addPrimaryClipChangedListener(listener)
    }

    private fun unregisterClipChangeWatcher(clipboard: ClipboardManager) {
        clipChangedListener?.let {
            try {
                clipboard.removePrimaryClipChangedListener(it)
            } catch (_: Exception) {
            }
        }
        clipChangedListener = null
    }

    private fun cancelTimersOnly(appCtx: Context) {
        clearRunnable?.let { handler.removeCallbacks(it) }
        tickRunnable?.let { handler.removeCallbacks(it) }
        clearRunnable = null
        tickRunnable = null
        val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        unregisterClipChangeWatcher(clipboard)
        cancelNotification(appCtx)
    }

    private fun startCountdownNotification(
        appCtx: Context,
        totalSeconds: Int,
        title: String,
        bodyTemplate: String,
        clearNowLabel: String,
        token: Long
    ) {
        if (!hasNotificationPermission(appCtx)) return

        val clearIntent = Intent(appCtx, ClipboardClearReceiver::class.java).apply {
            action = ACTION_CLEAR_NOW
        }
        val pendingClear = PendingIntent.getBroadcast(
            appCtx,
            101,
            clearIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        var remaining = totalSeconds
        val ticker = object : Runnable {
            override fun run() {
                if (activeCopyToken != token || remaining <= 0) {
                    cancelNotification(appCtx)
                    return
                }
                val body = bodyTemplate.replace("%d", remaining.toString())
                val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setOnlyAlertOnce(true)
                    .setOngoing(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .addAction(0, clearNowLabel, pendingClear)
                    .build()

                try {
                    NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
                } catch (_: SecurityException) {
                    return
                }

                remaining -= 1
                if (remaining > 0) {
                    handler.postDelayed(this, 1000L)
                }
            }
        }
        tickRunnable = ticker
        handler.post(ticker)
    }

    private fun cancelNotification(appCtx: Context) {
        try {
            NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    private fun ensureChannel(appCtx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Sifir Clipboard Timer",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Kiraan undur auto-padam clipboard Sifir"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun hasNotificationPermission(appCtx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
