package com.example.myapplication.application.services

import com.example.myapplication.domain.entities.AutobuzLive

/**
 * Interpolează lin (cu viteză constantă pe interval) poziția și orientarea autobuzelor
 * între coordonatele din poll-ul anterior și cele noi, evitând teleportarea pe hartă.
 */
class BusPositionInterpolator(
    private val maxSmoothDistanceMeters: Double = 600.0
) {
    private data class BusTrack(
        val startLat: Double,
        val startLon: Double,
        val startBearing: Double,
        val targetBus: AutobuzLive,
        val startTimeMs: Long,
        val endTimeMs: Long
    ) {
        fun sampleAt(nowMs: Long): AutobuzLive {
            val duration = (endTimeMs - startTimeMs).coerceAtLeast(1L)
            val t = if (nowMs >= endTimeMs) {
                1.0
            } else {
                ((nowMs - startTimeMs).toDouble() / duration.toDouble()).coerceIn(0.0, 1.0)
            }
            if (t >= 1.0) return targetBus

            val lat = startLat + (targetBus.latitudine - startLat) * t
            val lon = startLon + (targetBus.longitudine - startLon) * t
            val targetBearing = targetBus.directieGrade ?: startBearing
            val bearing = interpolateAngleDegrees(startBearing, targetBearing, t)

            return targetBus.copy(
                latitudine = lat,
                longitudine = lon,
                directieGrade = bearing
            )
        }
    }

    private val tracks = mutableMapOf<String, BusTrack>()

    @Synchronized
    fun updateTargets(
        buses: List<AutobuzLive>,
        nowMs: Long,
        transitionDurationMs: Long = 3_000L
    ) {
        val duration = transitionDurationMs.coerceAtLeast(1L)
        val activeIds = HashSet<String>(buses.size)

        for (bus in buses) {
            activeIds.add(bus.vehicleId)
            val existing = tracks[bus.vehicleId]
            val targetBearing = bus.directieGrade ?: 0.0

            if (existing == null) {
                tracks[bus.vehicleId] = BusTrack(
                    startLat = bus.latitudine,
                    startLon = bus.longitudine,
                    startBearing = targetBearing,
                    targetBus = bus,
                    startTimeMs = nowMs,
                    endTimeMs = nowMs
                )
            } else {
                val current = existing.sampleAt(nowMs)
                val currentBearing = current.directieGrade ?: targetBearing
                val distanceMeters = BusHeadingTracker.haversineMeters(
                    current.latitudine,
                    current.longitudine,
                    bus.latitudine,
                    bus.longitudine
                )

                val angleDiff = shortestAngleDiffDegrees(currentBearing, targetBearing)
                val shouldSnap = distanceMeters > maxSmoothDistanceMeters ||
                    (distanceMeters < 0.2 && kotlin.math.abs(angleDiff) < 1.0)

                tracks[bus.vehicleId] = if (shouldSnap) {
                    BusTrack(
                        startLat = bus.latitudine,
                        startLon = bus.longitudine,
                        startBearing = targetBearing,
                        targetBus = bus,
                        startTimeMs = nowMs,
                        endTimeMs = nowMs
                    )
                } else {
                    BusTrack(
                        startLat = current.latitudine,
                        startLon = current.longitudine,
                        startBearing = currentBearing,
                        targetBus = bus,
                        startTimeMs = nowMs,
                        endTimeMs = nowMs + duration
                    )
                }
            }
        }

        tracks.keys.retainAll(activeIds)
    }

    @Synchronized
    fun snapshotAt(nowMs: Long): List<AutobuzLive> {
        return tracks.values.map { it.sampleAt(nowMs) }
    }

    @Synchronized
    fun sampleVehicleAt(vehicleId: String, nowMs: Long): AutobuzLive? {
        return tracks[vehicleId]?.sampleAt(nowMs)
    }

    @Synchronized
    fun hasActiveAnimations(nowMs: Long): Boolean {
        return tracks.values.any { nowMs < it.endTimeMs }
    }

    @Synchronized
    fun clear() {
        tracks.clear()
    }

    companion object {
        fun shortestAngleDiffDegrees(startDeg: Double, endDeg: Double): Double {
            val start = BusHeadingTracker.normalizeDegrees(startDeg)
            val end = BusHeadingTracker.normalizeDegrees(endDeg)
            var diff = end - start
            if (diff > 180.0) diff -= 360.0
            if (diff < -180.0) diff += 360.0
            return diff
        }

        fun interpolateAngleDegrees(startDeg: Double, endDeg: Double, t: Double): Double {
            val diff = shortestAngleDiffDegrees(startDeg, endDeg)
            return BusHeadingTracker.normalizeDegrees(startDeg + diff * t)
        }
    }
}
