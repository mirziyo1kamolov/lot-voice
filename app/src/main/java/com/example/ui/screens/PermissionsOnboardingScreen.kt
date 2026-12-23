package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.MonoClockFont
import com.example.ui.theme.SolarAmber

private data class PermissionStatusSnapshot(
    val notificationsOk: Boolean,
    val cameraOk: Boolean,
    val locationOk: Boolean,
    val exactAlarmOk: Boolean,
    val fullScreenOk: Boolean,
    val batteryOk: Boolean,
    val alarmVolPercent: Int
)

private fun readPermissionSnapshot(context: Context): PermissionStatusSnapshot {
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

    val cameraOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

    val locationOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    val exactAlarmOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
    } else true

    val fullScreenOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.canUseFullScreenIntent() == true
    } else true

    val batteryOk = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
        ?.isIgnoringBatteryOptimizations(context.packageName) == true

    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val volPct = if (am != null) {
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_ALARM)
        ((cur.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else 100

    return PermissionStatusSnapshot(
        notificationsOk = notifOk,
        cameraOk = cameraOk,
        locationOk = locationOk,
        exactAlarmOk = exactAlarmOk,
        fullScreenOk = fullScreenOk,
        batteryOk = batteryOk,
        alarmVolPercent = volPct
    )
}

@Composable
fun PermissionsOnboardingScreen(
    isRevisit: Boolean = false,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val status = remember(refreshTick) { readPermissionSnapshot(context) }

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    val singleNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val singleCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val singleLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val checks = listOf(
        status.notificationsOk,
        status.cameraOk,
        status.locationOk,
        status.exactAlarmOk,
        status.fullScreenOk,
        status.batteryOk
    )
    val grantedCount = checks.count { it }
    val allRuntimeGranted = status.notificationsOk && status.cameraOk && status.locationOk

    val bgBrush = Brush.verticalGradient(
        listOf(
            SolarAmber.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.background
        )
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isRevisit) "Ruxsatlarni tekshirish" else "Xush kelibsiz — Uyg'on!",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Budilnik o'chiq/ochiq ekranda ham 100% ishlashi uchun quyidagi ruxsatlarni yoqing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Progress Summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tayyorgarlik darajasi",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$grantedCount / 6 tayyor",
                                fontFamily = MonoClockFont,
                                fontWeight = FontWeight.Bold,
                                color = if (grantedCount == 6) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { grantedCount / 6f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }
                }

                // Quick All-in-one Runtime Button
                if (!allRuntimeGranted) {
                    Button(
                        onClick = {
                            val toRequest = buildList {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationsOk) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                if (!status.cameraOk) add(Manifest.permission.CAMERA)
                                if (!status.locationOk) add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }.toTypedArray()
                            if (toRequest.isNotEmpty()) {
                                multiLauncher.launch(toRequest)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("grant_all_runtime_permissions_button")
                    ) {
                        Text("Asosiy ruxsatlarni birga berish")
                    }
                }

                // Individual Permission Rows
                PermissionWizardCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Bildirishnomalar",
                    subtitle = "Budilnik signali va ogohlantirish oynasini chiqarish uchun",
                    granted = status.notificationsOk,
                    actionLabel = "Ruxsat berish",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            singleNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    testTag = "perm_notif_button"
                )

                PermissionWizardCard(
                    icon = Icons.Rounded.CameraAlt,
                    title = "Kamera (Shtrix-kod)",
                    subtitle = "Uy buyumining shtrix-kodi yoki QR-kodini skanerlash uchun",
                    granted = status.cameraOk,
                    actionLabel = "Ruxsat berish",
                    onClick = { singleCameraLauncher.launch(Manifest.permission.CAMERA) },
                    testTag = "perm_camera_button"
                )

                PermissionWizardCard(
                    icon = Icons.Rounded.LocationOn,
                    title = "Joylashuv (Ob-havo)",
                    subtitle = "Shahringiz ob-havosini avtomatik aniqlash uchun",
                    granted = status.locationOk,
                    actionLabel = "Ruxsat berish",
                    onClick = { singleLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    testTag = "perm_location_button"
                )

                PermissionWizardCard(
                    icon = Icons.Rounded.Alarm,
                    title = "Aniq budilnik",
                    subtitle = "Sozlamalardan aniq soniyada chalishga ruxsat bering",
                    granted = status.exactAlarmOk,
                    actionLabel = "Sozlama",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                    },
                    testTag = "perm_exact_alarm_button"
                )

                PermissionWizardCard(
                    icon = Icons.Rounded.Fullscreen,
                    title = "Qulflangan ekranda ochish",
                    subtitle = "Ekran o'chiq paytda ham budilnikni to'liq ochish uchun",
                    granted = status.fullScreenOk,
                    actionLabel = "Sozlama",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                    testTag = "perm_fullscreen_button"
                )

                PermissionWizardCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Batareya cheklovisiz ishlash",
                    subtitle = "Ilova yopilganda ham tizim budilnikni to'xtatmasligi uchun",
                    granted = status.batteryOk,
                    actionLabel = "Sozlama",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }.onFailure {
                            openAppSettings(context)
                        }
                    },
                    testTag = "perm_battery_button"
                )

                // Alarm Stream Volume Readiness Row
                PermissionWizardCard(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "Budilnik ovozi (${status.alarmVolPercent}%)",
                    subtitle = "Hozir bosib budilnik ovozini 100% ga ko'tarib qo'ying",
                    granted = status.alarmVolPercent >= 95,
                    actionLabel = "100% qilish",
                    onClick = {
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                        if (am != null) {
                            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
                            runCatching {
                                am.setStreamVolume(AudioManager.STREAM_ALARM, max, AudioManager.FLAG_SHOW_UI)
                            }
                        }
                        refreshTick++
                    },
                    testTag = "perm_volume_max_button"
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button")
            ) {
                Text(
                    text = if (isRevisit) "Tayyor — qaytish"
                    else if (grantedCount == 6) "Boshlash"
                    else "Davom etish ($grantedCount/6)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (!isRevisit && grantedCount < 6) {
                TextButton(
                    onClick = onContinue,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        "Keyinroq sozlamalardan yoqaman",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionWizardCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (granted) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (granted) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Berilgan",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag(testTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        )
    }
}

private fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
    }
}
