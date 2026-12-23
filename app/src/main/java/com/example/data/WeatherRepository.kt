package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class WeatherResult {
    data class Success(val snapshot: WeatherSnapshot) : WeatherResult()
    data class Error(val messageUz: String, val cached: WeatherSnapshot? = null) : WeatherResult()
}

class WeatherRepository(
    private val context: Context,
    private val cacheDao: WeatherCacheDao,
    private val settingsRepo: SettingsRepository
) {
    private val moshi = Moshi.Builder().build()
    private val hourlyListAdapter = moshi.adapter<List<HourlyPoint>>(
        Types.newParameterizedType(List::class.java, HourlyPoint::class.java)
    )
    private val dailyListAdapter = moshi.adapter<List<DailyPoint>>(
        Types.newParameterizedType(List::class.java, DailyPoint::class.java)
    )

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    fun observeCachedWeather(): Flow<WeatherSnapshot?> =
        cacheDao.observeCache().map { it?.toSnapshot(isFromCache = true) }

    suspend fun getCachedWeather(): WeatherSnapshot? =
        cacheDao.getCache()?.toSnapshot(isFromCache = true)

    suspend fun refreshWeather(
        cityNameOverride: String? = null,
        latOverride: Double? = null,
        lonOverride: Double? = null
    ): WeatherResult = withContext(Dispatchers.IO) {
        val prefs = settingsRepo.current()
        var targetLat = latOverride ?: prefs.latitude
        var targetLon = lonOverride ?: prefs.longitude
        var targetName = cityNameOverride ?: prefs.cityName

        if (cityNameOverride == null && latOverride == null && prefs.useGpsLocation) {
            val location = getLastCoarseLocation()
            if (location != null) {
                targetLat = location.latitude
                targetLon = location.longitude
                val nearest = findNearestKnownCity(targetLat, targetLon)
                if (nearest != null) {
                    targetName = nearest.name
                } else {
                    targetName = "Joriy joylashuv"
                }
            }
        }

        try {
            val response = forecastApi.getForecast(targetLat, targetLon)
            val current = response.current ?: return@withContext WeatherResult.Error(
                "Ob-havo ma'lumotlari to'liq kelmadi",
                getCachedWeather()
            )
            val hourly = buildHourlyPoints(response.hourly)
            val daily = buildDailyPoints(response.daily)
            val sunrise = response.daily?.sunrise?.firstOrNull()?.substringAfter('T') ?: "06:30"
            val sunset = response.daily?.sunset?.firstOrNull()?.substringAfter('T') ?: "18:30"
            val uvIndex = response.daily?.uvMax?.firstOrNull() ?: 0.0
            val now = System.currentTimeMillis()

            val cacheEntity = WeatherCacheEntity(
                id = 1,
                cityName = targetName,
                latitude = targetLat,
                longitude = targetLon,
                currentTemp = current.temperature2m,
                apparentTemp = current.apparentTemp,
                weatherCode = current.weatherCode,
                humidity = current.humidity,
                windSpeed = current.windSpeed,
                pressure = current.pressure,
                uvIndex = uvIndex,
                isDay = current.isDay == 1,
                sunrise = sunrise,
                sunset = sunset,
                hourlyJson = hourlyListAdapter.toJson(hourly),
                dailyJson = dailyListAdapter.toJson(daily),
                updatedAtMillis = now
            )
            cacheDao.saveCache(cacheEntity)
            WeatherResult.Success(cacheEntity.toSnapshot(isFromCache = false))
        } catch (e: Exception) {
            WeatherResult.Error(
                messageUz = "Internet aloqasi yo'q yoki server javob bermadi",
                cached = getCachedWeather()
            )
        }
    }

    suspend fun searchCities(query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext UZBEKISTAN_CITIES
        val localMatches = UZBEKISTAN_CITIES.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.region.contains(trimmed, ignoreCase = true)
        }
        try {
            val remote = geocodingApi.searchCity(trimmed).results.orEmpty().map {
                CityOption(
                    name = it.name,
                    region = listOfNotNull(it.admin1, it.country).joinToString(", "),
                    latitude = it.latitude,
                    longitude = it.longitude
                )
            }
            (localMatches + remote).distinctBy { "${it.name}_${(it.latitude * 10).toInt()}" }
        } catch (_: Exception) {
            localMatches
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastCoarseLocation(): Location? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        return try {
            val network = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val passive = manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            when {
                network != null && passive != null ->
                    if (network.time >= passive.time) network else passive
                network != null -> network
                else -> passive
            }
        } catch (_: SecurityException) {
            null
        }
    }

    private fun findNearestKnownCity(lat: Double, lon: Double): CityOption? {
        val out = FloatArray(1)
        return UZBEKISTAN_CITIES.minByOrNull { city ->
            Location.distanceBetween(lat, lon, city.latitude, city.longitude, out)
            out[0]
        }?.takeIf { city ->
            Location.distanceBetween(lat, lon, city.latitude, city.longitude, out)
            out[0] < 80_000f
        }
    }

    private fun buildHourlyPoints(dto: HourlyWeatherDto?): List<HourlyPoint> {
        if (dto == null || dto.time.isEmpty()) return emptyList()
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Calendar.getInstance().time)
        val startIndex = dto.time.indexOfFirst { it >= nowIso }.takeIf { it >= 0 } ?: 0
        return (startIndex until minOf(startIndex + 24, dto.time.size)).map { idx ->
            val timeStr = dto.time[idx]
            val hour = timeStr.substringAfter('T').take(5)
            HourlyPoint(
                hourLabel = if (idx == startIndex) "Hozir" else hour,
                tempC = dto.temperatures.getOrNull(idx) ?: 0.0,
                weatherCode = dto.codes.getOrNull(idx) ?: 0,
                precipProbability = dto.precipProb.getOrNull(idx) ?: 0
            )
        }
    }

    private fun buildDailyPoints(dto: DailyWeatherDto?): List<DailyPoint> {
        if (dto == null || dto.time.isEmpty()) return emptyList()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayShortFmt = SimpleDateFormat("dd.MM", Locale.US)
        val dayNamesUz = arrayOf("Yak", "Dush", "Sesh", "Chor", "Pay", "Jum", "Shan")

        return dto.time.indices.map { idx ->
            val raw = dto.time[idx]
            val cal = Calendar.getInstance()
            val parsed = runCatching { parser.parse(raw) }.getOrNull()
            if (parsed != null) cal.time = parsed
            val dayLabel = if (idx == 0) {
                "Bugun"
            } else {
                dayNamesUz[cal.get(Calendar.DAY_OF_WEEK) - 1]
            }
            val dateShort = if (parsed != null) dayShortFmt.format(parsed) else raw.takeLast(5)
            DailyPoint(
                dayLabelUz = dayLabel,
                dateShort = dateShort,
                minTempC = dto.minTemps.getOrNull(idx) ?: 0.0,
                maxTempC = dto.maxTemps.getOrNull(idx) ?: 0.0,
                weatherCode = dto.codes.getOrNull(idx) ?: 0,
                precipProbability = dto.precipMax.getOrNull(idx) ?: 0
            )
        }
    }

    private fun WeatherCacheEntity.toSnapshot(isFromCache: Boolean): WeatherSnapshot {
        val hourly = runCatching { hourlyListAdapter.fromJson(hourlyJson) }.getOrNull().orEmpty()
        val daily = runCatching { dailyListAdapter.fromJson(dailyJson) }.getOrNull().orEmpty()
        return WeatherSnapshot(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            currentTempC = currentTemp,
            apparentTempC = apparentTemp,
            weatherCode = weatherCode,
            humidity = humidity,
            windSpeedKmh = windSpeed,
            pressureHpa = pressure,
            uvIndex = uvIndex,
            isDay = isDay,
            sunriseTime = sunrise,
            sunsetTime = sunset,
            hourly = hourly,
            daily = daily,
            updatedAtMillis = updatedAtMillis,
            isFromCache = isFromCache
        )
    }
}
