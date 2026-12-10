package com.ridedeck.app

import com.ridedeck.app.data.GpxBuilder
import com.ridedeck.app.data.GpxPoint
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxExporterTest {
    @Test
    fun generatesValidEscapedGpx11Xml() {
        val xml = GpxBuilder.buildGpx(
            trackName = "Morning & Coffee Ride",
            points = listOf(
                GpxPoint(12.9716, 77.5946, 1700000000000L),
                GpxPoint(12.9726, 77.5956, 1700000005000L),
            ),
        )
        assertTrue(xml.contains("<gpx version=\"1.1\""))
        assertTrue(xml.contains("<name>Morning &amp; Coffee Ride</name>"))
        assertTrue(xml.contains("lat=\"12.971600\" lon=\"77.594600\""))
        assertTrue(xml.contains("</gpx>"))
    }
}
