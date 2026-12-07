package com.checkly.util

object Links {
    private val pattern = Regex("\\[\\[([^\\]]+)]]")

    fun targets(text: String): Set<String> = pattern.findAll(text)
        .map { it.groupValues[1].trim() }
        .filter { it.isNotBlank() }
        .toSet()
}
