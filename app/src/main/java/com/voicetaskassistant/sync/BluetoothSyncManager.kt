package com.voicetaskassistant.sync

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.voicetaskassistant.data.TaskEntity
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.util.*

@SuppressLint("MissingPermission")
class BluetoothSyncManager(private val context: Context) : SyncManager {

    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var connectedSocket: BluetoothSocket? = null
    private var serverSocket: BluetoothServerSocket? = null
    private var onTaskReceived: ((TaskEntity) -> Unit)? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())
    private val sppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var connectedDevice: String? = null

    override fun startDiscovery() {
        if (bluetoothAdapter == null) return
        if (!bluetoothAdapter.isEnabled) {
            bluetoothAdapter.enable()
        }
        startServer()
    }

    override fun stopDiscovery() {
        try {
            connectedSocket?.close()
            serverSocket?.close()
        } catch (_: Exception) {}
        scope.cancel()
    }

    @SuppressLint("MissingPermission")
    private fun startServer() {
        scope.launch {
            try {
                serverSocket = bluetoothAdapter?.listenUsingInsecureRfcommWithServiceRecord("VTS", sppUuid)
                while (isActive) {
                    val socket = serverSocket?.accept()
                    socket?.let {
                        connectedSocket = it
                        connectedDevice = it.remoteDevice.name
                        handler.post { onTaskReceived?.invoke(TaskEntity(content="已连接到 ${it.remoteDevice.name}", alarmTimeMillis=0, hour=0, minute=0)) }
                        listenForData(it.inputStream)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDevice) {
        scope.launch {
            try {
                val socket = device.createInsecureRfcommSocketToServiceRecord(sppUuid)
                socket.connect()
                connectedSocket = socket
                connectedDevice = device.name
                listenForData(socket.inputStream)
            } catch (_: Exception) {}
        }
    }

    private fun listenForData(inputStream: InputStream) {
        scope.launch {
            val buffer = ByteArray(1024)
            while (isActive) {
                try {
                    val bytes = inputStream.read(buffer)
                    if (bytes > 0) {
                        val json = String(buffer, 0, bytes)
                        parseTaskJson(json)?.let { task ->
                            handler.post { onTaskReceived?.invoke(task) }
                        }
                    }
                } catch (_: Exception) { break }
            }
        }
    }

    override fun sendTask(task: TaskEntity) {
        scope.launch {
            try {
                val json = JSONObject().apply {
                    put("content", task.content)
                    put("alarmTimeMillis", task.alarmTimeMillis)
                    put("hour", task.hour)
                    put("minute", task.minute)
                    put("deviceId", task.deviceId)
                }.toString()
                connectedSocket?.outputStream?.write(json.toByteArray())
            } catch (_: Exception) {}
        }
    }

    private fun parseTaskJson(json: String): TaskEntity? {
        return try {
            val obj = JSONObject(json)
            TaskEntity(
                content = obj.getString("content"),
                alarmTimeMillis = obj.getLong("alarmTimeMillis"),
                hour = obj.getInt("hour"),
                minute = obj.getInt("minute"),
                deviceId = obj.optString("deviceId", ""),
                synced = true
            )
        } catch (_: Exception) { null }
    }

    override fun setOnTaskReceived(listener: (TaskEntity) -> Unit) {
        onTaskReceived = listener
    }

    override fun isConnected(): Boolean = connectedSocket?.isConnected == true
    override fun getConnectedDeviceName(): String? = connectedDevice
}
