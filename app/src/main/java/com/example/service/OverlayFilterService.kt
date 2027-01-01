package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.EyeComfortRepository
import com.example.data.EyeComfortSettings
import com.example.data.EyeMode
import com.example.data.ScheduleType
import com.example.quick.EyeComfortTileService
import com.example.quick.EyeComfortWidgetProvider
import com.example.system.DeviceCapabilityHelper
import com.example.system.NotificationHelper
import com.example.system.ReminderScheduler
import com.example.system.UsageStatsHelper
import com.example.util.BengaliFormat
import com.example.util.OverlayMath
import com.example.util.SolarCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

class OverlayFilterService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null

    private lateinit var repository: EyeComfortRepository
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var isLightSensorRegistered = false
    private var lastAppliedLuxBrightness = -1
    private var lastObservedPackage: String? = null
    private var lastUsageCheckMillis = 0L

    override fun onCreate() {
        super.onCreate()
        repository = EyeComfortRepository(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        NotificationHelper.createChannels(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        repository.refreshFromDisk()
        when (intent?.action) {
            ACTION_EMERGENCY_OFF -> {
                handleEmergencyOff()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE -> {
                val next = repository.updateSettings { it.copy(masterEnabled = !it.masterEnabled) }
                if (next.masterEnabled) {
                    ensureForegroundAndSync(next)
                } else {
                    removeOverlay()
                    unregisterLightSensor()
                    ensureForegroundAndSync(next)
                }
                EyeComfortWidgetProvider.updateAllWidgets(applicationContext, next.masterEnabled)
                EyeComfortTileService.requestTileUpdate(applicationContext)
            }

            ACTION_STOP -> {
                removeOverlay()
                unregisterLightSensor()
                stopMonitorLoop()
                EyeComfortWidgetProvider.updateAllWidgets(applicationContext, false)
                EyeComfortTileService.requestTileUpdate(applicationContext)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                val current = repository.settings.value
                ensureForegroundAndSync(current)
                EyeComfortWidgetProvider.updateAllWidgets(applicationContext, current.masterEnabled)
                EyeComfortTileService.requestTileUpdate(applicationContext)
            }
        }
        return START_STICKY
    }

    private fun handleEmergencyOff() {
        repository.emergencyTurnEverythingOff()
        ReminderScheduler.cancelAll(applicationContext)
        removeOverlay()
        unregisterLightSensor()
        stopMonitorLoop()
        EyeComfortWidgetProvider.updateAllWidgets(applicationContext, false)
        EyeComfortTileService.requestTileUpdate(applicationContext)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureForegroundAndSync(settings: EyeComfortSettings) {
        val factor = computeCurrentTransitionFactor(settings)
        val spec = OverlayMath.computeOverlay(
            extraDimEnabled = settings.masterEnabled && settings.extraDimEnabled,
            extraDimPercent = settings.extraDimPercent,
            blueFilterEnabled = settings.masterEnabled && settings.blueFilterEnabled,
            blueFilterStrengthPercent = settings.blueFilterStrength,
            blueFilterWarmthPercent = settings.blueFilterWarmth,
            transitionFactor = factor,
        )
        val effPct = (spec.combinedAlpha * 100f).roundToInt()

        val notification = NotificationHelper.buildOverlayNotification(
            context = applicationContext,
            settings = settings,
            effectiveOpacityPercent = effPct,
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationHelper.NOTIF_ID_OVERLAY,
            notification,
            fgsType,
        )

        applyOverlayColor(spec.colorInt, shouldShow = settings.masterEnabled && spec.combinedAlpha > 0.004f)
        syncLightSensor(settings)
        startMonitorLoopIfNeeded()
    }

    private fun computeCurrentTransitionFactor(settings: EyeComfortSettings): Float {
        if (settings.scheduleType == ScheduleType.OFF) return 1f
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val (startMin, endMin) = when (settings.scheduleType) {
            ScheduleType.SUNSET_TO_SUNRISE -> {
                val city = SolarCalculator.cityById(settings.scheduleCityId)
                val solar = SolarCalculator.calculate(city.latitude, city.longitude, cal, city.utcOffsetHours)
                solar.sunsetMinutes to solar.sunriseMinutes
            }

            ScheduleType.MANUAL -> settings.manualStartMinutes to settings.manualEndMinutes
            ScheduleType.OFF -> return 1f
        }
        return SolarCalculator.scheduleTransitionFactor(
            currentMinuteOfDay = nowMin,
            startMinute = startMin,
            endMinute = endMin,
            transitionMinutes = settings.transitionDurationMinutes,
        )
    }

    private fun applyOverlayColor(colorInt: Int, shouldShow: Boolean) {
        if (!shouldShow || !DeviceCapabilityHelper.canDrawOverlays(applicationContext)) {
            removeOverlay()
            return
        }
        val wm = windowManager ?: return
        if (overlayView == null) {
            val view = View(applicationContext).apply {
                setBackgroundColor(colorInt)
                isClickable = false
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            try {
                wm.addView(view, lp)
                overlayView = view
            } catch (_: Exception) {
                overlayView = null
            }
        } else {
            overlayView?.setBackgroundColor(colorInt)
        }
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
            // Already removed
        }
        overlayView = null
    }

    private fun syncLightSensor(settings: EyeComfortSettings) {
        val shouldListen = settings.masterEnabled && settings.autoBrightnessEnabled && lightSensor != null
        if (shouldListen && !isLightSensorRegistered) {
            sensorManager?.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            isLightSensorRegistered = true
        } else if (!shouldListen && isLightSensorRegistered) {
            unregisterLightSensor()
        }
    }

    private fun unregisterLightSensor() {
        if (isLightSensorRegistered) {
            sensorManager?.unregisterListener(this)
            isLightSensorRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_LIGHT) return
        val lux = event.values.firstOrNull() ?: return
        val target = OverlayMath.luxToBrightnessPercent(lux)
        if (lastAppliedLuxBrightness < 0 || kotlin.math.abs(target - lastAppliedLuxBrightness) >= 8) {
            lastAppliedLuxBrightness = target
            DeviceCapabilityHelper.applySystemBrightnessPercent(applicationContext, target)
            repository.updateSettings { it.copy(systemBrightnessPercent = target) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun startMonitorLoopIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (isActive) {
                delay(15_000L)
                repository.refreshFromDisk()
                val s = repository.settings.value

                // 1) Schedule transition update
                if (s.scheduleType != ScheduleType.OFF) {
                    val factor = computeCurrentTransitionFactor(s)
                    if (factor > 0.01f && !s.masterEnabled) {
                        val next = repository.applyModePreset(s.scheduledMode, turnOnMaster = true)
                        ensureForegroundAndSync(next)
                    } else if (s.masterEnabled) {
                        val spec = OverlayMath.computeOverlay(
                            extraDimEnabled = s.extraDimEnabled,
                            extraDimPercent = s.extraDimPercent,
                            blueFilterEnabled = s.blueFilterEnabled,
                            blueFilterStrengthPercent = s.blueFilterStrength,
                            blueFilterWarmthPercent = s.blueFilterWarmth,
                            transitionFactor = factor,
                        )
                        applyOverlayColor(spec.colorInt, spec.combinedAlpha > 0.004f)
                    }
                }

                // 2) Time-of-day fallback auto-brightness when hardware light sensor is absent
                if (s.masterEnabled && s.autoBrightnessEnabled && lightSensor == null) {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val target = SolarCalculator.timeOfDayBrightnessPercent(
                        hourOfDay = hour,
                        dayBrightnessPref = s.dayAutoBrightness,
                        eveningBrightnessPref = s.eveningAutoBrightness,
                        nightBrightnessPref = s.nightAutoBrightness,
                    )
                    if (kotlin.math.abs(target - s.systemBrightnessPercent) >= 3) {
                        DeviceCapabilityHelper.applySystemBrightnessPercent(applicationContext, target)
                        repository.updateSettings { it.copy(systemBrightnessPercent = target) }
                    }
                }

                // 3) Per-app automatic mode switching
                if (s.perAppAutoModeEnabled && DeviceCapabilityHelper.hasUsageStatsPermission(applicationContext)) {
                    val fgPkg = UsageStatsHelper.queryForegroundPackage(applicationContext)
                    if (fgPkg != null && fgPkg != lastObservedPackage && fgPkg != packageName) {
                        lastObservedPackage = fgPkg
                        val rules = repository.getEnabledAppRules()
                        val matched = rules.find { it.packageName == fgPkg }
                        if (matched != null) {
                            val mode = EyeMode.fromId(matched.modeId)
                            val updated = repository.applyModePreset(mode, turnOnMaster = true)
                                .let { repository.updateSettings { cur -> cur.copy(lastActiveAppLabel = matched.appLabel) } }
                            ensureForegroundAndSync(updated)
                        }
                    }
                }

                // 4) Daily usage limit gentle warning check (every ~2 minutes)
                val now = System.currentTimeMillis()
                if (s.usageLimitEnabled && now - lastUsageCheckMillis > 120_000L &&
                    DeviceCapabilityHelper.hasUsageStatsPermission(applicationContext)
                ) {
                    lastUsageCheckMillis = now
                    val cal = Calendar.getInstance()
                    val dateKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                    if (!repository.wasUsageWarningShownToday(dateKey)) {
                        val report = UsageStatsHelper.loadReport(applicationContext)
                        if (report.todayTotalMinutes >= s.dailyUsageLimitMinutes) {
                            repository.markUsageWarningShownToday(dateKey)
                            NotificationHelper.showSimpleReminder(
                                context = applicationContext,
                                notificationId = NotificationHelper.NOTIF_ID_USAGE_LIMIT,
                                channelId = NotificationHelper.CHANNEL_USAGE,
                                title = "দৈনিক স্ক্রিন-টাইম সীমা পূর্ণ",
                                message = "আজ আপনি ${BengaliFormat.minutesToDuration(report.todayTotalMinutes)} ফোন ব্যবহার করেছেন। চোখের বিশ্রামের জন্য একটু বিরতি নিন।",
                                openRelaxBreak = true,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun stopMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    override fun onDestroy() {
        stopMonitorLoop()
        unregisterLightSensor()
        removeOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.service.ACTION_START"
        const val ACTION_UPDATE = "com.example.service.ACTION_UPDATE"
        const val ACTION_TOGGLE = "com.example.service.ACTION_TOGGLE"
        const val ACTION_STOP = "com.example.service.ACTION_STOP"
        const val ACTION_EMERGENCY_OFF = "com.example.service.ACTION_EMERGENCY_OFF"

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context.applicationContext, OverlayFilterService::class.java).apply {
                this.action = action
            }
            try {
                if (action == ACTION_STOP || action == ACTION_EMERGENCY_OFF) {
                    context.applicationContext.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context.applicationContext, intent)
                }
            } catch (_: Exception) {
                // On Android 12+ background start restrictions, fall back safely
            }
        }
    }
}
