package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.AppLaunchHelper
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

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateHelper.scheduleLiveRefresh(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdateHelper.scheduleLiveRefresh(context)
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
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_DEVICE_CARE)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_DEVICE_CARE, 3)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_DEVICE_CARE, 3),
                styleOverride = style,
                cropRect = cropRect
            )
            val stats = DeviceMetricsReader.readDeviceCare(context)
            val isMinimal = style.layoutVariant == 1
            val s = style.textScale
            val labelVis = if (isMinimal) android.view.View.GONE else android.view.View.VISIBLE

            val views = RemoteViews(context.packageName, R.layout.widget_device_care).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_battery_val, stats.batteryLabel)
                setTextViewText(R.id.tv_ram_val, stats.ramLabel)
                setTextViewText(R.id.tv_storage_val, stats.storageLabel)

                setViewVisibility(R.id.tv_battery_lbl, labelVis)
                setViewVisibility(R.id.tv_ram_lbl, labelVis)
                setViewVisibility(R.id.tv_storage_lbl, labelVis)

                setTextViewTextSize(R.id.tv_battery_lbl, android.util.TypedValue.COMPLEX_UNIT_SP, 11f * s)
                setTextViewTextSize(R.id.tv_ram_lbl, android.util.TypedValue.COMPLEX_UNIT_SP, 11f * s)
                setTextViewTextSize(R.id.tv_storage_lbl, android.util.TypedValue.COMPLEX_UNIT_SP, 11f * s)
                setTextViewTextSize(R.id.tv_battery_val, android.util.TypedValue.COMPLEX_UNIT_SP, 14f * s)
                setTextViewTextSize(R.id.tv_ram_val, android.util.TypedValue.COMPLEX_UNIT_SP, 13f * s)
                setTextViewTextSize(R.id.tv_storage_val, android.util.TypedValue.COMPLEX_UNIT_SP, 14f * s)

                setTextColor(R.id.tv_battery_lbl, style.textIconColor)
                setTextColor(R.id.tv_ram_lbl, style.textIconColor)
                setTextColor(R.id.tv_storage_lbl, style.textIconColor)
                setTextColor(R.id.tv_battery_val, style.textIconColor)
                setTextColor(R.id.tv_ram_val, style.textIconColor)
                setTextColor(R.id.tv_storage_val, style.textIconColor)
                setInt(R.id.iv_battery_icon, "setColorFilter", style.accentColor)
                setInt(R.id.iv_ram_icon, "setColorFilter", style.accentColor)
                setInt(R.id.iv_storage_icon, "setColorFilter", style.accentColor)

                val careIntent = AppLaunchHelper.resolveIntent(context, PrefsManager.TAP_DEVICE_CARE)
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        50,
                        careIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
