package com.checkly.util

object Markdown {
    data class ImportedTask(val title: String, val completed: Boolean, val depth: Int)

    fun parseTasks(text: String): List<ImportedTask> = text.lineSequence().mapNotNull { raw ->
        val line = raw.trimStart()
        val match = Regex("^[-*]\\s+\\[([ xX])\\]\\s+(.+)$").find(line) ?: return@mapNotNull null
        val title = match.groupValues[2].trim()
        if (title.isBlank()) return@mapNotNull null
        ImportedTask(title, match.groupValues[1].lowercase() == "x", raw.length - line.length)
    }.toList()
}
