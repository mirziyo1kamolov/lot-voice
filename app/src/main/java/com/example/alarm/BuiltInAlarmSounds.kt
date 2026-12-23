package com.example.alarm

enum class AlarmWaveform {
    SIREN_SWEEP,
    SQUARE_PULSE,
    BELL_CLANG,
    DUAL_TONE,
    FOG_HORN,
    RADAR_BEEP,
    SAW_RISER,
    STACCATO_ALARM,
    SONAR_PING,
    EMERGENCY_WAIL
}

enum class SoundCategoryUz(val titleUz: String) {
    SIRENA("Sirena"),
    QONGIROQ("Qo'ng'iroq"),
    ELEKTRON("Elektron"),
    GUDOG("Gudok"),
    HARBIY("Harbiy"),
    FAVQULODDA("Favqulodda")
}

data class BuiltInAlarmSound(
    val id: Int, // 1..50
    val code: String,
    val titleUz: String,
    val category: SoundCategoryUz,
    val waveform: AlarmWaveform,
    val baseFreqHz: Float,
    val secondFreqHz: Float,
    val cycleMs: Int,
    val pulseDuty: Float = 0.65f,
    val loudnessLabelUz: String = "Maksimal"
) {
    val displayTitle: String
        get() = String.format("%02d. %s", id, titleUz)
}

