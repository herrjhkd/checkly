package com.checkly.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {
    @Test
    fun parsesCheckboxTasks() {
        val result = Markdown.parseTasks("# 今天\n- [ ] 写计划\n  - [x] 回复邮件\n- [x] 已完成")
        assertEquals(3, result.size)
        assertEquals("写计划", result[0].title)
        assertTrue(result[1].completed)
        assertTrue(result[2].completed)
    }
}
