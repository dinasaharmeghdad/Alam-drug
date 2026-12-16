package com.example.model

enum class DropType(
    val index: Int,
    val persianName: String,
    val intervalHours: Int,
    val intervalLabel: String
) {
    ARTIFICIAL_TEARS(0, "اشک مصنوعی", 2, "هر ۲ ساعت"),
    CLOBIOTIC(1, "کلوبیوتیک", 3, "هر ۳ ساعت"),
    BETAZONATE(2, "بتازونیت", 4, "هر ۴ ساعت");

    companion object {
        fun fromIndex(index: Int): DropType = entries.firstOrNull { it.index == index } ?: ARTIFICIAL_TEARS
    }
}

data class DropEvent(
    val id: String,
    val dropType: DropType,
    val rawMinute: Int,
    val minuteOfDay: Int,
    val isTomorrow: Boolean,
    val isDone: Boolean = false,
    val alarmEnabled: Boolean = true
)

data class DropScheduleResult(
    val firstDropMinute: Int,
    val gapMinutes: Int,
    val sleepHour: Int,
    val wakeHour: Int,
    val events: List<DropEvent>,
    val summaryByDrop: Map<DropType, List<Int>>
)

data class MealReminder(
    val id: String,
    val title: String,
    val minuteOfDay: Int,
    val enabled: Boolean,
    val isDefault: Boolean = false
)

data class RingtoneOption(
    val uriString: String,
    val title: String
)

data class AlarmConfig(
    val dropAlarmsEnabled: Boolean = false,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "زنگ پیش‌فرض هشدار",
    val vibrateEnabled: Boolean = true,
    val fullScreenRingEnabled: Boolean = true
)

data class AppPreferencesState(
    val firstDropMinute: Int = 9 * 60,
    val gapMinutes: Int = 5,
    val sleepHour: Int = 23,
    val wakeHour: Int = 7,
    val doneEventIds: Set<String> = emptySet(),
    val mutedEventIds: Set<String> = emptySet(),
    val alarmConfig: AlarmConfig = AlarmConfig(),
    val meals: List<MealReminder> = defaultMeals()
) {
    companion object {
        fun defaultMeals(): List<MealReminder> = listOf(
            MealReminder(id = "meal_breakfast", title = "صبحانه", minuteOfDay = 8 * 60, enabled = false, isDefault = true),
            MealReminder(id = "meal_lunch", title = "ناهار", minuteOfDay = 13 * 60, enabled = false, isDefault = true),
            MealReminder(id = "meal_dinner", title = "شام", minuteOfDay = 20 * 60, enabled = false, isDefault = true)
        )
    }
}

object PersianFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianNumber(value: Int): String = toPersianDigits(value.toString())

    fun formatMinute(minute: Int): String {
        val normalized = ((minute % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        val raw = "%02d:%02d".format(h, m)
        return toPersianDigits(raw)
    }

    fun formatHour(hour: Int): String {
        val normalized = ((hour % 24) + 24) % 24
        return toPersianDigits("%02d:00".format(normalized))
    }
}
