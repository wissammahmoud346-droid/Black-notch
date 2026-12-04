package com.wesam.blacknotch

import android.content.Context

object Prefs {
    private const val FILE = "black_notch_settings"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)
    fun setEnabled(context: Context, value: Boolean) = prefs(context).edit().putBoolean("enabled", value).apply()
    fun autoStart(context: Context) = prefs(context).getBoolean("auto_start", false)
    fun setAutoStart(context: Context, value: Boolean) = prefs(context).edit().putBoolean("auto_start", value).apply()
    fun visible(context: Context) = prefs(context).getBoolean("visible", true)
    fun setVisible(context: Context, value: Boolean) = prefs(context).edit().putBoolean("visible", value).apply()

    fun width(context: Context) = prefs(context).getInt("width", 154).coerceIn(40, 360)
    fun height(context: Context) = prefs(context).getInt("height", 38).coerceIn(12, 180)
    fun corner(context: Context) = prefs(context).getInt("corner", 28).coerceIn(0, 90)
    fun opacity(context: Context) = prefs(context).getInt("opacity", 100).coerceIn(0, 100)
    fun offsetX(context: Context) = prefs(context).getInt("offset_x", 0).coerceIn(-240, 240)
    fun offsetY(context: Context) = prefs(context).getInt("offset_y", 0).coerceIn(-80, 260)
    fun shape(context: Context) = prefs(context).getString("shape", "حبّة") ?: "حبّة"

    fun update(context: Context, key: String, value: Int) = prefs(context).edit().putInt(key, value).apply()
    fun updateShape(context: Context, value: String) = prefs(context).edit().putString("shape", value).apply()

    fun resetAppearance(context: Context) {
        prefs(context).edit()
            .putInt("width", 154).putInt("height", 38).putInt("corner", 28)
            .putInt("opacity", 100).putInt("offset_x", 0).putInt("offset_y", 0)
            .putString("shape", "حبّة").apply()
    }
}
