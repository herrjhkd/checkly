package com.checkly.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LinksTest {
    @Test
    fun extractsUniqueWikiLinks() {
        assertEquals(setOf("项目 A", "任务 B"), Links.targets("[[项目 A]] 和 [[任务 B]]，再次 [[项目 A]]"))
    }
}
