package com.closetly.app.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null
)

@JsonClass(generateAdapter = true)
data class WeatherForecastResponse(
    @Json(name = "current_weather") val currentWeather: CurrentWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    val temperature: Double,
    val windspeed: Double,
    val weathercode: Int,
    val time: String
)

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current_weather") currentWeather: Boolean = true
    ): WeatherForecastResponse
}

data class WeatherSummary(
    val city: String,
    val temperatureC: Double,
    val conditionText: String,
    val weatherBand: String, // "Cold", "Cool", "Mild", "Warm", "Rainy"
    val source: String = "Open-Meteo",
    val observedAtMillis: Long = System.currentTimeMillis()
)

class WeatherRepository(
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val weatherApi: OpenMeteoWeatherApi
) {
    private var cachedWeather: WeatherSummary? = null

    suspend fun getWeatherForCity(city: String): Result<WeatherSummary> {
        val trimmed = city.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("City not configured"))
        }
        val existing = cachedWeather
        val now = System.currentTimeMillis()
        if (existing != null && existing.city.equals(trimmed, ignoreCase = true) && (now - existing.observedAtMillis) < 20 * 60 * 1000L) {
            return Result.success(existing)
        }
        return try {
            val geo = geocodingApi.searchCity(trimmed)
            val first = geo.results?.firstOrNull()
                ?: return Result.failure(IllegalStateException("City not found"))
            val forecast = weatherApi.getCurrentWeather(first.latitude, first.longitude)
            val cw = forecast.currentWeather
                ?: return Result.failure(IllegalStateException("Weather unavailable"))
            val (cond, band) = mapWmoCode(cw.weathercode, cw.temperature)
            val summary = WeatherSummary(
                city = first.name,
                temperatureC = cw.temperature,
                conditionText = cond,
                weatherBand = band,
                source = "Open-Meteo",
                observedAtMillis = now
            )
            cachedWeather = summary
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapWmoCode(code: Int, tempC: Double): Pair<String, String> {
        val condition = when (code) {
            0 -> "Clear sky"
            1, 2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Rain"
            71, 73, 75, 85, 86 -> "Snow"
            95, 96, 99 -> "Thunderstorm"
            else -> "Mild"
        }
        val band = when {
            code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99) -> "Rainy"
            tempC < 12.0 -> "Cold"
            tempC < 20.0 -> "Cool"
            tempC < 27.0 -> "Mild"
            else -> "Warm"
        }
        return condition to band
    }
}
