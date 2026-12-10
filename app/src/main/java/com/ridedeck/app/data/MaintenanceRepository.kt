package com.ridedeck.app.data

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

@Immutable
data class MaintenanceStatus(
    val odometerKm: Float = 0f,
    val chainLubeDue: Boolean = false,
    val chainLubeRemainingKm: Int = 500,
    val oilServiceDue: Boolean = false,
    val oilServiceRemainingKm: Int = 3000,
) {
    val anyDue: Boolean get() = chainLubeDue || oilServiceDue
    val nextBadgeKm: Int? get() = when {
        chainLubeDue -> 0
        oilServiceDue -> 0
        else -> minOf(chainLubeRemainingKm, oilServiceRemainingKm)
    }
}

object MaintenanceMath {
    fun computeStatus(
        odometerKm: Float,
        chainLastResetKm: Float,
        chainIntervalKm: Int,
        oilLastResetKm: Float,
        oilIntervalKm: Int,
    ): MaintenanceStatus {
        val chainElapsed = (odometerKm - chainLastResetKm).coerceAtLeast(0f)
        val oilElapsed = (odometerKm - oilLastResetKm).coerceAtLeast(0f)
        val chainRemaining = (chainIntervalKm - chainElapsed).coerceAtLeast(0f).roundToInt()
        val oilRemaining = (oilIntervalKm - oilElapsed).coerceAtLeast(0f).roundToInt()
        return MaintenanceStatus(
            odometerKm = odometerKm,
            chainLubeDue = chainElapsed >= chainIntervalKm,
            chainLubeRemainingKm = chainRemaining,
            oilServiceDue = oilElapsed >= oilIntervalKm,
            oilServiceRemainingKm = oilRemaining,
        )
    }
}
