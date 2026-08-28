package com.voicetaskassistant

import android.app.Application
import androidx.room.Room
import com.voicetaskassistant.data.TaskDatabase

class App : Application() {
    companion object {
        lateinit var database: TaskDatabase
            private set
    }

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            TaskDatabase::class.java,
            "voice_task_db"
        ).build()
    }
}
