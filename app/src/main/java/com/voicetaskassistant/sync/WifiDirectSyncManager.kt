package com.voicetaskassistant.sync

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import com.voicetaskassistant.data.TaskEntity
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import javax.jmdns.JmDNS
import javax.jmdns.ServiceInfo

class WifiDirectSyncManager(private val context: Context) : SyncManager {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var jmDNS: JmDNS? = null
    private var onTaskReceived: ((TaskEntity) -> Unit)? = null
    private val port = 8765
    private val serviceType = "_voicetask._tcp.local."
    private var connectedDevice: String? = null

    override fun startDiscovery() {
        scope.launch {
            startServer()
            discoverPeers()
        }
    }

    override fun stopDiscovery() {
        try {
            serverSocket?.close()
            clientSocket?.close()
            jmDNS?.unregisterAllServices()
            jmDNS?.close()
        } catch (_: Exception) {}
        scope.cancel()
    }

    private fun startServer() {
        scope.launch {
            try {
                serverSocket = ServerSocket(port)
                registerService()
                while (isActive) {
                    val socket = serverSocket?.accept()
                    socket?.let {
                        clientSocket = it
                        connectedDevice = it.inetAddress.hostName
                        handler.post { onTaskReceived?.invoke(TaskEntity(content="WiFi直连: 已连接", alarmTimeMillis=0, hour=0, minute=0)) }
                        listenForData(it)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun registerService() {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ip = Formatter.formatIpAddress(wifiManager.connectionInfo.ipAddress)
            jmDNS = JmDNS.create(InetAddress.getByName(ip))
            val info = ServiceInfo.create(serviceType, "VoiceTaskAssistant", port, "Sync service")
            jmDNS?.registerService(info)
        } catch (_: Exception) {}
    }

    private fun discoverPeers() {
        scope.launch {
            try {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val ip = Formatter.formatIpAddress(wifiManager.connectionInfo.ipAddress)
                val dns = JmDNS.create(InetAddress.getByName(ip))
                dns.addServiceListener(serviceType, object : ServiceListener {
                    override fun serviceAdded(event: ServiceEvent?) {}
                    override fun serviceRemoved(event: ServiceEvent?) {}
                    override fun serviceResolved(event: ServiceEvent?) {
                        event?.info?.inetAddresses?.firstOrNull()?.let { addr ->
                            connectToPeer(addr.hostAddress)
                        }
                    }
                })
            } catch (_: Exception) {}
        }
    }

    private fun connectToPeer(host: String) {
        scope.launch {
            try {
                val socket = Socket(host, port)
                clientSocket = socket
                listenForData(socket)
            } catch (_: Exception) {}
        }
    }

    private fun listenForData(socket: Socket) {
        scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    parseTaskJson(line)?.let { task ->
                        handler.post { onTaskReceived?.invoke(task) }
                    }
                }
            } catch (_: Exception) {}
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
                clientSocket?.getOutputStream()?.let { out ->
                    PrintWriter(out, true).println(json)
                }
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

    override fun isConnected(): Boolean = clientSocket?.isConnected == true
    override fun getConnectedDeviceName(): String? = connectedDevice
}
