package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.domain.ScheduleCalculator
import com.example.model.AppPreferencesState
import com.example.model.MealReminder
import com.example.model.PersianFormat
import java.util.Calendar

object AlarmScheduler {

    private const val PREF_NAME = "ghatrehyar_alarm_ids"
    private const val KEY_ACTIVE_CODES = "active_request_codes"
    private const val DROP_CODE_BASE = 10_000
    private const val MEAL_CODE_BASE = 20_000
    private const val SNOOZE_CODE_BASE = 30_000

    fun syncAllAlarms(context: Context, state: AppPreferencesState) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAllScheduledAlarms(context, alarmManager)

        val newCodes = mutableSetOf<String>()
        val nowMillis = System.currentTimeMillis()

        // 1. Schedule eye drop alarms if master toggle is enabled
        if (state.alarmConfig.dropAlarmsEnabled) {
            val schedule = ScheduleCalculator.calculate(
                firstDropMinute = state.firstDropMinute,
                gapMinutes = state.gapMinutes,
                sleepHour = state.sleepHour,
                wakeHour = state.wakeHour,
                doneEventIds = state.doneEventIds,
                mutedEventIds = state.mutedEventIds
            )
            val baseMidnight = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            schedule.events.forEachIndexed { index, event ->
                if (!event.isDone && event.alarmEnabled) {
                    val triggerMillis = baseMidnight + event.rawMinute * 60_000L
                    if (triggerMillis > nowMillis + 3_000L) {
                        val reqCode = DROP_CODE_BASE + index
                        val intent = Intent(context, AlarmReceiver::class.java).apply {
                            putExtra(AlarmRingService.EXTRA_TITLE, "زمان قطره ${event.dropType.persianName}")
                            putExtra(
                                AlarmRingService.EXTRA_SUBTITLE,
                                "نوبت ${event.dropType.intervalLabel} — لطفاً قطره چشمی را بریزید"
                            )
                            putExtra(AlarmRingService.EXTRA_CATEGORY, AlarmRingService.CATEGORY_DROP)
                            putExtra(AlarmRingService.EXTRA_ITEM_ID, event.id)
                            putExtra(AlarmRingService.EXTRA_TIME_LABEL, PersianFormat.formatMinute(event.minuteOfDay))
                        }
                        scheduleAt(context, alarmManager, reqCode, triggerMillis, intent)
                        newCodes.add(reqCode.toString())
                    }
                }
            }
        }

        // 2. Schedule enabled daily meal alarms
        state.meals.forEach { meal ->
            if (meal.enabled) {
                val reqCode = MEAL_CODE_BASE + (meal.id.hashCode() and 0x0FFF)
                val triggerMillis = nextDailyTriggerMillis(meal.minuteOfDay, nowMillis)
                val intent = buildMealIntent(context, meal)
                scheduleAt(context, alarmManager, reqCode, triggerMillis, intent)
                newCodes.add(reqCode.toString())
            }
        }

        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_ACTIVE_CODES, newCodes)
            .apply()
    }

    fun rescheduleSingleMeal(context: Context, mealId: String, title: String, minuteOfDay: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val reqCode = MEAL_CODE_BASE + (mealId.hashCode() and 0x0FFF)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val meal = MealReminder(id = mealId, title = title, minuteOfDay = minuteOfDay, enabled = true)
        scheduleAt(context, alarmManager, reqCode, cal.timeInMillis, buildMealIntent(context, meal))
    }

    fun scheduleSnooze(
        context: Context,
        title: String,
        subtitle: String,
        category: String,
        itemId: String,
        snoozeMinutes: Int = 5
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val cal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        val timeLabel = PersianFormat.formatMinute(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
        val reqCode = SNOOZE_CODE_BASE + ((itemId.hashCode() and 0x0FFF))
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmRingService.EXTRA_TITLE, title)
            putExtra(AlarmRingService.EXTRA_SUBTITLE, "یادآوری مجدد: $subtitle")
            putExtra(AlarmRingService.EXTRA_CATEGORY, category)
            putExtra(AlarmRingService.EXTRA_ITEM_ID, itemId)
            putExtra(AlarmRingService.EXTRA_TIME_LABEL, timeLabel)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        scheduleAt(context, alarmManager, reqCode, triggerMillis, intent)
    }

    private fun buildMealIntent(context: Context, meal: MealReminder): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmRingService.EXTRA_TITLE, "زمان غذا: ${meal.title}")
            putExtra(AlarmRingService.EXTRA_SUBTITLE, "وقت وعده غذایی ${meal.title} فرا رسیده است")
            putExtra(AlarmRingService.EXTRA_CATEGORY, AlarmRingService.CATEGORY_MEAL)
            putExtra(AlarmRingService.EXTRA_ITEM_ID, meal.id)
            putExtra(AlarmRingService.EXTRA_TIME_LABEL, PersianFormat.formatMinute(meal.minuteOfDay))
            putExtra(EXTRA_MEAL_TITLE, meal.title)
            putExtra(EXTRA_MEAL_MINUTE, meal.minuteOfDay)
        }
    }

    private fun nextDailyTriggerMillis(minuteOfDay: Int, nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 3_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleAt(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        receiverIntent: Intent
    ) {
        val fixedIntent = Intent(receiverIntent).apply {
            setClass(context, AlarmReceiver::class.java)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            fixedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppPending = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (RingtoneHelper.canScheduleExactAlarms(context)) {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showAppPending),
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAllScheduledAlarms(context: Context, alarmManager: AlarmManager) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val savedCodes = prefs.getStringSet(KEY_ACTIVE_CODES, emptySet()).orEmpty()
        for (codeStr in savedCodes) {
            val code = codeStr.toIntOrNull() ?: continue
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    const val EXTRA_MEAL_TITLE = "extra_meal_title"
    const val EXTRA_MEAL_MINUTE = "extra_meal_minute"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
}
