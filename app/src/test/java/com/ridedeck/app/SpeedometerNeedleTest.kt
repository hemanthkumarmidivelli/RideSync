package com.ridedeck.app

import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedometerNeedleTest {
    @Test
    fun riderProStateDefaultsSpeedometerNeedleToTrue() {
        val state = RiderProState()
        assertTrue(state.speedometerNeedleEnabled)
    }
}
