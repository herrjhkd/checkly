package com.checkly.util

object Outline {
    fun addBlock(text: String, cursor: Int): Pair<String, Int> {
        val at = cursor.coerceIn(0, text.length)
        val end = text.indexOf('\n', at).let { if (it < 0) text.length else it }
        val result = text.substring(0, end) + "\n- " + text.substring(end)
        return result to (end + 3)
    }

    fun adjustCurrentLine(text: String, cursor: Int, increase: Boolean): Pair<String, Int> {
        val at = cursor.coerceIn(0, text.length)
        val start = text.lastIndexOf('\n', at - 1).let { if (it < 0) 0 else it + 1 }
        val prefix = text.substring(start, at.coerceAtLeast(start))
        val spaces = prefix.takeWhile { it == ' ' }.length
        val amount = if (increase) 2 else -2
        val nextSpaces = (spaces + amount).coerceAtLeast(0)
        val bodyStart = start + spaces
        val result = text.substring(0, start) + " ".repeat(nextSpaces) + text.substring(bodyStart)
        return result to (at + nextSpaces - spaces)
    }
}
