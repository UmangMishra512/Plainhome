package com.plainhome.launcher.settings

import androidx.appcompat.app.AppCompatDelegate

/**
 * Supported appearance modes for PlainHome.
 */
enum class ThemeMode(val storageKey: String, val nightModeFlag: Int) {
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES),
    SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

    companion object {
        fun fromStorageKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}
