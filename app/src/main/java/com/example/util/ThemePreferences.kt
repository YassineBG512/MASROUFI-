package com.example.util

import android.content.Context

object ThemePreferences {
  private const val PREFS_NAME = "masroufi_theme_prefs"
  private const val KEY_DARK_THEME = "dark_theme_enabled"

  fun isDarkThemeEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(KEY_DARK_THEME, false)
  }

  fun setDarkThemeEnabled(context: Context, enabled: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
  }
}
