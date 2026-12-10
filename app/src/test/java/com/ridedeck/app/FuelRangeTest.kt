package com.ridedeck.app

import com.ridedeck.app.data.FuelRangeMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelRangeTest {
    @Test
    fun calculatesAccurateRangeFromFuelAndMileage() {
        assertEquals(350, FuelRangeMath.calculateRemainingRangeKm(10f, 35f))
        assertEquals(0, FuelRangeMath.calculateRemainingRangeKm(0f, 35f))
        assertEquals(0, FuelRangeMath.calculateRemainingRangeKm(5f, 0f))
    }

    @Test
    fun deductsFuelCorrectlyForDistanceAndClamps() {
        val remaining = FuelRangeMath.deductFuelForDistance(
            currentFuelLiters = 10f,
            deltaKm = 35f,
            averageMileageKmPerL = 35f,
            tankMaxCapacityLiters = 15f,
        )
        assertEquals(9f, remaining, 0.001f)

        val clamped = FuelRangeMath.deductFuelForDistance(
            currentFuelLiters = 0.5f,
            deltaKm = 100f,
            averageMileageKmPerL = 35f,
            tankMaxCapacityLiters = 15f,
        )
        assertEquals(0f, clamped, 0.001f)
    }

    @Test
    fun detectsReserveLowAt40KmOr20Percent() {
        assertTrue(FuelRangeMath.isReserveLow(remainingRangeKm = 40, currentFuelLiters = 5f, tankMaxCapacityLiters = 15f))
        assertTrue(FuelRangeMath.isReserveLow(remainingRangeKm = 90, currentFuelLiters = 3f, tankMaxCapacityLiters = 15f))
        assertFalse(FuelRangeMath.isReserveLow(remainingRangeKm = 140, currentFuelLiters = 4f, tankMaxCapacityLiters = 15f))
    }
}
