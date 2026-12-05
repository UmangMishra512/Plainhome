package com.plainhome.launcher

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.plainhome.launcher.settings.LauncherPreferences

/**
 * Applies the saved theme mode at process startup before any activity renders.
 */
class PlainHomeApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val preferences = LauncherPreferences(this)
        AppCompatDelegate.setDefaultNightMode(preferences.getThemeMode().nightModeFlag)
    }
}
