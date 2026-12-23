package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.ChallengeType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun challengeIconFor(type: ChallengeType): ImageVector = when (type) {
    ChallengeType.MATH -> Icons.Rounded.Calculate
    ChallengeType.BARCODE -> Icons.Rounded.QrCodeScanner
    ChallengeType.SHAKE -> Icons.Rounded.Vibration
    ChallengeType.TYPING -> Icons.Rounded.Keyboard
    ChallengeType.MEMORY -> Icons.Rounded.GridView
    ChallengeType.SEQUENCE -> Icons.Rounded.FormatListNumbered
    ChallengeType.MIXED -> Icons.Rounded.AutoAwesome
}

fun weatherIconFor(code: Int, isDay: Boolean = true): ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2 -> if (isDay) Icons.Rounded.CloudQueue else Icons.Rounded.NightsStay
    3 -> Icons.Rounded.Cloud
    45, 48 -> Icons.Rounded.Grain
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> if (isDay) Icons.Rounded.CloudQueue else Icons.Rounded.NightsStay
}

fun formatUzbekDate(millis: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val weekdays = arrayOf(
        "Yakshanba", "Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba"
    )
    val months = arrayOf(
        "yanvar", "fevral", "mart", "aprel", "may", "iyun",
        "iyul", "avgust", "sentyabr", "oktyabr", "noyabr", "dekabr"
    )
    val weekday = weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = months[cal.get(Calendar.MONTH)]
    return "$weekday, $day-$month"
}

fun formatShortTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
