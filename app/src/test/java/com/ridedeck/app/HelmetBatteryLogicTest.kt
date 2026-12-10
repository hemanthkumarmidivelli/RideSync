package com.ridedeck.app

import com.ridedeck.app.data.HelmetBatteryMath
import com.ridedeck.app.data.HelmetBatteryTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelmetBatteryLogicTest {
    @Test
    fun mapsBatteryPercentagesToCorrectColorTiers() {
        assertEquals(HelmetBatteryTier.GREEN, HelmetBatteryMath.tierFor(true, 100))
        assertEquals(HelmetBatteryTier.GREEN, HelmetBatteryMath.tierFor(true, 60))
        assertEquals(HelmetBatteryTier.AMBER, HelmetBatteryMath.tierFor(true, 59))
        assertEquals(HelmetBatteryTier.AMBER, HelmetBatteryMath.tierFor(true, 25))
        assertEquals(HelmetBatteryTier.RED, HelmetBatteryMath.tierFor(true, 24))
        assertEquals(HelmetBatteryTier.DISCONNECTED, HelmetBatteryMath.tierFor(false, 85))
        assertEquals(HelmetBatteryTier.DISCONNECTED, HelmetBatteryMath.tierFor(true, null))
    }

    @Test
    fun enforcesTapActionClickabilityRules() {
        assertTrue(HelmetBatteryMath.isPillClickable(alwaysEnabled = true, isConnected = true))
        assertTrue(HelmetBatteryMath.isPillClickable(alwaysEnabled = false, isConnected = false))
        assertFalse(HelmetBatteryMath.isPillClickable(alwaysEnabled = false, isConnected = true))
    }
}
