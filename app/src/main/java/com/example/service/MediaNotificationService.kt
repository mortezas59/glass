package com.example.service

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.widgets.MusicWidgetProvider

data class MusicState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val hasActiveSession: Boolean,
    val hasPermission: Boolean,
    val albumArt: Bitmap?,
    val packageName: String?
)

class MediaNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        notifyMusicWidget(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        notifyMusicWidget(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        notifyMusicWidget(this)
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners =
                Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                    ?: return false
            val component = ComponentName(context, MediaNotificationService::class.java).flattenToString()
            return enabledListeners.contains(component)
        }

        fun getActiveController(context: Context): MediaController? {
            return try {
                val msm =
                    context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
                val component = ComponentName(context, MediaNotificationService::class.java)
                val controllers = msm.getActiveSessions(component)
                controllers.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING
                } ?: controllers.firstOrNull()
            } catch (_: SecurityException) {
                null
            }
        }

        fun getMusicState(context: Context): MusicState {
            val hasPerm = isNotificationAccessEnabled(context)
            if (!hasPerm) {
                return MusicState(
                    title = "در انتظار پخش موزیک",
                    artist = "دسترسی اعلان را فعال کنید",
                    isPlaying = false,
                    hasActiveSession = false,
                    hasPermission = false,
                    albumArt = null,
                    packageName = null
                )
            }
            val controller = getActiveController(context)
                ?: return MusicState(
                    title = "موزیکی در حال پخش نیست",
                    artist = "پخش‌کننده را باز کنید",
                    isPlaying = false,
                    hasActiveSession = false,
                    hasPermission = true,
                    albumArt = null,
                    packageName = null
                )

            val meta = controller.metadata
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "بدون عنوان"
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: "هنرمند ناشناس"
            val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING

            return MusicState(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                hasActiveSession = true,
                hasPermission = true,
                albumArt = art,
                packageName = controller.packageName
            )
        }

        fun notifyMusicWidget(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, MusicWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
