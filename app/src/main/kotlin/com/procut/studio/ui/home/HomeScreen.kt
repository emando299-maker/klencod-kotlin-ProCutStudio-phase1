package com.procut.studio.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.procut.core.model.AspectRatio
import com.procut.storage.ProjectSummary
import com.procut.studio.R
import com.procut.studio.ui.formatDate
import com.procut.studio.ui.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Template(@StringRes val name: Int, val aspect: AspectRatio, val fps: Int)

private val templates = listOf(
    Template(R.string.tpl_vertical, AspectRatio.R9_16, 30),
    Template(R.string.tpl_landscape, AspectRatio.R16_9, 30),
    Template(R.string.tpl_square, AspectRatio.R1_1, 30),
    Template(R.string.tpl_classic, AspectRatio.R4_3, 25),
    Template(R.string.tpl_portrait, AspectRatio.R3_4, 30),
    Template(R.string.tpl_cinema, AspectRatio.R2_1, 24),
)

private val frameRates = listOf(24, 25, 30, 50, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenProject: (String) -> Unit,
    onSettings: () -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val projects by vm.projects.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectSummary?>(null) }
    var pendingExportId by rememberSaveable { mutableStateOf<String?>(null) }
    var draftsOnly by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.messages.collect { m -> snack.showSnackbar(context.getString(m.res, *m.args.toTypedArray())) }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importProject(uri, onOpenProject)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val id = pendingExportId
        if (uri != null && id != null) vm.exportProject(id, uri)
        pendingExportId = null
    }

    val list = projects.orEmpty()
    val shown = if (draftsOnly) list.filter { it.isDraft } else list

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { showNew = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.new_project))
                    }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) {
                        Text(stringResource(R.string.import_project))
                    }
                }
            }
            item { SectionTitle(R.string.templates) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(templates) { t ->
                        Card(
                            onClick = {
                                vm.create(defaultName(context), t.aspect, t.fps, onOpenProject)
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(stringResource(t.name), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${t.aspect.label} · ${t.fps} fps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            if (list.isNotEmpty()) {
                item { SectionTitle(R.string.recent) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(list.take(5), key = { it.id }) { p ->
                            Card(
                                onClick = { onOpenProject(p.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        "${p.aspectW}:${p.aspectH} · ${formatDuration(p.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle(R.string.projects) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !draftsOnly, onClick = { draftsOnly = false }, label = { Text(stringResource(R.string.filter_all)) })
                    FilterChip(selected = draftsOnly, onClick = { draftsOnly = true }, label = { Text(stringResource(R.string.filter_drafts)) })
                }
            }
            if (projects != null && shown.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.no_projects),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(shown, key = { it.id }) { p ->
                ProjectRow(
                    p = p,
                    onOpen = { onOpenProject(p.id) },
                    onRename = { renameTarget = p },
                    onDuplicate = { vm.duplicate(p.id) },
                    onBackup = { vm.backup(p) },
                    onExport = {
                        pendingExportId = p.id
                        exportLauncher.launch("${p.name}.procut.json")
                    },
                    onDelete = { deleteTarget = p },
                )
            }
        }
    }

    if (showNew) {
        NewProjectDialog(
            defaultName = defaultName(context),
            onDismiss = { showNew = false },
            onCreate = { name, aspect, fps ->
                showNew = false
                vm.create(name, aspect, fps, onOpenProject)
            },
        )
    }
    renameTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename_title)) },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = { vm.rename(target.id, text); renameTarget = null }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message, target.name)) },
            confirmButton = {
                TextButton(onClick = { vm.delete(target.id); deleteTarget = null }) {
                    Text(stringResource(R.string.menu_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun defaultName(context: android.content.Context): String =
    context.getString(
        R.string.default_project_name,
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date()),
    )

@Composable
private fun SectionTitle(@StringRes res: Int) {
    Text(stringResource(res), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ProjectRow(
    p: ProjectSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onBackup: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    "${p.aspectW}:${p.aspectH} · ${p.frameRate} fps · ${formatDuration(p.durationMs)} · ${formatDate(p.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_rename)) }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_duplicate)) }, onClick = { menu = false; onDuplicate() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_backup)) }, onClick = { menu = false; onBackup() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_export)) }, onClick = { menu = false; onExport() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewProjectDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onCreate: (String, AspectRatio, Int) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var aspectIdx by rememberSaveable { mutableIntStateOf(0) }
    var fps by rememberSaveable { mutableIntStateOf(30) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    placeholder = { Text(defaultName) },
                    singleLine = true,
                )
                Text(stringResource(R.string.aspect_ratio), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatio.presets.forEachIndexed { i, a ->
                        FilterChip(selected = aspectIdx == i, onClick = { aspectIdx = i }, label = { Text(a.label) })
                    }
                }
                Text(stringResource(R.string.frame_rate), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    frameRates.forEach { f ->
                        FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("$f") })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.ifBlank { defaultName }, AspectRatio.presets[aspectIdx], fps) }) {
                Text(stringResource(R.string.create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
