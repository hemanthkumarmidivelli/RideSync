package com.ridedeck.app

import com.ridedeck.app.data.LeanMath
import com.ridedeck.app.data.LeanState
import org.junit.Assert.assertEquals
import org.junit.Test

class LeanMathTest {
    @Test
    fun subtractsZeroMountOffsetAndClamps() {
        val zero = Math.toRadians(5.0).toFloat()
        val raw = Math.toRadians(23.0).toFloat()
        assertEquals(18f, LeanMath.computeRelativeLeanDeg(raw, zero), 0.1f)

        val extreme = Math.toRadians(80.0).toFloat()
        assertEquals(65f, LeanMath.computeRelativeLeanDeg(extreme, 0f), 0.01f)
    }

    @Test
    fun tracksPeakLeftAndRightAngles() {
        var state = LeanState()
        state = LeanMath.updatePeaks(state, -18f)
        state = LeanMath.updatePeaks(state, 22f)
        state = LeanMath.updatePeaks(state, -10f)
        assertEquals(18f, state.peakLeftDeg, 0.01f)
        assertEquals(22f, state.peakRightDeg, 0.01f)
        assertEquals(-10f, state.currentDeg, 0.01f)
    }
}
