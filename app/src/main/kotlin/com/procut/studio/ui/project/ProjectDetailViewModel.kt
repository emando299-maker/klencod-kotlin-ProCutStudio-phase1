package com.procut.studio.ui.project

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.procut.core.model.ProjectScene
import com.procut.studio.ProCutApp
import com.procut.studio.R
import com.procut.studio.media.MediaImporter
import com.procut.studio.ui.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface DetailState {
    data object Loading : DetailState
    data object Failed : DetailState
    data class Ready(val name: String, val scene: ProjectScene) : DetailState
}

class ProjectDetailViewModel(app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {
    private val projectId: String = checkNotNull(handle["id"])
    private val repo = (app as ProCutApp).repository
    private val importer = MediaImporter(app)

    private val _state = MutableStateFlow<DetailState>(DetailState.Loading)
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val name = repo.projectName(projectId)
            val scene = repo.loadScene(projectId)
            _state.value = if (name != null && scene != null) DetailState.Ready(name, scene) else DetailState.Failed
        }
    }

    fun importMedia(uris: List<Uri>) {
        val current = _state.value as? DetailState.Ready ?: return
        viewModelScope.launch {
            try {
                val known = current.scene.mediaPool.map { it.uri }.toSet()
                val fresh = uris.filter { it.toString() !in known }
                val duplicates = uris.size - fresh.size
                val result = importer.import(fresh)
                val latest = (_state.value as? DetailState.Ready) ?: return@launch
                val scene = latest.scene.copy(mediaPool = latest.scene.mediaPool + result.imported)
                repo.saveScene(projectId, scene)
                _state.value = latest.copy(scene = scene)
                messageChannel.trySend(UiMessage(R.string.msg_import_result, listOf(result.imported.size, result.failedCount)))
                if (duplicates > 0) messageChannel.trySend(UiMessage(R.string.msg_import_duplicates, listOf(duplicates)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messageChannel.trySend(UiMessage(R.string.msg_failed))
            }
        }
    }

    fun removeMedia(mediaId: String) {
        val current = _state.value as? DetailState.Ready ?: return
        viewModelScope.launch {
            try {
                val scene = current.scene.copy(
                    mediaPool = current.scene.mediaPool.filterNot { it.id == mediaId },
                    tracks = current.scene.tracks.map { t -> t.copy(clips = t.clips.filterNot { it.mediaId == mediaId }) },
                )
                repo.saveScene(projectId, scene)
                _state.value = current.copy(scene = scene)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messageChannel.trySend(UiMessage(R.string.msg_failed))
            }
        }
    }
}
