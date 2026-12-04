package com.wesam.blacknotch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && Prefs.autoStart(context) && Prefs.enabled(context) && Settings.canDrawOverlays(context)) {
            val service = Intent(context, NotchOverlayService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(service) else context.startService(service)
            } catch (_: Exception) { Prefs.setEnabled(context, false) }
        }
    }
}
