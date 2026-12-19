package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.session.PlaybackState
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.core.AppLaunchHelper
import com.example.core.LiquidGlassRenderer
import com.example.core.PrefsManager
import com.example.core.WidgetUpdateHelper
import com.example.service.MediaNotificationService

class MusicWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val controller = MediaNotificationService.getActiveController(context)
        when (intent.action) {
            ACTION_PREV -> controller?.transportControls?.skipToPrevious()
            ACTION_NEXT -> controller?.transportControls?.skipToNext()
            ACTION_PLAY_PAUSE -> {
                if (controller?.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller?.transportControls?.play()
                }
            }
        }
        if (intent.action == ACTION_PREV || intent.action == ACTION_NEXT || intent.action == ACTION_PLAY_PAUSE) {
            MediaNotificationService.notifyMusicWidget(context)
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
        const val ACTION_PREV = "com.example.ACTION_MUSIC_PREV"
        const val ACTION_PLAY_PAUSE = "com.example.ACTION_MUSIC_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.ACTION_MUSIC_NEXT"

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val (wDp, hDp) = WidgetUpdateHelper.getWidgetDimensionsDp(manager, widgetId, 320, 140)
            val prefs = PrefsManager(context)
            val style = prefs.getEffectiveWidgetStyle(PrefsManager.KEY_MUSIC)
            val cropRect = prefs.getWidgetCropRect(PrefsManager.KEY_MUSIC, 2)
            val bg = LiquidGlassRenderer.renderWidgetBackground(
                context = context,
                widthDp = wDp,
                heightDp = hDp,
                zoneIndex = prefs.getWidgetZone(PrefsManager.KEY_MUSIC, 2),
                styleOverride = style,
                cropRect = cropRect
            )
            val state = MediaNotificationService.getMusicState(context)
            val isMinimal = style.layoutVariant == 1
            val s = style.textScale

            val views = RemoteViews(context.packageName, R.layout.widget_music).apply {
                setImageViewBitmap(R.id.iv_glass_bg, bg)
                setTextViewText(R.id.tv_song_title, state.title)
                setTextViewText(R.id.tv_song_artist, state.artist)
                setViewVisibility(R.id.tv_song_artist, if (isMinimal) android.view.View.GONE else android.view.View.VISIBLE)
                setTextViewTextSize(R.id.tv_song_title, android.util.TypedValue.COMPLEX_UNIT_SP, 15f * s)
                setTextViewTextSize(R.id.tv_song_artist, android.util.TypedValue.COMPLEX_UNIT_SP, 12f * s)
                setImageViewResource(
                    R.id.btn_play_pause,
                    if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                )

                setTextColor(R.id.tv_song_title, style.textIconColor)
                setTextColor(R.id.tv_song_artist, style.textIconColor)
                setInt(R.id.btn_prev, "setColorFilter", style.cardTextIconColor)
                setInt(R.id.btn_play_pause, "setColorFilter", style.accentColor)
                setInt(R.id.btn_next, "setColorFilter", style.cardTextIconColor)

                val art = state.albumArt?.let { roundCorners(it, 160, 28f) }
                if (art != null) {
                    setImageViewBitmap(R.id.iv_album_art, art)
                } else {
                    setImageViewResource(R.id.iv_album_art, R.drawable.ic_music_note)
                    setInt(R.id.iv_album_art, "setColorFilter", style.textIconColor)
                }

                setOnClickPendingIntent(R.id.btn_prev, broadcastIntent(context, ACTION_PREV, 31))
                setOnClickPendingIntent(R.id.btn_play_pause, broadcastIntent(context, ACTION_PLAY_PAUSE, 32))
                setOnClickPendingIntent(R.id.btn_next, broadcastIntent(context, ACTION_NEXT, 33))

                val launchIntent = AppLaunchHelper.resolveIntent(
                    context = context,
                    actionKey = PrefsManager.TAP_MUSIC,
                    activeMusicPackage = state.packageName
                )
                setOnClickPendingIntent(
                    R.id.iv_album_art,
                    PendingIntent.getActivity(
                        context,
                        34,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun broadcastIntent(context: Context, actionStr: String, reqCode: Int): PendingIntent {
            val i = Intent(context, MusicWidgetProvider::class.java).apply { action = actionStr }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun roundCorners(src: Bitmap, size: Int, radius: Float): Bitmap {
            val scaled = Bitmap.createScaledBitmap(src, size, size, true)
            val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            scaled.recycle()
            return output
        }
    }
}
