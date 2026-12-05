package com.plainhome.launcher.update

/**
 * Metadata for an installable APK release published on GitHub Releases.
 */
data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val apkDownloadUrl: String
)
