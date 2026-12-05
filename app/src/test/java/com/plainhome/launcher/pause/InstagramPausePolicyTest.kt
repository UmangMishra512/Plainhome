package com.plainhome.launcher.pause

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramPausePolicyTest {

    @Test
    fun identifiesOfficialInstagramPackageOnly() {
        assertTrue(InstagramPausePolicy.isTargetPackage("com.instagram.android"))
        assertFalse(InstagramPausePolicy.isTargetPackage("com.example.fake"))
        assertFalse(InstagramPausePolicy.isTargetPackage("Instagram"))
    }

    @Test
    fun pausesOnlyWhenEnabledAndTargetPackage() {
        assertTrue(InstagramPausePolicy.shouldPauseBeforeLaunch("com.instagram.android", pauseEnabled = true))
        assertFalse(InstagramPausePolicy.shouldPauseBeforeLaunch("com.instagram.android", pauseEnabled = false))
        assertFalse(InstagramPausePolicy.shouldPauseBeforeLaunch("com.android.camera", pauseEnabled = true))
    }

    @Test
    fun elapsedTimeComputesRemainingWithoutBypassOrNegativeValues() {
        val deadline = InstagramPausePolicy.computeDeadlineElapsedMs(startElapsedMs = 10_000L)
        assertEquals(12_000L, deadline)
        assertEquals(2_000L, InstagramPausePolicy.remainingMillis(deadline, nowElapsedMs = 10_000L))
        assertEquals(750L, InstagramPausePolicy.remainingMillis(deadline, nowElapsedMs = 11_250L))
        assertEquals(0L, InstagramPausePolicy.remainingMillis(deadline, nowElapsedMs = 12_000L))
        assertEquals(0L, InstagramPausePolicy.remainingMillis(deadline, nowElapsedMs = 15_000L))
    }
}
