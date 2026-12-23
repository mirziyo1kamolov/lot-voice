package com.example

import android.app.Application
import com.example.alarm.AlarmNotificationHelper
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.AppDatabase
import com.example.data.ChallengeDifficulty
import com.example.data.ChallengeType
import com.example.data.SettingsRepository
import com.example.data.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UygonApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var weatherRepository: WeatherRepository
        private set
    lateinit var alarmScheduler: AlarmScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        weatherRepository = WeatherRepository(
            context = this,
            cacheDao = database.weatherCacheDao(),
            settingsRepo = settingsRepository
        )
        alarmScheduler = AlarmScheduler(this)
        AlarmNotificationHelper.ensureNotificationChannel(this)

        applicationScope.launch {
            seedStarterAlarmsIfNeeded()
        }
    }

    private suspend fun seedStarterAlarmsIfNeeded() {
        if (settingsRepository.current().starterSeeded) return
        if (database.alarmDao().countAlarms() == 0) {
            val morningAlarm = AlarmEntity(
                hour = 6,
                minute = 30,
                label = "Tonggi uyg'onish",
                isEnabled = false,
                repeatDaysMask = AlarmEntity.MASK_WEEKDAYS,
                challengeType = ChallengeType.MATH.name,
                difficulty = ChallengeDifficulty.EASY.name,
                challengeCount = 2,
                ringtoneUri = "siren_01",
                ringtoneTitle = "01. Qattiq Sirena",
                vibrate = true,
                gradualVolume = false,
                preventVolumeMute = true,
                strictMode = true,
                snoozeEnabled = false
            )
            val barcodeAlarm = AlarmEntity(
                hour = 7,
                minute = 15,
                label = "Yuvinish xonasi — shtrix-kod",
                isEnabled = false,
                repeatDaysMask = AlarmEntity.MASK_EVERYDAY,
                challengeType = ChallengeType.BARCODE.name,
                difficulty = ChallengeDifficulty.EASY.name,
                challengeCount = 1,
                barcodeLabel = "Buyum tanlanmagan (tahrirlang)",
                ringtoneUri = "bell_10",
                ringtoneTitle = "10. Temir Budilnik",
                vibrate = true,
                gradualVolume = false,
                preventVolumeMute = true,
                strictMode = true,
                snoozeEnabled = false
            )
            database.alarmDao().insertAlarm(morningAlarm)
            database.alarmDao().insertAlarm(barcodeAlarm)
        }
        settingsRepository.markStarterSeeded()
    }
}
