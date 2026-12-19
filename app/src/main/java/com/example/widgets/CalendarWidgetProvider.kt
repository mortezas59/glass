package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.AppLaunchHelper
import com.example.core.DeviceMetricsReader
import com.example.core.LiquidGlassRenderer
import com.example.core.PersianUtils
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

class CalendarWidgetProvider : AppWidgetProvider() {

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
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 150)
            val prefs = PrefsManager(context)
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_CALENDAR)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_CALENDAR, 1)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_CALENDAR, 1),
                styleOverride = style,
                cropRect = cropRect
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
            val isMinimal = style.layoutVariant == 1
            val s = style.textScale

            val views = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_day_num, PersianUtils.toPersianDigits(jalali.day))
                setTextViewText(R.id.tv_weekday, jalali.weekDayName)
                setTextViewText(R.id.tv_month_year, jalali.monthYear)
                setTextViewText(R.id.tv_event_1, firstLine)
                setTextViewText(R.id.tv_event_2, secondLine)

                setViewVisibility(R.id.tv_event_2, if (isMinimal || secondLine.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)

                setTextViewTextSize(R.id.tv_day_num, android.util.TypedValue.COMPLEX_UNIT_SP, 32f * s)
                setTextViewTextSize(R.id.tv_weekday, android.util.TypedValue.COMPLEX_UNIT_SP, 15f * s)
                setTextViewTextSize(R.id.tv_month_year, android.util.TypedValue.COMPLEX_UNIT_SP, 13f * s)
                setTextViewTextSize(R.id.tv_event_1, android.util.TypedValue.COMPLEX_UNIT_SP, 13f * s)
                setTextViewTextSize(R.id.tv_event_2, android.util.TypedValue.COMPLEX_UNIT_SP, 12f * s)

                setTextColor(R.id.tv_day_num, style.textIconColor)
                setTextColor(R.id.tv_weekday, style.textIconColor)
                setTextColor(R.id.tv_month_year, style.textIconColor)
                setTextColor(R.id.tv_event_1, style.textIconColor)
                setTextColor(R.id.tv_event_2, style.textIconColor)
                setInt(R.id.iv_calendar_icon, "setColorFilter", style.accentColor)

                // باز کردن بادصبا به صورت پیش‌فرض (یا برنامه انتخابی کاربر)
                val calIntent = AppLaunchHelper.resolveIntent(context, PrefsManager.TAP_CALENDAR)
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        20,
                        calIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
