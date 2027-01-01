package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EyeComfortSettings
import com.example.service.OverlayFilterService
import com.example.util.BengaliFormat

object NotificationHelper {
    const val CHANNEL_OVERLAY = "eye_comfort_overlay"
    const val CHANNEL_REMINDERS = "eye_comfort_reminders"
    const val CHANNEL_USAGE = "eye_comfort_usage"

    const val NOTIF_ID_OVERLAY = 1001
    const val NOTIF_ID_2020 = 2001
    const val NOTIF_ID_BLINK = 2002
    const val NOTIF_ID_WATER = 2003
    const val NOTIF_ID_BEDTIME = 2004
    const val NOTIF_ID_USAGE_LIMIT = 2005

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val overlayChannel = NotificationChannel(
            CHANNEL_OVERLAY,
            context.getString(R.string.channel_overlay_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.channel_overlay_desc)
            setShowBadge(false)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminder_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_reminder_desc)
        }

        val usageChannel = NotificationChannel(
            CHANNEL_USAGE,
            context.getString(R.string.channel_usage_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_usage_desc)
        }

        nm.createNotificationChannels(listOf(overlayChannel, reminderChannel, usageChannel))
    }

    fun buildOverlayNotification(
        context: Context,
        settings: EyeComfortSettings,
        effectiveOpacityPercent: Int,
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleIntent = Intent(context, OverlayFilterService::class.java).apply {
            action = OverlayFilterService.ACTION_TOGGLE
        }
        val togglePi = PendingIntent.getService(
            context,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val emergencyIntent = Intent(context, OverlayFilterService::class.java).apply {
            action = OverlayFilterService.ACTION_EMERGENCY_OFF
        }
        val emergencyPi = PendingIntent.getService(
            context,
            2,
            emergencyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (settings.masterEnabled) {
            context.getString(R.string.notif_filter_on_title)
        } else {
            context.getString(R.string.notif_filter_off_title)
        }
        val detail = if (settings.masterEnabled) {
            "মোড: ${settings.activeMode.titleBn} • ফিল্টার: ${BengaliFormat.percent(effectiveOpacityPercent)}"
        } else {
            "পুনরায় চালু করতে ‘চালু’ বাটনে ট্যাপ করুন"
        }
        val toggleLabel = if (settings.masterEnabled) {
            context.getString(R.string.notif_action_off)
        } else {
            context.getString(R.string.notif_action_on)
        }

        return NotificationCompat.Builder(context, CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_tile_eye_comfort)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, toggleLabel, togglePi)
            .addAction(0, context.getString(R.string.notif_action_emergency), emergencyPi)
            .build()
    }

    fun showSimpleReminder(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        message: String,
        openRelaxBreak: Boolean = false,
    ) {
        if (!DeviceCapabilityHelper.hasNotificationPermission(context)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openRelaxBreak) putExtra(MainActivity.EXTRA_OPEN_RELAX_BREAK, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_tile_eye_comfort)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        nm.notify(notificationId, notif)
    }
}
