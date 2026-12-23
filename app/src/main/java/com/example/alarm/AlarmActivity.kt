package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.UygonApplication
import com.example.data.AlarmEntity
import com.example.data.ChallengeDifficulty
import com.example.data.ChallengeType
import com.example.data.WakeLogEntity
import com.example.data.WeatherSnapshot
import com.example.ui.components.weatherIconFor
import com.example.ui.theme.MonoClockFont
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.UygonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var challengeUnlocked: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenAndImmersiveMode()
        forceMaxAlarmVolume()
        tts = TextToSpeech(this, this)

        val alarmId = intent.getLongExtra(AlarmService.EXTRA_ALARM_ID, -1L)
        val isTestMode = intent.getBooleanExtra(AlarmService.EXTRA_TEST_MODE, false)
        val fallbackChallengeName = intent.getStringExtra(AlarmService.EXTRA_TEST_CHALLENGE)
        val app = application as UygonApplication

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            val weather by app.weatherRepository.observeCachedWeather().collectAsStateWithLifecycle(null)
            var alarmState by remember { mutableStateOf<AlarmEntity?>(null) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(alarmId, fallbackChallengeName) {
                val found = if (alarmId > 0L) app.database.alarmDao().getAlarmById(alarmId) else null
                alarmState = found ?: AlarmEntity(
                    id = -1L,
                    label = if (isTestMode) "Sinov budilniki" else "Tonggi uyg'onish",
                    challengeType = fallbackChallengeName ?: ChallengeType.MATH.name,
                    difficulty = ChallengeDifficulty.EASY.name,
                    challengeCount = ChallengeType.fromName(fallbackChallengeName ?: ChallengeType.MATH.name).defaultCount,
                    strictMode = true,
                    snoozeEnabled = false,
                    preventVolumeMute = true
                )
                loaded = true
            }

            UygonTheme(darkTheme = settings.darkMode) {
                if (loaded && alarmState != null) {
                    RingingScreen(
                        alarm = alarmState!!,
                        isTestMode = isTestMode,
                        useCelsius = settings.tempUnitCelsius,
                        use24Hour = settings.use24HourFormat,
                        weather = weather,
                        autoSpeakWeather = settings.autoReadWeatherOnDismiss,
                        onVerifiedComplete = { durationSeconds, attempts ->
                            challengeUnlocked = true
                            AlarmService.sendVerifiedDismiss(this@AlarmActivity)
                            recordWakeAndReschedule(app, alarmState!!, isTestMode, durationSeconds, attempts)
                        },
                        onSpeakMorning = { summary -> speakText(summary) },
                        onCloseAfterSummary = {
                            challengeUnlocked = true
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!challengeUnlocked) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN,
                KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    forceMaxAlarmVolume()
                    return true
                }
                KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_SEARCH,
                KeyEvent.KEYCODE_CAMERA,
                KeyEvent.KEYCODE_CALL,
                KeyEvent.KEYCODE_MEDIA_STOP,
                KeyEvent.KEYCODE_MEDIA_PAUSE,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_HEADSETHOOK,
                KeyEvent.KEYCODE_APP_SWITCH -> {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !challengeUnlocked) {
            hideSystemBars()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!challengeUnlocked && AlarmService.isRinging.value) {
            AlarmService.requestRelaunch(this)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!challengeUnlocked && !isFinishing && AlarmService.isRinging.value) {
            AlarmService.requestRelaunch(this)
        }
    }

    private fun forceMaxAlarmVolume() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0) }
    }

    private fun recordWakeAndReschedule(
        app: UygonApplication,
        alarm: AlarmEntity,
        isTestMode: Boolean,
        durationSeconds: Int,
        attempts: Int
    ) {
        app.applicationScope.launch(Dispatchers.IO) {
            app.database.wakeLogDao().insertLog(
                WakeLogEntity(
                    alarmId = alarm.id,
                    alarmLabel = alarm.label,
                    scheduledTimeLabel = alarm.formattedTime(true),
                    challengeType = alarm.challengeType,
                    durationSeconds = durationSeconds,
                    attempts = attempts
                )
            )
            if (!isTestMode && alarm.id > 0L) {
                if (alarm.repeatDaysMask == 0) {
                    app.database.alarmDao().setAlarmEnabled(alarm.id, false)
                    app.alarmScheduler.cancel(alarm.id)
                } else {
                    app.alarmScheduler.schedule(alarm)
                }
            }
        }
    }

    private fun configureLockScreenAndImmersiveMode() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val uz = Locale("uz", "UZ")
            val result = tts?.setLanguage(uz)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("en", "US"))
            }
            ttsReady = true
        }
    }

    private fun speakText(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "uygon_morning_tts")
        }
    }

    override fun onDestroy() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        super.onDestroy()
    }
}

