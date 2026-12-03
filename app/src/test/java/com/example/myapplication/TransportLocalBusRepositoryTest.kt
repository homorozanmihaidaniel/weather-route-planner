package com.example.myapplication

import com.example.myapplication.infrastructure.api.TransportLocalApi
import com.example.myapplication.infrastructure.repositories.TransportLocalBusRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TransportLocalBusRepositoryTest {

    @Test
    fun parseJourneysJson_extractsActiveServingBusesAndFiltersInactive() {
        val sampleJson = """
            {
              "journeys": [
                {
                  "vehicle_id": "MS431",
                  "route": "6",
                  "lat": 46.54043,
                  "lon": 24.55714,
                  "speed": 34.5,
                  "direction": 120.0,
                  "headsign": "Unirii - Tudor",
                  "timestamp": "2026-12-03T13:04:00.7959760Z",
                  "position_source": "thoreb",
                  "schedule": {
                    "stop_name": "Piața Trandafirilor",
                    "delay_seconds": 45
                  }
                },
                {
                  "vehicle_id": "MS104",
                  "route": "0",
                  "lat": 46.53584,
                  "lon": 24.53711,
                  "headsign": null
                },
                {
                  "vehicle_id": "MS200",
                  "route": "12",
                  "lat": 46.541,
                  "lon": 24.551,
                  "headsign": "RETRAS LA GARAJ"
                },
                {
                  "vehicle_id": "MS310",
                  "route": "102",
                  "lat": 46.55814,
                  "lon": 24.57617,
                  "speed": null,
                  "headsign": null,
                  "schedule": { "stop_name": null, "delay_seconds": null }
                },
                {
                  "vehicle_id": "MS999",
                  "route": "4",
                  "lat": 0.0,
                  "lon": 24.55
                }
              ]
            }
        """.trimIndent()

        val buses = TransportLocalBusRepositoryImpl.parseJourneysJson(sampleJson)
        assertEquals(2, buses.size)

        val bus1 = buses[0]
        assertEquals("MS431", bus1.vehicleId)
        assertEquals("6", bus1.linie)
        assertEquals(46.54043, bus1.latitudine, 0.00001)
        assertEquals(24.55714, bus1.longitudine, 0.00001)
        assertEquals("#EA580C", bus1.culoareHex)
        assertEquals(34.5, bus1.vitezaKmh!!, 0.01)
        assertEquals("Unirii - Tudor", bus1.destinatie)
        assertEquals("Piața Trandafirilor", bus1.statieCurenta)
        assertEquals(45, bus1.intarziereSecunde)

        val bus2 = buses[1]
        assertEquals("MS310", bus2.vehicleId)
        assertEquals("10B", bus2.linie)
        assertNull(bus2.vitezaKmh)
        assertNull(bus2.statieCurenta)
    }

    @Test
    fun parseJourneysJson_handlesMalformedAndEmptyInput() {
        assertTrue(TransportLocalBusRepositoryImpl.parseJourneysJson("").isEmpty())
        assertTrue(TransportLocalBusRepositoryImpl.parseJourneysJson("{not valid json").isEmpty())
        assertTrue(TransportLocalBusRepositoryImpl.parseJourneysJson("{\"journeys\":[]}").isEmpty())
    }

    @Test
    fun getLiveBuses_delegatesToApi() = runBlocking {
        val fakeApi = object : TransportLocalApi() {
            override fun fetchLiveJourneysJson(): String {
                return """{"journeys":[{"vehicle_id":"MS101","route":"2b","lat":46.52336,"lon":24.51927}]}"""
            }
        }
        val repo = TransportLocalBusRepositoryImpl(fakeApi)
        val result = repo.getLiveBuses()
        assertEquals(1, result.size)
        assertEquals("2B", result[0].linie)
        assertEquals("#0D9488", result[0].culoareHex)
    }
}
