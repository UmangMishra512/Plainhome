package com.plainhome.launcher.settings

import android.content.Context

/**
 * Persists user preferences locally using SharedPreferences with zero external dependencies.
 */
class LauncherPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode =
        ThemeMode.fromStorageKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.storageKey))

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
    }

    fun isInstagramPauseEnabled(): Boolean =
        prefs.getBoolean(KEY_INSTAGRAM_PAUSE_ENABLED, true)

    fun setInstagramPauseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INSTAGRAM_PAUSE_ENABLED, enabled).apply()
    }

    fun hasPromptedDefaultHome(): Boolean =
        prefs.getBoolean(KEY_PROMPTED_DEFAULT_HOME, false)

    fun setHasPromptedDefaultHome(prompted: Boolean) {
        prefs.edit().putBoolean(KEY_PROMPTED_DEFAULT_HOME, prompted).apply()
    }

    private companion object {
        const val PREFS_NAME = "plainhome_prefs"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_INSTAGRAM_PAUSE_ENABLED = "instagram_pause_enabled"
        const val KEY_PROMPTED_DEFAULT_HOME = "prompted_default_home"
    }
}
