package com.checkly.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DatesTest {

    @Test
    fun dailyRepeatMovesOneDay() {
        val base = System.currentTimeMillis()
        val next = Dates.nextOccurrence(base, "DAILY")!!
        val diff = next - base
        assertEquals(24 * 3600_000L, diff)
    }

    @Test
    fun weeklyRepeatMovesSevenDays() {
        val base = Instant.now().toEpochMilli()
        val next = Dates.nextOccurrence(base, "WEEKLY")!!
        assertEquals(7 * 24 * 3600_000L, next - base)
    }

    @Test
    fun unknownRuleReturnsNull() {
        assertEquals(null, Dates.nextOccurrence(System.currentTimeMillis(), "NONE"))
    }

    @Test
    fun weekdayRepeatSkipsWeekend() {
        val friday = Instant.parse("2026-12-04T09:00:00Z").toEpochMilli()
        val next = Dates.nextOccurrence(friday, "WEEKDAYS")!!
        val day = Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).dayOfWeek.value
        assert(day in 1..5)
    }
}
