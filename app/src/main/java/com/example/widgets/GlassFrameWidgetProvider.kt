package com.example.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.LiquidGlassRenderer
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

/**
 * قاب شیشه‌ای آزاد: این ویجت را می‌توانید در Smart Launcher پشت هر ویجت دیگری
 * قرار دهید تا هر ویجتی روی گوشی همان تم شیشه مایع را بگیرد.
 */
class GlassFrameWidgetProvider : AppWidgetProvider() {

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
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 300, 140)
            val prefs = PrefsManager(context)
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_GLASS_FRAME)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_GLASS_FRAME, 2)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_GLASS_FRAME, 2),
                styleOverride = style,
                cropRect = cropRect
            )

            val views = RemoteViews(context.packageName, R.layout.widget_glass_frame).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
