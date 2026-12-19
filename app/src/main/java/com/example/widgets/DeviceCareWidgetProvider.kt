package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.RemoteViews
import com.example.R
import com.example.core.DeviceMetricsReader
import com.example.core.LiquidGlassRenderer
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

class DeviceCareWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetUpdateHelper.updateAllWidgets(context)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, manager, id)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.ACTION_REFRESH_DEVICE_CARE"

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 100)
            val prefs = PrefsManager(context)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_DEVICE_CARE, 3)
            )
            val stats = DeviceMetricsReader.readDeviceCare(context)

            val views = RemoteViews(context.packageName, R.layout.widget_device_care).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_battery_val, stats.batteryLabel)
                setTextViewText(R.id.tv_ram_val, stats.ramLabel)
                setTextViewText(R.id.tv_storage_val, stats.storageLabel)

                val careIntent =
                    context.packageManager.getLaunchIntentForPackage("com.samsung.android.lool")
                        ?: Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                careIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(context, 50, careIntent, PendingIntent.FLAG_IMMUTABLE)
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
