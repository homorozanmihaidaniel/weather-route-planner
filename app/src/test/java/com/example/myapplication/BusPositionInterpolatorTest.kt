package com.example.myapplication

import com.example.myapplication.application.services.BusPositionInterpolator
import com.example.myapplication.domain.entities.AutobuzLive
import org.junit.Assert.*
import org.junit.Test

class BusPositionInterpolatorTest {

    private fun bus(
        id: String = "MS431",
        lat: Double,
        lon: Double,
        dir: Double = 0.0
    ) = AutobuzLive(
        vehicleId = id,
        linie = "6",
        latitudine = lat,
        longitudine = lon,
        culoareHex = "#EA580C",
        directieGrade = dir
    )

    @Test
    fun updateTargets_interpolatesLinearlyAcrossDuration() {
        val interpolator = BusPositionInterpolator()

        // T = 0: punct inițial
        interpolator.updateTargets(listOf(bus(lat = 46.5400, lon = 24.5500, dir = 350.0)), nowMs = 1_000L)
        assertFalse(interpolator.hasActiveAnimations(1_000L))

        // T = 1000: țintă nouă (~30m spre Nord-Est), durată 3000ms
        interpolator.updateTargets(
            listOf(bus(lat = 46.5403, lon = 24.5503, dir = 10.0)),
            nowMs = 1_000L,
            transitionDurationMs = 3_000L
        )
        assertTrue(interpolator.hasActiveAnimations(1_000L))

        // La jumătatea intervalului (T = 2500 -> t = 0.5)
        val mid = interpolator.snapshotAt(2_500L).single()
        assertEquals(46.54015, mid.latitudine, 0.000001)
        assertEquals(24.55015, mid.longitudine, 0.000001)
        // Cel mai scurt arc între 350° și 10° la t=0.5 este 0° (sau 360°)
        assertTrue(mid.directieGrade!! < 0.1 || mid.directieGrade!! > 359.9)

        // La final (T = 4000 -> t = 1.0)
        val end = interpolator.snapshotAt(4_000L).single()
        assertEquals(46.5403, end.latitudine, 0.000001)
        assertEquals(24.5503, end.longitudine, 0.000001)
        assertEquals(10.0, end.directieGrade!!, 0.01)
        assertFalse(interpolator.hasActiveAnimations(4_000L))
    }

    @Test
    fun updateTargets_startsNewSegmentFromCurrentVisualPosition() {
        val interpolator = BusPositionInterpolator()
        interpolator.updateTargets(listOf(bus(lat = 46.5400, lon = 24.5500, dir = 90.0)), nowMs = 0L)
        interpolator.updateTargets(listOf(bus(lat = 46.5400, lon = 24.5510, dir = 90.0)), nowMs = 0L, transitionDurationMs = 3_000L)

        // Poll nou sosește la jumătate (1500ms), când autobuzul este vizual la lon = 24.5505
        interpolator.updateTargets(listOf(bus(lat = 46.5400, lon = 24.5515, dir = 90.0)), nowMs = 1_500L, transitionDurationMs = 3_000L)

        // Chiar la 1500ms nu trebuie să sară înapoi la 24.5500 sau înainte la 24.5510
        val atSwitch = interpolator.snapshotAt(1_500L).single()
        assertEquals(24.5505, atSwitch.longitudine, 0.000001)

        // La 3000ms (jumătate din noul segment 24.5505 -> 24.5515) trebuie să fie la 24.5510
        val midSecond = interpolator.snapshotAt(3_000L).single()
        assertEquals(24.5510, midSecond.longitudine, 0.000001)
    }

    @Test
    fun updateTargets_snapsOnLargeTeleport() {
        val interpolator = BusPositionInterpolator(maxSmoothDistanceMeters = 600.0)
        interpolator.updateTargets(listOf(bus(lat = 46.5400, lon = 24.5500)), nowMs = 0L)

        // Salt > 1 km
        interpolator.updateTargets(listOf(bus(lat = 46.5550, lon = 24.5500)), nowMs = 3_000L)
        assertFalse(interpolator.hasActiveAnimations(3_000L))
        val snapped = interpolator.snapshotAt(3_000L).single()
        assertEquals(46.5550, snapped.latitudine, 0.000001)
    }
}
