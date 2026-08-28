package com.voicetaskassistant

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.voicetaskassistant.data.TaskEntity
import com.voicetaskassistant.receivers.AlarmReceiver
import com.voicetaskassistant.utils.TaskAnalyzer
import com.voicetaskassistant.utils.TimeParser
import kotlinx.coroutines.launch
import java.util.*

class VoiceCommandActivity : AppCompatActivity() {

    private val VOICE_REQUEST_CODE = 100
    private lateinit var tvResult: TextView
    private var textToSpeech: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voice_command)
        tvResult = findViewById(R.id.tvVoiceResult)
        tvResult.text = "正在启动系统语音输入法..."

        initTextToSpeech()
        launchSystemVoiceInput()
    }

    private fun initTextToSpeech() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.CHINESE
            }
        }
    }

    private fun launchSystemVoiceInput() {
        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "请说出任务和时间，例如：下午3点提醒我买牛奶")
        }
        try {
            startActivityForResult(intent, VOICE_REQUEST_CODE)
        } catch (e: Exception) {
            tvResult.text = "系统语音输入法不可用，请安装语音输入法"
            speak("系统语音输入法不可用")
            finishDelayed()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            val matches = data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            val command = matches?.firstOrNull() ?: ""
            tvResult.text = "识别结果：$command"
            processCommand(command)
        } else {
            tvResult.text = "语音输入已取消"
            finishDelayed()
        }
    }

    private fun processCommand(command: String) {
        val taskInfo = TaskAnalyzer.analyze(command)
        val timeInfo = TimeParser.parse(command)

        if (timeInfo != null && taskInfo.isNotEmpty()) {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, timeInfo.hour)
                set(Calendar.MINUTE, timeInfo.minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis < System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            val task = TaskEntity(
                content = taskInfo,
                alarmTimeMillis = calendar.timeInMillis,
                hour = timeInfo.hour,
                minute = timeInfo.minute,
                deviceId = android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ANDROID_ID)
            )

            lifecycleScope.launch {
                val taskId = App.database.taskDao().insertTask(task)
                setAlarm(calendar.timeInMillis, taskInfo, taskId.toInt())
            }

            val confirmMsg = "已设置${timeInfo.hour}点${timeInfo.minute}分的提醒：$taskInfo"
            tvResult.text = confirmMsg
            speak(confirmMsg)
        } else {
            val errorMsg = if (timeInfo == null) "未能识别具体时间，请说例如「下午3点提醒我买牛奶」"
                          else "未能识别具体任务内容"
            tvResult.text = errorMsg
            speak(errorMsg)
        }
        finishDelayed()
    }

    private fun setAlarm(timeInMillis: Long, taskContent: String, requestCode: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("task_content", taskContent)
            putExtra("task_id", requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            Toast.makeText(this, "请授予精确闹钟权限", Toast.LENGTH_LONG).show()
        }
    }

    private fun speak(text: String) {
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_1")
    }

    private fun finishDelayed() {
        window.decorView.postDelayed({ finish() }, 3500)
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech?.shutdown()
    }
}
