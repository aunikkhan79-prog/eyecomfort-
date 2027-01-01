package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.system.NotificationHelper
import com.example.system.ReminderScheduler

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannels(context)
        when (intent.getStringExtra(EXTRA_REMINDER_TYPE)) {
            ReminderScheduler.TYPE_2020 -> NotificationHelper.showSimpleReminder(
                context = context,
                notificationId = NotificationHelper.NOTIF_ID_2020,
                channelId = NotificationHelper.CHANNEL_REMINDERS,
                title = "২০-২০-২০ বিশ্রাম নিন",
                message = "২০ ফুট দূরের কোনো কিছুর দিকে ২০ সেকেন্ড তাকিয়ে থাকুন। ট্যাপ করে গাইডেড বিশ্রাম শুরু করুন।",
                openRelaxBreak = true,
            )

            ReminderScheduler.TYPE_BLINK -> NotificationHelper.showSimpleReminder(
                context = context,
                notificationId = NotificationHelper.NOTIF_ID_BLINK,
                channelId = NotificationHelper.CHANNEL_REMINDERS,
                title = "চোখের পলক ফেলুন",
                message = "ধীরে ধীরে ৫ বার চোখের পলক ফেলুন যাতে চোখ আর্দ্র ও সতেজ থাকে।",
            )

            ReminderScheduler.TYPE_WATER -> NotificationHelper.showSimpleReminder(
                context = context,
                notificationId = NotificationHelper.NOTIF_ID_WATER,
                channelId = NotificationHelper.CHANNEL_REMINDERS,
                title = "পানি পান করার সময়",
                message = "এক গ্লাস পানি পান করুন। শরীর ও চোখের আর্দ্রতার জন্য পানি খুব জরুরি।",
            )

            ReminderScheduler.TYPE_BEDTIME -> NotificationHelper.showSimpleReminder(
                context = context,
                notificationId = NotificationHelper.NOTIF_ID_BEDTIME,
                channelId = NotificationHelper.CHANNEL_REMINDERS,
                title = "ঘুমানোর সময় হয়েছে",
                message = "চোখের বিশ্রামের জন্য এখন ফোন রেখে দিন অথবা রাতের মোড চালু করে উজ্জ্বলতা কমিয়ে নিন।",
            )
        }
    }

    companion object {
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    }
}
