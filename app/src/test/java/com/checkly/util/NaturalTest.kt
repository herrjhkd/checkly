package com.checkly.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NaturalTest {

    @Test
    fun parsesTomorrowAfternoon() {
        val p = Natural.parse("明天下午3点开会")
        assertEquals("开会", p.title)
        assertNotNull(p.dueAt)
        val date = Dates.localDate(p.dueAt!!)
        assertEquals(LocalDate.now().plusDays(1), date)
        assertEquals(15, java.time.Instant.ofEpochMilli(p.dueAt)
            .atZone(java.time.ZoneId.systemDefault()).hour)
    }

    @Test
    fun keepsPlainTitleWithoutTime() {
        val p = Natural.parse("买牛奶")
        assertEquals("买牛奶", p.title)
        assertEquals(null, p.dueAt)
    }

    @Test
    fun parsesDayOfWeek() {
        val p = Natural.parse("周五交报告")
        assertNotNull(p.dueAt)
        assertEquals(5, Dates.localDate(p.dueAt!!).dayOfWeek.value)
    }
}
