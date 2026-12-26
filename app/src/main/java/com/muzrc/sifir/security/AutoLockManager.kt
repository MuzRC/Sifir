package com.muzrc.sifir.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

class AutoLockManager(
    private val context: Context,
    private val getTimeoutSeconds: () -> Int,
    private val isUnlocked: () -> Boolean,
    private val onLockRequired: () -> Unit,
    private val onAppForegrounded: () -> Unit
) : DefaultLifecycleObserver {

    private var backgroundElapsedMillis: Long = -1L
    private var registered: Boolean = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF && isUnlocked()) {
                backgroundElapsedMillis = -1L
                onLockRequired()
            }
        }
    }

    fun start() {
        if (registered) return
        registered = true
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        ContextCompat.registerReceiver(
            context.applicationContext,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    fun stop() {
        if (!registered) return
        registered = false
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        try {
            context.applicationContext.unregisterReceiver(screenOffReceiver)
        } catch (_: Exception) {
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!isUnlocked()) return
        val timeout = getTimeoutSeconds()
        if (timeout <= 0) {
            backgroundElapsedMillis = -1L
            onLockRequired()
        } else {
            backgroundElapsedMillis = SystemClock.elapsedRealtime()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        onAppForegrounded()
        if (!isUnlocked()) {
            backgroundElapsedMillis = -1L
            return
        }
        val stoppedAt = backgroundElapsedMillis
        backgroundElapsedMillis = -1L
        if (stoppedAt > 0L) {
            val timeoutMs = getTimeoutSeconds() * 1000L
            val elapsed = SystemClock.elapsedRealtime() - stoppedAt
            if (timeoutMs <= 0L || elapsed >= timeoutMs) {
                onLockRequired()
            }
        }
    }
}
