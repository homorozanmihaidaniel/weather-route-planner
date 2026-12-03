package com.example.myapplication.application.services

import com.example.myapplication.domain.entities.AutobuzLive
import kotlin.math.*

/**
 * Calculează și păstrează direcția de deplasare (bearing în grade, 0° = Nord, sens orar)
 * pentru autobuzele live pe baza pozițiilor GPS succesive atunci când feed-ul nu furnizează `direction`.
 */
class BusHeadingTracker(
    private val minDisplacementMeters: Double = 4.0
) {
    private data class TrackedState(
        val anchorLat: Double,
        val anchorLon: Double,
        val bearingDegrees: Double
    )

    private val trackedByVehicleId = mutableMapOf<String, TrackedState>()

    fun resolveHeadings(buses: List<AutobuzLive>): List<AutobuzLive> {
        return buses.map { bus ->
            val explicitBearing = bus.directieGrade
                ?.takeIf { it.isFinite() }
                ?.let { normalizeDegrees(it) }

            if (explicitBearing != null) {
                trackedByVehicleId[bus.vehicleId] = TrackedState(
                    anchorLat = bus.latitudine,
                    anchorLon = bus.longitudine,
                    bearingDegrees = explicitBearing
                )
                bus.copy(directieGrade = explicitBearing)
            } else {
                val prev = trackedByVehicleId[bus.vehicleId]
                val resolvedBearing = if (prev == null) {
                    trackedByVehicleId[bus.vehicleId] = TrackedState(
                        anchorLat = bus.latitudine,
                        anchorLon = bus.longitudine,
                        bearingDegrees = 0.0
                    )
                    0.0
                } else {
                    val movedMeters = haversineMeters(
                        prev.anchorLat, prev.anchorLon,
                        bus.latitudine, bus.longitudine
                    )
                    if (movedMeters >= minDisplacementMeters) {
                        val newBearing = computeBearingDegrees(
                            prev.anchorLat, prev.anchorLon,
                            bus.latitudine, bus.longitudine
                        )
                        trackedByVehicleId[bus.vehicleId] = TrackedState(
                            anchorLat = bus.latitudine,
                            anchorLon = bus.longitudine,
                            bearingDegrees = newBearing
                        )
                        newBearing
                    } else {
                        prev.bearingDegrees
                    }
                }
                bus.copy(directieGrade = resolvedBearing)
            }
        }
    }

    fun clear() {
        trackedByVehicleId.clear()
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        fun normalizeDegrees(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

        fun computeBearingDegrees(
            lat1Deg: Double,
            lon1Deg: Double,
            lat2Deg: Double,
            lon2Deg: Double
        ): Double {
            val lat1 = Math.toRadians(lat1Deg)
            val lat2 = Math.toRadians(lat2Deg)
            val dLon = Math.toRadians(lon2Deg - lon1Deg)
            val y = sin(dLon) * cos(lat2)
            val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
            return normalizeDegrees(Math.toDegrees(atan2(y, x)))
        }

        fun haversineMeters(
            lat1Deg: Double,
            lon1Deg: Double,
            lat2Deg: Double,
            lon2Deg: Double
        ): Double {
            val dLat = Math.toRadians(lat2Deg - lat1Deg)
            val dLon = Math.toRadians(lon2Deg - lon1Deg)
            val lat1 = Math.toRadians(lat1Deg)
            val lat2 = Math.toRadians(lat2Deg)
            val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return EARTH_RADIUS_METERS * c
        }
    }
}
