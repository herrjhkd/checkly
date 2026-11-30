package com.checkly.util

import java.time.LocalDate

/**
 * 从「明天下午3点开会」这类文本里提取日期和时间。
 */
object Natural {

    data class Parsed(val title: String, val dueAt: Long?, val label: String?)

    private val weekMap = mapOf(
        "一" to 1, "二" to 2, "三" to 3, "四" to 4, "五" to 5, "六" to 6, "日" to 7, "天" to 7
    )

    fun parse(text: String): Parsed {
        var s = text
        var date: LocalDate? = null
        var hour = 9
        var minute = 0
        var hasTime = false

        val rel = listOf("大后天" to 3, "后天" to 2, "明天" to 1, "今天" to 0)
        for ((k, off) in rel) {
            if (s.contains(k)) {
                date = LocalDate.now().plusDays(off.toLong())
                s = s.replace(k, " ")
                break
            }
        }

        if (date == null) {
            val m = Regex("(下?)(周|星期|礼拜)([一二三四五六日天])").find(s)
            if (m != null) {
                val nextWeek = m.groupValues[1] == "下"
                val target = weekMap[m.groupValues[3]] ?: 1
                var d = LocalDate.now()
                var diff = (target - d.dayOfWeek.value + 7) % 7
                if (nextWeek) diff += 7
                if (diff == 0 && !nextWeek) diff = 0
                date = d.plusDays(diff.toLong())
                s = s.replace(m.value, " ")
            }
        }

        if (date == null) {
            val m = Regex("(\\d{1,2})月(\\d{1,2})[日号]").find(s)
            if (m != null) {
                val mo = m.groupValues[1].toIntOrNull() ?: 1
                val dy = m.groupValues[2].toIntOrNull() ?: 1
                runCatching { LocalDate.of(LocalDate.now().year, mo, dy) }.getOrNull()?.let { date = it }
                s = s.replace(m.value, " ")
            }
        }

        val tm = Regex("(上午|早上|早晨|中午|下午|晚上|傍晚)?\\s*(\\d{1,2})\\s*(点|时|:|：)\\s*(\\d{1,2})?\\s*分?").find(s)
        if (tm != null) {
            hour = tm.groupValues[2].toIntOrNull() ?: 9
            minute = tm.groupValues[4].toIntOrNull() ?: 0
            when (tm.groupValues[1]) {
                "下午", "晚上", "傍晚" -> if (hour < 12) hour += 12
                "中午" -> if (hour < 11) hour += 12
            }
            hour = hour.coerceIn(0, 23)
            minute = minute.coerceIn(0, 59)
            hasTime = true
            s = s.replace(tm.value, " ")
        }

        val clean = s.replace(Regex("\\s+"), " ").trim().ifBlank { text }

        if (date == null && !hasTime) return Parsed(text, null, null)

        val d = date ?: LocalDate.now()
        val due = Dates.toEpoch(d, hour, minute)
        val label = Dates.relativeLabel(due) + " " + Dates.fmtTime(due)
        return Parsed(clean, due, label)
    }
}
