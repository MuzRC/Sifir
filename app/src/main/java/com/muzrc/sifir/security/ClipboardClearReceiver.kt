package com.muzrc.sifir.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ClipboardClearReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ClipboardSecurityManager.ACTION_CLEAR_NOW) {
            ClipboardSecurityManager.clearNow(context.applicationContext)
        }
    }
}
