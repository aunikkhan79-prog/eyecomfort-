package com.example.data

enum class EyeMode(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val defaultBrightness: Int,
    val defaultDimEnabled: Boolean,
    val defaultDimPercent: Int,
    val defaultBlueEnabled: Boolean,
    val defaultBlueWarmth: Int,
    val defaultBlueStrength: Int,
) {
    READING(
        id = "reading",
        titleBn = "পড়াশোনা",
        subtitleBn = "কোমল উষ্ণ আলো, আরামদায়ক লেখা",
        defaultBrightness = 42,
        defaultDimEnabled = false,
        defaultDimPercent = 10,
        defaultBlueEnabled = true,
        defaultBlueWarmth = 68,
        defaultBlueStrength = 34,
    ),
    NIGHT(
        id = "night",
        titleBn = "রাত",
        subtitleBn = "বেশি উষ্ণ ও কম উজ্জ্বলতা",
        defaultBrightness = 16,
        defaultDimEnabled = true,
        defaultDimPercent = 40,
        defaultBlueEnabled = true,
        defaultBlueWarmth = 86,
        defaultBlueStrength = 48,
    ),
    OUTDOOR(
        id = "outdoor",
        titleBn = "বাইরে",
        subtitleBn = "রোদে পরিষ্কার দেখার উজ্জ্বলতা",
        defaultBrightness = 95,
        defaultDimEnabled = false,
        defaultDimPercent = 0,
        defaultBlueEnabled = false,
        defaultBlueWarmth = 15,
        defaultBlueStrength = 0,
    ),
    VIDEO(
        id = "video",
        titleBn = "ভিডিও",
        subtitleBn = "ভারসাম্যপূর্ণ রঙ ও হালকা সুরক্ষা",
        defaultBrightness = 62,
        defaultDimEnabled = false,
        defaultDimPercent = 5,
        defaultBlueEnabled = true,
        defaultBlueWarmth = 32,
        defaultBlueStrength = 16,
    ),
    GAMING(
        id = "gaming",
        titleBn = "গেমিং",
        subtitleBn = "স্পষ্ট দৃশ্য ও কম ঝলকানি",
        defaultBrightness = 72,
        defaultDimEnabled = false,
        defaultDimPercent = 0,
        defaultBlueEnabled = true,
        defaultBlueWarmth = 24,
        defaultBlueStrength = 12,
    ),
    CUSTOM(
        id = "custom",
        titleBn = "নিজের পছন্দ",
        subtitleBn = "আপনার সাজানো স্লাইডার মান",
        defaultBrightness = 50,
        defaultDimEnabled = false,
        defaultDimPercent = 20,
        defaultBlueEnabled = true,
        defaultBlueWarmth = 55,
        defaultBlueStrength = 28,
    );

    companion object {
        fun fromId(id: String?): EyeMode = entries.find { it.id == id } ?: CUSTOM
    }
}

enum class ScheduleType(val id: String, val labelBn: String) {
    OFF("off", "বন্ধ"),
    SUNSET_TO_SUNRISE("sunset_sunrise", "সূর্যাস্ত থেকে সূর্যোদয়"),
    MANUAL("manual", "নির্দিষ্ট সময়");

    companion object {
        fun fromId(id: String?): ScheduleType = entries.find { it.id == id } ?: OFF
    }
}

data class EyeComfortSettings(
    val masterEnabled: Boolean = false,
    val activeMode: EyeMode = EyeMode.NIGHT,
    val systemBrightnessPercent: Int = 50,
    val autoBrightnessEnabled: Boolean = false,
    val dayAutoBrightness: Int = 72,
    val eveningAutoBrightness: Int = 42,
    val nightAutoBrightness: Int = 18,
    val extraDimEnabled: Boolean = false,
    val extraDimPercent: Int = 30,
    val blueFilterEnabled: Boolean = true,
    val blueFilterWarmth: Int = 65,
    val blueFilterStrength: Int = 32,
    // Schedule
    val scheduleType: ScheduleType = ScheduleType.OFF,
    val scheduleCityId: String = "dhaka",
    val manualStartMinutes: Int = 19 * 60, // 7:00 PM
    val manualEndMinutes: Int = 6 * 60,    // 6:00 AM
    val transitionDurationMinutes: Int = 30,
    val scheduledMode: EyeMode = EyeMode.NIGHT,
    // Per-app automatic mode
    val perAppAutoModeEnabled: Boolean = false,
    // Eye care reminders
    val reminder2020Enabled: Boolean = false,
    val reminderBlinkEnabled: Boolean = false,
    val reminderBlinkIntervalMin: Int = 15,
    val reminderWaterEnabled: Boolean = false,
    val reminderWaterIntervalMin: Int = 60,
    val reminderBedtimeEnabled: Boolean = false,
    val bedtimeMinutes: Int = 22 * 60 + 30, // 10:30 PM
    val reminderSoundEnabled: Boolean = false,
    // Reports & Usage limit
    val usageLimitEnabled: Boolean = false,
    val dailyUsageLimitMinutes: Int = 240, // 4 hours
    // Custom saved snapshot
    val customBrightness: Int = 50,
    val customDimEnabled: Boolean = false,
    val customDimPercent: Int = 20,
    val customBlueEnabled: Boolean = true,
    val customBlueWarmth: Int = 55,
    val customBlueStrength: Int = 28,
    // Last status
    val lastActiveAppLabel: String = "",
    val emergencyOffTimestamp: Long = 0L,
)
