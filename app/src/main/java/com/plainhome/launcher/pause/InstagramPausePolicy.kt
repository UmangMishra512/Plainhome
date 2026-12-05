package com.plainhome.launcher.pause

/**
 * Single source of truth for Instagram pause identification and wait duration.
 */
object InstagramPausePolicy {

    /** Official Android package identifier for Instagram (never matched by display label). */
    const val INSTAGRAM_PACKAGE_NAME = "com.instagram.android"

    /**
     * Starting wait duration before "Open Instagram" becomes active.
     * Adjust this constant to tune the pause length after trying the launcher.
     */
    const val PAUSE_DURATION_MS = 2_000L

    fun isTargetPackage(packageName: String): Boolean =
        packageName == INSTAGRAM_PACKAGE_NAME

    fun shouldPauseBeforeLaunch(packageName: String, pauseEnabled: Boolean): Boolean =
        pauseEnabled && isTargetPackage(packageName)

    fun computeDeadlineElapsedMs(startElapsedMs: Long): Long =
        startElapsedMs + PAUSE_DURATION_MS

    fun remainingMillis(deadlineElapsedMs: Long, nowElapsedMs: Long): Long =
        (deadlineElapsedMs - nowElapsedMs).coerceAtLeast(0L)
}
