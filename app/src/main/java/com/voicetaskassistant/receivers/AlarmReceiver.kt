package com.voicetaskassistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.voicetaskassistant.AlarmAlertActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskContent = intent.getStringExtra("task_content") ?: "待办提醒"
        val taskId = intent.getIntExtra("task_id", -1)
        val alertIntent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("task_content", taskContent)
            putExtra("task_id", taskId)
        }
        context.startActivity(alertIntent)
    }
}
