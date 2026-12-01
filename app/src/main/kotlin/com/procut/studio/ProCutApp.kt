package com.procut.studio

import android.app.Application
import androidx.room.Room
import com.procut.storage.ProCutDatabase
import com.procut.storage.ProjectRepository

class ProCutApp : Application() {
    private val database: ProCutDatabase by lazy {
        Room.databaseBuilder(this, ProCutDatabase::class.java, "procut.db").build()
    }
    val repository: ProjectRepository by lazy { ProjectRepository(database.projectDao()) }
}
