package com.voicetaskassistant

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.*
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AlarmAlertActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        setContentView(R.layout.activity_alarm_alert)

        val taskContent = intent.getStringExtra("task_content") ?: "待办提醒"
        val taskId = intent.getIntExtra("task_id", -1)
        findViewById<TextView>(R.id.tvAlarmTask).text = taskContent

        findViewById<Button>(R.id.btnDismiss).setOnClickListener {
            if (taskId != -1) {
                lifecycleScope.launch {
                    App.database.taskDao().deleteById(taskId.toLong())
                }
            }
            stopAlarm()
            finish()
        }

        findViewById<Button>(R.id.btnSnooze).setOnClickListener {
            stopAlarm()
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            val snoozeTime = System.currentTimeMillis() + 5 * 60 * 1000
            val intent = Intent(this, AlarmReceiver::class.java).apply {
                putExtra("task_content", "[稍后] $taskContent")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                this, taskId + 10000, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
            } catch (_: SecurityException) {}
            finish()
        }

        startAlarm()
    }

    private fun startAlarm() {
        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        val pattern = longArrayOf(0, 500, 300, 500, 300, 1000)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }

        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmAlertActivity, alarmUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) { e.printStackTrace() }

        handler.postDelayed({ stopAlarm() }, 60000)
    }

    private fun stopAlarm() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarm()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Prevent back button dismissal
    }
}
