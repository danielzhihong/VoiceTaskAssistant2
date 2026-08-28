package com.voicetaskassistant

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.voicetaskassistant.data.TaskEntity
import com.voicetaskassistant.sync.BluetoothSyncManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var syncManager: BluetoothSyncManager
    private val PERMISSIONS = mutableListOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.VIBRATE
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        syncManager = BluetoothSyncManager(this)
        syncManager.setOnTaskReceived { task ->
            lifecycleScope.launch {
                App.database.taskDao().insertTask(task)
                Toast.makeText(this@MainActivity, "同步收到任务: ${task.content}", Toast.LENGTH_SHORT).show()
            }
        }
        syncManager.startDiscovery()

        findViewById<TextView>(R.id.tvStatus).text = "语音智能助手已就绪（离线模式）"

        findViewById<Button>(R.id.btnStartVoice).setOnClickListener {
            startVoiceCommand()
        }

        findViewById<Button>(R.id.btnTaskList).setOnClickListener {
            startActivity(Intent(this, TaskListActivity::class.java))
        }

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            openAccessibilitySettings()
        }

        findViewById<Button>(R.id.btnAlarmPermission).setOnClickListener {
            requestExactAlarmPermission()
        }

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            requestOverlayPermission()
        }

        checkPermissions()
    }

    private fun checkPermissions() {
        val missing = PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1001)
        }
    }

    private fun startVoiceCommand() {
        val intent = Intent(this, VoiceCommandActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
        Toast.makeText(this, "请开启「语音智能助手」无障碍服务以使用快捷键", Toast.LENGTH_LONG).show()
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            } else {
                Toast.makeText(this, "精确闹钟权限已获取", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        syncManager.stopDiscovery()
    }
}
