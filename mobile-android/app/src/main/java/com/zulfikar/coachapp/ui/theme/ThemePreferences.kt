package com.zulfikar.coachapp.ui.theme

import android.content.Context

object ThemePreferences {
    private const val PREF_NAME = "lasthopes_theme_prefs"
    private const val KEY_DARK_THEME = "is_dark_theme"

    fun isDarkTheme(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME, true)
    }

    fun setDarkTheme(context: Context, isDark: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .apply()
    }
}
