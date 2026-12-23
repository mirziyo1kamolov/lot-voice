package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

data class CityOption(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

val UZBEKISTAN_CITIES = listOf(
    CityOption("Toshkent", "Toshkent shahri", 41.2995, 69.2401),
    CityOption("Samarqand", "Samarqand viloyati", 39.6542, 66.9597),
    CityOption("Buxoro", "Buxoro viloyati", 39.7747, 64.4286),
    CityOption("Andijon", "Andijon viloyati", 40.7821, 72.3442),
    CityOption("Farg'ona", "Farg'ona viloyati", 40.3842, 71.7843),
    CityOption("Namangan", "Namangan viloyati", 40.9983, 71.6726),
    CityOption("Xiva", "Xorazm viloyati", 41.3775, 60.3639),
    CityOption("Urganch", "Xorazm viloyati", 41.5500, 60.6333),
    CityOption("Qarshi", "Qashqadaryo viloyati", 38.8606, 65.7891),
    CityOption("Termiz", "Surxondaryo viloyati", 37.2242, 67.2783),
    CityOption("Nukus", "Qoraqalpog'iston", 42.4602, 59.6166),
    CityOption("Jizzax", "Jizzax viloyati", 40.1158, 67.8422),
    CityOption("Navoiy", "Navoiy viloyati", 40.0844, 65.3792),
    CityOption("Guliston", "Sirdaryo viloyati", 40.4897, 68.7842),
)

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    @Json(name = "current") val current: CurrentWeatherDto? = null,
    @Json(name = "hourly") val hourly: HourlyWeatherDto? = null,
    @Json(name = "daily") val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "relative_humidity_2m") val humidity: Int = 0,
    @Json(name = "apparent_temperature") val apparentTemp: Double = 0.0,
    @Json(name = "is_day") val isDay: Int = 1,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "wind_speed_10m") val windSpeed: Double = 0.0,
    @Json(name = "surface_pressure") val pressure: Double = 1013.0
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    @Json(name = "time") val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperatures: List<Double> = emptyList(),
    @Json(name = "weather_code") val codes: List<Int> = emptyList(),
    @Json(name = "precipitation_probability") val precipProb: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    @Json(name = "time") val time: List<String> = emptyList(),
    @Json(name = "weather_code") val codes: List<Int> = emptyList(),
    @Json(name = "temperature_2m_max") val maxTemps: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val minTemps: List<Double> = emptyList(),
    @Json(name = "sunrise") val sunrise: List<String> = emptyList(),
    @Json(name = "sunset") val sunset: List<String> = emptyList(),
    @Json(name = "uv_index_max") val uvMax: List<Double> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipMax: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    @Json(name = "results") val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    @Json(name = "name") val name: String,
    @Json(name = "country") val country: String? = null,
    @Json(name = "admin1") val admin1: String? = null,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double
)

@JsonClass(generateAdapter = true)
data class HourlyPoint(
    val hourLabel: String,
    val tempC: Double,
    val weatherCode: Int,
    val precipProbability: Int
)

@JsonClass(generateAdapter = true)
data class DailyPoint(
    val dayLabelUz: String,
    val dateShort: String,
    val minTempC: Double,
    val maxTempC: Double,
    val weatherCode: Int,
    val precipProbability: Int
)

data class WeatherSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTempC: Double,
    val apparentTempC: Double,
    val weatherCode: Int,
    val humidity: Int,
    val windSpeedKmh: Double,
    val pressureHpa: Double,
    val uvIndex: Double,
    val isDay: Boolean,
    val sunriseTime: String,
    val sunsetTime: String,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val updatedAtMillis: Long,
    val isFromCache: Boolean = false
) {
    fun formatTemp(tempC: Double, useCelsius: Boolean): String {
        val value = if (useCelsius) tempC else (tempC * 9.0 / 5.0 + 32.0)
        return "${kotlin.math.round(value).toInt()}°"
    }

    val conditionUz: String
        get() = weatherCodeToUzbek(weatherCode, isDay)

    val morningAdviceUz: String
        get() = generateMorningAdviceUz(weatherCode, currentTempC, windSpeedKmh)
}

fun weatherCodeToUzbek(code: Int, isDay: Boolean = true): String = when (code) {
    0 -> if (isDay) "Ochiq quyoshli" else "Musaffo osmon"
    1 -> "Asosan ochiq"
    2 -> "Qisman bulutli"
    3 -> "Bulutli"
    45, 48 -> "Tumanli"
    51, 53, 55 -> "Mayda yomg'ir"
    56, 57 -> "Muzlovchi yomg'ir"
    61 -> "Yengil yomg'ir"
    63 -> "Yomg'ir"
    65 -> "Kuchli yomg'ir"
    66, 67 -> "Sovuq yomg'ir"
    71, 73 -> "Qor yog'moqda"
    75, 77 -> "Kuchli qor"
    80, 81, 82 -> "Jala yomg'ir"
    85, 86 -> "Qor bo'roni"
    95 -> "Momaqaldiroq"
    96, 99 -> "Kuchli momaqaldiroq"
    else -> "O'zgaruvchan havo"
}

fun generateMorningAdviceUz(code: Int, tempC: Double, windKmh: Double): String {
    return when {
        code in listOf(95, 96, 99) -> "Momaqaldiroq kutilmoqda — ehtiyot bo'ling va soyabon oling."
        code in listOf(61, 63, 65, 66, 67, 80, 81, 82) -> "Bugun yomg'irli — o'zingiz bilan soyabon va suv o'tkazmaydigan kiyim oling."
        code in listOf(51, 53, 55, 56, 57) -> "Mayda yomg'ir ehtimoli bor — yengil kurtka yoki soyabon qulay."
        code in listOf(71, 73, 75, 77, 85, 86) -> "Qor yog'adi — issiq palto, qo'lqop va sirpanmaydigan poyabzal kiying."
        code in listOf(45, 48) -> "Tumanli tong — haydashda diqqatli bo'ling va issiqroq kiyining."
        tempC <= 0.0 -> "Sovuq ob-havo — qalin issiq kiyim va shapka kiying."
        tempC <= 10.0 -> "Salqin tong — kurtka yoki issiq sviter kiyib chiqing."
        tempC <= 20.0 && windKmh > 22.0 -> "Havo mo'tadil, lekin shamolli — shamoldan himoyalovchi ustki kiyim oling."
        tempC <= 20.0 -> "Yoqimli salqin havo — yengil kurtka bilan tonggi sayrga ajoyib."
        tempC <= 28.0 -> "Iliq va qulay havo — yengil kiyimlar kiyishingiz mumkin."
        else -> "Issiq ob-havo — ko'proq suv iching va bosh kiyim taqing."
    }
}
