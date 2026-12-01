package com.procut.studio.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.procut.core.model.AspectRatio
import com.procut.storage.ProjectSummary
import com.procut.studio.ProCutApp
import com.procut.studio.R
import com.procut.studio.ui.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class HomeViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = (app as ProCutApp).repository

    /** null while loading. */
    val projects: StateFlow<List<ProjectSummary>?> =
        repo.observeProjects().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private fun msg(res: Int, vararg args: Any) {
        messageChannel.trySend(UiMessage(res, args.toList()))
    }

    private fun launchSafely(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            msg(R.string.msg_failed)
        }
    }

    fun create(name: String, aspect: AspectRatio, fps: Int, onCreated: (String) -> Unit) = launchSafely {
        onCreated(repo.create(name, aspect, fps))
    }

    fun rename(id: String, name: String) = launchSafely { repo.rename(id, name) }

    fun delete(id: String) = launchSafely { repo.delete(id) }

    fun duplicate(id: String) = launchSafely {
        repo.duplicate(id, app.getString(R.string.copy_suffix))
    }

    fun backup(p: ProjectSummary) = launchSafely {
        val file = withContext(Dispatchers.IO) {
            val dir = File(app.filesDir, "backups").apply { mkdirs() }
            val safe = p.name.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(40)
            File(dir, "$safe-${System.currentTimeMillis()}.procut.json")
        }
        try {
            file.outputStream().use { repo.exportToStream(p.id, it) }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        msg(R.string.msg_backup_saved, file.absolutePath)
    }

    fun exportProject(id: String, target: Uri) = launchSafely {
        val out = app.contentResolver.openOutputStream(target, "wt") ?: throw IllegalStateException("No stream")
        out.use { repo.exportToStream(id, it) }
        msg(R.string.msg_exported)
    }

    fun importProject(source: Uri, onImported: (String) -> Unit) = viewModelScope.launch {
        try {
            val input = app.contentResolver.openInputStream(source) ?: throw IllegalStateException("No stream")
            val id = input.use { repo.importFromStream(it) }
            msg(R.string.msg_imported)
            onImported(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            msg(R.string.msg_import_invalid)
        } catch (e: Exception) {
            msg(R.string.msg_failed)
        }
    }
}
