package com.procut.studio.ui.project

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.procut.core.model.MediaKind
import com.procut.core.model.MediaRef
import com.procut.studio.R
import com.procut.studio.ui.formatDuration
import com.procut.studio.ui.formatSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(onBack: () -> Unit, vm: ProjectDetailViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.messages.collect { m -> snack.showSnackbar(context.getString(m.res, *m.args.toTypedArray())) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importMedia(uris)
    }

    val title = (state as? DetailState.Ready)?.name ?: ""
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { padding ->
        when (val s = state) {
            DetailState.Loading -> Column(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
            }
            DetailState.Failed -> Text(stringResource(R.string.detail_load_failed), Modifier.padding(padding).padding(16.dp))
            is DetailState.Ready -> LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        "${s.scene.aspect.label} · ${s.scene.frameRate} fps",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Text(stringResource(R.string.detail_status), color = MaterialTheme.colorScheme.secondary)
                }
                item {
                    Button(onClick = { picker.launch(arrayOf("video/*", "image/*", "audio/*")) }) {
                        Text(stringResource(R.string.detail_import_media))
                    }
                }
                item { Text(stringResource(R.string.detail_media_pool), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                if (s.scene.mediaPool.isEmpty()) {
                    item { Text(stringResource(R.string.detail_empty_media), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(s.scene.mediaPool, key = { it.id }) { m ->
                    MediaRow(m, onRemove = { vm.removeMedia(m.id) })
                }
            }
        }
    }
}

@Composable
private fun MediaRow(m: MediaRef, onRemove: () -> Unit) {
    val context = LocalContext.current
    val kind = when (m.kind) {
        MediaKind.VIDEO -> stringResource(R.string.kind_video)
        MediaKind.IMAGE -> stringResource(R.string.kind_image)
        MediaKind.AUDIO -> stringResource(R.string.kind_audio)
    }
    val parts = buildList {
        add(kind)
        if (m.kind != MediaKind.IMAGE) add(formatDuration(m.durationMs))
        if (m.width > 0) add("${m.width}×${m.height}")
        if (m.sizeBytes > 0) add(formatSize(context, m.sizeBytes))
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove))
            }
        }
    }
}
