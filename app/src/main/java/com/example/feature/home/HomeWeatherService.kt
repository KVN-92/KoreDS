package com.example.feature.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class WeatherConditionCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM
}

@JsonClass(generateAdapter = true)
internal data class OpenMeteoGeocodingResponse(
    val results: List<OpenMeteoGeocodingItem>? = null
)

@JsonClass(generateAdapter = true)
internal data class OpenMeteoGeocodingItem(
    val name: String? = null,
    val admin1: String? = null,
    val country: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@JsonClass(generateAdapter = true)
internal data class OpenMeteoForecastResponse(
    val current: OpenMeteoCurrentBlock? = null,
    val hourly: OpenMeteoHourlyBlock? = null,
    val daily: OpenMeteoDailyBlock? = null
)

@JsonClass(generateAdapter = true)
internal data class OpenMeteoCurrentBlock(
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "apparent_temperature") val apparentTemperature: Double? = null,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "is_day") val isDay: Int? = null
)

@JsonClass(generateAdapter = true)
internal data class OpenMeteoHourlyBlock(
    val time: List<String>? = null,
    @Json(name = "temperature_2m") val temperature2m: List<Double>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int>? = null,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int>? = null
)

@JsonClass(generateAdapter = true)
internal data class OpenMeteoDailyBlock(
    val time: List<String>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int>? = null,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double>? = null,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double>? = null
)

data class ResolvedCoarseLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String
)

/**
 * Free, zero-API-key Weather client backed by Open-Meteo geocoding & forecast endpoints.
 * Primary city search requires zero runtime permissions; GPS uses foreground coarse location only when tapped.
 */
