package com.example.widgets

import android.app.PendingIntent
import android.app.SearchManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.RemoteViews
import com.example.R
import com.example.core.LiquidGlassRenderer
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper

class GoogleSearchWidgetProvider : AppWidgetProvider() {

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
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 62)
            val prefs = PrefsManager(context)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_SEARCH, 4),
                isPill = true
            )

            val searchIntent = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val safeSearchIntent = if (searchIntent.resolveActivity(context.packageManager) != null) {
                searchIntent
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }

            val voiceIntent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            val views = RemoteViews(context.packageName, R.layout.widget_google_search).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setOnClickPendingIntent(
                    R.id.search_bar_area,
                    PendingIntent.getActivity(context, 60, safeSearchIntent, PendingIntent.FLAG_IMMUTABLE)
                )
                setOnClickPendingIntent(
                    R.id.btn_voice,
                    PendingIntent.getActivity(context, 61, voiceIntent, PendingIntent.FLAG_IMMUTABLE)
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
