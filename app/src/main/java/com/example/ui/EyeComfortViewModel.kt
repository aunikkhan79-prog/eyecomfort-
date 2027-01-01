package com.example.ui

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppModeRuleEntity
import com.example.data.EyeComfortRepository
import com.example.data.EyeComfortSettings
import com.example.data.EyeMode
import com.example.data.RelaxSessionLogEntity
import com.example.data.ScheduleType
import com.example.quick.EyeComfortTileService
import com.example.quick.EyeComfortWidgetProvider
import com.example.service.OverlayFilterService
import com.example.system.DeviceCapabilities
import com.example.system.DeviceCapabilityHelper
import com.example.system.InstalledAppItem
import com.example.system.ReminderScheduler
import com.example.system.UsageReportSnapshot
import com.example.system.UsageStatsHelper
import com.example.util.OverlayMath
import com.example.util.OverlayRenderSpec
import com.example.util.SolarCalculator
import com.example.util.SolarTimes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab { CONTROL, MODES, EYE_CARE, REPORTS }

enum class PendingPermissionType {
    OVERLAY,
    WRITE_SETTINGS,
    USAGE_STATS,
    NOTIFICATIONS,
    CAMERA,
}

class EyeComfortViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = EyeComfortRepository(appContext)

    val settings: StateFlow<EyeComfortSettings> = repository.settings
    val appRules: StateFlow<List<AppModeRuleEntity>> = repository.appRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentSessions: StateFlow<List<RelaxSessionLogEntity>> = repository.recentSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(MainTab.CONTROL)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _capabilities = MutableStateFlow(DeviceCapabilityHelper.inspect(appContext))
    val capabilities: StateFlow<DeviceCapabilities> = _capabilities.asStateFlow()

    private val _usageReport = MutableStateFlow(UsageStatsHelper.emptyNoPermission())
    val usageReport: StateFlow<UsageReportSnapshot> = _usageReport.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _showRelaxBreakScreen = MutableStateFlow(false)
    val showRelaxBreakScreen: StateFlow<Boolean> = _showRelaxBreakScreen.asStateFlow()

    private val _showDistanceSessionScreen = MutableStateFlow(false)
    val showDistanceSessionScreen: StateFlow<Boolean> = _showDistanceSessionScreen.asStateFlow()

    private val _pendingPermissionDialog = MutableStateFlow<PendingPermissionType?>(null)
    val pendingPermissionDialog: StateFlow<PendingPermissionType?> = _pendingPermissionDialog.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        refreshSystemState()
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab == MainTab.REPORTS) {
            refreshUsageReport()
        }
    }

    fun refreshSystemState() {
        repository.refreshFromDisk()
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (caps.hasUsageStats) {
            refreshUsageReport()
        } else {
            _usageReport.value = UsageStatsHelper.emptyNoPermission()
        }
    }

    fun refreshUsageReport() {
        viewModelScope.launch(Dispatchers.IO) {
            _usageReport.value = UsageStatsHelper.loadReport(appContext)
        }
    }

    fun loadInstalledApps() {
        if (_installedApps.value.isNotEmpty() || _isLoadingApps.value) return
        _isLoadingApps.value = true
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = DeviceCapabilityHelper.getInstalledLauncherApps(appContext)
            _isLoadingApps.value = false
        }
    }

    fun openRelaxBreak() {
        _showRelaxBreakScreen.value = true
    }

    fun closeRelaxBreak() {
        _showRelaxBreakScreen.value = false
    }

    fun openDistanceSession() {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (!caps.hasFrontCamera) {
            _bannerMessage.value = "এই ফোনে সামনের ক্যামেরা পাওয়া যায়নি, তাই দূরত্ব যাচাই চালু করা সম্ভব নয়।"
            return
        }
        if (!caps.hasCameraPermission) {
            _pendingPermissionDialog.value = PendingPermissionType.CAMERA
            return
        }
        _showDistanceSessionScreen.value = true
    }

    fun openDistanceSessionAfterPermission() {
        _capabilities.value = DeviceCapabilityHelper.inspect(appContext)
        if (_capabilities.value.hasCameraPermission) {
            _showDistanceSessionScreen.value = true
        }
    }

    fun closeDistanceSession() {
        _showDistanceSessionScreen.value = false
    }

    fun showPermissionExplanation(type: PendingPermissionType) {
        _pendingPermissionDialog.value = type
    }

    fun dismissPermissionExplanation() {
        _pendingPermissionDialog.value = null
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun currentOverlayPreview(s: EyeComfortSettings): OverlayRenderSpec {
        return OverlayMath.computeOverlay(
            extraDimEnabled = s.extraDimEnabled,
            extraDimPercent = s.extraDimPercent,
            blueFilterEnabled = s.blueFilterEnabled,
            blueFilterStrengthPercent = s.blueFilterStrength,
            blueFilterWarmthPercent = s.blueFilterWarmth,
            transitionFactor = 1f,
        )
    }

    fun solarTimesForCity(cityId: String): SolarTimes {
        val city = SolarCalculator.cityById(cityId)
        return SolarCalculator.calculate(
            latitude = city.latitude,
            longitude = city.longitude,
            utcOffsetHours = city.utcOffsetHours,
        )
    }

    fun setMasterEnabled(enabled: Boolean) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.canDrawOverlays) {
            _pendingPermissionDialog.value = PendingPermissionType.OVERLAY
        }
        val next = repository.updateSettings { it.copy(masterEnabled = enabled) }
        syncServiceAndQuickControls(next)
    }

    fun setSystemBrightness(percent: Int) {
        val clamped = percent.coerceIn(1, 100)
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (!caps.canWriteSettings) {
            _pendingPermissionDialog.value = PendingPermissionType.WRITE_SETTINGS
        } else {
            DeviceCapabilityHelper.applySystemBrightnessPercent(appContext, clamped)
        }
        repository.updateSettings {
            it.copy(
                systemBrightnessPercent = clamped,
                activeMode = EyeMode.CUSTOM,
                customBrightness = clamped,
                autoBrightnessEnabled = false,
            )
        }
    }

    fun setAutoBrightnessEnabled(enabled: Boolean) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.canWriteSettings) {
            _pendingPermissionDialog.value = PendingPermissionType.WRITE_SETTINGS
        }
        val next = repository.updateSettings { it.copy(autoBrightnessEnabled = enabled) }
        if (enabled && !caps.hasLightSensor && caps.canWriteSettings) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val target = SolarCalculator.timeOfDayBrightnessPercent(
                hourOfDay = hour,
                dayBrightnessPref = next.dayAutoBrightness,
                eveningBrightnessPref = next.eveningAutoBrightness,
                nightBrightnessPref = next.nightAutoBrightness,
            )
            DeviceCapabilityHelper.applySystemBrightnessPercent(appContext, target)
            repository.updateSettings { it.copy(systemBrightnessPercent = target) }
        }
        syncServiceAndQuickControls(repository.settings.value)
    }

    fun setAutoBrightnessPrefs(day: Int, evening: Int, night: Int) {
        val next = repository.updateSettings {
            it.copy(
                dayAutoBrightness = day.coerceIn(10, 100),
                eveningAutoBrightness = evening.coerceIn(10, 100),
                nightAutoBrightness = night.coerceIn(5, 100),
            )
        }
        if (next.autoBrightnessEnabled && !_capabilities.value.hasLightSensor && _capabilities.value.canWriteSettings) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val target = SolarCalculator.timeOfDayBrightnessPercent(hour, next.dayAutoBrightness, next.eveningAutoBrightness, next.nightAutoBrightness)
            DeviceCapabilityHelper.applySystemBrightnessPercent(appContext, target)
            repository.updateSettings { it.copy(systemBrightnessPercent = target) }
        }
    }

    fun setExtraDimEnabled(enabled: Boolean) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.canDrawOverlays) {
            _pendingPermissionDialog.value = PendingPermissionType.OVERLAY
        }
        val next = repository.updateSettings {
            it.copy(
                extraDimEnabled = enabled,
                masterEnabled = if (enabled) true else it.masterEnabled,
                activeMode = EyeMode.CUSTOM,
                customDimEnabled = enabled,
            )
        }
        syncServiceAndQuickControls(next)
    }

    fun setExtraDimPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 75)
        val next = repository.updateSettings {
            it.copy(
                extraDimPercent = clamped,
                activeMode = EyeMode.CUSTOM,
                customDimPercent = clamped,
            )
        }
        if (next.masterEnabled) syncServiceAndQuickControls(next)
    }

    fun setBlueFilterEnabled(enabled: Boolean) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.canDrawOverlays) {
            _pendingPermissionDialog.value = PendingPermissionType.OVERLAY
        }
        val next = repository.updateSettings {
            it.copy(
                blueFilterEnabled = enabled,
                masterEnabled = if (enabled) true else it.masterEnabled,
                activeMode = EyeMode.CUSTOM,
                customBlueEnabled = enabled,
            )
        }
        syncServiceAndQuickControls(next)
    }

    fun setBlueFilterWarmth(warmth: Int) {
        val clamped = warmth.coerceIn(0, 100)
        val next = repository.updateSettings {
            it.copy(
                blueFilterWarmth = clamped,
                activeMode = EyeMode.CUSTOM,
                customBlueWarmth = clamped,
            )
        }
        if (next.masterEnabled) syncServiceAndQuickControls(next)
    }

    fun setBlueFilterStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 75)
        val next = repository.updateSettings {
            it.copy(
                blueFilterStrength = clamped,
                activeMode = EyeMode.CUSTOM,
                customBlueStrength = clamped,
            )
        }
        if (next.masterEnabled) syncServiceAndQuickControls(next)
    }

    fun applyMode(mode: EyeMode) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if ((mode.defaultDimEnabled || mode.defaultBlueEnabled) && !caps.canDrawOverlays) {
            _pendingPermissionDialog.value = PendingPermissionType.OVERLAY
        }
        val next = repository.applyModePreset(mode, turnOnMaster = true)
        if (caps.canWriteSettings) {
            DeviceCapabilityHelper.applySystemBrightnessPercent(appContext, next.systemBrightnessPercent)
        }
        syncServiceAndQuickControls(next)
        _bannerMessage.value = "‘${mode.titleBn}’ মোড চালু হয়েছে।"
    }

    fun setScheduleType(type: ScheduleType) {
        val next = repository.updateSettings { it.copy(scheduleType = type) }
        syncServiceAndQuickControls(next)
    }

    fun setScheduleCity(cityId: String) {
        val next = repository.updateSettings { it.copy(scheduleCityId = cityId) }
        syncServiceAndQuickControls(next)
    }

    fun setManualScheduleTimes(startMinutes: Int, endMinutes: Int) {
        val next = repository.updateSettings {
            it.copy(
                manualStartMinutes = ((startMinutes % 1440) + 1440) % 1440,
                manualEndMinutes = ((endMinutes % 1440) + 1440) % 1440,
            )
        }
        syncServiceAndQuickControls(next)
    }

    fun setTransitionDuration(minutes: Int) {
        val next = repository.updateSettings { it.copy(transitionDurationMinutes = minutes.coerceIn(0, 120)) }
        syncServiceAndQuickControls(next)
    }

    fun setScheduledMode(mode: EyeMode) {
        val next = repository.updateSettings { it.copy(scheduledMode = mode) }
        syncServiceAndQuickControls(next)
    }

    fun setPerAppAutoModeEnabled(enabled: Boolean) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.hasUsageStats) {
            _pendingPermissionDialog.value = PendingPermissionType.USAGE_STATS
        }
        val next = repository.updateSettings { it.copy(perAppAutoModeEnabled = enabled) }
        syncServiceAndQuickControls(next)
    }

    fun saveAppRule(app: InstalledAppItem, mode: EyeMode) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertAppRule(
                AppModeRuleEntity(
                    packageName = app.packageName,
                    appLabel = app.appLabel,
                    modeId = mode.id,
                    enabled = true,
                ),
            )
        }
    }

    fun deleteAppRule(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAppRule(packageName)
        }
    }

    fun updateReminderSettings(transform: (EyeComfortSettings) -> EyeComfortSettings) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        val next = repository.updateSettings(transform)
        val anyReminderOn = next.reminder2020Enabled || next.reminderBlinkEnabled ||
            next.reminderWaterEnabled || next.reminderBedtimeEnabled
        if (anyReminderOn && !caps.hasNotificationPermission) {
            _pendingPermissionDialog.value = PendingPermissionType.NOTIFICATIONS
        }
        ReminderScheduler.syncAll(appContext, next)
    }

    fun setUsageLimit(enabled: Boolean, dailyLimitMinutes: Int) {
        val caps = DeviceCapabilityHelper.inspect(appContext)
        _capabilities.value = caps
        if (enabled && !caps.hasUsageStats) {
            _pendingPermissionDialog.value = PendingPermissionType.USAGE_STATS
        }
        val next = repository.updateSettings {
            it.copy(
                usageLimitEnabled = enabled,
                dailyUsageLimitMinutes = dailyLimitMinutes.coerceIn(30, 720),
            )
        }
        syncServiceAndQuickControls(next)
    }

    fun logCompletedSession(type: String, durationSeconds: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.logSession(type, durationSeconds)
        }
    }

    fun emergencyTurnEverythingOff() {
        _showRelaxBreakScreen.value = false
        _showDistanceSessionScreen.value = false
        val next = repository.emergencyTurnEverythingOff()
        ReminderScheduler.cancelAll(appContext)
        if (DeviceCapabilityHelper.canWriteSettings(appContext)) {
            DeviceCapabilityHelper.applySystemBrightnessPercent(appContext, 65)
        }
        OverlayFilterService.sendAction(appContext, OverlayFilterService.ACTION_EMERGENCY_OFF)
        EyeComfortWidgetProvider.updateAllWidgets(appContext, next.masterEnabled)
        EyeComfortTileService.requestTileUpdate(appContext)
        val msg = appContext.getString(R.string.emergency_off_done)
        _bannerMessage.value = msg
        Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
    }

    private fun syncServiceAndQuickControls(s: EyeComfortSettings) {
        if (s.masterEnabled || s.scheduleType != ScheduleType.OFF || s.perAppAutoModeEnabled || s.usageLimitEnabled) {
            OverlayFilterService.sendAction(appContext, OverlayFilterService.ACTION_UPDATE)
        } else {
            OverlayFilterService.sendAction(appContext, OverlayFilterService.ACTION_STOP)
        }
        EyeComfortWidgetProvider.updateAllWidgets(appContext, s.masterEnabled)
        EyeComfortTileService.requestTileUpdate(appContext)
    }
}
