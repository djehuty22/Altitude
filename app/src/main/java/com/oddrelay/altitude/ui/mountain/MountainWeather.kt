package com.oddrelay.altitude.ui.mountain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

enum class Weather { CLEAR, SNOW, RAIN, FOG }

/** Sans réseau : brouillard le matin, sinon neige fine en hiver. */
fun defaultWeather(hour: Float): Weather = when {
    hour >= 5f && hour < 9f -> Weather.FOG
    Mountain3DEngine.isWinter -> Weather.SNOW
    else -> Weather.CLEAR
}

/** Météo actuelle de Rimouski, ou null en cas d'échec. */
suspend fun fetchWeather(): Weather? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=48.45&longitude=-68.52&current=weather_code")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            when (JSONObject(body).getJSONObject("current").getInt("weather_code")) {
                45, 48 -> Weather.FOG
                in 71..77, 85, 86 -> Weather.SNOW
                in 51..67, in 80..82, in 95..99 -> Weather.RAIN
                else -> Weather.CLEAR
            }
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

