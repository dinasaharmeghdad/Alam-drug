package com.example

import com.example.domain.ScheduleCalculator
import com.example.model.DropType
import com.example.model.PersianFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleCalculatorTest {

    @Test
    fun defaultScheduleMatchesHtmlAlgorithm() {
        val result = ScheduleCalculator.calculate(
            firstDropMinute = 9 * 60, // 09:00
            gapMinutes = 5,
            sleepHour = 23,
            wakeHour = 7
        )

        // First three drops all start at 09:00, spaced by 5-minute gap
        val firstThree = result.events.take(3)
        assertEquals(DropType.ARTIFICIAL_TEARS, firstThree[0].dropType)
        assertEquals(9 * 60, firstThree[0].minuteOfDay)

        assertEquals(DropType.CLOBIOTIC, firstThree[1].dropType)
        assertEquals(9 * 60 + 5, firstThree[1].minuteOfDay)

        assertEquals(DropType.BETAZONATE, firstThree[2].dropType)
        assertEquals(9 * 60 + 10, firstThree[2].minuteOfDay)

        // Ensure no events fall inside sleep window (23:00 .. 07:00)
        for (event in result.events) {
            val m = event.minuteOfDay
            val inSleep = m >= 23 * 60 || m < 7 * 60
            assertTrue("Event at $m should not be in sleep window", !inSleep)
        }

        // Ensure consecutive events respect >= 5 min gap
        for (i in 1 until result.events.size) {
            val diff = result.events[i].rawMinute - result.events[i - 1].rawMinute
            assertTrue("Gap between consecutive drops should be >= 5", diff >= 5)
        }
    }

    @Test
    fun persianFormattingFormatsTimeCorrectly() {
        assertEquals("۰۹:۰۵", PersianFormat.formatMinute(9 * 60 + 5))
        assertEquals("۲۳:۰۰", PersianFormat.formatHour(23))
    }
}
