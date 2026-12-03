package com.example.myapplication.infrastructure.api

import java.net.HttpURLConnection
import java.net.URL

open class TransportLocalApi {
    companion object {
        const val LIVE_JOURNEYS_URL = "https://live.transportlocal.ro/journeys.json"
    }

    open fun fetchLiveJourneysJson(): String? {
        val url = URL(LIVE_JOURNEYS_URL)
        val conn = url.openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 8000
            conn.useCaches = false
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "WeatherRoutePlanner/1.0")
            conn.connect()

            val responseCode = conn.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw Exception("HTTP code $responseCode")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
