package com.procut.core.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object SceneJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encodeScene(scene: ProjectScene): String = json.encodeToString(ProjectScene.serializer(), scene)

    fun decodeScene(text: String): ProjectScene = try {
        json.decodeFromString(ProjectScene.serializer(), text)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("Invalid scene data", e)
    }

    fun encodeEnvelope(envelope: ProjectEnvelope): String =
        json.encodeToString(ProjectEnvelope.serializer(), envelope)

    fun decodeEnvelope(text: String): ProjectEnvelope {
        val env = try {
            json.decodeFromString(ProjectEnvelope.serializer(), text)
        } catch (e: SerializationException) {
            throw IllegalArgumentException("Invalid project file", e)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid project file", e)
        }
        require(env.format == ProjectEnvelope.FORMAT) { "Unsupported project format ${env.format}" }
        return env
    }
}