@Composable
private fun RingingScreen(
    alarm: AlarmEntity,
    isTestMode: Boolean,
    useCelsius: Boolean,
    use24Hour: Boolean,
    weather: WeatherSnapshot?,
    autoSpeakWeather: Boolean,
    onVerifiedComplete: (durationSeconds: Int, attempts: Int) -> Unit,
    onSpeakMorning: (String) -> Unit,
    onCloseAfterSummary: () -> Unit
) {
    val startTimeMillis = remember { System.currentTimeMillis() }
    var currentMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var attempts by remember { mutableIntStateOf(1) }
    var completed by remember { mutableStateOf(false) }
    var solvedDurationSec by remember { mutableIntStateOf(0) }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val challengeQueue = remember(alarm.id, alarm.challengeType, alarm.barcodeValue) {
        if (alarm.parsedChallengeType == ChallengeType.MIXED) {
            buildList {
                add(ChallengeType.MATH)
                if (alarm.barcodeValue.isNotBlank()) add(ChallengeType.BARCODE) else add(ChallengeType.MEMORY)
                add(ChallengeType.TYPING)
            }
        } else {
            listOf(alarm.parsedChallengeType)
        }
    }
    var queueIndex by remember { mutableIntStateOf(0) }
    var overriddenChallenge by remember(queueIndex) { mutableStateOf<ChallengeType?>(null) }
    val baseChallenge = challengeQueue[queueIndex.coerceAtMost(challengeQueue.lastIndex)]
    val activeChallenge = overriddenChallenge ?: baseChallenge

    fun switchToNextFallbackChallenge() {
        val rotation = buildList {
            add(ChallengeType.SHAKE)
            add(ChallengeType.MEMORY)
            add(ChallengeType.SEQUENCE)
            add(ChallengeType.TYPING)
            if (alarm.barcodeValue.isNotBlank()) add(ChallengeType.BARCODE)
        }.filter { it != activeChallenge }
        val next = rotation.firstOrNull() ?: ChallengeType.SHAKE
        overriddenChallenge = next
        infoBanner = "«${next.shortTitleUz}» shartiga o'tildi! Ovoz hali ham 100% baland."
        scope.launch {
            delay(3200)
            infoBanner = null
        }
    }

    LaunchedEffect(Unit) {
        while (!completed) {
            currentMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    // Strictly block Back navigation while ringing
    BackHandler(enabled = !completed) {
        infoBanner = "Chiqish bloklangan! Avval shartni bajaring."
        scope.launch {
            delay(2500)
            infoBanner = null
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    val timeFmt = remember(use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", Locale.US)
    }
    val soundObj = remember(alarm.ringtoneUri) {
        BuiltInAlarmSounds.findByCode(alarm.ringtoneUri)
    }

    val morningSummarySpeech = remember(weather, useCelsius) {
        if (weather != null) {
            "Xayrli tong! ${weather.cityName}da hozir ${weather.formatTemp(weather.currentTempC, useCelsius)} ${weather.conditionUz}. ${weather.morningAdviceUz}"
        } else {
            "Xayrli tong! Kuningiz barakali va unumli o'tsin!"
        }
    }

    fun finishChallengeStep() {
        if (queueIndex + 1 < challengeQueue.size) {
            queueIndex++
            overriddenChallenge = null
        } else {
            solvedDurationSec = ((System.currentTimeMillis() - startTimeMillis) / 1000L).toInt().coerceAtLeast(1)
            completed = true
            onVerifiedComplete(solvedDurationSec, attempts)
            if (autoSpeakWeather) {
                onSpeakMorning(morningSummarySpeech)
            }
        }
    }

    val bgBrush = if (completed) {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.background
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                SolarCoral.copy(alpha = 0.25f),
                SolarAmber.copy(alpha = 0.10f),
                MaterialTheme.colorScheme.background
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AnimatedContent(targetState = completed, label = "alarm_complete_state") { isDone ->
            if (!isDone) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Urgent locked header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTestMode) "SINOV · 100% OVOZ" else "100% BALAND OVOZ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Chiqish bloklangan",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Chiqish bloklangan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = timeFmt.format(Date(currentMillis)),
                        fontFamily = MonoClockFont,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${alarm.label.ifBlank { "Uyg'onish vaqti!" }}  ·  ${soundObj.displayTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    if (weather != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = weatherIconFor(weather.weatherCode, weather.isDay),
                                    contentDescription = weather.conditionUz,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${weather.cityName} · ${weather.formatTemp(weather.currentTempC, useCelsius)} · ${weather.conditionUz}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (infoBanner != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = infoBanner.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (challengeQueue.size > 1) {
                                "Majburiy shart (${queueIndex + 1}/${challengeQueue.size}): ${activeChallenge.titleUz}"
                            } else {
                                "Majburiy shart: ${activeChallenge.titleUz}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (activeChallenge) {
                        ChallengeType.MATH -> MathChallengeView(
                            difficulty = alarm.parsedDifficulty,
                            totalProblems = if (challengeQueue.size > 1) 2 else alarm.challengeCount,
                            onAttemptError = { attempts++ },
                            onSwitchToOtherChallenge = { switchToNextFallbackChallenge() },
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.BARCODE -> BarcodeChallengeView(
                            targetBarcodeValue = alarm.barcodeValue,
                            targetBarcodeLabel = alarm.barcodeLabel,
                            isPreviewMode = isTestMode,
                            onAttemptError = { attempts++ },
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.SHAKE -> ShakeChallengeView(
                            difficulty = alarm.parsedDifficulty,
                            targetShakes = alarm.challengeCount.coerceAtLeast(15),
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.TYPING -> TypingChallengeView(
                            totalPhrases = if (challengeQueue.size > 1) 1 else alarm.challengeCount.coerceAtMost(3),
                            onAttemptError = { attempts++ },
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.MEMORY -> MemoryChallengeView(
                            difficulty = alarm.parsedDifficulty,
                            totalRounds = if (challengeQueue.size > 1) 2 else alarm.challengeCount.coerceAtMost(4),
                            onAttemptError = { attempts++ },
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.SEQUENCE -> SequenceChallengeView(
                            difficulty = alarm.parsedDifficulty,
                            totalRounds = if (challengeQueue.size > 1) 1 else alarm.challengeCount.coerceAtMost(3),
                            onAttemptError = { attempts++ },
                            onComplete = { finishChallengeStep() }
                        )

                        ChallengeType.MIXED -> Unit
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Muvaffaqiyatli",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(76.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Xayrli tong!",
                        fontFamily = OutfitFont,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Shart $solvedDurationSec soniyada bajarildi · Ovoz o'chirildi",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (weather != null) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${weather.cityName} · ${weather.formatTemp(weather.currentTempC, useCelsius)}",
                                        fontFamily = OutfitFont,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = weather.conditionUz,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = weather.morningAdviceUz,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = { onSpeakMorning(morningSummarySpeech) },
                                    modifier = Modifier.testTag("speak_morning_weather_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ovozli o'qish")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onCloseAfterSummary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("close_morning_summary_button")
                    ) {
                        Text("Kunni boshlash", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
