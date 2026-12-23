package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar
import java.util.Locale

enum class ChallengeType(
    val titleUz: String,
    val shortTitleUz: String,
    val descriptionUz: String,
    val defaultCount: Int,
    val unitUz: String
) {
    MATH(
        titleUz = "Matematika misoli",
        shortTitleUz = "Matematika",
        descriptionUz = "Arifmetik misollarni to'g'ri yechmaguncha ovoz o'chmaydi",
        defaultCount = 3,
        unitUz = "ta misol"
    ),
    BARCODE(
        titleUz = "Shtrix-kod skaneri",
        shortTitleUz = "Shtrix-kod",
        descriptionUz = "Uy ichidagi tanlangan buyumning shtrix-kodini kamera bilan skanerlang",
        defaultCount = 1,
        unitUz = "ta kod"
    ),
    SHAKE(
        titleUz = "Telefonni silkitish",
        shortTitleUz = "Silkitish",
        descriptionUz = "Telefonni akselerometr sensori orqali faol silkiting",
        defaultCount = 20,
        unitUz = "marta"
    ),
    TYPING(
        titleUz = "Matnni yozish",
        shortTitleUz = "Matn terish",
        descriptionUz = "Tonggi foydali jumlani xatosiz qayta yozing",
        defaultCount = 2,
        unitUz = "ta jumla"
    ),
    MEMORY(
        titleUz = "Xotira naqshi",
        shortTitleUz = "Xotira",
        descriptionUz = "Yonib-o'chgan kataklar tartibini eslab qolib takrorlang",
        defaultCount = 3,
        unitUz = "bosqich"
    ),
    SEQUENCE(
        titleUz = "Tartib raqamlari",
        shortTitleUz = "Tartib",
        descriptionUz = "Aralash raqamlarni 1 dan boshlab ketma-ket bosing",
        defaultCount = 2,
        unitUz = "bosqich"
    ),
    MIXED(
        titleUz = "Aralash Pro",
        shortTitleUz = "Aralash",
        descriptionUz = "Matematika + Xotira + Shtrix-kod/Matn kombinatsiyasi",
        defaultCount = 2,
        unitUz = "ta shart"
    );

    companion object {
        fun fromName(value: String): ChallengeType =
            entries.firstOrNull { it.name == value } ?: MATH
    }
}

enum class ChallengeDifficulty(
    val titleUz: String,
    val level: Int
) {
    EASY("Oson", 1),
    MEDIUM("O'rta", 2),
    HARD("Qiyin", 3);

    companion object {
        fun fromName(value: String): ChallengeDifficulty =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "Tonggi uyg'onish",
    val isEnabled: Boolean = true,
    val repeatDaysMask: Int = 0, // bit 0=Mon .. bit 6=Sun; 0=one-time
    val challengeType: String = ChallengeType.MATH.name,
    val difficulty: String = ChallengeDifficulty.MEDIUM.name,
    val challengeCount: Int = 3,
    val barcodeValue: String = "",
    val barcodeLabel: String = "",
    val vibrate: Boolean = true,
    val gradualVolume: Boolean = false,
    val preventVolumeMute: Boolean = true,
    val strictMode: Boolean = true,
    val ringtoneUri: String = "siren_01",
    val ringtoneTitle: String = "01. Qattiq Sirena",
    val snoozeEnabled: Boolean = false,
    val snoozeMinutes: Int = 5,
    val createdAt: Long = System.currentTimeMillis()
) {
    val parsedChallengeType: ChallengeType
        get() = ChallengeType.fromName(challengeType)

    val parsedDifficulty: ChallengeDifficulty
        get() = ChallengeDifficulty.fromName(difficulty)

    fun formattedTime(use24Hour: Boolean = true): String {
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, minute)
        } else {
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.US, "%d:%02d", h12, minute)
        }
    }

    fun amPmSuffix(use24Hour: Boolean = true): String {
        if (use24Hour) return ""
        return if (hour < 12) "AM" else "PM"
    }

    fun repeatDaysSummaryUz(): String {
        if (repeatDaysMask == 0) return "Bir marta"
        if (repeatDaysMask == 0b1111111) return "Har kuni"
        if (repeatDaysMask == 0b0011111) return "Ish kunlari"
        if (repeatDaysMask == 0b1100000) return "Dam olish"
        val labels = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")
        return labels.filterIndexed { index, _ -> (repeatDaysMask and (1 shl index)) != 0 }
            .joinToString(" · ")
    }

    fun isDaySelected(dayIndexMonZero: Int): Boolean =
        (repeatDaysMask and (1 shl dayIndexMonZero)) != 0

    fun nextTriggerMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }
        for (offset in 0..7) {
            val check = Calendar.getInstance().apply {
                timeInMillis = candidate.timeInMillis
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val monZero = calendarDayToMonZero(check.get(Calendar.DAY_OF_WEEK))
            if (isDaySelected(monZero) && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    companion object {
        const val MASK_EVERYDAY = 0b1111111
        const val MASK_WEEKDAYS = 0b0011111
        const val MASK_WEEKEND = 0b1100000
        val DAY_LABELS_UZ = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")

        fun calendarDayToMonZero(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }
}

@Entity(tableName = "saved_barcodes")
data class SavedBarcodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcodeValue: String,
    val formatLabel: String = "EAN-13 / QR",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wake_logs")
data class WakeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val alarmLabel: String,
    val scheduledTimeLabel: String,
    val dismissedAtMillis: Long = System.currentTimeMillis(),
    val challengeType: String,
    val durationSeconds: Int,
    val attempts: Int = 1
) {
    val parsedChallengeType: ChallengeType
        get() = ChallengeType.fromName(challengeType)
}

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTemp: Double,
    val apparentTemp: Double,
    val weatherCode: Int,
    val humidity: Int,
    val windSpeed: Double,
    val pressure: Double,
    val uvIndex: Double,
    val isDay: Boolean,
    val sunrise: String,
    val sunset: String,
    val hourlyJson: String,
    val dailyJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "delete_feedback")
data class DeleteFeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String, // "ALARM" or "APP"
    val targetLabel: String,
    val reasonsCsv: String,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

fun formatCountdownUz(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diffMinutes = ((targetMillis - nowMillis).coerceAtLeast(0L) + 59_999L) / 60_000L
    val days = diffMinutes / (60 * 24)
    val hours = (diffMinutes % (60 * 24)) / 60
    val minutes = diffMinutes % 60
    return when {
        days > 0 && hours > 0 -> "${days} kun ${hours} soatdan keyin"
        days > 0 -> "${days} kundan keyin"
        hours > 0 && minutes > 0 -> "${hours} soat ${minutes} daqiqadan keyin"
        hours > 0 -> "${hours} soatdan keyin"
        minutes > 0 -> "${minutes} daqiqadan keyin"
        else -> "1 daqiqa ichida"
    }
}