object BuiltInAlarmSounds {
    val ALL_50: List<BuiltInAlarmSound> = listOf(
        // Sirena (1..9)
        BuiltInAlarmSound(1, "siren_01", "Qattiq Sirena", SoundCategoryUz.SIRENA, AlarmWaveform.SIREN_SWEEP, 680f, 1520f, 900),
        BuiltInAlarmSound(2, "siren_02", "Tez Yordam Signali", SoundCategoryUz.SIRENA, AlarmWaveform.DUAL_TONE, 740f, 980f, 650),
        BuiltInAlarmSound(3, "siren_03", "Tungi Bo'ron", SoundCategoryUz.SIRENA, AlarmWaveform.SIREN_SWEEP, 520f, 1450f, 1200),
        BuiltInAlarmSound(4, "siren_04", "Baland Ogohlantirish", SoundCategoryUz.SIRENA, AlarmWaveform.SIREN_SWEEP, 920f, 1980f, 700),
        BuiltInAlarmSound(5, "siren_05", "Shahar Sirenasi", SoundCategoryUz.SIRENA, AlarmWaveform.EMERGENCY_WAIL, 600f, 1380f, 1100),
        BuiltInAlarmSound(6, "siren_06", "Politsiya Yoyilmasi", SoundCategoryUz.SIRENA, AlarmWaveform.SIREN_SWEEP, 820f, 1740f, 480),
        BuiltInAlarmSound(7, "siren_07", "Chuqur To'lqin", SoundCategoryUz.SIRENA, AlarmWaveform.EMERGENCY_WAIL, 420f, 1100f, 1400),
        BuiltInAlarmSound(8, "siren_08", "Zudlik Signali", SoundCategoryUz.SIRENA, AlarmWaveform.DUAL_TONE, 880f, 1320f, 420),
        BuiltInAlarmSound(9, "siren_09", "Turbo Sirena", SoundCategoryUz.SIRENA, AlarmWaveform.SIREN_SWEEP, 1050f, 2250f, 380),

        // Qo'ng'iroq (10..18)
        BuiltInAlarmSound(10, "bell_10", "Temir Budilnik", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1180f, 2360f, 220, 0.72f),
        BuiltInAlarmSound(11, "bell_11", "Maktab Qo'ng'irog'i", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1420f, 2840f, 180, 0.75f),
        BuiltInAlarmSound(12, "bell_12", "Bronza Jang", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 920f, 1840f, 280, 0.68f),
        BuiltInAlarmSound(13, "bell_13", "Shiddatli Qo'ng'iroq", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1650f, 3100f, 140, 0.78f),
        BuiltInAlarmSound(14, "bell_14", "Ikki Barabanli Budilnik", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1280f, 2120f, 160, 0.80f),
        BuiltInAlarmSound(15, "bell_15", "Po'lat Charchog'i", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1520f, 2580f, 200, 0.74f),
        BuiltInAlarmSound(16, "bell_16", "Temiryo'l Qo'ng'irog'i", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1080f, 2700f, 340, 0.70f),
        BuiltInAlarmSound(17, "bell_17", "Oltin Zang", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 1780f, 2670f, 240, 0.66f),
        BuiltInAlarmSound(18, "bell_18", "Boks Rungi", SoundCategoryUz.QONGIROQ, AlarmWaveform.BELL_CLANG, 860f, 2240f, 520, 0.82f),

        // Elektron (19..27)
        BuiltInAlarmSound(19, "elec_19", "Kvadrat Impuls", SoundCategoryUz.ELEKTRON, AlarmWaveform.SQUARE_PULSE, 1320f, 1320f, 340, 0.58f),
        BuiltInAlarmSound(20, "elec_20", "Raqamli Zarba", SoundCategoryUz.ELEKTRON, AlarmWaveform.SQUARE_PULSE, 1850f, 1850f, 240, 0.52f),
        BuiltInAlarmSound(21, "elec_21", "Kibernetik Signal", SoundCategoryUz.ELEKTRON, AlarmWaveform.DUAL_TONE, 1480f, 2220f, 260),
        BuiltInAlarmSound(22, "elec_22", "Yuqori Chastota", SoundCategoryUz.ELEKTRON, AlarmWaveform.SQUARE_PULSE, 2340f, 2340f, 290, 0.62f),
        BuiltInAlarmSound(23, "elec_23", "Arra Tishi", SoundCategoryUz.ELEKTRON, AlarmWaveform.SAW_RISER, 580f, 1880f, 550),
        BuiltInAlarmSound(24, "elec_24", "Tez Bipper", SoundCategoryUz.ELEKTRON, AlarmWaveform.STACCATO_ALARM, 2050f, 2050f, 190, 0.55f),
        BuiltInAlarmSound(25, "elec_25", "Lazer Uyg'otgich", SoundCategoryUz.ELEKTRON, AlarmWaveform.SAW_RISER, 2400f, 700f, 430),
        BuiltInAlarmSound(26, "elec_26", "Matrix Impulsi", SoundCategoryUz.ELEKTRON, AlarmWaveform.DUAL_TONE, 1100f, 1760f, 300),
        BuiltInAlarmSound(27, "elec_27", "Kosmik Bipper", SoundCategoryUz.ELEKTRON, AlarmWaveform.SONAR_PING, 1680f, 2480f, 520),

        // Gudok (28..35)
        BuiltInAlarmSound(28, "horn_28", "Kema Gudogi", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 175f, 262f, 1100, 0.72f),
        BuiltInAlarmSound(29, "horn_29", "Poyezd Signali", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 290f, 365f, 950, 0.75f),
        BuiltInAlarmSound(30, "horn_30", "Yuk Mashinasi", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 230f, 308f, 820, 0.78f),
        BuiltInAlarmSound(31, "horn_31", "Zavod Gudogi", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 340f, 455f, 1050, 0.74f),
        BuiltInAlarmSound(32, "horn_32", "Kuchli Karnay", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 410f, 615f, 760, 0.70f),
        BuiltInAlarmSound(33, "horn_33", "Port Signali", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 155f, 232f, 1300, 0.76f),
        BuiltInAlarmSound(34, "horn_34", "Stadion Karnayi", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 465f, 588f, 680, 0.80f),
        BuiltInAlarmSound(35, "horn_35", "Lokomotiv Zarbasi", SoundCategoryUz.GUDOG, AlarmWaveform.FOG_HORN, 260f, 390f, 900, 0.77f),

        // Harbiy (36..43)
        BuiltInAlarmSound(36, "mil_36", "Radar Signali", SoundCategoryUz.HARBIY, AlarmWaveform.RADAR_BEEP, 1980f, 1980f, 460, 0.42f),
        BuiltInAlarmSound(37, "mil_37", "Suv Osti Sonari", SoundCategoryUz.HARBIY, AlarmWaveform.SONAR_PING, 1440f, 1440f, 720),
        BuiltInAlarmSound(38, "mil_38", "Taktik Bipper", SoundCategoryUz.HARBIY, AlarmWaveform.STACCATO_ALARM, 1760f, 1320f, 210, 0.50f),
        BuiltInAlarmSound(39, "mil_39", "Qismda Trevoqa", SoundCategoryUz.HARBIY, AlarmWaveform.DUAL_TONE, 640f, 960f, 340),
        BuiltInAlarmSound(40, "mil_40", "Aviatsiya Radari", SoundCategoryUz.HARBIY, AlarmWaveform.RADAR_BEEP, 2240f, 1680f, 380, 0.46f),
        BuiltInAlarmSound(41, "mil_41", "Bunker Ogohlantiruvi", SoundCategoryUz.HARBIY, AlarmWaveform.EMERGENCY_WAIL, 480f, 960f, 950),
        BuiltInAlarmSound(42, "mil_42", "Katta Zarba", SoundCategoryUz.HARBIY, AlarmWaveform.STACCATO_ALARM, 1540f, 1540f, 160, 0.60f),
        BuiltInAlarmSound(43, "mil_43", "Tezkor Trevoqa", SoundCategoryUz.HARBIY, AlarmWaveform.RADAR_BEEP, 2480f, 2480f, 240, 0.48f),

        // Favqulodda (44..50)
        BuiltInAlarmSound(44, "emg_44", "Yong'in Signali", SoundCategoryUz.FAVQULODDA, AlarmWaveform.STACCATO_ALARM, 2900f, 2900f, 310, 0.64f),
        BuiltInAlarmSound(45, "emg_45", "Yadroviy Trevoqa", SoundCategoryUz.FAVQULODDA, AlarmWaveform.EMERGENCY_WAIL, 540f, 1620f, 1000),
        BuiltInAlarmSound(46, "emg_46", "Qizil Kod", SoundCategoryUz.FAVQULODDA, AlarmWaveform.DUAL_TONE, 990f, 1980f, 300),
        BuiltInAlarmSound(47, "emg_47", "Maksimal Zarba", SoundCategoryUz.FAVQULODDA, AlarmWaveform.SQUARE_PULSE, 1660f, 2490f, 200, 0.72f),
        BuiltInAlarmSound(48, "emg_48", "Tutun Datchigi", SoundCategoryUz.FAVQULODDA, AlarmWaveform.STACCATO_ALARM, 3100f, 3100f, 260, 0.56f),
        BuiltInAlarmSound(49, "emg_49", "Kuchli Tsunami", SoundCategoryUz.FAVQULODDA, AlarmWaveform.SAW_RISER, 360f, 1580f, 850),
        BuiltInAlarmSound(50, "emg_50", "Uyg'onish Bombasi", SoundCategoryUz.FAVQULODDA, AlarmWaveform.EMERGENCY_WAIL, 780f, 2340f, 520),
    )

    val DEFAULT_SOUND: BuiltInAlarmSound = ALL_50.first()

    fun findByCode(code: String): BuiltInAlarmSound =
        ALL_50.firstOrNull { it.code == code } ?: DEFAULT_SOUND

    fun isBuiltInCode(code: String): Boolean =
        ALL_50.any { it.code == code }
}
