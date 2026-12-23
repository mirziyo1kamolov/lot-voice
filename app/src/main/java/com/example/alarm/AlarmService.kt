package com.example.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.UygonApplication
import com.example.data.AlarmEntity
import com.example.data.ChallengeType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val synthesizer = LoudAlarmSynthesizer()
    private var volumeGuardJob: Job? = null
    private var relaunchJob: Job? = null
    private var vibrator: Vibrator? = null
    private var cpuWakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null

    private var activeAlarmId: Long = -1L
    private var activeIsTest: Boolean = false
    private var activeFallbackChallenge: String? = null
    private var activeSoundCode: String = BuiltInAlarmSounds.DEFAULT_SOUND.code
    private var activeLabel: String = "Uyg'onish vaqti!"
    private var activeChallengeType: ChallengeType = ChallengeType.MATH

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                val isTest = intent.getBooleanExtra(EXTRA_TEST_MODE, false)
                val fallbackChallenge = intent.getStringExtra(EXTRA_TEST_CHALLENGE)
                startAlarmPlayback(alarmId, isTest, fallbackChallenge)
            }

            ACTION_RELAUNCH_ACTIVITY -> {
                if (_isRinging.value) {
                    scheduleActivityRelaunch(delayMs = 180L)
                }
            }

            ACTION_REPOST_NOTIFICATION -> {
                if (_isRinging.value) {
                    startForeground(
                        AlarmNotificationHelper.NOTIFICATION_ID,
                        AlarmNotificationHelper.buildRingingNotification(
                            context = this,
                            alarmId = activeAlarmId,
                            label = activeLabel,
                            challengeType = activeChallengeType,
                            isTestMode = activeIsTest
                        )
                    )
                }
            }

            ACTION_DISMISS_ALARM -> {
                val verified = intent.getBooleanExtra(EXTRA_CHALLENGE_VERIFIED, false)
                if (verified) {
                    stopAlarmAndFinish()
                }
            }

            ACTION_SNOOZE_ALARM -> {
                val snoozeMinutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 5)
                handleSnooze(snoozeMinutes)
            }

            else -> {
                // If restarted by OS with START_STICKY while ringing, keep ringing
                if (_isRinging.value) {
                    launchAlarmActivity()
                }
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (_isRinging.value) {
            // App was swiped from recents while ringing -> keep sound playing & relaunch challenge!
            launchAlarmActivity()
            scheduleActivityRelaunch(delayMs = 450L)
        }
    }

    private fun startAlarmPlayback(alarmId: Long, isTest: Boolean, fallbackChallenge: String?) {
        activeAlarmId = alarmId
        activeIsTest = isTest
        activeFallbackChallenge = fallbackChallenge
        _isRinging.value = true
        _ringingAlarmId.value = alarmId

        val app = application as UygonApplication
        val initialChallenge = fallbackChallenge?.let { ChallengeType.fromName(it) } ?: ChallengeType.MATH
        activeChallengeType = initialChallenge
        activeLabel = if (isTest) "Sinov budilniki" else "Uyg'onish vaqti!"

        startForeground(
            AlarmNotificationHelper.NOTIFICATION_ID,
            AlarmNotificationHelper.buildRingingNotification(
                context = this,
                alarmId = alarmId,
                label = activeLabel,
                challengeType = initialChallenge,
                isTestMode = isTest
            )
        )

        acquireWakeLocks()
        forceMaxAlarmVolume()

        serviceScope.launch(Dispatchers.IO) {
            val loadedAlarm = if (alarmId > 0L) app.database.alarmDao().getAlarmById(alarmId) else null
            val alarm = loadedAlarm ?: AlarmEntity(
                id = -1L,
                label = "Sinov budilniki",
                challengeType = initialChallenge.name,
                ringtoneUri = BuiltInAlarmSounds.DEFAULT_SOUND.code,
                ringtoneTitle = BuiltInAlarmSounds.DEFAULT_SOUND.displayTitle,
                vibrate = true,
                gradualVolume = false,
                preventVolumeMute = true,
                strictMode = true
            )
            activeLabel = alarm.label
            activeChallengeType = alarm.parsedChallengeType
            activeSoundCode = alarm.ringtoneUri.ifBlank { BuiltInAlarmSounds.DEFAULT_SOUND.code }

            launch(Dispatchers.Main) {
                val updatedNotif = AlarmNotificationHelper.buildRingingNotification(
                    context = this@AlarmService,
                    alarmId = alarm.id,
                    label = alarm.label,
                    challengeType = alarm.parsedChallengeType,
                    isTestMode = isTest
                )
                startForeground(AlarmNotificationHelper.NOTIFICATION_ID, updatedNotif)
                forceMaxAlarmVolume()
                startMaxVolumeGuard()
                val sound = BuiltInAlarmSounds.findByCode(activeSoundCode)
                synthesizer.startLoop(sound)
                if (alarm.vibrate) startVibration()
                launchAlarmActivity()
            }
        }
    }

    private fun forceMaxAlarmVolume() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
        }
    }

    private fun startMaxVolumeGuard() {
        volumeGuardJob?.cancel()
        volumeGuardJob = serviceScope.launch {
            while (isActive && _isRinging.value) {
                forceMaxAlarmVolume()
                delay(450L)
            }
        }
    }

    private fun startVibration() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val pattern = longArrayOf(0, 750, 280, 750, 380)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, 0)
            }
        }
    }

    private fun scheduleActivityRelaunch(delayMs: Long) {
        relaunchJob?.cancel()
        relaunchJob = serviceScope.launch {
            delay(delayMs)
            if (_isRinging.value) {
                launchAlarmActivity()
            }
        }
    }

    private fun launchAlarmActivity() {
        val intent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(EXTRA_ALARM_ID, activeAlarmId)
            putExtra(EXTRA_TEST_MODE, activeIsTest)
            if (activeFallbackChallenge != null) {
                putExtra(EXTRA_TEST_CHALLENGE, activeFallbackChallenge)
            }
        }
        runCatching { startActivity(intent) }
    }

    private fun handleSnooze(snoozeMinutes: Int) {
        val app = application as UygonApplication
        val alarmId = activeAlarmId
        if (!activeIsTest && alarmId > 0L) {
            serviceScope.launch(Dispatchers.IO) {
                val alarm = app.database.alarmDao().getAlarmById(alarmId)
                if (alarm != null && alarm.snoozeEnabled && !alarm.strictMode) {
                    app.alarmScheduler.scheduleSnooze(alarm, snoozeMinutes)
                }
            }
        }
        stopAlarmAndFinish()
    }

    private fun stopAlarmAndFinish() {
        _isRinging.value = false
        _ringingAlarmId.value = -1L
        volumeGuardJob?.cancel()
        relaunchJob?.cancel()
        synthesizer.stop()
        runCatching { vibrator?.cancel() }
        releaseWakeLocks()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun acquireWakeLocks() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (cpuWakeLock?.isHeld != true) {
            cpuWakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "uygon:alarm_cpu_lock"
            ).apply { acquire(30 * 60 * 1000L) }
        }
        if (screenWakeLock?.isHeld != true) {
            @Suppress("DEPRECATION")
            screenWakeLock = runCatching {
                pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "uygon:alarm_screen_lock"
                ).apply { acquire(10 * 60 * 1000L) }
            }.getOrNull()
        }
    }

    private fun releaseWakeLocks() {
        runCatching { if (cpuWakeLock?.isHeld == true) cpuWakeLock?.release() }
        runCatching { if (screenWakeLock?.isHeld == true) screenWakeLock?.release() }
        cpuWakeLock = null
        screenWakeLock = null
    }

    override fun onDestroy() {
        volumeGuardJob?.cancel()
        relaunchJob?.cancel()
        synthesizer.stop()
        runCatching { vibrator?.cancel() }
        releaseWakeLocks()
        _isRinging.value = false
        _ringingAlarmId.value = -1L
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.alarm.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"
        const val ACTION_RELAUNCH_ACTIVITY = "com.example.alarm.ACTION_RELAUNCH_ACTIVITY"
        const val ACTION_REPOST_NOTIFICATION = "com.example.alarm.ACTION_REPOST_NOTIFICATION"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_TEST_MODE = "extra_test_mode"
        const val EXTRA_TEST_CHALLENGE = "extra_test_challenge"
        const val EXTRA_CHALLENGE_VERIFIED = "extra_challenge_verified"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

        private val _isRinging = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

        private val _ringingAlarmId = MutableStateFlow(-1L)
        val ringingAlarmId: StateFlow<Long> = _ringingAlarmId.asStateFlow()

        fun startTestAlarm(
            context: Context,
            challengeType: ChallengeType,
            alarmId: Long = -1L
        ) {
            val intent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_START_ALARM
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_TEST_MODE, true)
                putExtra(EXTRA_TEST_CHALLENGE, challengeType.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun requestRelaunch(context: Context) {
            if (!_isRinging.value) return
            val intent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_RELAUNCH_ACTIVITY
            }
            runCatching { context.startService(intent) }
        }

        fun sendVerifiedDismiss(context: Context) {
            val intent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_DISMISS_ALARM
                putExtra(EXTRA_CHALLENGE_VERIFIED, true)
            }
            runCatching { context.startService(intent) }
        }

        fun sendSnooze(context: Context, snoozeMinutes: Int) {
            val intent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
            runCatching { context.startService(intent) }
        }
    }
}
