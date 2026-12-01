package com.procut.storage

import com.procut.core.model.AspectRatio
import com.procut.core.model.ProjectEnvelope
import com.procut.core.model.ProjectScene
import com.procut.core.model.SceneJson
import com.procut.core.model.newId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

class ProjectRepository(
    private val dao: ProjectDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeProjects(): Flow<List<ProjectSummary>> = dao.observeSummaries()

    suspend fun projectName(id: String): String? = dao.getName(id)

    suspend fun create(name: String, aspect: AspectRatio, frameRate: Int): String {
        val now = clock()
        val id = newId()
        dao.upsert(toEntity(id, name.trim().ifEmpty { "Untitled" }, now, now, ProjectScene.empty(aspect, frameRate)))
        return id
    }

    /** Returns null if the project is missing or its stored scene cannot be decoded. */
    suspend fun loadScene(id: String): ProjectScene? {
        val entity = dao.get(id) ?: return null
        return try {
            SceneJson.decodeScene(entity.sceneJson)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    suspend fun saveScene(id: String, scene: ProjectScene) {
        dao.updateScene(
            id = id,
            sceneJson = SceneJson.encodeScene(scene),
            isDraft = !scene.hasClips,
            aspectW = scene.aspect.w,
            aspectH = scene.aspect.h,
            frameRate = scene.frameRate,
            durationMs = scene.durationMs,
            now = clock(),
        )
    }

    suspend fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) dao.rename(id, clean, clock())
    }

    suspend fun delete(id: String) = dao.delete(id)

    /** Copies a project (new id, same media references). Returns the new id or null if missing. */
    suspend fun duplicate(id: String, copySuffix: String): String? {
        val src = dao.get(id) ?: return null
        val now = clock()
        val newId = newId()
        dao.upsert(src.copy(id = newId, name = src.name + copySuffix, createdAt = now, updatedAt = now))
        return newId
    }

    suspend fun exportToStream(id: String, out: OutputStream) {
        val entity = dao.get(id) ?: throw IllegalArgumentException("Project not found")
        val envelope = ProjectEnvelope(
            name = entity.name,
            createdAt = entity.createdAt,
            scene = SceneJson.decodeScene(entity.sceneJson),
        )
        val bytes = SceneJson.encodeEnvelope(envelope).toByteArray(Charsets.UTF_8)
        withContext(Dispatchers.IO) {
            out.write(bytes)
            out.flush()
        }
    }

    /** Imports a project file as a new project. Throws IllegalArgumentException for invalid files. */
    suspend fun importFromStream(input: InputStream): String {
        val text = withContext(Dispatchers.IO) { input.readBytes().toString(Charsets.UTF_8) }
        val env = SceneJson.decodeEnvelope(text)
        val now = clock()
        val id = newId()
        dao.upsert(toEntity(id, env.name.ifBlank { "Imported" }, now, now, env.scene))
        return id
    }

    private fun toEntity(id: String, name: String, createdAt: Long, updatedAt: Long, scene: ProjectScene) =
        ProjectEntity(
            id = id,
            name = name,
            createdAt = createdAt,
            updatedAt = updatedAt,
            isDraft = !scene.hasClips,
            aspectW = scene.aspect.w,
            aspectH = scene.aspect.h,
            frameRate = scene.frameRate,
            durationMs = scene.durationMs,
            sceneJson = SceneJson.encodeScene(scene),
        )
}
