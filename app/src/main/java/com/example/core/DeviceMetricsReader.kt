package com.example.core

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

data class DeviceCareStats(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val freeRamGb: Double,
    val totalRamGb: Double,
    val freeStorageGb: Int,
    val totalStorageGb: Int
) {
    val batteryLabel: String
        get() = "${PersianUtils.toPersianDigits(batteryPercent)}٪" + if (isCharging) " ⚡" else ""

    val ramLabel: String
        get() {
            val formatted = String.format(Locale.US, "%.1f", freeRamGb)
            return "${PersianUtils.toPersianDigits(formatted)} گیگ"
        }

    val storageLabel: String
        get() = "${PersianUtils.toPersianDigits(freeStorageGb)} گیگ"
}

data class NextAlarmInfo(
    val isSet: Boolean,
    val timeText: String,
    val subText: String
)

data class CalendarEventSummary(
    val title: String,
    val timeLabel: String
) {
    val formattedLine: String
        get() = "• $title ($timeLabel)"
}

object DeviceMetricsReader {

    fun readDeviceCare(context: Context): DeviceCareStats {
        val battIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 0
        val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = (level * 100 / scale.coerceAtLeast(1)).coerceIn(0, 100)
        val status = battIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val freeRamGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeStorageGb = (stat.availableBytes / (1024L * 1024L * 1024L)).toInt()
        val totalStorageGb = (stat.totalBytes / (1024L * 1024L * 1024L)).toInt()

        return DeviceCareStats(
            batteryPercent = pct,
            isCharging = charging,
            freeRamGb = freeRamGb,
            totalRamGb = totalRamGb,
            freeStorageGb = freeStorageGb,
            totalStorageGb = totalStorageGb
        )
    }

    fun readNextAlarm(context: Context): NextAlarmInfo {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextAlarm = alarmManager.nextAlarmClock
        return if (nextAlarm != null) {
            val cal = Calendar.getInstance().apply { timeInMillis = nextAlarm.triggerTime }
            val j = PersianUtils.gregorianToJalali(cal)
            NextAlarmInfo(
                isSet = true,
                timeText = PersianUtils.formatTime(cal),
                subText = j.shortDate
            )
        } else {
            NextAlarmInfo(
                isSet = false,
                timeText = "خاموش",
                subText = "آلارمی فعال نیست"
            )
        }
    }

    fun readUpcomingEvents(context: Context, maxCount: Int = 2): List<CalendarEventSummary> {
        if (!hasCalendarPermission(context)) {
            return emptyList()
        }
        val list = mutableListOf<CalendarEventSummary>()
        val now = System.currentTimeMillis()
        val end = now + 7L * 24 * 60 * 60 * 1000
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY
        )
        try {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && list.size < maxCount) {
                    val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                    val begin = cursor.getLong(1)
                    val allDay = cursor.getInt(2) == 1
                    val cal = Calendar.getInstance().apply { timeInMillis = begin }
                    val j = PersianUtils.gregorianToJalali(cal)
                    val prefix = if (allDay) {
                        "${PersianUtils.toPersianDigits(j.day)} ${j.monthName}"
                    } else {
                        "${PersianUtils.formatTime(cal)} • ${PersianUtils.toPersianDigits(j.day)} ${j.monthName}"
                    }
                    list.add(CalendarEventSummary(title = title, timeLabel = prefix))
                }
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun hasCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
}
