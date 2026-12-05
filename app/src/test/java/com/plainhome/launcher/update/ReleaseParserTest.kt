package com.plainhome.launcher.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseParserTest {

    @Test
    fun normalizesAndComparesVersionsNumerically() {
        assertEquals("1.2", ReleaseParser.normalizeVersionName("v1.2"))
        assertEquals(listOf(1, 2, 3), ReleaseParser.parseVersionParts("V1.2.3"))
        assertNull(ReleaseParser.parseVersionParts("not-a-version"))

        assertTrue(ReleaseParser.isNewerVersion("v1.3", "1.2"))
        assertTrue(ReleaseParser.isNewerVersion("v1.10", "1.2"))
        assertTrue(ReleaseParser.isNewerVersion("v1.2.1", "1.2"))
        assertFalse(ReleaseParser.isNewerVersion("v1.2", "1.2"))
        assertFalse(ReleaseParser.isNewerVersion("v1.1", "1.2"))
    }

    @Test
    fun allowsOnlyTrustedGitHubHttpsUrls() {
        assertTrue(
            ReleaseParser.isAllowedDownloadUrl(
                "https://github.com/UmangMishra512/Plainhome/releases/download/v1.3/PlainHome-v1.3.apk"
            )
        )
        assertTrue(
            ReleaseParser.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/app.apk"
            )
        )
        assertFalse(
            ReleaseParser.isAllowedDownloadUrl(
                "http://github.com/UmangMishra512/Plainhome/releases/download/v1.3/PlainHome-v1.3.apk"
            )
        )
        assertFalse(
            ReleaseParser.isAllowedDownloadUrl("https://github.com.evil.com/app.apk")
        )
    }
}
