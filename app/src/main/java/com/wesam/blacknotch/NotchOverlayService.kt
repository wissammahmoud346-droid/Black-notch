package com.wesam.blacknotch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class NotchOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var notch: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var receiverRegistered = false
    private val channelId = "black_notch_overlay"

    private val systemStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT, Intent.ACTION_CONFIGURATION_CHANGED -> {
                    if (Prefs.enabled(this@NotchOverlayService) && Settings.canDrawOverlays(this@NotchOverlayService)) {
                        updateOverlay()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, buildNotification(!Prefs.visible(this)))
        registerSystemReceiver()
        if (Settings.canDrawOverlays(this)) updateOverlay() else stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                Prefs.setEnabled(this, false)
                Prefs.setVisible(this, true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_VISIBILITY -> {
                val visible = !Prefs.visible(this)
                Prefs.setVisible(this, visible)
                updateOverlay()
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(!visible))
                return START_STICKY
            }
            ACTION_REFRESH -> {
                updateOverlay()
                return START_STICKY
            }
        }
        if (Settings.canDrawOverlays(this)) updateOverlay() else stopSelf()
        return START_STICKY
    }

    private fun buildNotification(hidden: Boolean): Notification {
        val toggleIntent = Intent(this, NotchOverlayService::class.java).setAction(ACTION_TOGGLE_VISIBILITY)
        val togglePending = PendingIntent.getService(this, 9, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopIntent = Intent(this, NotchOverlayService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(this, 7, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val openIntent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openPending = PendingIntent.getActivity(this, 8, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_notch)
            .setContentTitle(if (hidden) "Black Notch مخفي مؤقتًا" else "Black Notch يعمل")
            .setContentText("يظهر فوق التطبيقات المسموح بها؛ اضغط للتحكم")
            .setContentIntent(openPending)
            .addAction(Notification.Action.Builder(null, if (hidden) "إظهار" else "إخفاء مؤقت", togglePending).build())
            .addAction(Notification.Action.Builder(null, "إيقاف", stopPending).build())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun registerSystemReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(systemStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(systemStateReceiver, filter)
            }
            receiverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Could not register display-state receiver", e)
        }
    }

    private fun showOverlay() {
        if (notch != null || !Prefs.visible(this)) return
        val view = View(this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            contentDescription = "Black Notch screen decoration"
        }
        val density = resources.displayMetrics.density
        val layout = WindowManager.LayoutParams(
            (Prefs.width(this) * density).toInt(), (Prefs.height(this) * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (Prefs.offsetX(this@NotchOverlayService) * density).toInt()
            y = (Prefs.offsetY(this@NotchOverlayService) * density).toInt()
            title = "Black Notch"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        notch = view
        params = layout
        applyStyle()
        try {
            windowManager?.addView(view, layout)
        } catch (e: Exception) {
            notch = null
            params = null
            Log.e(TAG, "Unable to attach overlay. Check the overlay permission.", e)
            Prefs.setEnabled(this, false)
            stopSelf()
        }
    }

    private fun applyStyle() {
        val view = notch ?: return
        val density = resources.displayMetrics.density
        val radius = when (Prefs.shape(this)) {
            "مستطيل" -> 3f * density
            "دائري" -> 1000f * density
            else -> Prefs.corner(this) * density
        }
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            val alpha = (Prefs.opacity(this@NotchOverlayService) * 255 / 100).coerceIn(0, 255)
            setColor(Color.argb(alpha, 0, 0, 0))
        }
        params?.let { layout ->
            layout.width = (Prefs.width(this) * density).toInt()
            layout.height = (Prefs.height(this) * density).toInt()
            layout.x = (Prefs.offsetX(this) * density).toInt()
            layout.y = (Prefs.offsetY(this) * density).toInt()
        }
    }

    private fun updateOverlay() {
        if (!Prefs.visible(this)) {
            removeOverlay()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            removeOverlay()
            return
        }
        if (notch == null) {
            showOverlay()
            return
        }
        val view = notch ?: return
        val layout = params ?: return
        applyStyle()
        try {
            windowManager?.updateViewLayout(view, layout)
        } catch (e: Exception) {
            Log.w(TAG, "Overlay refresh failed; recreating the view", e)
            removeOverlay()
            showOverlay()
        }
    }

    private fun removeOverlay() {
        val oldView = notch
        notch = null
        params = null
        if (oldView != null) {
            try { windowManager?.removeView(oldView) } catch (_: Exception) { }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "حالة Black Notch", NotificationManager.IMPORTANCE_LOW).apply {
                description = "إشعار التحكم باستمرار تراكب Black Notch"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try { unregisterReceiver(systemStateReceiver) } catch (_: Exception) { }
            receiverRegistered = false
        }
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "BlackNotch"
        private const val NOTIFICATION_ID = 42
        const val ACTION_STOP = "com.wesam.blacknotch.STOP"
        const val ACTION_TOGGLE_VISIBILITY = "com.wesam.blacknotch.TOGGLE_VISIBILITY"
        const val ACTION_REFRESH = "com.wesam.blacknotch.REFRESH"
    }
}
