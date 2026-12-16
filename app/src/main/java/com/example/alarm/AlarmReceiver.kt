package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(AlarmRingService.EXTRA_TITLE) ?: "یادآور قطره‌یار"
        val subtitle = intent.getStringExtra(AlarmRingService.EXTRA_SUBTITLE) ?: ""
        val category = intent.getStringExtra(AlarmRingService.EXTRA_CATEGORY) ?: AlarmRingService.CATEGORY_DROP
        val itemId = intent.getStringExtra(AlarmRingService.EXTRA_ITEM_ID) ?: ""
        val timeLabel = intent.getStringExtra(AlarmRingService.EXTRA_TIME_LABEL) ?: ""
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START_ALARM
            putExtra(AlarmRingService.EXTRA_TITLE, title)
            putExtra(AlarmRingService.EXTRA_SUBTITLE, subtitle)
            putExtra(AlarmRingService.EXTRA_CATEGORY, category)
            putExtra(AlarmRingService.EXTRA_ITEM_ID, itemId)
            putExtra(AlarmRingService.EXTRA_TIME_LABEL, timeLabel)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Daily recurrence for enabled meal alarms (skip when it was a one-off snooze)
        if (category == AlarmRingService.CATEGORY_MEAL && !isSnooze && itemId.isNotBlank()) {
            val mealTitle = intent.getStringExtra(AlarmScheduler.EXTRA_MEAL_TITLE) ?: title
            val mealMinute = intent.getIntExtra(AlarmScheduler.EXTRA_MEAL_MINUTE, 8 * 60)
            AlarmScheduler.rescheduleSingleMeal(
                context = context,
                mealId = itemId,
                title = mealTitle,
                minuteOfDay = mealMinute
            )
        }
    }
}
