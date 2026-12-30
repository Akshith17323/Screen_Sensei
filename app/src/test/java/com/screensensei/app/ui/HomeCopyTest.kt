package com.screensensei.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCopyTest {

    @Test
    fun statusLabelReflectsServiceState() {
        assertEquals("Service active", HomeCopy.serviceStatusLabel(serviceEnabled = true))
        assertEquals("Service off", HomeCopy.serviceStatusLabel(serviceEnabled = false))
    }

    @Test
    fun actionLabelReflectsServiceState() {
        assertEquals("Accessibility settings", HomeCopy.actionLabel(serviceEnabled = true))
        assertEquals("Enable accessibility service", HomeCopy.actionLabel(serviceEnabled = false))
    }

    @Test
    fun landingCopyNamesTheAppAndTheCountWindow() {
        assertEquals("Screen Sensei", HomeCopy.TITLE)
        assertTrue(HomeCopy.HOW_IT_WORKS.contains("2 s"))
    }
}
