package com.oddrelay.altitude.ui.mountain

import com.oddrelay.altitude.ui.SunTimes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class Weather { CLEAR, SNOW, RAIN, FOG }

/** Sans réseau : brouillard le matin, sinon neige fine en hiver. */
fun defaultWeather(hour: Float): Weather = when {
    hour >= 5f && hour < 9f -> Weather.FOG
    Mountain3DEngine.isWinter -> Weather.SNOW
    else -> Weather.CLEAR
}

/** Conditions actuelles ; le lever et le coucher sont en heures locales. */
data class LiveConditions(val weather: Weather, val sun: SunTimes?)

/** Conditions à la position donnée, ou null en cas d'échec. */
suspend fun fetchConditions(latitude: Double, longitude: Double): LiveConditions? = withContext(Dispatchers.IO) {
    try {
        // Deux décimales (environ 1 km) suffisent pour la météo
        val url = URL(
            String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                    "&current=weather_code&daily=sunrise,sunset&timezone=auto&forecast_days=1",
                latitude, longitude
            )
        )
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        try {
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val weather = when (root.getJSONObject("current").getInt("weather_code")) {
                45, 48 -> Weather.FOG
                in 71..77, 85, 86 -> Weather.SNOW
                in 51..67, in 80..82, in 95..99 -> Weather.RAIN
                else -> Weather.CLEAR
            }
            LiveConditions(weather, parseSunTimes(root))
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

private fun parseSunTimes(root: JSONObject): SunTimes? = try {
    val daily = root.getJSONObject("daily")
    // Format reçu : 2027-01-01T07:45
    fun hourOf(key: String): Float {
        val time = daily.getJSONArray(key).getString(0).substringAfter('T').split(':')
        return time[0].toInt() + time[1].toInt() / 60f
    }
    SunTimes(hourOf("sunrise"), hourOf("sunset")).takeIf { it.sunset > it.sunrise }
} catch (_: Exception) {
    null
}
