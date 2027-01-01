package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.EyeComfortRepository
import com.example.system.NotificationHelper
import com.example.system.ReminderScheduler

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        NotificationHelper.createChannels(context)
        val repo = EyeComfortRepository(context)
        ReminderScheduler.syncAll(context, repo.settings.value)
    }
}
