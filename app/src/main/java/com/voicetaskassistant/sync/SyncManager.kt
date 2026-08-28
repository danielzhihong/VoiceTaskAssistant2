package com.voicetaskassistant.sync

import com.voicetaskassistant.data.TaskEntity

interface SyncManager {
    fun startDiscovery()
    fun stopDiscovery()
    fun sendTask(task: TaskEntity)
    fun setOnTaskReceived(listener: (TaskEntity) -> Unit)
    fun isConnected(): Boolean
    fun getConnectedDeviceName(): String?
}
