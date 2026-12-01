package com.procut.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class MediaKind { VIDEO, IMAGE, AUDIO }

@Serializable
enum class TrackType { VIDEO, OVERLAY, IMAGE, TEXT, MUSIC, SFX, VOICEOVER, STICKER }

@Serializable
data class AspectRatio(val w: Int, val h: Int) {
    init {
        require(w > 0 && h > 0) { "Aspect ratio must be positive" }
    }

    val label: String get() = "$w:$h"

    companion object {
        val R16_9 = AspectRatio(16, 9)
        val R9_16 = AspectRatio(9, 16)
        val R1_1 = AspectRatio(1, 1)
        val R4_3 = AspectRatio(4, 3)
        val R3_4 = AspectRatio(3, 4)
        val R2_1 = AspectRatio(2, 1)
        val presets = listOf(R16_9, R9_16, R1_1, R4_3, R3_4, R2_1)
    }
}

/** A media file referenced by URI (never by a temporary file path). */
@Serializable
data class MediaRef(
    val id: String,
    val uri: String,
    val kind: MediaKind,
    val displayName: String,
    val mimeType: String? = null,
    val durationMs: Long = 0,
    val width: Int = 0,
    val height: Int = 0,
    val rotation: Int = 0,
    val sizeBytes: Long = 0,
    val hasAudio: Boolean = false,
)

@Serializable
data class Clip(
    val id: String,
    val mediaId: String? = null,
    val startMs: Long,
    val durationMs: Long,
    val sourceInMs: Long = 0,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val opacity: Float = 1f,
) {
    val endMs: Long get() = startMs + durationMs
}

@Serializable
data class Track(
    val id: String,
    val type: TrackType,
    val name: String = "",
    val locked: Boolean = false,
    val hidden: Boolean = false,
    val clips: List<Clip> = emptyList(),
)

@Serializable
data class ExportSettings(
    val heightPx: Int = 1080,
    val frameRate: Int = 30,
    val videoBitrateKbps: Int? = null,
    val codec: String = "h264",
    val audioBitrateKbps: Int = 192,
    val audioSampleRate: Int = 44100,
    val stereo: Boolean = true,
)

@Serializable
data class ProjectScene(
    val version: Int = CURRENT_VERSION,
    val aspect: AspectRatio = AspectRatio.R16_9,
    val frameRate: Int = 30,
    val mediaPool: List<MediaRef> = emptyList(),
    val tracks: List<Track> = listOf(Track(id = newId(), type = TrackType.VIDEO, name = "Main")),
    val export: ExportSettings = ExportSettings(),
) {
    val durationMs: Long get() = tracks.flatMap { it.clips }.maxOfOrNull { it.endMs } ?: 0L
    val hasClips: Boolean get() = tracks.any { it.clips.isNotEmpty() }

    companion object {
        const val CURRENT_VERSION = 1
        fun empty(aspect: AspectRatio, frameRate: Int) =
            ProjectScene(aspect = aspect, frameRate = frameRate, export = ExportSettings(frameRate = frameRate))
    }
}

/** File format used to export/import a single project. */
@Serializable
data class ProjectEnvelope(
    val format: Int = FORMAT,
    val name: String,
    val createdAt: Long,
    val scene: ProjectScene,
) {
    companion object { const val FORMAT = 1 }
}
