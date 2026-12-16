package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ActiveAlarmPayload(
    val title: String,
    val subtitle: String,
    val category: String,
    val itemId: String,
    val timeLabel: String,
    val isTest: Boolean = false
)

object AlarmRuntimeState {
    private val _activeAlarm = MutableStateFlow<ActiveAlarmPayload?>(null)
    val activeAlarm: StateFlow<ActiveAlarmPayload?> = _activeAlarm.asStateFlow()

    fun setActive(payload: ActiveAlarmPayload?) {
        _activeAlarm.value = payload
    }
}

class AlarmRingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private var currentPayload: ActiveAlarmPayload? = null

    private val autoStopRunnable = Runnable {
        stopPlaybackAndFinish()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM, ACTION_STOP_TEST_RING -> {
                val markDone = intent.getBooleanExtra(EXTRA_MARK_DONE, false)
                val itemId = intent.getStringExtra(EXTRA_ITEM_ID) ?: currentPayload?.itemId
                val category = intent.getStringExtra(EXTRA_CATEGORY) ?: currentPayload?.category
                if (markDone && category == CATEGORY_DROP && !itemId.isNullOrBlank()) {
                    serviceScope.launch(Dispatchers.IO) {
                        AppPreferencesRepository(applicationContext).setEventDone(itemId, true)
                    }
                }
                stopPlaybackAndFinish()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE_ALARM -> {
                val payload = currentPayload ?: extractPayload(intent)
                AlarmScheduler.scheduleSnooze(
                    context = applicationContext,
                    title = payload.title,
                    subtitle = payload.subtitle,
                    category = payload.category,
                    itemId = payload.itemId,
                    snoozeMinutes = 5
                )
                stopPlaybackAndFinish()
                return START_NOT_STICKY
            }

            ACTION_TEST_RING -> {
                val uriStr = intent.getStringExtra(EXTRA_RINGTONE_URI)
                val vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true)
                val payload = ActiveAlarmPayload(
                    title = "تست زنگ خور قطره‌یار",
                    subtitle = "صدای انتخاب‌شده در حال پخش است",
                    category = CATEGORY_TEST,
                    itemId = "test",
                    timeLabel = "",
                    isTest = true
                )
                currentPayload = payload
                AlarmRuntimeState.setActive(payload)
                ensureChannel()
                startForeground(NOTIFICATION_ID, buildNotification(payload, fullScreen = false))
                startAudioAndVibration(uriStr, vibrate)
                handler.removeCallbacks(autoStopRunnable)
                handler.postDelayed(autoStopRunnable, 15_000L)
                return START_NOT_STICKY
            }

            else -> {
                val payload = extractPayload(intent)
                currentPayload = payload
                AlarmRuntimeState.setActive(payload)
                ensureChannel()

                serviceScope.launch {
                    val prefs = AppPreferencesRepository(applicationContext).stateFlow.first()
                    val fullScreen = prefs.alarmConfig.fullScreenRingEnabled
                    val notification = buildNotification(payload, fullScreen = fullScreen)
                    startForeground(NOTIFICATION_ID, notification)
                    startAudioAndVibration(prefs.alarmConfig.ringtoneUri, prefs.alarmConfig.vibrateEnabled)

                    if (fullScreen) {
                        val activityIntent = Intent(applicationContext, AlarmActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            putExtra(EXTRA_TITLE, payload.title)
                            putExtra(EXTRA_SUBTITLE, payload.subtitle)
                            putExtra(EXTRA_CATEGORY, payload.category)
                            putExtra(EXTRA_ITEM_ID, payload.itemId)
                            putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
                        }
                        try {
                            startActivity(activityIntent)
                        } catch (_: Exception) {
                            // Full-screen notification intent serves as fallback on restricted OS builds
                        }
                    }

                    handler.removeCallbacks(autoStopRunnable)
                    handler.postDelayed(autoStopRunnable, 120_000L)
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun extractPayload(intent: Intent?): ActiveAlarmPayload {
        return ActiveAlarmPayload(
            title = intent?.getStringExtra(EXTRA_TITLE) ?: "یادآور قطره‌یار",
            subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "زمان یادآوری فرا رسیده است",
            category = intent?.getStringExtra(EXTRA_CATEGORY) ?: CATEGORY_DROP,
            itemId = intent?.getStringExtra(EXTRA_ITEM_ID) ?: "",
            timeLabel = intent?.getStringExtra(EXTRA_TIME_LABEL) ?: "",
            isTest = false
        )
    }

    private fun startAudioAndVibration(ringtoneUri: String?, vibrate: Boolean) {
        stopAudioAndVibration()
        val uri = RingtoneHelper.resolvePlayableUri(ringtoneUri)
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            try {
                val fallbackUri = RingtoneHelper.resolvePlayableUri(null)
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(applicationContext, fallbackUri)
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (_: Exception) {
                // Ignore if audio device unavailable in test environment
            }
        }

        if (vibrate) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 600, 400, 600, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }
    }

    private fun stopAudioAndVibration() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
    }

    private fun stopPlaybackAndFinish() {
        handler.removeCallbacks(autoStopRunnable)
        stopAudioAndVibration()
        AlarmRuntimeState.setActive(null)
        currentPayload = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = getString(R.string.alarm_channel_desc)
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(payload: ActiveAlarmPayload, fullScreen: Boolean): Notification {
        val openIntent = Intent(
            this,
            if (fullScreen && !payload.isTest) AlarmActivity::class.java else MainActivity::class.java
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_TITLE, payload.title)
            putExtra(EXTRA_SUBTITLE, payload.subtitle)
            putExtra(EXTRA_CATEGORY, payload.category)
            putExtra(EXTRA_ITEM_ID, payload.itemId)
            putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
        }
        val contentPending = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmRingService::class.java).apply {
            action = ACTION_STOP_ALARM
            putExtra(EXTRA_MARK_DONE, !payload.isTest)
            putExtra(EXTRA_ITEM_ID, payload.itemId)
            putExtra(EXTRA_CATEGORY, payload.category)
        }
        val stopPending = PendingIntent.getService(
            this,
            902,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.title)
            .setContentText(
                if (payload.timeLabel.isNotBlank()) "${payload.subtitle} • ساعت ${payload.timeLabel}"
                else payload.subtitle
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(contentPending)
            .addAction(0, getString(R.string.alarm_dismiss), stopPending)

        if (!payload.isTest) {
            val snoozeIntent = Intent(this, AlarmRingService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(EXTRA_TITLE, payload.title)
                putExtra(EXTRA_SUBTITLE, payload.subtitle)
                putExtra(EXTRA_CATEGORY, payload.category)
                putExtra(EXTRA_ITEM_ID, payload.itemId)
                putExtra(EXTRA_TIME_LABEL, payload.timeLabel)
            }
            val snoozePending = PendingIntent.getService(
                this,
                903,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, getString(R.string.alarm_snooze), snoozePending)
            if (fullScreen) {
                builder.setFullScreenIntent(contentPending, true)
            }
        }

        return builder.build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoStopRunnable)
        stopAudioAndVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "ghatrehyar_alarm_channel_v1"
        const val NOTIFICATION_ID = 4401

        const val ACTION_START_ALARM = "com.example.alarm.START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.alarm.STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.SNOOZE_ALARM"
        const val ACTION_TEST_RING = "com.example.alarm.TEST_RING"
        const val ACTION_STOP_TEST_RING = "com.example.alarm.STOP_TEST_RING"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_TIME_LABEL = "extra_time_label"
        const val EXTRA_MARK_DONE = "extra_mark_done"
        const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
        const val EXTRA_VIBRATE = "extra_vibrate"

        const val CATEGORY_DROP = "DROP"
        const val CATEGORY_MEAL = "MEAL"
        const val CATEGORY_TEST = "TEST"

        fun startTestRing(context: Context, ringtoneUri: String?, vibrate: Boolean) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_TEST_RING
                putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
                putExtra(EXTRA_VIBRATE, vibrate)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopActiveAlarm(context: Context, markDone: Boolean = false, itemId: String? = null, category: String? = null) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_STOP_ALARM
                putExtra(EXTRA_MARK_DONE, markDone)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_CATEGORY, category)
            }
            context.startService(intent)
        }

        fun snoozeActiveAlarm(context: Context) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
            }
            context.startService(intent)
        }
    }
}
