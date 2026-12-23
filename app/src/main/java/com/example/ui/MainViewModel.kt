package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.UygonApplication
import com.example.data.AlarmEntity
import com.example.data.AppSettings
import com.example.data.CityOption
import com.example.data.DeleteFeedbackEntity
import com.example.data.SavedBarcodeEntity
import com.example.data.UZBEKISTAN_CITIES
import com.example.data.WakeLogEntity
import com.example.data.WeatherResult
import com.example.data.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeatherUiState(
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val errorMessageUz: String? = null,
    val searchQuery: String = "",
    val searchResults: List<CityOption> = UZBEKISTAN_CITIES,
    val isSearching: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as UygonApplication
    private val alarmDao = app.database.alarmDao()
    private val barcodeDao = app.database.barcodeDao()
    private val wakeLogDao = app.database.wakeLogDao()
    private val deleteFeedbackDao = app.database.deleteFeedbackDao()
    private val weatherRepo = app.weatherRepository
    private val settingsRepo = app.settingsRepository
    val scheduler = app.alarmScheduler

    val settings: StateFlow<AppSettings> = settingsRepo.settings

    val alarms: StateFlow<List<AlarmEntity>> = alarmDao.observeAllAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedBarcodes: StateFlow<List<SavedBarcodeEntity>> = barcodeDao.observeAllBarcodes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wakeLogs: StateFlow<List<WakeLogEntity>> = wakeLogDao.observeRecentLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deleteFeedbackLogs: StateFlow<List<DeleteFeedbackEntity>> = deleteFeedbackDao.observeFeedback()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _weatherUi = MutableStateFlow(WeatherUiState(isLoading = true))
    val weatherUi: StateFlow<WeatherUiState> = _weatherUi.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            weatherRepo.observeCachedWeather().collect { cached ->
                if (cached != null) {
                    _weatherUi.value = _weatherUi.value.copy(
                        snapshot = _weatherUi.value.snapshot ?: cached
                    )
                }
            }
        }
        refreshWeather()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val savedId = if (alarm.id == 0L) {
                alarmDao.insertAlarm(alarm)
            } else {
                alarmDao.updateAlarm(alarm)
                alarm.id
            }
            val finalAlarm = alarm.copy(id = savedId)
            if (finalAlarm.isEnabled) {
                scheduler.schedule(finalAlarm)
                showMessage("Budilnik saqlandi va yoqildi")
            } else {
                scheduler.cancel(savedId)
                showMessage("Budilnik saqlandi")
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = alarm.copy(isEnabled = enabled)
            alarmDao.updateAlarm(updated)
            if (enabled) {
                scheduler.schedule(updated)
                showMessage("${updated.formattedTime(settings.value.use24HourFormat)} budilniki yoqildi")
            } else {
                scheduler.cancel(updated.id)
                showMessage("Budilnik o'chirildi")
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            scheduler.cancel(alarm.id)
            alarmDao.deleteAlarm(alarm)
            showMessage("Budilnik o'chirildi")
        }
    }

    fun saveBarcode(name: String, value: String, formatLabel: String, onSaved: (SavedBarcodeEntity) -> Unit = {}) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "Uy buyumi" }
            val cleanValue = value.trim()
            if (cleanValue.isEmpty()) return@launch
            val entity = SavedBarcodeEntity(
                name = cleanName,
                barcodeValue = cleanValue,
                formatLabel = formatLabel
            )
            val id = barcodeDao.insertBarcode(entity)
            showMessage("«$cleanName» shtrix-kodi saqlandi")
            onSaved(entity.copy(id = id))
        }
    }

    fun deleteBarcode(barcode: SavedBarcodeEntity) {
        viewModelScope.launch {
            barcodeDao.deleteBarcode(barcode)
            showMessage("Shtrix-kod o'chirildi")
        }
    }

    fun clearWakeLogs() {
        viewModelScope.launch {
            wakeLogDao.clearAllLogs()
            showMessage("Tarix tozalandi")
        }
    }

    fun refreshWeather(
        cityNameOverride: String? = null,
        latOverride: Double? = null,
        lonOverride: Double? = null
    ) {
        viewModelScope.launch {
            _weatherUi.value = _weatherUi.value.copy(isLoading = true, errorMessageUz = null)
            when (val result = weatherRepo.refreshWeather(cityNameOverride, latOverride, lonOverride)) {
                is WeatherResult.Success -> {
                    _weatherUi.value = _weatherUi.value.copy(
                        isLoading = false,
                        snapshot = result.snapshot,
                        errorMessageUz = null
                    )
                }
                is WeatherResult.Error -> {
                    _weatherUi.value = _weatherUi.value.copy(
                        isLoading = false,
                        snapshot = result.cached ?: _weatherUi.value.snapshot,
                        errorMessageUz = result.messageUz
                    )
                }
            }
        }
    }

    fun selectCity(city: CityOption) {
        settingsRepo.updateCity(city.name, city.latitude, city.longitude, fromGps = false)
        refreshWeather(city.name, city.latitude, city.longitude)
        showMessage("${city.name} ob-havosi yuklanmoqda")
    }

    fun enableGpsAndRefresh() {
        settingsRepo.setUseGpsLocation(true)
        refreshWeather()
    }

    fun searchCities(query: String) {
        _weatherUi.value = _weatherUi.value.copy(searchQuery = query, isSearching = true)
        viewModelScope.launch {
            val found = weatherRepo.searchCities(query)
            _weatherUi.value = _weatherUi.value.copy(
                searchResults = found,
                isSearching = false
            )
        }
    }

    fun saveDeleteFeedback(
        scope: String,
        targetLabel: String,
        reasons: List<String>,
        note: String
    ) {
        viewModelScope.launch {
            if (reasons.isEmpty() && note.isBlank()) return@launch
            deleteFeedbackDao.insertFeedback(
                DeleteFeedbackEntity(
                    scope = scope,
                    targetLabel = targetLabel,
                    reasonsCsv = reasons.joinToString(" | "),
                    note = note.trim()
                )
            )
            if (scope == "APP") {
                showMessage("Fikringiz saqlandi. Rahmat!")
            }
        }
    }

    fun setOnboardingCompleted(completed: Boolean) = settingsRepo.setOnboardingCompleted(completed)
    fun setDarkMode(enabled: Boolean) = settingsRepo.setDarkMode(enabled)
    fun setUse24HourFormat(enabled: Boolean) = settingsRepo.setUse24HourFormat(enabled)
    fun setTempUnitCelsius(enabled: Boolean) = settingsRepo.setTempUnitCelsius(enabled)
    fun setDefaultVolumePercent(percent: Int) = settingsRepo.setDefaultVolumePercent(percent)
    fun setAutoReadWeatherOnDismiss(enabled: Boolean) = settingsRepo.setAutoReadWeatherOnDismiss(enabled)
}
