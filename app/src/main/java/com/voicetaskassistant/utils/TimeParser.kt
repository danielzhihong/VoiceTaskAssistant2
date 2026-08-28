package com.voicetaskassistant.utils

import java.util.Calendar

data class TimeInfo(val hour: Int, val minute: Int)

object TimeParser {
    fun parse(command: String): TimeInfo? {
        val lower = command.lowercase()
        val cal = Calendar.getInstance()

        // Pattern: X点Y分 / X点
        val regex1 = Regex("(\\d{1,2})点(\\d{1,2})?分?")
        val match1 = regex1.find(lower)
        if (match1 != null) {
            var hour = match1.groupValues[1].toIntOrNull() ?: return null
            val minute = match1.groupValues[2].toIntOrNull() ?: 0
            if (lower.contains("下午") || lower.contains("晚上")) {
                if (hour < 12) hour += 12
            }
            if (lower.contains("上午") || lower.contains("早上")) {
                if (hour == 12) hour = 0
            }
            return TimeInfo(hour, minute)
        }

        // Relative time
        if (lower.contains("半小时后")) {
            cal.add(Calendar.MINUTE, 30)
            return TimeInfo(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        }
        if (lower.contains("一小时后") || lower.contains("1小时后")) {
            cal.add(Calendar.HOUR, 1)
            return TimeInfo(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        }
        if (lower.contains("十分钟后") || lower.contains("10分钟后")) {
            cal.add(Calendar.MINUTE, 10)
            return TimeInfo(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        }
        if (lower.contains("五分钟后") || lower.contains("5分钟后")) {
            cal.add(Calendar.MINUTE, 5)
            return TimeInfo(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        }

        return null
    }
}
