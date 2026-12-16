package com.example.domain

import com.example.model.DropEvent
import com.example.model.DropScheduleResult
import com.example.model.DropType

object ScheduleCalculator {

    private data class RawEvent(
        var minute: Int,
        val dropType: DropType
    )

    fun calculate(
        firstDropMinute: Int,
        gapMinutes: Int,
        sleepHour: Int,
        wakeHour: Int,
        doneEventIds: Set<String> = emptySet(),
        mutedEventIds: Set<String> = emptySet()
    ): DropScheduleResult {
        val clampedFirst = ((firstDropMinute % 1440) + 1440) % 1440
        val clampedGap = gapMinutes.coerceIn(5, 30)
        val sl = (((sleepHour % 24) + 24) % 24) * 60
        val wk = (((wakeHour % 24) + 24) % 24) * 60
        val limit = clampedFirst + 1440

        fun isAsleep(m: Int): Boolean {
            val norm = ((m % 1440) + 1440) % 1440
            return when {
                sl == wk -> false
                sl < wk -> norm in sl until wk
                else -> norm >= sl || norm < wk
            }
        }

        fun nextWake(start: Int): Int {
            var m = start
            var steps = 0
            while (steps < 1500 && isAsleep(m)) {
                m++
                steps++
            }
            return m
        }

        val rawEvents = mutableListOf<RawEvent>()
        DropType.entries.forEach { drop ->
            var t = clampedFirst
            var guard = 0
            while (t < limit && guard < 100) {
                if (t != clampedFirst && isAsleep(t)) {
                    t = nextWake(t)
                    guard++
                    continue
                }
                rawEvents.add(RawEvent(minute = t, dropType = drop))
                t += drop.intervalHours * 60
                guard++
            }
        }

        rawEvents.sortWith(compareBy<RawEvent> { it.minute }.thenBy { it.dropType.index })

        var lastMinute = -1_000_000_000
        for (event in rawEvents) {
            if (event.minute < lastMinute + clampedGap) {
                event.minute = lastMinute + clampedGap
            }
            lastMinute = event.minute
        }

        val occurrenceCounter = mutableMapOf<DropType, Int>()
        val events = rawEvents.map { raw ->
            val occ = occurrenceCounter.getOrDefault(raw.dropType, 0)
            occurrenceCounter[raw.dropType] = occ + 1
            val id = "${raw.dropType.index}_$occ"
            val normMinute = ((raw.minute % 1440) + 1440) % 1440
            val isTomorrow = raw.minute >= 1440
            DropEvent(
                id = id,
                dropType = raw.dropType,
                rawMinute = raw.minute,
                minuteOfDay = normMinute,
                isTomorrow = isTomorrow,
                isDone = id in doneEventIds,
                alarmEnabled = id !in mutedEventIds
            )
        }

        val summaryByDrop = DropType.entries.associateWith { drop ->
            events
                .filter { it.dropType == drop && it.rawMinute < clampedFirst + 1440 }
                .map { it.minuteOfDay }
        }

        return DropScheduleResult(
            firstDropMinute = clampedFirst,
            gapMinutes = clampedGap,
            sleepHour = ((sleepHour % 24) + 24) % 24,
            wakeHour = ((wakeHour % 24) + 24) % 24,
            events = events,
            summaryByDrop = summaryByDrop
        )
    }
}
