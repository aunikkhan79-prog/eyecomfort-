package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.EyeComfortSettings
import com.example.receiver.ReminderReceiver
import java.util.Calendar

object ReminderScheduler {
    const val TYPE_2020 = "rule_2020"
    const val TYPE_BLINK = "blink"
    const val TYPE_WATER = "water"
    const val TYPE_BEDTIME = "bedtime"

    private const val REQ_2020 = 3001
    private const val REQ_BLINK = 3002
    private const val REQ_WATER = 3003
    private const val REQ_BEDTIME = 3004

    fun syncAll(context: Context, settings: EyeComfortSettings) {
        if (settings.reminder2020Enabled) {
            scheduleInterval(context, TYPE_2020, REQ_2020, 20)
        } else {
            cancel(context, TYPE_2020, REQ_2020)
        }

        if (settings.reminderBlinkEnabled) {
            scheduleInterval(context, TYPE_BLINK, REQ_BLINK, settings.reminderBlinkIntervalMin)
        } else {
            cancel(context, TYPE_BLINK, REQ_BLINK)
        }

        if (settings.reminderWaterEnabled) {
            scheduleInterval(context, TYPE_WATER, REQ_WATER, settings.reminderWaterIntervalMin)
        } else {
            cancel(context, TYPE_WATER, REQ_WATER)
        }

        if (settings.reminderBedtimeEnabled) {
            scheduleDailyTime(context, TYPE_BEDTIME, REQ_BEDTIME, settings.bedtimeMinutes)
        } else {
            cancel(context, TYPE_BEDTIME, REQ_BEDTIME)
        }
    }

    fun cancelAll(context: Context) {
        cancel(context, TYPE_2020, REQ_2020)
        cancel(context, TYPE_BLINK, REQ_BLINK)
        cancel(context, TYPE_WATER, REQ_WATER)
        cancel(context, TYPE_BEDTIME, REQ_BEDTIME)
    }

    private fun scheduleInterval(context: Context, type: String, requestCode: Int, intervalMinutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intervalMs = intervalMinutes.coerceAtLeast(1) * 60_000L
        val pi = buildPendingIntent(context, type, requestCode)
        am.cancel(pi)
        val triggerAt = System.currentTimeMillis() + intervalMs
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, intervalMs, pi)
    }

    private fun scheduleDailyTime(context: Context, type: String, requestCode: Int, minutesOfDay: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(context, type, requestCode)
        am.cancel(pi)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, (minutesOfDay / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (minutesOfDay % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi,
        )
    }

    private fun cancel(context: Context, type: String, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(context, type, requestCode)
        am.cancel(pi)
    }

    private fun buildPendingIntent(context: Context, type: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_REMINDER_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
