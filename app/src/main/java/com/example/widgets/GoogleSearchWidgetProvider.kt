package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.AppLaunchHelper
import com.example.core.LiquidGlassRenderer
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

class GoogleSearchWidgetProvider : AppWidgetProvider() {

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
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 62)
            val prefs = PrefsManager(context)
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_SEARCH)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_SEARCH, 4)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_SEARCH, 4),
                isPill = true,
                styleOverride = style,
                cropRect = cropRect
            )

            val searchIntent = AppLaunchHelper.resolveIntent(context, PrefsManager.TAP_SEARCH)
            val voiceIntent = AppLaunchHelper.resolveIntent(context, PrefsManager.TAP_VOICE)
            val isMinimal = style.layoutVariant == 1

            val views = RemoteViews(context.packageName, R.layout.widget_google_search).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setViewVisibility(R.id.tv_search_hint, if (isMinimal) android.view.View.GONE else android.view.View.VISIBLE)
                setTextViewTextSize(R.id.tv_search_hint, android.util.TypedValue.COMPLEX_UNIT_SP, 15f * style.textScale)
                setTextColor(R.id.tv_search_hint, style.textIconColor)
                setInt(R.id.iv_search_icon, "setColorFilter", style.cardTextIconColor)
                setInt(R.id.btn_voice, "setColorFilter", style.accentColor)

                setOnClickPendingIntent(
                    R.id.search_bar_area,
                    PendingIntent.getActivity(
                        context,
                        60,
                        searchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                setOnClickPendingIntent(
                    R.id.btn_voice,
                    PendingIntent.getActivity(
                        context,
                        61,
                        voiceIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
