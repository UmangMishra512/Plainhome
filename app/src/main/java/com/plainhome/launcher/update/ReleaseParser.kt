package com.plainhome.launcher.update

import org.json.JSONException
import org.json.JSONObject
import java.net.URI
import java.util.Locale

/**
 * Pure parsing, semantic version comparison, and download URL validation for GitHub Releases.
 */
object ReleaseParser {

    fun normalizeVersionName(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun parseVersionParts(rawVersion: String): List<Int>? {
        val core = normalizeVersionName(rawVersion).substringBefore('-').trim()
        if (core.isEmpty()) return null
        val segments = core.split('.')
        val parts = ArrayList<Int>(segments.size)
        for (segment in segments) {
            val number = segment.toIntOrNull() ?: return null
            if (number < 0) return null
            parts.add(number)
        }
        return parts
    }

    fun isNewerVersion(remoteTagOrVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTagOrVersion) ?: return false
        val currentParts = parseVersionParts(currentVersion) ?: return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun isAllowedDownloadUrl(url: String): Boolean {
        val parsed = try {
            URI(url)
        } catch (_: IllegalArgumentException) {
            return false
        }
        if (!parsed.scheme.equals("https", ignoreCase = true)) return false
        val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
        return host == "github.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    fun parseLatestRelease(jsonText: String): ReleaseInfo? {
        val root = try {
            JSONObject(jsonText)
        } catch (_: JSONException) {
            return null
        }

        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
            return null
        }

        val tagName = root.optString("tag_name", "").trim()
        if (tagName.isEmpty() || parseVersionParts(tagName) == null) {
            return null
        }

        val assets = root.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val downloadUrl = asset.optString("browser_download_url", "").trim()
            if (name.endsWith(".apk", ignoreCase = true) && isAllowedDownloadUrl(downloadUrl)) {
                return ReleaseInfo(
                    tagName = tagName,
                    versionName = normalizeVersionName(tagName),
                    apkDownloadUrl = downloadUrl
                )
            }
        }
        return null
    }
}
