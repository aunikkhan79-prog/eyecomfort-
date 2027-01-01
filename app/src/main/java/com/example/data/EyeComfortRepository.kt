package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for offline Eye Comfort settings & Room data.
 * Uses SharedPreferences for fast synchronous reads by ForegroundService, TileService, and Widget,
 * paired with Room for per-app mode rules and completed session history.
 */
class EyeComfortRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dao: EyeComfortDao = EyeComfortDatabase.getInstance(context).eyeComfortDao()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<EyeComfortSettings> = _settings.asStateFlow()

    val appRules: Flow<List<AppModeRuleEntity>> = dao.observeAppRules()
    val recentSessions: Flow<List<RelaxSessionLogEntity>> = dao.observeRecentSessions()

    fun observeTodaySessionsCount(startOfDayMillis: Long): Flow<Int> =
        dao.observeSessionCountSince(startOfDayMillis)

    private fun readSettings(): EyeComfortSettings = EyeComfortSettings(
        masterEnabled = prefs.getBoolean(KEY_MASTER_ENABLED, false),
        activeMode = EyeMode.fromId(prefs.getString(KEY_ACTIVE_MODE, EyeMode.NIGHT.id)),
        systemBrightnessPercent = prefs.getInt(KEY_SYS_BRIGHTNESS, 50).coerceIn(1, 100),
        autoBrightnessEnabled = prefs.getBoolean(KEY_AUTO_BRIGHTNESS, false),
        dayAutoBrightness = prefs.getInt(KEY_DAY_AUTO_BRIGHTNESS, 72).coerceIn(10, 100),
        eveningAutoBrightness = prefs.getInt(KEY_EVENING_AUTO_BRIGHTNESS, 42).coerceIn(10, 100),
        nightAutoBrightness = prefs.getInt(KEY_NIGHT_AUTO_BRIGHTNESS, 18).coerceIn(5, 100),
        extraDimEnabled = prefs.getBoolean(KEY_EXTRA_DIM_ENABLED, false),
        extraDimPercent = prefs.getInt(KEY_EXTRA_DIM_PERCENT, 30).coerceIn(0, 75),
        blueFilterEnabled = prefs.getBoolean(KEY_BLUE_ENABLED, true),
        blueFilterWarmth = prefs.getInt(KEY_BLUE_WARMTH, 65).coerceIn(0, 100),
        blueFilterStrength = prefs.getInt(KEY_BLUE_STRENGTH, 32).coerceIn(0, 75),
        scheduleType = ScheduleType.fromId(prefs.getString(KEY_SCHEDULE_TYPE, ScheduleType.OFF.id)),
        scheduleCityId = prefs.getString(KEY_SCHEDULE_CITY, "dhaka") ?: "dhaka",
        manualStartMinutes = prefs.getInt(KEY_MANUAL_START_MIN, 19 * 60),
        manualEndMinutes = prefs.getInt(KEY_MANUAL_END_MIN, 6 * 60),
        transitionDurationMinutes = prefs.getInt(KEY_TRANSITION_MIN, 30).coerceIn(0, 120),
        scheduledMode = EyeMode.fromId(prefs.getString(KEY_SCHEDULED_MODE, EyeMode.NIGHT.id)),
        perAppAutoModeEnabled = prefs.getBoolean(KEY_PER_APP_AUTO, false),
        reminder2020Enabled = prefs.getBoolean(KEY_REM_2020, false),
        reminderBlinkEnabled = prefs.getBoolean(KEY_REM_BLINK, false),
        reminderBlinkIntervalMin = prefs.getInt(KEY_REM_BLINK_MIN, 15).coerceIn(5, 60),
        reminderWaterEnabled = prefs.getBoolean(KEY_REM_WATER, false),
        reminderWaterIntervalMin = prefs.getInt(KEY_REM_WATER_MIN, 60).coerceIn(15, 180),
        reminderBedtimeEnabled = prefs.getBoolean(KEY_REM_BEDTIME, false),
        bedtimeMinutes = prefs.getInt(KEY_BEDTIME_MIN, 22 * 60 + 30),
        reminderSoundEnabled = prefs.getBoolean(KEY_REM_SOUND, false),
        usageLimitEnabled = prefs.getBoolean(KEY_USAGE_LIMIT_ENABLED, false),
        dailyUsageLimitMinutes = prefs.getInt(KEY_DAILY_LIMIT_MIN, 240).coerceIn(30, 720),
        customBrightness = prefs.getInt(KEY_CUSTOM_BRIGHTNESS, 50).coerceIn(1, 100),
        customDimEnabled = prefs.getBoolean(KEY_CUSTOM_DIM_ENABLED, false),
        customDimPercent = prefs.getInt(KEY_CUSTOM_DIM_PERCENT, 20).coerceIn(0, 75),
        customBlueEnabled = prefs.getBoolean(KEY_CUSTOM_BLUE_ENABLED, true),
        customBlueWarmth = prefs.getInt(KEY_CUSTOM_BLUE_WARMTH, 55).coerceIn(0, 100),
        customBlueStrength = prefs.getInt(KEY_CUSTOM_BLUE_STRENGTH, 28).coerceIn(0, 75),
        lastActiveAppLabel = prefs.getString(KEY_LAST_APP_LABEL, "") ?: "",
        emergencyOffTimestamp = prefs.getLong(KEY_EMERGENCY_OFF_TS, 0L),
    )

    fun refreshFromDisk() {
        _settings.value = readSettings()
    }

    fun updateSettings(transform: (EyeComfortSettings) -> EyeComfortSettings): EyeComfortSettings {
        val next = transform(readSettings())
        persistSettings(next)
        _settings.value = next
        return next
    }

    fun applyModePreset(mode: EyeMode, turnOnMaster: Boolean = true): EyeComfortSettings {
        return updateSettings { current ->
            if (mode == EyeMode.CUSTOM) {
                current.copy(
                    masterEnabled = if (turnOnMaster) true else current.masterEnabled,
                    activeMode = EyeMode.CUSTOM,
                    systemBrightnessPercent = current.customBrightness,
                    extraDimEnabled = current.customDimEnabled,
                    extraDimPercent = current.customDimPercent,
                    blueFilterEnabled = current.customBlueEnabled,
                    blueFilterWarmth = current.customBlueWarmth,
                    blueFilterStrength = current.customBlueStrength,
                )
            } else {
                current.copy(
                    masterEnabled = if (turnOnMaster) true else current.masterEnabled,
                    activeMode = mode,
                    systemBrightnessPercent = mode.defaultBrightness,
                    extraDimEnabled = mode.defaultDimEnabled,
                    extraDimPercent = mode.defaultDimPercent,
                    blueFilterEnabled = mode.defaultBlueEnabled,
                    blueFilterWarmth = mode.defaultBlueWarmth,
                    blueFilterStrength = mode.defaultBlueStrength,
                )
            }
        }
    }

    fun emergencyTurnEverythingOff(): EyeComfortSettings {
        return updateSettings { current ->
            current.copy(
                masterEnabled = false,
                extraDimEnabled = false,
                blueFilterEnabled = false,
                autoBrightnessEnabled = false,
                scheduleType = ScheduleType.OFF,
                perAppAutoModeEnabled = false,
                reminder2020Enabled = false,
                reminderBlinkEnabled = false,
                reminderWaterEnabled = false,
                reminderBedtimeEnabled = false,
                usageLimitEnabled = false,
                lastActiveAppLabel = "",
                emergencyOffTimestamp = System.currentTimeMillis(),
            )
        }
    }

    fun wasUsageWarningShownToday(dateKey: String): Boolean =
        prefs.getString(KEY_LAST_USAGE_WARN_DAY, "") == dateKey

    fun markUsageWarningShownToday(dateKey: String) {
        prefs.edit().putString(KEY_LAST_USAGE_WARN_DAY, dateKey).apply()
    }

    private fun persistSettings(s: EyeComfortSettings) {
        prefs.edit()
            .putBoolean(KEY_MASTER_ENABLED, s.masterEnabled)
            .putString(KEY_ACTIVE_MODE, s.activeMode.id)
            .putInt(KEY_SYS_BRIGHTNESS, s.systemBrightnessPercent.coerceIn(1, 100))
            .putBoolean(KEY_AUTO_BRIGHTNESS, s.autoBrightnessEnabled)
            .putInt(KEY_DAY_AUTO_BRIGHTNESS, s.dayAutoBrightness.coerceIn(10, 100))
            .putInt(KEY_EVENING_AUTO_BRIGHTNESS, s.eveningAutoBrightness.coerceIn(10, 100))
            .putInt(KEY_NIGHT_AUTO_BRIGHTNESS, s.nightAutoBrightness.coerceIn(5, 100))
            .putBoolean(KEY_EXTRA_DIM_ENABLED, s.extraDimEnabled)
            .putInt(KEY_EXTRA_DIM_PERCENT, s.extraDimPercent.coerceIn(0, 75))
            .putBoolean(KEY_BLUE_ENABLED, s.blueFilterEnabled)
            .putInt(KEY_BLUE_WARMTH, s.blueFilterWarmth.coerceIn(0, 100))
            .putInt(KEY_BLUE_STRENGTH, s.blueFilterStrength.coerceIn(0, 75))
            .putString(KEY_SCHEDULE_TYPE, s.scheduleType.id)
            .putString(KEY_SCHEDULE_CITY, s.scheduleCityId)
            .putInt(KEY_MANUAL_START_MIN, s.manualStartMinutes)
            .putInt(KEY_MANUAL_END_MIN, s.manualEndMinutes)
            .putInt(KEY_TRANSITION_MIN, s.transitionDurationMinutes.coerceIn(0, 120))
            .putString(KEY_SCHEDULED_MODE, s.scheduledMode.id)
            .putBoolean(KEY_PER_APP_AUTO, s.perAppAutoModeEnabled)
            .putBoolean(KEY_REM_2020, s.reminder2020Enabled)
            .putBoolean(KEY_REM_BLINK, s.reminderBlinkEnabled)
            .putInt(KEY_REM_BLINK_MIN, s.reminderBlinkIntervalMin.coerceIn(5, 60))
            .putBoolean(KEY_REM_WATER, s.reminderWaterEnabled)
            .putInt(KEY_REM_WATER_MIN, s.reminderWaterIntervalMin.coerceIn(15, 180))
            .putBoolean(KEY_REM_BEDTIME, s.reminderBedtimeEnabled)
            .putInt(KEY_BEDTIME_MIN, s.bedtimeMinutes)
            .putBoolean(KEY_REM_SOUND, s.reminderSoundEnabled)
            .putBoolean(KEY_USAGE_LIMIT_ENABLED, s.usageLimitEnabled)
            .putInt(KEY_DAILY_LIMIT_MIN, s.dailyUsageLimitMinutes.coerceIn(30, 720))
            .putInt(KEY_CUSTOM_BRIGHTNESS, s.customBrightness.coerceIn(1, 100))
            .putBoolean(KEY_CUSTOM_DIM_ENABLED, s.customDimEnabled)
            .putInt(KEY_CUSTOM_DIM_PERCENT, s.customDimPercent.coerceIn(0, 75))
            .putBoolean(KEY_CUSTOM_BLUE_ENABLED, s.customBlueEnabled)
            .putInt(KEY_CUSTOM_BLUE_WARMTH, s.customBlueWarmth.coerceIn(0, 100))
            .putInt(KEY_CUSTOM_BLUE_STRENGTH, s.customBlueStrength.coerceIn(0, 75))
            .putString(KEY_LAST_APP_LABEL, s.lastActiveAppLabel)
            .putLong(KEY_EMERGENCY_OFF_TS, s.emergencyOffTimestamp)
            .apply()
    }

    suspend fun getEnabledAppRules(): List<AppModeRuleEntity> = dao.getEnabledAppRules()

    suspend fun upsertAppRule(rule: AppModeRuleEntity) = dao.upsertAppRule(rule)

    suspend fun deleteAppRule(packageName: String) = dao.deleteAppRule(packageName)

    suspend fun logSession(sessionType: String, durationSeconds: Int) {
        dao.insertSessionLog(
            RelaxSessionLogEntity(
                sessionType = sessionType,
                durationSeconds = durationSeconds,
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "eye_comfort_settings"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_SYS_BRIGHTNESS = "sys_brightness"
        private const val KEY_AUTO_BRIGHTNESS = "auto_brightness"
        private const val KEY_DAY_AUTO_BRIGHTNESS = "day_auto_brightness"
        private const val KEY_EVENING_AUTO_BRIGHTNESS = "evening_auto_brightness"
        private const val KEY_NIGHT_AUTO_BRIGHTNESS = "night_auto_brightness"
        private const val KEY_EXTRA_DIM_ENABLED = "extra_dim_enabled"
        private const val KEY_EXTRA_DIM_PERCENT = "extra_dim_percent"
        private const val KEY_BLUE_ENABLED = "blue_enabled"
        private const val KEY_BLUE_WARMTH = "blue_warmth"
        private const val KEY_BLUE_STRENGTH = "blue_strength"
        private const val KEY_SCHEDULE_TYPE = "schedule_type"
        private const val KEY_SCHEDULE_CITY = "schedule_city"
        private const val KEY_MANUAL_START_MIN = "manual_start_min"
        private const val KEY_MANUAL_END_MIN = "manual_end_min"
        private const val KEY_TRANSITION_MIN = "transition_min"
        private const val KEY_SCHEDULED_MODE = "scheduled_mode"
        private const val KEY_PER_APP_AUTO = "per_app_auto"
        private const val KEY_REM_2020 = "rem_2020"
        private const val KEY_REM_BLINK = "rem_blink"
        private const val KEY_REM_BLINK_MIN = "rem_blink_min"
        private const val KEY_REM_WATER = "rem_water"
        private const val KEY_REM_WATER_MIN = "rem_water_min"
        private const val KEY_REM_BEDTIME = "rem_bedtime"
        private const val KEY_BEDTIME_MIN = "bedtime_min"
        private const val KEY_REM_SOUND = "rem_sound"
        private const val KEY_USAGE_LIMIT_ENABLED = "usage_limit_enabled"
        private const val KEY_DAILY_LIMIT_MIN = "daily_limit_min"
        private const val KEY_CUSTOM_BRIGHTNESS = "custom_brightness"
        private const val KEY_CUSTOM_DIM_ENABLED = "custom_dim_enabled"
        private const val KEY_CUSTOM_DIM_PERCENT = "custom_dim_percent"
        private const val KEY_CUSTOM_BLUE_ENABLED = "custom_blue_enabled"
        private const val KEY_CUSTOM_BLUE_WARMTH = "custom_blue_warmth"
        private const val KEY_CUSTOM_BLUE_STRENGTH = "custom_blue_strength"
        private const val KEY_LAST_APP_LABEL = "last_app_label"
        private const val KEY_EMERGENCY_OFF_TS = "emergency_off_ts"
        private const val KEY_LAST_USAGE_WARN_DAY = "last_usage_warn_day"
    }
}
