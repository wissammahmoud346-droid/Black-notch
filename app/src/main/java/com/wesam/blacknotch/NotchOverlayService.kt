package com.wesam.blacknotch

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class NotchOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var notch: View? = null
    private var params: WindowManager.LayoutParams? = null
    private val channelId = "black_notch_overlay"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(42, buildNotification(false))
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Settings.canDrawOverlays(this)) showOverlay() else stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                Prefs.setEnabled(this, false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_VISIBILITY -> {
                if (notch == null) showOverlay() else removeOverlay()
                getSystemService(NotificationManager::class.java).notify(42, buildNotification(notch == null))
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
        val openPending = PendingIntent.getActivity(this, 8, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle(if (hidden) "Black Notch مخفي مؤقتًا" else "Black Notch يعمل")
            .setContentText("يمكنك إظهار النوتش أو إيقاف الخدمة")
            .setContentIntent(openPending)
            .addAction(Notification.Action.Builder(null, if (hidden) "إظهار" else "إخفاء مؤقت", togglePending).build())
            .addAction(Notification.Action.Builder(null, "إيقاف", stopPending).build())
            .setOngoing(true).build()
    }

    private fun showOverlay() {
        if (notch != null) return
        notch = View(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val density = resources.displayMetrics.density
        params = WindowManager.LayoutParams(
            (Prefs.width(this) * density).toInt(), (Prefs.height(this) * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (Prefs.offsetX(this@NotchOverlayService) * density).toInt()
            y = (Prefs.offsetY(this@NotchOverlayService) * density).toInt()
            title = "Black Notch"
        }
        applyStyle()
        try { windowManager?.addView(notch, params) } catch (_: Exception) { removeOverlay(); stopSelf() }
    }

    private fun applyStyle() {
        val view = notch ?: return
        val density = resources.displayMetrics.density
        val cornerRadius = when (Prefs.shape(this)) {
            "مستطيل" -> 2f * density
            "دائري" -> 1000f * density
            else -> Prefs.corner(this) * density
        }
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            val alpha = (Prefs.opacity(this@NotchOverlayService) * 255 / 100).coerceIn(0, 255)
            setColor(Color.argb(alpha, 0, 0, 0))
        }
    }

    private fun updateOverlay() {
        if (notch == null) { showOverlay(); return }
        val density = resources.displayMetrics.density
        params?.let {
            it.width = (Prefs.width(this) * density).toInt()
            it.height = (Prefs.height(this) * density).toInt()
            it.x = (Prefs.offsetX(this) * density).toInt()
            it.y = (Prefs.offsetY(this) * density).toInt()
            applyStyle()
            try { windowManager?.updateViewLayout(notch, it) } catch (_: Exception) { }
        }
    }

    private fun removeOverlay() {
        try { notch?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        notch = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "حالة Black Notch", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    override fun onDestroy() { removeOverlay(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.wesam.blacknotch.STOP"
        const val ACTION_TOGGLE_VISIBILITY = "com.wesam.blacknotch.TOGGLE_VISIBILITY"
    }
}
