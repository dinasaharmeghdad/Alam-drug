package com.example.alarm

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.model.RingtoneOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RingtoneHelper {

    suspend fun loadAvailableRingtones(context: Context): List<RingtoneOption> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<RingtoneOption>()
            val seenUris = mutableSetOf<String>()

            val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (defaultAlarmUri != null) {
                val uriStr = defaultAlarmUri.toString()
                seenUris.add(uriStr)
                result.add(
                    RingtoneOption(
                        uriString = uriStr,
                        title = "زنگ پیش‌فرض هشدار دستگاه"
                    )
                )
            }

            fun collectFromType(type: Int, prefix: String) {
                try {
                    val manager = RingtoneManager(context).apply { setType(type) }
                    val cursor = manager.cursor
                    while (cursor.moveToNext()) {
                        val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                        val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                        if (seenUris.add(uri)) {
                            result.add(RingtoneOption(uriString = uri, title = "$prefix: $title"))
                        }
                    }
                } catch (_: Exception) {
                    // Ignore security/provider edge cases on restricted devices
                }
            }

            collectFromType(RingtoneManager.TYPE_ALARM, "زنگ هشدار")
            collectFromType(RingtoneManager.TYPE_NOTIFICATION, "صدای اعلان")

            if (result.isEmpty()) {
                result.add(
                    RingtoneOption(
                        uriString = Settings.System.DEFAULT_ALARM_ALERT_URI.toString(),
                        title = "زنگ پیش‌فرض سیستم"
                    )
                )
            }

            result
        }

    fun resolvePlayableUri(uriString: String?): Uri {
        if (!uriString.isNullOrBlank()) {
            return Uri.parse(uriString)
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
