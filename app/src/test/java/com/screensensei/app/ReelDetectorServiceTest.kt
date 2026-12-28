package com.screensensei.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelDetectorServiceTest {

    private val ig = ReelDetectorService.INSTAGRAM
    private val yt = ReelDetectorService.YOUTUBE
    private val launcher = "com.android.launcher3"

    @Test
    fun armsWhenTargetAppOpens() {
        assertEquals(ig, ReelDetectorService.nextArmedPackage(null, ig, ig))
        assertEquals(yt, ReelDetectorService.nextArmedPackage(null, yt, yt))
    }

    @Test
    fun staysDisarmedOnUnrelatedApp() {
        assertNull(ReelDetectorService.nextArmedPackage(null, launcher, launcher))
        assertNull(ReelDetectorService.nextArmedPackage(null, "com.android.systemui", launcher))
    }

    @Test
    fun switchesDirectlyBetweenTargetApps() {
        assertEquals(yt, ReelDetectorService.nextArmedPackage(ig, yt, yt))
    }

    @Test
    fun staysArmedOnSystemOverlayOrKeyboard() {
        assertEquals(ig, ReelDetectorService.nextArmedPackage(ig, "com.android.systemui", ig))
        assertEquals(ig, ReelDetectorService.nextArmedPackage(ig, "android", null))
        assertEquals(ig, ReelDetectorService.nextArmedPackage(ig, "com.google.android.inputmethod.latin", ig))
    }

    @Test
    fun disarmsWhenLeavingForAnotherApp() {
        assertNull(ReelDetectorService.nextArmedPackage(ig, launcher, launcher))
        assertNull(ReelDetectorService.nextArmedPackage(ig, "com.android.chrome", null))
    }

    @Test
    fun instagramMarkersTargetOnlyTheReelsPlayer() {
        val ids = ReelDetectorService.playerMarkerViewIds(ig)
        assertTrue("$ig:id/clips_viewer_view_pager" in ids)
        assertFalse(ids.any { it.contains("clips_tab") || it.contains("reel_viewer") || it.contains("reels_tray") })
    }

    @Test
    fun youtubeMarkersTargetOnlyTheShortsPlayer() {
        val ids = ReelDetectorService.playerMarkerViewIds(yt)
        assertTrue("$yt:id/reel_recycler" in ids)
        assertFalse(ids.any { it.contains("reel_time_bar") || it.contains("shelf") })
    }

    @Test
    fun unknownPackageHasNoPlayerMarkers() {
        assertTrue(ReelDetectorService.playerMarkerViewIds(launcher).isEmpty())
    }
}
