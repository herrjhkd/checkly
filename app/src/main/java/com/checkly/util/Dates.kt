package com.checkly.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dateFmt = DateTimeFormatter.ofPattern("M月d日")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val fullFmt = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm")

    fun startOfDay(ts: Long): Long =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun todayStart(): Long = startOfDay(System.currentTimeMillis())

    fun endOfDay(ts: Long): Long = startOfDay(ts) + 24 * 3600_000L - 1

    fun fmtDate(ts: Long?): String = ts?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().format(dateFmt) } ?: ""

    fun fmtTime(ts: Long?): String = ts?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime().format(timeFmt) } ?: ""

    fun fmtDateTime(ts: Long?): String =
        ts?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime().format(fullFmt) } ?: ""

    fun dateKey(ts: Long): String =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toString()

    fun dateKey(date: LocalDate): String = date.toString()

    fun fromDateKey(key: String): LocalDate = LocalDate.parse(key)

    fun localDate(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()

    fun toEpoch(date: LocalDate, hour: Int = 9, minute: Int = 0): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    fun countdownLabel(ts: Long?): String {
        if (ts == null) return ""
        val days = java.time.Duration.ofMillis(ts - System.currentTimeMillis()).toDays()
        return when {
            days > 1 -> "还有 ${days} 天"
            days == 1L -> "明天"
            days == 0L && ts >= System.currentTimeMillis() -> "今天"
            days == 0L -> "逾期 1 天"
            else -> "逾期 ${-days} 天"
        }
    }

    fun relativeLabel(ts: Long?): String {
        if (ts == null) return ""
        val d = localDate(ts)
        val today = LocalDate.now(zone)
        return when {
            d == today -> "今天"
            d == today.plusDays(1) -> "明天"
            d == today.minusDays(1) -> "昨天"
            d.year == today.year -> d.format(dateFmt)
            else -> d.format(DateTimeFormatter.ofPattern("yyyy/M/d"))
        }
    }

    fun nextOccurrence(dueAt: Long, rule: String): Long? {
        val dt = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDateTime()
        val next: LocalDateTime = when (rule) {
            "DAILY" -> dt.plusDays(1)
            "WEEKDAYS" -> {
                var n = dt.plusDays(1)
                while (n.dayOfWeek == DayOfWeek.SATURDAY || n.dayOfWeek == DayOfWeek.SUNDAY) n = n.plusDays(1)
                n
            }
            "WEEKLY" -> dt.plusWeeks(1)
            "MONTHLY" -> dt.plusMonths(1)
            "YEARLY" -> dt.plusYears(1)
            else -> return null
        }
        return next.atZone(zone).toInstant().toEpochMilli()
    }

    fun weekDates(base: LocalDate): List<LocalDate> {
        val monday = base.with(DayOfWeek.MONDAY)
        return (0..6).map { monday.plusDays(it.toLong()) }
    }
}
