package com.procut.storage

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDraft: Boolean,
    val aspectW: Int,
    val aspectH: Int,
    val frameRate: Int,
    val durationMs: Long,
    val sceneJson: String,
)

/** Lightweight projection so the project list never loads scene JSON. */
data class ProjectSummary(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDraft: Boolean,
    val aspectW: Int,
    val aspectH: Int,
    val frameRate: Int,
    val durationMs: Long,
)

@Dao
interface ProjectDao {
    @Query("SELECT id, name, createdAt, updatedAt, isDraft, aspectW, aspectH, frameRate, durationMs FROM projects ORDER BY updatedAt DESC")
    fun observeSummaries(): Flow<List<ProjectSummary>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun get(id: String): ProjectEntity?

    @Query("SELECT name FROM projects WHERE id = :id")
    suspend fun getName(id: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("UPDATE projects SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long)

    @Query(
        "UPDATE projects SET sceneJson = :sceneJson, isDraft = :isDraft, aspectW = :aspectW, aspectH = :aspectH, " +
            "frameRate = :frameRate, durationMs = :durationMs, updatedAt = :now WHERE id = :id"
    )
    suspend fun updateScene(
        id: String, sceneJson: String, isDraft: Boolean, aspectW: Int, aspectH: Int,
        frameRate: Int, durationMs: Long, now: Long,
    )

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: String)
}

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class ProCutDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
