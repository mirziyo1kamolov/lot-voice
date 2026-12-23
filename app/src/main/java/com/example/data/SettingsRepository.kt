package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val cityName: String = "Toshkent",
    val latitude: Double = 41.2995,
    val longitude: Double = 69.2401,
    val useGpsLocation: Boolean = true,
    val use24HourFormat: Boolean = true,
    val tempUnitCelsius: Boolean = true,
    val darkMode: Boolean = true,
    val defaultVolumePercent: Int = 100,
    val autoReadWeatherOnDismiss: Boolean = true,
    val starterSeeded: Boolean = false,
    val onboardingCompleted: Boolean = false
)

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = _settings.value

    private fun readSettings(): AppSettings = AppSettings(
        cityName = prefs.getString(KEY_CITY, "Toshkent") ?: "Toshkent",
        latitude = prefs.getFloat(KEY_LAT, 41.2995f).toDouble(),
        longitude = prefs.getFloat(KEY_LON, 69.2401f).toDouble(),
        useGpsLocation = prefs.getBoolean(KEY_USE_GPS, true),
        use24HourFormat = prefs.getBoolean(KEY_24H, true),
        tempUnitCelsius = prefs.getBoolean(KEY_CELSIUS, true),
        darkMode = prefs.getBoolean(KEY_DARK_MODE, true),
        defaultVolumePercent = 100,
        autoReadWeatherOnDismiss = prefs.getBoolean(KEY_TTS_WEATHER, true),
        starterSeeded = prefs.getBoolean(KEY_SEEDED, false),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    )

    fun updateCity(name: String, lat: Double, lon: Double, fromGps: Boolean = false) {
        prefs.edit()
            .putString(KEY_CITY, name)
            .putFloat(KEY_LAT, lat.toFloat())
            .putFloat(KEY_LON, lon.toFloat())
            .putBoolean(KEY_USE_GPS, fromGps)
            .apply()
        _settings.value = readSettings()
    }

    fun setUseGpsLocation(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_GPS, enabled).apply()
        _settings.value = readSettings()
    }

    fun setUse24HourFormat(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_24H, enabled).apply()
        _settings.value = readSettings()
    }

    fun setTempUnitCelsius(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CELSIUS, enabled).apply()
        _settings.value = readSettings()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _settings.value = readSettings()
    }

    fun setDefaultVolumePercent(percent: Int) {
        prefs.edit().putInt(KEY_VOLUME, percent.coerceIn(25, 100)).apply()
        _settings.value = readSettings()
    }

    fun setAutoReadWeatherOnDismiss(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TTS_WEATHER, enabled).apply()
        _settings.value = readSettings()
    }

    fun markStarterSeeded() {
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        _settings.value = readSettings()
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
        _settings.value = readSettings()
    }

    companion object {
        private const val PREFS_NAME = "uygon_prefs"
        private const val KEY_CITY = "city_name"
        private const val KEY_LAT = "city_lat"
        private const val KEY_LON = "city_lon"
        private const val KEY_USE_GPS = "use_gps"
        private const val KEY_24H = "use_24h"
        private const val KEY_CELSIUS = "temp_celsius"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_VOLUME = "alarm_volume_pct"
        private const val KEY_TTS_WEATHER = "tts_weather"
        private const val KEY_SEEDED = "starter_seeded"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
