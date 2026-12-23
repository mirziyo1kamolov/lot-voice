package com.example.alarm

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChallengeDifficulty
import com.example.ui.theme.MonoClockFont
import com.example.ui.theme.OutfitFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sqrt

// 1. MATEMATIKA CHALLENGE
@Composable
fun MathChallengeView(
    difficulty: ChallengeDifficulty,
    totalProblems: Int,
    onAttemptError: () -> Unit,
    onSwitchToOtherChallenge: (() -> Unit)? = null,
    onComplete: () -> Unit
) {
    val count = totalProblems.coerceAtLeast(1)
    val maxMissesBeforeSwitch = 3
    var currentIndex by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(ChallengeGenerators.generateMathProblem(difficulty)) }
    var input by remember { mutableStateOf("") }
    var wrongCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun submit() {
        val parsed = input.toIntOrNull()
        if (parsed == problem.answer) {
            errorMessage = null
            wrongCount = 0
            if (currentIndex + 1 >= count) {
                onComplete()
            } else {
                currentIndex++
                input = ""
                problem = ChallengeGenerators.generateMathProblem(difficulty)
            }
        } else {
            onAttemptError()
            wrongCount++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            input = ""
            if (onSwitchToOtherChallenge != null && wrongCount >= maxMissesBeforeSwitch) {
                errorMessage = "3 marta topilmadi — boshqa shartga o'tilmoqda..."
                scope.launch {
                    delay(650)
                    onSwitchToOtherChallenge()
                }
            } else {
                val left = (maxMissesBeforeSwitch - wrongCount).coerceAtLeast(1)
                errorMessage = if (onSwitchToOtherChallenge != null) {
                    "Noto'g'ri! Yana $left imkoniyat — keyin boshqa shartga o'tiladi."
                } else {
                    "Noto'g'ri javob! Qayta hisoblang."
                }
                scope.launch {
                    listOf(18f, -18f, 12f, -12f, 6f, -6f, 0f).forEach { target ->
                        shakeOffset.animateTo(target, tween(45))
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressPills(current = currentIndex + 1, total = count, label = "Misol ${currentIndex + 1} / $count")
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(vertical = 22.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = problem.expression,
                    fontFamily = MonoClockFont,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(
                            width = 2.dp,
                            color = if (errorMessage != null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = input.ifEmpty { "?" },
                        fontFamily = MonoClockFont,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (input.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.primary
                    )
                }
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                if (onSwitchToOtherChallenge != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onSwitchToOtherChallenge,
                        modifier = Modifier.testTag("switch_from_math_button")
                    ) {
                        Text(
                            text = "Topa olmadim — boshqa shartga o'tish",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tactile Numeric Pad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("DEL", "0", "OK")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isOk = key == "OK"
                        val isDel = key == "DEL"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    when {
                                        isDel -> {
                                            if (input.isNotEmpty()) input = input.dropLast(1)
                                            errorMessage = null
                                        }
                                        isOk -> {
                                            if (input.isNotEmpty()) submit()
                                        }
                                        else -> {
                                            if (input.length < 6) {
                                                input += key
                                                errorMessage = null
                                            }
                                        }
                                    }
                                }
                                .testTag("math_key_$key"),
                            color = when {
                                isOk -> MaterialTheme.colorScheme.primary
                                isDel -> MaterialTheme.colorScheme.surfaceContainerHighest
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    isOk -> Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Tekshirish",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    isDel -> Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "O'chirish",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    else -> Text(
                                        text = key,
                                        fontFamily = MonoClockFont,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 2. BARCODE SCANNING CHALLENGE (CameraX + ML Kit)
@Composable
fun BarcodeChallengeView(
    targetBarcodeValue: String,
    targetBarcodeLabel: String,
    isPreviewMode: Boolean = false,
    onAttemptError: () -> Unit,
    onComplete: () -> Unit
) {
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var fallbackToMath by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    if (fallbackToMath) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Zaxira majburiy shart: 3 ta qiyin matematika misolini yeching.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            MathChallengeView(
                difficulty = ChallengeDifficulty.HARD,
                totalProblems = 3,
                onAttemptError = onAttemptError,
                onComplete = onComplete
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "Buyum shtrix-kodi",
                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (targetBarcodeValue.isBlank()) {
                            "Istalgan shtrix-kodni skanerlang"
                        } else {
                            "Toping: ${targetBarcodeLabel.ifBlank { "Saqlangan buyum" }}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (targetBarcodeValue.isBlank()) {
                            "Ushbu budilnikka aniq shtrix-kod biriktirilmagan"
                        } else {
                            "Kod oxiri: ••••${targetBarcodeValue.takeLast(4)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BarcodeScannerView(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp),
            highlightError = isError,
            onBarcodeScanned = { scanned ->
                if (targetBarcodeValue.isBlank() ||
                    scanned.value.equals(targetBarcodeValue.trim(), ignoreCase = true)
                ) {
                    isError = false
                    statusText = "Tasdiqlandi! (${scanned.formatLabel})"
                    onComplete()
                } else {
                    isError = true
                    onAttemptError()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    statusText = "Noto'g'ri kod (••••${scanned.value.takeLast(4)})! Kerakli buyumni toping."
                }
            },
            onPermissionDeniedContent = {
                OutlinedButton(
                    onClick = { fallbackToMath = true },
                    modifier = Modifier.testTag("barcode_fallback_math_button")
                ) {
                    Text("O'rniga 3 ta qiyin misol yechish")
                }
            }
        )

        if (statusText != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = statusText.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = { fallbackToMath = true },
            modifier = Modifier.testTag("barcode_emergency_math_button")
        ) {
            Text(
                text = if (isPreviewMode) "Matematika shartini sinash"
                else "Buyum yo'qmi? 3 ta qiyin misol yechish",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 3. SHAKE CHALLENGE (Real Hardware Accelerometer)
@Composable
fun ShakeChallengeView(
    difficulty: ChallengeDifficulty,
    targetShakes: Int,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val requiredShakes = targetShakes.coerceAtLeast(10)
    var shakeCount by remember { mutableIntStateOf(0) }
    var lastShakeMillis by remember { mutableLongStateOf(0L) }
    var intensity by remember { mutableStateOf(0f) }
    val threshold = when (difficulty) {
        ChallengeDifficulty.EASY -> 13.5f
        ChallengeDifficulty.MEDIUM -> 16.0f
        ChallengeDifficulty.HARD -> 19.0f
    }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val accelerometer = remember {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    fun triggerVibrationTick() {
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    DisposableEffect(accelerometer) {
        if (sensorManager == null || accelerometer == null) {
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gForce = sqrt(x * x + y * y + z * z)
                    intensity = ((gForce - 9.8f) / 14f).coerceIn(0f, 1f)
                    val now = System.currentTimeMillis()
                    if (gForce > threshold && now - lastShakeMillis > 240L) {
                        lastShakeMillis = now
                        shakeCount++
                        triggerVibrationTick()
                        if (shakeCount >= requiredShakes) {
                            onComplete()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val progress by animateFloatAsState(
        targetValue = (shakeCount.toFloat() / requiredShakes).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.7f),
        label = "shake_progress"
    )
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Telefonni qattiqroq silkiting!",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Akselerometr sensori faol · Chegara: ${difficulty.titleUz}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(22.dp))

        Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = "Silkitish",
                    tint = primary,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "${(requiredShakes - shakeCount).coerceAtLeast(0)}",
                    fontFamily = MonoClockFont,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "marta qoldi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        if (accelerometer == null) {
            // Only shown on hardware without an accelerometer sensor
            Button(
                onClick = {
                    shakeCount++
                    if (shakeCount >= requiredShakes) onComplete()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("shake_fallback_button")
            ) {
                Text("Sensor topilmadi — bosib davom eting ($shakeCount/$requiredShakes)")
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(intensity.coerceAtLeast(0.05f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(primary)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Silkitish kuchi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 4. TYPING CHALLENGE (Uzbek morning affirmations)
@Composable
fun TypingChallengeView(
    totalPhrases: Int,
    onAttemptError: () -> Unit,
    onComplete: () -> Unit
) {
    val count = totalPhrases.coerceAtLeast(1)
    var index by remember { mutableIntStateOf(0) }
    var targetPhrase by remember { mutableStateOf(ChallengeGenerators.pickPhrase()) }
    var typed by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        StepProgressPills(current = index + 1, total = count, label = "Jumla ${index + 1} / $count")
        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Quyidagi matnni aynan yozing:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = targetPhrase,
                    fontFamily = OutfitFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = typed,
            onValueChange = {
                typed = it
                errorMsg = null
            },
            label = { Text("Bu yerga yozing") },
            isError = errorMsg != null,
            supportingText = if (errorMsg != null) {
                { Text(errorMsg.orEmpty()) }
            } else {
                { Text("${typed.length} / ${targetPhrase.length} belgi") }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("typing_challenge_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                if (typed.trim().equals(targetPhrase.trim(), ignoreCase = true)) {
                    if (index + 1 >= count) {
                        onComplete()
                    } else {
                        index++
                        targetPhrase = ChallengeGenerators.pickPhrase(exclude = targetPhrase)
                        typed = ""
                        errorMsg = null
                    }
                } else {
                    onAttemptError()
                    errorMsg = "Matn to'liq mos kelmadi! Har bir harfni tekshiring."
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("typing_submit_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Tekshirish", style = MaterialTheme.typography.titleMedium)
        }
    }
}

// 5. MEMORY PATTERN CHALLENGE (3x3 glowing grid)
@Composable
fun MemoryChallengeView(
    difficulty: ChallengeDifficulty,
    totalRounds: Int,
    onAttemptError: () -> Unit,
    onComplete: () -> Unit
) {
    val rounds = totalRounds.coerceAtLeast(1)
    var round by remember { mutableIntStateOf(0) }
    val baseLen = when (difficulty) {
        ChallengeDifficulty.EASY -> 3
        ChallengeDifficulty.MEDIUM -> 4
        ChallengeDifficulty.HARD -> 5
    }
    var pattern by remember(round) {
        mutableStateOf(ChallengeGenerators.generateMemoryPattern(baseLen + round.coerceAtMost(2)))
    }
    var showingPattern by remember { mutableStateOf(true) }
    var activeTile by remember { mutableIntStateOf(-1) }
    val userTaps = remember { mutableStateListOf<Int>() }
    var statusText by remember { mutableStateOf("Naqshni eslab qoling...") }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(pattern) {
        showingPattern = true
        userTaps.clear()
        statusText = "Diqqat bilan kuzating..."
        isError = false
        delay(550)
        for (tile in pattern) {
            activeTile = tile
            delay(460)
            activeTile = -1
            delay(220)
        }
        showingPattern = false
        statusText = "Endi xuddi shu tartibda bosing (${pattern.size} ta)"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressPills(current = round + 1, total = rounds, label = "Bosqich ${round + 1} / $rounds")
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0..2) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.84f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val isLit = activeTile == idx
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isLit -> MaterialTheme.colorScheme.primary
                                isError -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            animationSpec = tween(140),
                            label = "mem_tile_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(bgColor)
                                .border(
                                    width = if (isLit) 2.dp else 1.dp,
                                    color = if (isLit) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable(enabled = !showingPattern) {
                                    val expected = pattern.getOrNull(userTaps.size)
                                    if (idx == expected) {
                                        userTaps.add(idx)
                                        isError = false
                                        if (userTaps.size == pattern.size) {
                                            if (round + 1 >= rounds) {
                                                onComplete()
                                            } else {
                                                round++
                                            }
                                        }
                                    } else {
                                        isError = true
                                        onAttemptError()
                                        statusText = "Xato! Naqsh qaytadan ko'rsatiladi..."
                                        pattern = pattern.toList() // retriggers LaunchedEffect
                                    }
                                }
                                .testTag("memory_tile_$idx")
                        )
                    }
                }
            }
        }
    }
}

// 6. SEQUENCE NUMBER CHALLENGE (Tap 1..N in ascending order)
@Composable
fun SequenceChallengeView(
    difficulty: ChallengeDifficulty,
    totalRounds: Int,
    onAttemptError: () -> Unit,
    onComplete: () -> Unit
) {
    val rounds = totalRounds.coerceAtLeast(1)
    val tileCount = ChallengeGenerators.sequenceGridCount(difficulty)
    val columns = if (tileCount == 9) 3 else 4
    var round by remember { mutableIntStateOf(0) }
    var numbers by remember(round) { mutableStateOf((1..tileCount).shuffled()) }
    var nextExpected by remember(round) { mutableIntStateOf(1) }
    var errorFlash by remember { mutableStateOf(false) }

    LaunchedEffect(errorFlash) {
        if (errorFlash) {
            delay(350)
            errorFlash = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressPills(current = round + 1, total = rounds, label = "Bosqich ${round + 1} / $rounds")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Keyingi raqam: $nextExpected",
            fontFamily = MonoClockFont,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (errorFlash) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(14.dp))

        val chunked = numbers.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chunked.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { num ->
                        val solved = num < nextExpected
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !solved) {
                                    if (num == nextExpected) {
                                        if (nextExpected >= tileCount) {
                                            if (round + 1 >= rounds) {
                                                onComplete()
                                            } else {
                                                round++
                                            }
                                        } else {
                                            nextExpected++
                                        }
                                    } else {
                                        errorFlash = true
                                        onAttemptError()
                                        nextExpected = 1
                                        numbers = numbers.shuffled()
                                    }
                                }
                                .testTag("seq_tile_$num"),
                            color = when {
                                solved -> MaterialTheme.colorScheme.tertiaryContainer
                                errorFlash -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$num",
                                    fontFamily = MonoClockFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (solved) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepProgressPills(current: Int, total: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total.coerceAtMost(8)) { idx ->
                val active = idx < current
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(if (idx == current - 1) 28.dp else 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                )
            }
        }
    }
}
