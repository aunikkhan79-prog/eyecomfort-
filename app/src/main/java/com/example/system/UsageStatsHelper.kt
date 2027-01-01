package com.example.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.util.BengaliFormat
import java.util.Calendar

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val totalMinutes: Long,
)

data class ChartBarPoint(
    val labelBn: String,
    val minutes: Long,
)

data class UsageReportSnapshot(
    val hasPermission: Boolean,
    val todayTotalMinutes: Long,
    val weekTotalMinutes: Long,
    val weeklyBars: List<ChartBarPoint>,
    val dailyBlockBars: List<ChartBarPoint>,
    val topAppsToday: List<AppUsageEntry>,
)

object UsageStatsHelper {

    fun emptyNoPermission(): UsageReportSnapshot = UsageReportSnapshot(
        hasPermission = false,
        todayTotalMinutes = 0L,
        weekTotalMinutes = 0L,
        weeklyBars = emptyList(),
        dailyBlockBars = emptyList(),
        topAppsToday = emptyList(),
    )

    fun queryForegroundPackage(context: Context): String? {
        if (!DeviceCapabilityHelper.hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val start = now - 60_000L
        return try {
            val events = usm.queryEvents(start, now) ?: return null
            val event = UsageEvents.Event()
            var lastPkg: String? = null
            var lastTs = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForeground = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION") (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                if (isForeground && event.timeStamp >= lastTs) {
                    lastTs = event.timeStamp
                    lastPkg = event.packageName
                }
            }
            lastPkg
        } catch (_: Exception) {
            null
        }
    }

    fun loadReport(context: Context): UsageReportSnapshot {
        if (!DeviceCapabilityHelper.hasUsageStatsPermission(context)) {
            return emptyNoPermission()
        }
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyNoPermission()
        val pm = context.packageManager

        val nowCal = Calendar.getInstance()
        val now = nowCal.timeInMillis

        // Start of today
        val todayStartCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = todayStartCal.timeInMillis

        // Today per-app totals & 4-hour block breakdown from real UsageEvents
        val appMillisToday = mutableMapOf<String, Long>()
        val activeStartByPkg = mutableMapOf<String, Long>()
        val hourlyBlockMillis = LongArray(6) // 0-4, 4-8, 8-12, 12-16, 16-20, 20-24

        try {
            val events = usm.queryEvents(todayStart, now)
            val event = UsageEvents.Event()
            if (events != null) {
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val pkg = event.packageName ?: continue
                    val ts = event.timeStamp
                    val isResume = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        @Suppress("DEPRECATION") (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                    val isPause = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                        @Suppress("DEPRECATION") (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)

                    if (isResume) {
                        activeStartByPkg[pkg] = ts
                    } else if (isPause) {
                        val started = activeStartByPkg.remove(pkg) ?: continue
                        val duration = (ts - started).coerceAtLeast(0L)
                        if (duration in 1L..14_400_000L) {
                            appMillisToday[pkg] = (appMillisToday[pkg] ?: 0L) + duration
                            val hourCal = Calendar.getInstance().apply { timeInMillis = started }
                            val bucket = (hourCal.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5)
                            hourlyBlockMillis[bucket] += duration
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback cleanly to queryUsageStats below
        }

        // Fallback if queryEvents returned nothing (some devices restrict short ranges)
        if (appMillisToday.isEmpty()) {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, todayStart, now)
            stats?.forEach { st ->
                if (st.totalTimeInForeground > 0L) {
                    appMillisToday[st.packageName] =
                        (appMillisToday[st.packageName] ?: 0L) + st.totalTimeInForeground
                }
            }
        }

        val todayTotalMin = appMillisToday.values.sum() / 60_000L

        val topApps = appMillisToday.entries
            .filter { it.value >= 60_000L }
            .sortedByDescending { it.value }
            .take(6)
            .map { (pkg, ms) ->
                AppUsageEntry(
                    packageName = pkg,
                    appLabel = resolveAppLabel(pm, pkg),
                    totalMinutes = ms / 60_000L,
                )
            }

        val dailyBlocks = listOf(
            ChartBarPoint("রাত ১২-৪", hourlyBlockMillis[0] / 60_000L),
            ChartBarPoint("ভোর ৪-৮", hourlyBlockMillis[1] / 60_000L),
            ChartBarPoint("সকাল ৮-১২", hourlyBlockMillis[2] / 60_000L),
            ChartBarPoint("দুপুর ১২-৪", hourlyBlockMillis[3] / 60_000L),
            ChartBarPoint("বিকাল ৪-৮", hourlyBlockMillis[4] / 60_000L),
            ChartBarPoint("রাত ৮-১২", hourlyBlockMillis[5] / 60_000L),
        )

        // 7-day weekly breakdown
        val weeklyBars = mutableListOf<ChartBarPoint>()
        var weekTotalMin = 0L
        for (daysAgo in 6 downTo 0) {
            val dayStartCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayEndMillis = if (daysAgo == 0) {
                now
            } else {
                (dayStartCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                }.timeInMillis
            }

            val dayMins = if (daysAgo == 0) {
                todayTotalMin
            } else {
                val stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStartCal.timeInMillis,
                    dayEndMillis,
                )
                val totalMs = stats?.sumOf { it.totalTimeInForeground } ?: 0L
                (totalMs / 60_000L).coerceAtMost(1440L)
            }
            weekTotalMin += dayMins
            val label = if (daysAgo == 0) "আজ" else BengaliFormat.shortDayNameBn(dayStartCal.get(Calendar.DAY_OF_WEEK))
            weeklyBars.add(ChartBarPoint(labelBn = label, minutes = dayMins))
        }

        return UsageReportSnapshot(
            hasPermission = true,
            todayTotalMinutes = todayTotalMin,
            weekTotalMinutes = weekTotalMin,
            weeklyBars = weeklyBars,
            dailyBlockBars = dailyBlocks,
            topAppsToday = topApps,
        )
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
        }
    }
}
