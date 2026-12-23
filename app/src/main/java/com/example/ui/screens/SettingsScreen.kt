package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alarm.BuiltInAlarmSounds
import com.example.alarm.ScannedBarcodeResult
import com.example.data.AppSettings
import com.example.data.SavedBarcodeEntity
import com.example.ui.components.BuiltInSoundPickerDialog
import com.example.ui.theme.MonoClockFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    savedBarcodes: List<SavedBarcodeEntity>,
    onDarkModeChange: (Boolean) -> Unit,
    on24HourChange: (Boolean) -> Unit,
    onCelsiusChange: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onAutoTtsChange: (Boolean) -> Unit,
    onRegisterBarcode: (name: String, value: String, formatLabel: String) -> Unit,
    onDeleteBarcode: (SavedBarcodeEntity) -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    onOpenUninstallFeedback: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAddBarcode by remember { mutableStateOf(false) }
    var showSoundLibrary by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exactAlarmOk = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
        } else true
    }
    val notificationsOk = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }
    val cameraOk = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }
    val locationOk = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Sozlamalar", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Ruxsatlar, ovoz, shtrix-kodlar va ko'rinish",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // System Permissions Diagnostics
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Tizim ruxsatlari holati", style = MaterialTheme.typography.titleMedium)
                    PermissionHealthRow(
                        icon = Icons.Rounded.Alarm,
                        title = "Aniq budilnik",
                        ok = exactAlarmOk,
                        onOpenSettings = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        }
                    )
                    PermissionHealthRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Bildirishnomalar",
                        ok = notificationsOk,
                        onOpenSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                )
                            }
                        }
                    )
                    PermissionHealthRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Kamera (Shtrix-kod uchun)",
                        ok = cameraOk,
                        onOpenSettings = { openAppDetails(context) }
                    )
                    PermissionHealthRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "Joylashuv (Ob-havo uchun)",
                        ok = locationOk,
                        onOpenSettings = { openAppDetails(context) }
                    )
                    OutlinedButton(
                        onClick = onOpenPermissionsWizard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_permissions_wizard_button")
                    ) {
                        Text("Barcha ruxsatlarni to'liq sozlash")
                    }
                }
            }
        }

        // Household Barcodes Library
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saqlangan buyum shtrix-kodlari", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showAddBarcode = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("settings_add_barcode_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Qo'shish")
                        }
                    }
                    if (savedBarcodes.isEmpty()) {
                        Text(
                            text = "Hali buyum shtrix-kodi ro'yxatdan o'tkazilmagan. Tish pastasi, qahva idishi yoki QR-kodni qo'shishingiz mumkin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        savedBarcodes.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${item.formatLabel} · ••••${item.barcodeValue.takeLast(5)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBarcode(item) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "O'chirish",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sound & Volume (Locked at 100% MAX + 50 built-in sounds only)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Signal ovozi (Qulflangan)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "100% MAX",
                            fontFamily = MonoClockFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = "Ilovada faqat 50 ta ichki baland ovoz mavjud. Ovoz doim eng baland darajada chaladi va tashqaridan ovoz qo'shib bo'lmaydi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showSoundLibrary = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browse_50_sounds_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("50 ta baland ovozni tinglash")
                    }
                }
            }
        }

        // Display & Weather toggles
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Tungi ko'rinish",
                        subtitle = "Ko'zga qulay qorong'i mavzu",
                        checked = settings.darkMode,
                        onCheckedChange = onDarkModeChange
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Alarm,
                        title = "24-soatlik format",
                        subtitle = "Masalan: 18:30 o'rniga 6:30 PM",
                        checked = settings.use24HourFormat,
                        onCheckedChange = on24HourChange
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "Selsiy (°C) birligi",
                        subtitle = "O'chirilsa Farengeyt (°F) ko'rsatiladi",
                        checked = settings.tempUnitCelsius,
                        onCheckedChange = onCelsiusChange
                    )
                    SettingSwitchRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = "Xayrli tong ob-havo ovozi",
                        subtitle = "Shart bajarilgach ob-havoni ovozli o'qib beradi",
                        checked = settings.autoReadWeatherOnDismiss,
                        onCheckedChange = onAutoTtsChange
                    )
                }
            }
        }

        // Privacy On-Device Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "To'liq telefoningizda ishlaydi",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Budilniklar, shtrix-kodlar, matematika shartlari va statistika qurilmangiz ichida saqlanadi. Ro'yxatdan o'tish talab qilinmaydi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Uninstall / Feedback prompt button
        item {
            OutlinedButton(
                onClick = onOpenUninstallFeedback,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_uninstall_feedback_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ilovani o'chirish / Fikr bildirish")
            }
        }
    }

    if (showSoundLibrary) {
        BuiltInSoundPickerDialog(
            selectedCode = BuiltInAlarmSounds.DEFAULT_SOUND.code,
            readOnlyLibrary = true,
            onDismiss = { showSoundLibrary = false }
        )
    }

    if (showAddBarcode) {
        RegisterBarcodeDialog(
            onDismiss = { showAddBarcode = false },
            onSaved = { name, scanned: ScannedBarcodeResult ->
                onRegisterBarcode(name, scanned.value, scanned.formatLabel)
                showAddBarcode = false
            }
        )
    }
}

@Composable
private fun PermissionHealthRow(
    icon: ImageVector,
    title: String,
    ok: Boolean,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (ok) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Ruxsat berilgan",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp)
            )
        } else {
            OutlinedButton(
                onClick = onOpenSettings,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Yoqish", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openAppDetails(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
    }
}
