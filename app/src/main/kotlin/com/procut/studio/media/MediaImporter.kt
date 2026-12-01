package com.procut.studio.media

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.procut.core.model.MediaKind
import com.procut.core.model.MediaRef
import com.procut.core.model.newId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Reads real metadata from user-selected URIs and keeps read access across restarts. */
class MediaImporter(private val context: Context) {

    data class Result(val imported: List<MediaRef>, val failedCount: Int)

    suspend fun import(uris: List<Uri>): Result = withContext(Dispatchers.IO) {
        val ok = ArrayList<MediaRef>()
        var failed = 0
        for (uri in uris) {
            try {
                ok += read(uri)
            } catch (e: Exception) {
                failed++
            }
        }
        Result(ok, failed)
    }

    private fun read(uri: Uri): MediaRef {
        val resolver = context.contentResolver
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Provider offers no persistable grant; access may last only for this session.
        } catch (_: IllegalArgumentException) {
        }

        val mime = resolver.getType(uri)
        val kind = when {
            mime?.startsWith("video/") == true -> MediaKind.VIDEO
            mime?.startsWith("image/") == true -> MediaKind.IMAGE
            mime?.startsWith("audio/") == true -> MediaKind.AUDIO
            else -> throw IOException("Unsupported type: $mime")
        }

        var name = uri.lastPathSegment ?: "media"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                val si = c.getColumnIndex(OpenableColumns.SIZE)
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
            }
        }

        return when (kind) {
            MediaKind.IMAGE -> {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: throw IOException("Cannot open image")
                if (opts.outWidth <= 0 || opts.outHeight <= 0) throw IOException("Corrupt image")
                MediaRef(newId(), uri.toString(), kind, name, mime, DEFAULT_IMAGE_DURATION_MS, opts.outWidth, opts.outHeight, 0, size, false)
            }
            MediaKind.VIDEO, MediaKind.AUDIO -> {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(context, uri)
                    val duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                        ?: throw IOException("No duration")
                    if (duration <= 0) throw IOException("Empty media")
                    if (kind == MediaKind.VIDEO) {
                        val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        if (w <= 0 || h <= 0) throw IOException("No video track")
                        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                        val hasAudio = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                        MediaRef(newId(), uri.toString(), kind, name, mime, duration, w, h, rot, size, hasAudio)
                    } else {
                        MediaRef(newId(), uri.toString(), kind, name, mime, duration, 0, 0, 0, size, true)
                    }
                } finally {
                    r.release()
                }
            }
        }
    }

    companion object {
        const val DEFAULT_IMAGE_DURATION_MS = 5000L
    }
}
