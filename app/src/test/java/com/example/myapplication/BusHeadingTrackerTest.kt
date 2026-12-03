package com.example.myapplication

import com.example.myapplication.application.services.BusHeadingTracker
import com.example.myapplication.domain.entities.AutobuzLive
import org.junit.Assert.*
import org.junit.Test

class BusHeadingTrackerTest {

    private fun bus(
        id: String = "MS431",
        lat: Double,
        lon: Double,
        dir: Double? = null
    ) = AutobuzLive(
        vehicleId = id,
        linie = "6",
        latitudine = lat,
        longitudine = lon,
        culoareHex = "#EA580C",
        directieGrade = dir
    )

    @Test
    fun computeBearing_cardinalDirectionsAreAccurate() {
        val north = BusHeadingTracker.computeBearingDegrees(46.5400, 24.5500, 46.5410, 24.5500)
        val east = BusHeadingTracker.computeBearingDegrees(46.5400, 24.5500, 46.5400, 24.5510)
        val south = BusHeadingTracker.computeBearingDegrees(46.5410, 24.5500, 46.5400, 24.5500)
        val west = BusHeadingTracker.computeBearingDegrees(46.5400, 24.5510, 46.5400, 24.5500)

        assertTrue(north < 1.0 || north > 359.0)
        assertEquals(90.0, east, 1.0)
        assertEquals(180.0, south, 1.0)
        assertEquals(270.0, west, 1.0)
    }

    @Test
    fun resolveHeadings_tracksMovementAndIgnoresStationaryJitter() {
        val tracker = BusHeadingTracker(minDisplacementMeters = 4.0)

        // Primul poll: direcție inițială 0°
        val p1 = tracker.resolveHeadings(listOf(bus(lat = 46.54000, lon = 24.55000)))
        assertEquals(0.0, p1[0].directieGrade!!, 0.01)

        // Deplasare ~76m spre Est -> trebuie să devină ~90°
        val p2 = tracker.resolveHeadings(listOf(bus(lat = 46.54000, lon = 24.55100)))
        assertEquals(90.0, p2[0].directieGrade!!, 1.0)

        // Jitter foarte mic (< 2m) spre Sud-Vest -> trebuie să păstreze 90°
        val p3 = tracker.resolveHeadings(listOf(bus(lat = 46.53999, lon = 24.55099)))
        assertEquals(90.0, p3[0].directieGrade!!, 1.0)

        // Deplasare mare spre Sud (~111m) -> trebuie să devină ~180°
        val p4 = tracker.resolveHeadings(listOf(bus(lat = 46.53900, lon = 24.55100)))
        assertEquals(180.0, p4[0].directieGrade!!, 1.0)
    }

    @Test
    fun resolveHeadings_usesExplicitDirectionWhenProvided() {
        val tracker = BusHeadingTracker()
        val p1 = tracker.resolveHeadings(listOf(bus(lat = 46.5400, lon = 24.5500, dir = 245.5)))
        assertEquals(245.5, p1[0].directieGrade!!, 0.01)
    }
}
