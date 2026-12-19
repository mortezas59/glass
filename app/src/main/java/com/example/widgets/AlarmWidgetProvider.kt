package com.example.widgets

import android.app.AlarmManager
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

class AlarmWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) {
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
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 180, 120)
            val prefs = PrefsManager(context)
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_ALARM)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_ALARM, 3)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_ALARM, 3),
                styleOverride = style,
                cropRect = cropRect
            )
            val alarmInfo = DeviceMetricsReader.readNextAlarm(context)
            val isMinimal = style.layoutVariant == 1
            val s = style.textScale

            val views = RemoteViews(context.packageName, R.layout.widget_alarm).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_alarm_time, alarmInfo.timeText)
                setTextViewText(R.id.tv_alarm_day, alarmInfo.subText)
                setViewVisibility(R.id.tv_alarm_day, if (isMinimal) android.view.View.GONE else android.view.View.VISIBLE)
                setTextViewTextSize(R.id.tv_alarm_label, android.util.TypedValue.COMPLEX_UNIT_SP, 13f * s)
                setTextViewTextSize(R.id.tv_alarm_time, android.util.TypedValue.COMPLEX_UNIT_SP, 26f * s)
                setTextViewTextSize(R.id.tv_alarm_day, android.util.TypedValue.COMPLEX_UNIT_SP, 12f * s)

                setTextColor(R.id.tv_alarm_label, style.textIconColor)
                setTextColor(R.id.tv_alarm_time, style.textIconColor)
                setTextColor(R.id.tv_alarm_day, style.textIconColor)
                setInt(R.id.iv_alarm_icon, "setColorFilter", style.accentColor)

                val openAlarm = AppLaunchHelper.resolveIntent(context, PrefsManager.TAP_ALARM)
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        40,
                        openAlarm,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
