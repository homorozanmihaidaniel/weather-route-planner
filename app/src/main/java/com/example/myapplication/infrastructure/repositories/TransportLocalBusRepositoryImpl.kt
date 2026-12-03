package com.example.myapplication.infrastructure.repositories

import com.example.myapplication.application.interfaces.IBusRepository
import com.example.myapplication.domain.entities.AutobuzLive
import com.example.myapplication.infrastructure.api.TransportLocalApi
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

class TransportLocalBusRepositoryImpl(
    private val api: TransportLocalApi = TransportLocalApi()
) : IBusRepository {

    override suspend fun getLiveBuses(): List<AutobuzLive> {
        val rawJson = api.fetchLiveJourneysJson() ?: return emptyList()
        return parseJourneysJson(rawJson)
    }

    companion object {
        private val VALID_ROUTE_REGEX = Regex("^[1-9]\\d{0,2}[A-Z]?$")

        private val NON_SERVING_ROUTES = setOf("0", "NULL", "NO_", "", "-", "N/A")

        private val NON_SERVING_HEADSIGN_MARKERS = listOf(
            "NU TRANSPORT",
            "RETRAS",
            "GARAJ",
            "DEFECT"
        )

        private val ROUTE_ALIASES = mapOf(
            "202" to "2B",
            "302" to "30B",
            "232" to "23B",
            "102" to "10B"
        )

        private val ROUTE_PALETTE = mapOf(
            "1" to "#2563EB",
            "2B" to "#0D9488",
            "2E" to "#0891B2",
            "3" to "#16A34A",
            "4" to "#DC2626",
            "5" to "#9333EA",
            "6" to "#EA580C",
            "7" to "#0284C7",
            "9" to "#C026D3",
            "10" to "#4F46E5",
            "10B" to "#6366F1",
            "11" to "#059669",
            "12" to "#D97706",
            "14" to "#E11D48",
            "15" to "#7C3AED",
            "16" to "#15803D",
            "16C" to "#166534",
            "17" to "#B91C1C",
            "18" to "#1D4ED8",
            "19" to "#A21CAF",
            "19L" to "#86198F",
            "19P" to "#701A75",
            "20" to "#0369A1",
            "21" to "#B45309",
            "22" to "#0F766E",
            "23" to "#BE123C",
            "23B" to "#9F1239",
            "26" to "#4338CA",
            "27" to "#047857",
            "30" to "#C2410C",
            "30B" to "#9A3412",
            "32" to "#6D28D9",
            "42" to "#374151",
            "43" to "#1E40AF",
            "44" to "#115E59"
        )

        private val FALLBACK_PALETTE = listOf(
            "#2563EB", "#DC2626", "#16A34A", "#9333EA",
            "#EA580C", "#0891B2", "#C026D3", "#4F46E5"
        )

        fun normalizeRouteName(rawRoute: String?): String {
            val trimmed = rawRoute?.trim()?.uppercase() ?: return ""
            return ROUTE_ALIASES[trimmed] ?: trimmed
        }

        fun getRouteColorHex(routeName: String): String {
            val key = routeName.trim().uppercase()
            ROUTE_PALETTE[key]?.let { return it }
            var hash = 0L
            for (ch in key) {
                hash = (hash * 31L + ch.code) and 0xFFFFFFFFL
            }
            val index = (hash % FALLBACK_PALETTE.size).toInt()
            return FALLBACK_PALETTE[index]
        }

        fun parseJourneysJson(jsonText: String): List<AutobuzLive> {
            if (jsonText.isBlank()) return emptyList()
            return try {
                val root = JsonParser.parseString(jsonText)
                if (!root.isJsonObject) return emptyList()
                val journeysEl = root.asJsonObject.get("journeys") ?: return emptyList()
                if (!journeysEl.isJsonArray) return emptyList()

                val result = mutableListOf<AutobuzLive>()
                val seenIds = mutableSetOf<String>()

                for (elem in journeysEl.asJsonArray) {
                    if (!elem.isJsonObject) continue
                    val obj = elem.asJsonObject

                    val vehicleId = obj.optString("vehicle_id")?.trim().orEmpty()
                    if (vehicleId.isEmpty() || !seenIds.add(vehicleId)) continue

                    val route = normalizeRouteName(obj.optString("route"))
                    if (route in NON_SERVING_ROUTES || !VALID_ROUTE_REGEX.matches(route)) {
                        continue
                    }

                    val headsign = obj.optString("headsign")?.trim()?.takeIf { it.isNotEmpty() }
                    val headsignUpper = headsign?.uppercase().orEmpty()
                    if (NON_SERVING_HEADSIGN_MARKERS.any { headsignUpper.contains(it) }) {
                        continue
                    }

                    val lat = obj.optDouble("lat") ?: continue
                    val lon = obj.optDouble("lon") ?: continue
                    if (!lat.isFinite() || !lon.isFinite() || lat == 0.0 || lon == 0.0) continue
                    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue

                    val speed = obj.optDouble("speed")?.takeIf { it.isFinite() && it >= 0.0 }
                    val direction = obj.optDouble("direction")?.takeIf { it.isFinite() }
                    val gpsTimestamp = obj.optString("gps_timestamp")?.trim()?.takeIf { it.isNotEmpty() }
                    val timestamp = gpsTimestamp ?: obj.optString("timestamp")?.trim()?.takeIf { it.isNotEmpty() }
                    val positionSource = obj.optString("position_source")?.trim()?.takeIf { it.isNotEmpty() }

                    val scheduleObj = obj.get("schedule")?.takeIf { it.isJsonObject }?.asJsonObject
                    val stopName = scheduleObj?.optString("stop_name")?.trim()?.takeIf { it.isNotEmpty() }
                    val delaySeconds = scheduleObj?.optInt("delay_seconds")

                    result.add(
                        AutobuzLive(
                            vehicleId = vehicleId,
                            linie = route,
                            latitudine = lat,
                            longitudine = lon,
                            culoareHex = getRouteColorHex(route),
                            vitezaKmh = speed,
                            directieGrade = direction,
                            destinatie = headsign,
                            timestampUtc = timestamp,
                            sursaPozitie = positionSource,
                            statieCurenta = stopName,
                            intarziereSecunde = delaySeconds
                        )
                    )
                }

                result
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun JsonObject.optString(key: String): String? {
            val el: JsonElement = get(key) ?: return null
            if (el.isJsonNull || !el.isJsonPrimitive) return null
            return try {
                el.asString
            } catch (_: Exception) {
                null
            }
        }

        private fun JsonObject.optDouble(key: String): Double? {
            val el: JsonElement = get(key) ?: return null
            if (el.isJsonNull || !el.isJsonPrimitive) return null
            return try {
                el.asDouble
            } catch (_: Exception) {
                null
            }
        }

        private fun JsonObject.optInt(key: String): Int? {
            val el: JsonElement = get(key) ?: return null
            if (el.isJsonNull || !el.isJsonPrimitive) return null
            return try {
                el.asInt
            } catch (_: Exception) {
                null
            }
        }
    }
}
