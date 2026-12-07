package com.checkly.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartQueryTest {

    @Test
    fun roundTripPreservesFields() {
        val q = SmartQuery.Query(
            listIds = listOf(1L, 2L),
            tagIds = listOf(9L),
            priorityMin = 2,
            dueRange = "WEEK",
            includeCompleted = true
        )
        val parsed = SmartQuery.parse(SmartQuery.toJson(q))
        assertEquals(q, parsed)
    }

    @Test
    fun brokenJsonFallsBackToDefault() {
        val parsed = SmartQuery.parse("{not json")
        assertEquals(emptyList<Long>(), parsed.listIds)
        assertEquals("ALL", parsed.dueRange)
    }

    @Test
    fun summaryMentionsConditions() {
        val s = SmartQuery.summary(SmartQuery.Query(priorityMin = 3, dueRange = "OVERDUE"))
        assert(s.contains("高优先级"))
        assert(s.contains("已逾期"))
    }
}
