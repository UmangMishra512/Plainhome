package com.plainhome.launcher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.UserHandle

/**
 * Shared helper for launching an activity safely and handling missing/uninstalled apps.
 */
object AppLauncher {

    fun launch(context: Context, componentName: ComponentName, userHandle: UserHandle): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        return try {
            if (launcherApps != null) {
                launcherApps.startMainActivity(componentName, userHandle, null, null)
                true
            } else {
                launchViaIntent(context, componentName)
            }
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun launchViaIntent(context: Context, componentName: ComponentName): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = componentName
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
