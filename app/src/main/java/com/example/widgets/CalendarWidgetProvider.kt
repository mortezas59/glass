package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.DeviceMetricsReader
import com.example.core.LiquidGlassRenderer
import com.example.core.PersianUtils
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

class CalendarWidgetProvider : AppWidgetProvider() {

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
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 150)
            val prefs = PrefsManager(context)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_CALENDAR, 1)
            )
            val jalali = PersianUtils.gregorianToJalali()
            val hasPerm = DeviceMetricsReader.hasCalendarPermission(context)
            val events = if (hasPerm) DeviceMetricsReader.readUpcomingEvents(context, 2) else emptyList()

            val firstLine = when {
                !hasPerm -> context.getString(R.string.widget_calendar_no_perm)
                events.isEmpty() -> context.getString(R.string.widget_calendar_empty)
                else -> events[0].formattedLine
            }
            val secondLine = events.getOrNull(1)?.formattedLine ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_day_num, PersianUtils.toPersianDigits(jalali.day))
                setTextViewText(R.id.tv_weekday, jalali.weekDayName)
                setTextViewText(R.id.tv_month_year, jalali.monthYear)
                setTextViewText(R.id.tv_event_1, firstLine)
                setTextViewText(R.id.tv_event_2, secondLine)

                val calIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALENDAR)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(context, 20, calIntent, PendingIntent.FLAG_IMMUTABLE)
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
