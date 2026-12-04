package com.wesam.blacknotch

import android.content.Context

object Prefs {
    private const val FILE = "black_notch_settings"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, value: Boolean) = prefs(c).edit().putBoolean("enabled", value).apply()
    fun autoStart(c: Context) = prefs(c).getBoolean("auto_start", false)
    fun setAutoStart(c: Context, value: Boolean) = prefs(c).edit().putBoolean("auto_start", value).apply()
    fun width(c: Context) = prefs(c).getInt("width", 150)
    fun height(c: Context) = prefs(c).getInt("height", 36)
    fun corner(c: Context) = prefs(c).getInt("corner", 24)
    fun opacity(c: Context) = prefs(c).getInt("opacity", 100)
    fun offsetX(c: Context) = prefs(c).getInt("offset_x", 0)
    fun offsetY(c: Context) = prefs(c).getInt("offset_y", 0)
    fun shape(c: Context) = prefs(c).getString("shape", "Pill") ?: "Pill"
    fun update(c: Context, key: String, value: Int) = prefs(c).edit().putInt(key, value).apply()
    fun updateShape(c: Context, value: String) = prefs(c).edit().putString("shape", value).apply()
}
