package com.plainhome.launcher.data

import android.content.ComponentName
import android.os.UserHandle

/**
 * Represents a single launchable app entry in the launcher list.
 */
data class AppEntry(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val userHandle: UserHandle
)
