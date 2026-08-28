package com.voicetaskassistant.utils

object TaskAnalyzer {
    fun analyze(command: String): String {
        val timePatterns = listOf(
            "\\d{1,2}点\\d{1,2}分", "\\d{1,2}点钟", "\\d{1,2}点",
            "下午", "上午", "早上", "晚上", "中午",
            "明天", "后天", "今天",
            "提醒我", "记得", "闹钟", "设置",
            "半小时后", "一小时后", "1小时后", "十分钟后", "10分钟后", "五分钟后", "5分钟后"
        )
        var task = command
        for (pattern in timePatterns) {
            task = task.replace(Regex(pattern), "")
        }
        task = task.replace(Regex("[，。！？,.!?]"), " ")
        return task.trim().ifEmpty { "待办事项" }
    }
}