class HomeWeatherService(
    private val httpClient: OkHttpClient
) {
    suspend fun searchCities(query: String): Result<List<WeatherCityResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        runCatching {
            val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
                .addQueryParameter("name", clean)
                .addQueryParameter("count", "6")
                .addQueryParameter("language", "en")
                .addQueryParameter("format", "json")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("City search failed (HTTP ${resp.code})")
                }
                val body = resp.body?.string().orEmpty()
                parseGeocodingJson(body)
            }
        }
    }

    suspend fun fetchForecast(
        latitude: Double,
        longitude: Double,
        cityName: String,
        useFahrenheit: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Result<WeatherForecastSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
                .addQueryParameter("latitude", String.format(Locale.US, "%.4f", latitude))
                .addQueryParameter("longitude", String.format(Locale.US, "%.4f", longitude))
                .addQueryParameter(
                    "current",
                    "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day"
                )
                .addQueryParameter("hourly", "temperature_2m,weather_code,precipitation_probability")
                .addQueryParameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
                .addQueryParameter("temperature_unit", if (useFahrenheit) "fahrenheit" else "celsius")
                .addQueryParameter("wind_speed_unit", if (useFahrenheit) "mph" else "kmh")
                .addQueryParameter("timezone", "auto")
                .addQueryParameter("forecast_days", "4")
                .addQueryParameter("forecast_hours", "12")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Forecast request failed (HTTP ${resp.code})")
                }
                val body = resp.body?.string().orEmpty()
                parseForecastJson(
                    rawJson = body,
                    cityName = cityName,
                    useFahrenheit = useFahrenheit,
                    nowMs = nowMs
                ) ?: error("Could not parse weather forecast payload")
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveCoarseLocation(context: Context): Result<ResolvedCoarseLocation> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!hasCoarseLocationPermission(context)) {
                    error("Location permission is not granted")
                }
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    ?: error("Location service unavailable")
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                    LocationManager.GPS_PROVIDER
                )
                val best: Location = providers
                    .mapNotNull { provider ->
                        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                    }
                    .maxByOrNull { it.time }
                    ?: error("No recent location available yet. Try searching your city instead.")

                val label = resolveCityLabel(context, best.latitude, best.longitude)
                ResolvedCoarseLocation(
                    latitude = best.latitude,
                    longitude = best.longitude,
                    cityName = label
                )
            }
        }

    @Suppress("DEPRECATION")
    private fun resolveCityLabel(context: Context, lat: Double, lon: Double): String {
        return runCatching {
            if (!Geocoder.isPresent()) return@runCatching "Current Location"
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
            val region = addr?.adminArea?.takeIf { it != city }
            listOfNotNull(city, region)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { "Current Location" }
        }.getOrDefault("Current Location")
    }

    companion object {
        const val AUTO_REFRESH_INTERVAL_MS: Long = 30L * 60L * 1000L

        private val moshi: Moshi = Moshi.Builder().build()
        private val geoAdapter = moshi.adapter(OpenMeteoGeocodingResponse::class.java)
        private val forecastAdapter = moshi.adapter(OpenMeteoForecastResponse::class.java)

        fun hasCoarseLocationPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        fun isForecastStale(snapshot: WeatherForecastSnapshot?, nowMs: Long = System.currentTimeMillis()): Boolean {
            if (snapshot == null || snapshot.fetchedAtMs <= 0L) return true
            return (nowMs - snapshot.fetchedAtMs) >= AUTO_REFRESH_INTERVAL_MS
        }

        fun parseGeocodingJson(rawJson: String): List<WeatherCityResult> {
            if (rawJson.isBlank()) return emptyList()
            val parsed = runCatching { geoAdapter.fromJson(rawJson) }.getOrNull() ?: return emptyList()
            return parsed.results.orEmpty().mapNotNull { item ->
                val name = item.name?.trim().orEmpty()
                val lat = item.latitude ?: return@mapNotNull null
                val lon = item.longitude ?: return@mapNotNull null
                if (name.isBlank()) return@mapNotNull null
                WeatherCityResult(
                    name = name,
                    admin1 = item.admin1?.trim().orEmpty(),
                    country = item.country?.trim().orEmpty(),
                    latitude = lat,
                    longitude = lon
                )
            }
        }

        fun parseForecastJson(
            rawJson: String,
            cityName: String,
            useFahrenheit: Boolean,
            nowMs: Long = System.currentTimeMillis()
        ): WeatherForecastSnapshot? {
            if (rawJson.isBlank()) return null
            val parsed = runCatching { forecastAdapter.fromJson(rawJson) }.getOrNull() ?: return null
            val current = parsed.current ?: return null
            val curTemp = current.temperature2m ?: return null

            val hourlyBlock = parsed.hourly
            val hourlyTimes = hourlyBlock?.time.orEmpty()
            val hourlyTemps = hourlyBlock?.temperature2m.orEmpty()
            val hourlyCodes = hourlyBlock?.weatherCode.orEmpty()
            val hourlyPrecip = hourlyBlock?.precipitationProbability.orEmpty()
            val hourlyCount = minOf(hourlyTimes.size, hourlyTemps.size, 12)
            val hourlyEntries = (0 until hourlyCount).map { idx ->
                WeatherHourlyEntry(
                    timeLabel = formatHourlyLabel(hourlyTimes[idx]),
                    tempValue = hourlyTemps[idx],
                    weatherCode = hourlyCodes.getOrElse(idx) { current.weatherCode ?: 0 },
                    precipChance = hourlyPrecip.getOrElse(idx) { 0 }.coerceIn(0, 100)
                )
            }

            val dailyBlock = parsed.daily
            val dailyTimes = dailyBlock?.time.orEmpty()
            val dailyMax = dailyBlock?.temperature2mMax.orEmpty()
            val dailyMin = dailyBlock?.temperature2mMin.orEmpty()
            val dailyCodes = dailyBlock?.weatherCode.orEmpty()
            val dailyCount = minOf(dailyTimes.size, dailyMax.size, dailyMin.size, 4)
            val dailyEntries = (0 until dailyCount).map { idx ->
                WeatherDailyEntry(
                    dayLabel = formatDayLabel(dailyTimes[idx], idx),
                    weatherCode = dailyCodes.getOrElse(idx) { 0 },
                    maxTemp = dailyMax[idx],
                    minTemp = dailyMin[idx]
                )
            }

            val todayHigh = dailyEntries.firstOrNull()?.maxTemp ?: curTemp
            val todayLow = dailyEntries.firstOrNull()?.minTemp ?: curTemp

            return WeatherForecastSnapshot(
                cityName = cityName.trim().ifBlank { "Local Weather" },
                useFahrenheit = useFahrenheit,
                currentTemp = curTemp,
                feelsLikeTemp = current.apparentTemperature ?: curTemp,
                humidityPercent = (current.relativeHumidity2m ?: 0).coerceIn(0, 100),
                windSpeed = current.windSpeed10m ?: 0.0,
                weatherCode = current.weatherCode ?: 0,
                isDay = (current.isDay ?: 1) != 0,
                todayHigh = todayHigh,
                todayLow = todayLow,
                hourly = hourlyEntries,
                daily = dailyEntries,
                fetchedAtMs = nowMs
            )
        }

        fun formatHourlyLabel(isoDateTime: String): String {
            // Expected format: "2026-12-22T14:00"
            val hourPart = isoDateTime.substringAfter('T', "").take(2).toIntOrNull() ?: return isoDateTime
            return when {
                hourPart == 0 -> "12 AM"
                hourPart < 12 -> "$hourPart AM"
                hourPart == 12 -> "12 PM"
                else -> "${hourPart - 12} PM"
            }
        }

        fun formatDayLabel(isoDate: String, dayIndex: Int): String {
            if (dayIndex == 0) return "Today"
            return runCatching {
                val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
                val parsed: Date = inFmt.parse(isoDate) ?: return@runCatching isoDate
                outFmt.format(parsed)
            }.getOrDefault(isoDate)
        }

        fun wmoDescription(code: Int): String = when (code) {
            0 -> "Clear"
            1 -> "Mostly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing Drizzle"
            61 -> "Light Rain"
            63 -> "Rain"
            65 -> "Heavy Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Storm"
            else -> "Fair"
        }

        fun wmoCategory(code: Int): WeatherConditionCategory = when (code) {
            0, 1 -> WeatherConditionCategory.CLEAR
            2 -> WeatherConditionCategory.PARTLY_CLOUDY
            3 -> WeatherConditionCategory.CLOUDY
            45, 48 -> WeatherConditionCategory.FOG
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherConditionCategory.RAIN
            71, 73, 75, 77, 85, 86 -> WeatherConditionCategory.SNOW
            95, 96, 99 -> WeatherConditionCategory.STORM
            else -> WeatherConditionCategory.PARTLY_CLOUDY
        }
    }
}
