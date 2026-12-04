package com.wesam.blacknotch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if ((action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) &&
            Prefs.autoStart(context) && Prefs.enabled(context) && Settings.canDrawOverlays(context)) {
            try {
                val serviceIntent = Intent(context, NotchOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ContextCompat.startForegroundService(context, serviceIntent)
                else context.startService(serviceIntent)
            } catch (e: Exception) {
                // Keep the user preference; Android/One UI may defer startup until the app is opened.
                Log.w("BlackNotch", "Auto-start was deferred by the system", e)
            }
        }
    }
}
