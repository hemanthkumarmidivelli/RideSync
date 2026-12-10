package com.ridedeck.app

import com.ridedeck.app.data.MaintenanceMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceThresholdTest {
    @Test
    fun triggersDueFlagsAtConfiguredIntervals() {
        val status = MaintenanceMath.computeStatus(
            odometerKm = 520f,
            chainLastResetKm = 0f,
            chainIntervalKm = 500,
            oilLastResetKm = 0f,
            oilIntervalKm = 3000,
        )
        assertTrue(status.chainLubeDue)
        assertEquals(0, status.chainLubeRemainingKm)
        assertFalse(status.oilServiceDue)
        assertEquals(2480, status.oilServiceRemainingKm)
        assertTrue(status.anyDue)
    }

    @Test
    fun resetsRemainingDistanceAfterServiceReset() {
        val status = MaintenanceMath.computeStatus(
            odometerKm = 520f,
            chainLastResetKm = 520f,
            chainIntervalKm = 500,
            oilLastResetKm = 0f,
            oilIntervalKm = 3000,
        )
        assertFalse(status.chainLubeDue)
        assertEquals(500, status.chainLubeRemainingKm)
    }
}
