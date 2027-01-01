package com.example.quick

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.EyeComfortRepository
import com.example.service.OverlayFilterService

class EyeComfortWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val repo = EyeComfortRepository(context)
        val enabled = repo.settings.value.masterEnabled
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(context, appWidgetManager, appWidgetId, enabled)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE -> {
                val repo = EyeComfortRepository(context)
                val nextEnabled = !repo.settings.value.masterEnabled
                repo.updateSettings { it.copy(masterEnabled = nextEnabled) }
                if (nextEnabled) {
                    OverlayFilterService.sendAction(context, OverlayFilterService.ACTION_START)
                } else {
                    OverlayFilterService.sendAction(context, OverlayFilterService.ACTION_STOP)
                }
                updateAllWidgets(context, nextEnabled)
                EyeComfortTileService.requestTileUpdate(context)
            }

            ACTION_WIDGET_EMERGENCY_OFF -> {
                val repo = EyeComfortRepository(context)
                repo.emergencyTurnEverythingOff()
                OverlayFilterService.sendAction(context, OverlayFilterService.ACTION_EMERGENCY_OFF)
                updateAllWidgets(context, false)
                EyeComfortTileService.requestTileUpdate(context)
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "com.example.action.WIDGET_TOGGLE"
        const val ACTION_WIDGET_EMERGENCY_OFF = "com.example.action.WIDGET_EMERGENCY_OFF"

        fun updateAllWidgets(context: Context, isEnabled: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, EyeComfortWidgetProvider::class.java),
            )
            ids.forEach { id ->
                updateSingleWidget(context, manager, id, isEnabled)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            isEnabled: Boolean,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_eye_comfort)
            val statusText = if (isEnabled) {
                context.getString(R.string.status_active)
            } else {
                context.getString(R.string.status_inactive)
            }
            val toggleText = if (isEnabled) {
                context.getString(R.string.widget_turn_off)
            } else {
                context.getString(R.string.widget_turn_on)
            }

            views.setTextViewText(R.id.widget_status, statusText)
            views.setTextViewText(R.id.widget_btn_toggle, toggleText)
            views.setInt(
                R.id.widget_btn_toggle,
                "setBackgroundResource",
                if (isEnabled) R.drawable.bg_widget_btn_dark else R.drawable.bg_widget_btn_amber,
            )
            views.setTextColor(
                R.id.widget_btn_toggle,
                if (isEnabled) 0xFFF5F2EB.toInt() else 0xFF1E1200.toInt(),
            )

            // Open app on title tap
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openPi = PendingIntent.getActivity(
                context,
                400,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val toggleIntent = Intent(context, EyeComfortWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE
            }
            val togglePi = PendingIntent.getBroadcast(
                context,
                401,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_toggle, togglePi)

            val emergencyIntent = Intent(context, EyeComfortWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_EMERGENCY_OFF
            }
            val emergencyPi = PendingIntent.getBroadcast(
                context,
                402,
                emergencyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_emergency, emergencyPi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
