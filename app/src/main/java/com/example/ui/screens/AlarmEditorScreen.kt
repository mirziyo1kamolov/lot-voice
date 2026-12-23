package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.BarcodeScannerView
import com.example.alarm.BuiltInAlarmSounds
import com.example.alarm.ScannedBarcodeResult
import com.example.data.AlarmEntity
import com.example.data.ChallengeDifficulty
import com.example.data.ChallengeType
import com.example.data.SavedBarcodeEntity
import com.example.ui.components.BuiltInSoundPickerDialog
import com.example.ui.components.challengeIconFor
import com.example.ui.theme.MonoClockFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    initialAlarm: AlarmEntity?,
    use24Hour: Boolean,
    savedBarcodes: List<SavedBarcodeEntity>,
    onSave: (AlarmEntity) -> Unit,
    onDeleteBarcode: (SavedBarcodeEntity) -> Unit,
    onRegisterBarcode: (name: String, value: String, formatLabel: String, onSaved: (SavedBarcodeEntity) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    val base = initialAlarm ?: AlarmEntity(hour = 6, minute = 30, label = "Tonggi uyg'onish")
    val timeState = rememberTimePickerState(
        initialHour = base.hour,
        initialMinute = base.minute,
        is24Hour = use24Hour
    )
    var useKeyboardTimeInput by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf(base.label) }
    var repeatMask by remember { mutableIntStateOf(base.repeatDaysMask) }
    var challengeType by remember { mutableStateOf(base.parsedChallengeType) }
    var difficulty by remember { mutableStateOf(base.parsedDifficulty) }
    var challengeCount by remember { mutableIntStateOf(base.challengeCount) }
    var barcodeValue by remember { mutableStateOf(base.barcodeValue) }
    var barcodeLabel by remember { mutableStateOf(base.barcodeLabel) }
    var vibrate by remember { mutableStateOf(base.vibrate) }
    var gradualVolume by remember { mutableStateOf(false) }
    var preventVolumeMute by remember { mutableStateOf(true) }
    var strictMode by remember { mutableStateOf(true) }
    var snoozeEnabled by remember { mutableStateOf(false) }
    var snoozeMinutes by remember { mutableIntStateOf(base.snoozeMinutes) }
    val initialSound = remember { BuiltInAlarmSounds.findByCode(base.ringtoneUri) }
    var ringtoneUri by remember { mutableStateOf(initialSound.code) }
    var ringtoneTitle by remember { mutableStateOf(initialSound.displayTitle) }

    var showBarcodeScannerDialog by remember { mutableStateOf(false) }
    var showSoundPickerDialog by remember { mutableStateOf(false) }

    val labelPresets = listOf("Bomdod", "Yugurish", "Ishga", "Darsga", "Dori ichish")

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Orqaga")
                }
                Text(
                    text = if (initialAlarm == null) "Yangi budilnik" else "Budilnikni tahrirlash",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(
                    onClick = {
                        onSave(
                            base.copy(
                                hour = timeState.hour,
                                minute = timeState.minute,
                                label = label.trim().ifBlank { "Tonggi uyg'onish" },
                                isEnabled = true,
                                repeatDaysMask = repeatMask,
                                challengeType = challengeType.name,
                                difficulty = difficulty.name,
                                challengeCount = challengeCount,
                                barcodeValue = barcodeValue,
                                barcodeLabel = barcodeLabel,
                                vibrate = vibrate,
                                gradualVolume = gradualVolume,
                                preventVolumeMute = preventVolumeMute,
                                strictMode = strictMode,
                                snoozeEnabled = if (strictMode) false else snoozeEnabled,
                                snoozeMinutes = snoozeMinutes,
                                ringtoneUri = ringtoneUri,
                                ringtoneTitle = ringtoneTitle
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("editor_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Saqlash")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Time Picker Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val pickerColors = TimePickerDefaults.colors(
                            clockDialColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectorColor = MaterialTheme.colorScheme.primary,
                            periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        if (useKeyboardTimeInput) {
                            TimeInput(state = timeState, colors = pickerColors)
                        } else {
                            TimePicker(state = timeState, colors = pickerColors)
                        }
                        TextButton(onClick = { useKeyboardTimeInput = !useKeyboardTimeInput }) {
                            Text(
                                if (useKeyboardTimeInput) "Soat siferblatiga qaytish"
                                else "Raqamli kiritishga o'tish"
                            )
                        }
                    }
                }

                // Label + quick presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Budilnik nomi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_label_input"),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        labelPresets.forEach { preset ->
                            FilterChip(
                                selected = label == preset,
                                onClick = { label = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }

                // Repeat Days Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Takrorlanish", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AlarmEntity.DAY_LABELS_UZ.forEachIndexed { idx, day ->
                                val selected = (repeatMask and (1 shl idx)) != 0
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            repeatMask = repeatMask xor (1 shl idx)
                                        }
                                        .testTag("day_chip_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = repeatMask == AlarmEntity.MASK_EVERYDAY,
                                onClick = { repeatMask = AlarmEntity.MASK_EVERYDAY },
                                label = { Text("Har kuni") }
                            )
                            FilterChip(
                                selected = repeatMask == AlarmEntity.MASK_WEEKDAYS,
                                onClick = { repeatMask = AlarmEntity.MASK_WEEKDAYS },
                                label = { Text("Ish kunlari") }
                            )
                            FilterChip(
                                selected = repeatMask == 0,
                                onClick = { repeatMask = 0 },
                                label = { Text("Bir marta") }
                            )
                        }
                    }
                }

                // Mandatory Challenge Picker
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Ovozni o'chirish sharti (Majburiy)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Ushbu shart bajarilmaguncha budilnik ovozi o'chmaydi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Highlighted primary pair: Math & Barcode
                        val orderedTypes = listOf(
                            ChallengeType.MATH,
                            ChallengeType.BARCODE,
                            ChallengeType.SHAKE,
                            ChallengeType.TYPING,
                            ChallengeType.MEMORY,
                            ChallengeType.SEQUENCE,
                            ChallengeType.MIXED
                        )
                        orderedTypes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { type ->
                                    val selected = challengeType == type
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                challengeType = type
                                                challengeCount = type.defaultCount
                                            }
                                            .testTag("select_challenge_${type.name}"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = challengeIconFor(type),
                                                contentDescription = type.titleUz,
                                                tint = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = type.shortTitleUz,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (type == ChallengeType.MATH || type == ChallengeType.BARCODE) "Tavsiya etiladi" else type.unitUz,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        // BARCODE Setup Block (when BARCODE or MIXED selected)
                        if (challengeType == ChallengeType.BARCODE || challengeType == ChallengeType.MIXED) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.QrCode2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (barcodeValue.isBlank()) "Buyum shtrix-kodi tanlanmagan"
                                                else barcodeLabel.ifBlank { "Saqlangan buyum" },
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = if (barcodeValue.isBlank()) "Masalan: tish pastasi, qahva idishi yoki eshikdagi QR-kod"
                                                else "Kod: ••••${barcodeValue.takeLast(6)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { showBarcodeScannerDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("scan_new_barcode_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (barcodeValue.isBlank()) "Yangi buyumni skanerlash"
                                            else "Boshqa shtrix-kodni skanerlash"
                                        )
                                    }

                                    if (savedBarcodes.isNotEmpty()) {
                                        Text(
                                            text = "Saqlangan uy buyumlari:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        savedBarcodes.forEach { item ->
                                            val isSelected = barcodeValue == item.barcodeValue
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        barcodeValue = item.barcodeValue
                                                        barcodeLabel = item.name
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.QrCode2,
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(item.name, style = MaterialTheme.typography.labelLarge)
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
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Difficulty & Count Controls (for non-barcode challenges)
                        if (challengeType != ChallengeType.BARCODE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChallengeDifficulty.entries.forEach { diff ->
                                    FilterChip(
                                        selected = difficulty == diff,
                                        onClick = { difficulty = diff },
                                        label = { Text(diff.titleUz) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (challengeType != ChallengeType.MIXED) {
                                val range = when (challengeType) {
                                    ChallengeType.SHAKE -> 10..60
                                    ChallengeType.MATH -> 1..10
                                    else -> 1..5
                                }
                                val step = if (challengeType == ChallengeType.SHAKE) 5 else 1
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Miqdori",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                challengeCount = (challengeCount - step).coerceAtLeast(range.first)
                                            },
                                            modifier = Modifier.testTag("count_minus_button")
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Kamaytirish")
                                        }
                                        Text(
                                            text = "$challengeCount ${challengeType.unitUz}",
                                            fontFamily = MonoClockFont,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                challengeCount = (challengeCount + step).coerceAtMost(range.last)
                                            },
                                            modifier = Modifier.testTag("count_plus_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Oshirish")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Built-in 50 Loud Sounds Picker (external custom sounds disabled)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showSoundPickerDialog = true }
                        .testTag("open_sound_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = "Signal ovozi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Signal ovozi (50 ta baland)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                ringtoneTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "Tanlash",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Pro Protection Info (locked at 100% max volume & blocked exit)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Qat'iy himoya (Doimiy faol)",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = "Ovoz doim 100% baland, tashqi ovoz qo'shish yopiq, chiqish va ovoz tugmalari bloklangan, ilova yopilsa ham chaladi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        EditorToggleRow(
                            title = "Tebranish (Vibratsiya)",
                            subtitle = "Signal bilan birga kuchli tebranish",
                            checked = vibrate,
                            onCheckedChange = { vibrate = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSoundPickerDialog) {
        BuiltInSoundPickerDialog(
            selectedCode = ringtoneUri,
            onSelect = { sound ->
                ringtoneUri = sound.code
                ringtoneTitle = sound.displayTitle
                showSoundPickerDialog = false
            },
            onDismiss = { showSoundPickerDialog = false }
        )
    }

    if (showBarcodeScannerDialog) {
        RegisterBarcodeDialog(
            onDismiss = { showBarcodeScannerDialog = false },
            onSaved = { name, scanned ->
                onRegisterBarcode(name, scanned.value, scanned.formatLabel) { saved ->
                    barcodeValue = saved.barcodeValue
                    barcodeLabel = saved.name
                }
                showBarcodeScannerDialog = false
            }
        )
    }
}

@Composable
private fun EditorToggleRow(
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
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun RegisterBarcodeDialog(
    onDismiss: () -> Unit,
    onSaved: (name: String, scanned: ScannedBarcodeResult) -> Unit
) {
    var captured by remember { mutableStateOf<ScannedBarcodeResult?>(null) }
    var itemName by remember { mutableStateOf("") }
    val presets = listOf("Tish pastasi", "Qahva idishi", "Choy qutisi", "Oshxona mahsuloti", "Dori qutisi")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(28.dp)),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (captured == null) "Buyumni skanerlang" else "Buyumga nom bering",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish")
                    }
                }

                if (captured == null) {
                    Text(
                        text = "Uyg'onganda turib borishingiz kerak bo'lgan uy ichidagi buyumning shtrix-kodi yoki QR-kodini kameraga ko'rsating.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BarcodeScannerView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        onBarcodeScanned = { scanned ->
                            captured = scanned
                        }
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Skanerlandi (${captured!!.formatLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    captured!!.value,
                                    fontFamily = MonoClockFont,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Buyum nomi (masalan: Tish pastasi)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barcode_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { p ->
                            FilterChip(
                                selected = itemName == p,
                                onClick = { itemName = p },
                                label = { Text(p) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { captured = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Qayta skaner")
                        }
                        Button(
                            onClick = { onSaved(itemName.ifBlank { "Uy buyumi" }, captured!!) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_registered_barcode_button")
                        ) {
                            Text("Saqlash")
                        }
                    }
                }
            }
        }
    }
}
