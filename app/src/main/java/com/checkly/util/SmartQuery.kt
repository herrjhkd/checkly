package com.checkly.util

import org.json.JSONArray
import org.json.JSONObject

object SmartQuery {

    data class Query(
        val listIds: List<Long> = emptyList(),
        val tagIds: List<Long> = emptyList(),
        val priorityMin: Int = 0,
        val dueRange: String = "ALL",
        val includeCompleted: Boolean = false
    )

    fun parse(json: String): Query = runCatching {
        val o = JSONObject(json)
        Query(
            listIds = o.optJSONArray("listIds")?.let { arr ->
                (0 until arr.length()).map { arr.getLong(it) }
            } ?: emptyList(),
            tagIds = o.optJSONArray("tagIds")?.let { arr ->
                (0 until arr.length()).map { arr.getLong(it) }
            } ?: emptyList(),
            priorityMin = o.optInt("priorityMin", 0),
            dueRange = o.optString("dueRange", "ALL"),
            includeCompleted = o.optBoolean("includeCompleted", false)
        )
    }.getOrDefault(Query())

    fun toJson(q: Query): String = JSONObject().apply {
        put("listIds", JSONArray(q.listIds))
        put("tagIds", JSONArray(q.tagIds))
        put("priorityMin", q.priorityMin)
        put("dueRange", q.dueRange)
        put("includeCompleted", q.includeCompleted)
    }.toString()

    fun summary(q: Query): String {
        val parts = mutableListOf<String>()
        if (q.listIds.isNotEmpty()) parts.add("指定清单")
        if (q.tagIds.isNotEmpty()) parts.add("指定标签")
        when (q.priorityMin) {
            2 -> parts.add("中及以上")
            3 -> parts.add("仅高优先级")
        }
        when (q.dueRange) {
            "TODAY" -> parts.add("今天")
            "WEEK" -> parts.add("本周")
            "OVERDUE" -> parts.add("已逾期")
        }
        if (q.includeCompleted) parts.add("含已完成")
        return if (parts.isEmpty()) "全部任务" else parts.joinToString(" · ")
    }
}
