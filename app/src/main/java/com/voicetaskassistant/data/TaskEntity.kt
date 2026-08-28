package com.voicetaskassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val content: String,
    val alarmTimeMillis: Long,
    val hour: Int,
    val minute: Int,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val deviceId: String = ""
)
