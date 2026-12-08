package com.example.data.weather

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "WeatherTelemetry"

data class LiveWeatherTelemetry(
    val cityDisplay: String,
    val tempCelsius: Int,
    val humidityPercent: Int,
    val aqi: Int,
    val conditionLabel: String,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

class WeatherTelemetryClient(
    clientOverride: OkHttpClient? = null
) {
    private val httpClient: OkHttpClient by lazy {
        clientOverride ?: OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }
    suspend fun fetchForCity(cityQuery: String): Result<LiveWeatherTelemetry> = withContext(Dispatchers.IO) {
        try {
            val cleanCity = cityQuery.trim().substringBefore(",").ifBlank { "Jakarta" }
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
                .addQueryParameter("name", cleanCity)
                .addQueryParameter("count", "1")
                .addQueryParameter("language", "en")
                .addQueryParameter("format", "json")
                .build()

            val geoJson = executeGetJson(geoUrl.toString())
            val results = geoJson.optJSONArray("results")
            val firstMatch = if (results != null && results.length() > 0) results.getJSONObject(0) else null

            val lat = firstMatch?.optDouble("latitude", -6.2088) ?: -6.2088
            val lon = firstMatch?.optDouble("longitude", 106.8456) ?: 106.8456
            val resolvedName = firstMatch?.let { item ->
                val name = item.optString("name", cleanCity)
                val country = item.optString("country", "")
                if (country.isNotBlank()) "$name, $country" else name
            } ?: cityQuery.ifBlank { "Jakarta, Indonesia" }

            val weatherUrl = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
                .addQueryParameter("latitude", lat.toString())
                .addQueryParameter("longitude", lon.toString())
                .addQueryParameter("current", "temperature_2m,relative_humidity_2m,weather_code")
                .addQueryParameter("timezone", "auto")
                .build()

            val weatherJson = executeGetJson(weatherUrl.toString())
            val currentWeather = weatherJson.getJSONObject("current")
            val tempC = kotlin.math.round(currentWeather.optDouble("temperature_2m", 28.0)).toInt()
            val humidity = kotlin.math.round(currentWeather.optDouble("relative_humidity_2m", 65.0)).toInt().coerceIn(0, 100)
            val weatherCode = currentWeather.optInt("weather_code", 0)

            val aqi = runCatching {
                val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality".toHttpUrl().newBuilder()
                    .addQueryParameter("latitude", lat.toString())
                    .addQueryParameter("longitude", lon.toString())
                    .addQueryParameter("current", "us_aqi")
                    .build()
                val aqiJson = executeGetJson(aqiUrl.toString())
                aqiJson.getJSONObject("current").optInt("us_aqi", 42)
            }.getOrDefault(42)

            Result.success(
                LiveWeatherTelemetry(
                    cityDisplay = resolvedName,
                    tempCelsius = tempC,
                    humidityPercent = humidity,
                    aqi = aqi.coerceAtLeast(0),
                    conditionLabel = mapWmoWeatherCode(weatherCode)
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch live weather for $cityQuery", e)
            Result.failure(e)
        }
    }

    private fun executeGetJson(url: String): JSONObject {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Weather service HTTP ${response.code}")
            }
            val raw = response.body?.string().orEmpty()
            if (raw.isBlank()) throw IllegalStateException("Empty weather response")
            return JSONObject(raw)
        }
    }

    private fun mapWmoWeatherCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Mostly Sunny"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Light Drizzle"
        61, 63, 65, 66, 67 -> "Rainy"
        71, 73, 75, 77 -> "Snowy"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Partly Cloudy"
    }
}
