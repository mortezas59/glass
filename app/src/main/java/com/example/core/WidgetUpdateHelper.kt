package com.example.core

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.widgets.AlarmWidgetProvider
import com.example.widgets.CalendarWidgetProvider
import com.example.widgets.ClockWeatherWidgetProvider
import com.example.widgets.DeviceCareWidgetProvider
import com.example.widgets.GlassFrameWidgetProvider
import com.example.widgets.GoogleSearchWidgetProvider
import com.example.widgets.MusicWidgetProvider

object WidgetUpdateHelper {

    fun updateAllWidgets(context: Context) {
        val providers = listOf(
            ClockWeatherWidgetProvider::class.java,
            CalendarWidgetProvider::class.java,
            MusicWidgetProvider::class.java,
            AlarmWidgetProvider::class.java,
            DeviceCareWidgetProvider::class.java,
            GoogleSearchWidgetProvider::class.java,
            GlassFrameWidgetProvider::class.java
        )
        val manager = AppWidgetManager.getInstance(context)
        for (cls in providers) {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, providerClass)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(component, null, null)
        } else {
            false
        }
    }

    fun getWidgetDimensionsDp(
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        defaultWidth: Int,
        defaultHeight: Int
    ): Pair<Int, Int> {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, defaultWidth)
            .takeIf { it > 0 } ?: defaultWidth
        val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, defaultHeight)
            .takeIf { it > 0 } ?: defaultHeight
        return w to h
    }
}
