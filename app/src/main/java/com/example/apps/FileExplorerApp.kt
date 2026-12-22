package com.example.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.fs.formatFileSize
import com.example.core.model.VirtualFileEntry
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import com.example.vm.DesktopViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FileExplorerApp(
    vm: DesktopViewModel,
    initialPath: String?
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val scope = rememberCoroutineScope()

    var currentPath by remember(initialPath) { mutableStateOf(vm.fs.normalizeRelative(initialPath ?: "Documents")) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<VirtualFileEntry?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<VirtualFileEntry?>(null) }
    var showPropsDialog by remember { mutableStateOf<VirtualFileEntry?>(null) }
    var nameInput by remember { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { vm.fs.importFromUri(uri, currentPath.ifEmpty { "Downloads" }) }
                res.onSuccess {
                    vm.bumpFsVersion()
                    vm.showToast("Imported ${it.substringAfterLast('/')}")
                }.onFailure {
                    vm.showToast("Import failed: ${it.message}")
                }
            }
        }
    }

    val entries = remember(currentPath, state.fsVersion, search) {
        vm.fs.list(currentPath).filter {
            search.isBlank() || it.name.contains(search, ignoreCase = true)
        }
    }

    val sidebarFolders = remember {
        listOf("", "Desktop", "Documents", "Downloads", "Pictures", "Music", "Projects")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val parent = currentPath.substringBeforeLast('/', "")
                    currentPath = if (currentPath.contains('/')) parent else ""
                    selected = null
                },
                enabled = currentPath.isNotEmpty()
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up", modifier = Modifier.size(18.dp))
            }
            Text(
                text = "C:\\${currentPath.replace('/', '\\')}",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            IconButton(onClick = { nameInput = ""; showNewFolderDialog = true }, modifier = Modifier.testTag("explorer_new_folder")) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { nameInput = "note.txt"; showNewFileDialog = true }) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "New File", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.testTag("explorer_import")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Import from Android", modifier = Modifier.size(18.dp))
            }
            if (state.clipboard != null) {
                IconButton(onClick = { vm.pasteClipboard(currentPath.ifEmpty { "Documents" }) }) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        HorizontalDivider(color = glass.divider)

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Sidebar
            Column(
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxHeight()
                    .background(glass.cardBg.copy(alpha = 0.5f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                sidebarFolders.forEach { folder ->
                    val label = folder.ifEmpty { "WinPocketFS" }
                    val active = currentPath == folder
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { currentPath = folder; selected = null }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.primary else Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Right File List
            Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search folder…", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))

                if (entries.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("This folder is empty", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(entries, key = { it.relativePath }) { entry ->
                            val isSelected = selected?.relativePath == entry.relativePath
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isSelected) {
                                            if (entry.isDirectory) {
                                                currentPath = entry.relativePath
                                                selected = null
                                            } else {
                                                vm.openFileInAppropriateApp(entry.relativePath)
                                            }
                                        } else {
                                            selected = entry
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val (icon, tint) = fileIconFor(entry)
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        entry.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (entry.isDirectory) "${entry.sizeBytes} items" else formatFileSize(entry.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected item action bar
                selected?.let { sel ->
                    HorizontalDivider(color = glass.divider, modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TextButton(onClick = {
                            if (sel.isDirectory) { currentPath = sel.relativePath; selected = null }
                            else vm.openFileInAppropriateApp(sel.relativePath)
                        }) {
                            Text("Open")
                        }
                        IconButton(onClick = { vm.setClipboard(sel.relativePath, isCut = false) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { vm.setClipboard(sel.relativePath, isCut = true) }) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = "Cut", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { nameInput = sel.name; showRenameDialog = sel }) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", modifier = Modifier.size(16.dp))
                        }
                        if (sel.extension == "zip") {
                            IconButton(onClick = {
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) { vm.fs.extractZip(sel.relativePath) }
                                    res.onSuccess {
                                        vm.bumpFsVersion()
                                        vm.showToast("Extracted to /${it.substringAfterLast('/')}")
                                    }.onFailure {
                                        vm.showToast("Extract failed: ${it.message}")
                                    }
                                }
                            }) {
                                Icon(Icons.Rounded.Unarchive, contentDescription = "Extract Here", modifier = Modifier.size(16.dp))
                            }
                        } else {
                            IconButton(onClick = {
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) { vm.fs.compressToZip(sel.relativePath) }
                                    res.onSuccess {
                                        vm.bumpFsVersion()
                                        vm.showToast("Created ${it.substringAfterLast('/')}")
                                    }.onFailure {
                                        vm.showToast("ZIP failed: ${it.message}")
                                    }
                                }
                            }) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = "Compress to ZIP", modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { showPropsDialog = sel }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Properties", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = {
                            if (vm.fs.moveToRecycleBin(sel.relativePath)) {
                                selected = null
                                vm.bumpFsVersion()
                                vm.showToast("Moved ${sel.name} to Recycle Bin")
                            }
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = WinDanger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Folder name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val target = listOf(currentPath, nameInput.trim()).filter { it.isNotEmpty() }.joinToString("/")
                    if (vm.fs.createFolder(target)) vm.bumpFsVersion()
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New File") },
            text = {
                OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("File name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val target = listOf(currentPath, nameInput.trim()).filter { it.isNotEmpty() }.joinToString("/")
                    if (vm.fs.createFile(target, "")) vm.bumpFsVersion()
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }

    showRenameDialog?.let { target ->
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("New name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (vm.fs.rename(target.relativePath, nameInput)) {
                        vm.bumpFsVersion()
                        selected = null
                    }
                    showRenameDialog = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = null }) { Text("Cancel") } }
        )
    }

    showPropsDialog?.let { target ->
        val dateStr = remember(target.lastModified) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(target.lastModified))
        }
        AlertDialog(
            onDismissRequest = { showPropsDialog = null },
            title = { Text("Properties") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Name: ${target.name}", style = MaterialTheme.typography.bodySmall)
                    Text("Path: /${target.relativePath}", style = MaterialTheme.typography.bodySmall)
                    Text("Type: ${if (target.isDirectory) "Folder" else target.extension.uppercase().ifEmpty { "File" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${if (target.isDirectory) "${target.sizeBytes} item(s)" else formatFileSize(target.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Modified: $dateStr", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showPropsDialog = null }) { Text("OK") } }
        )
    }
}

private fun fileIconFor(entry: VirtualFileEntry): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> =
    when {
        entry.isDirectory -> Icons.Rounded.Folder to Color(0xFFF59E0B)
        entry.extension == "zip" -> Icons.Rounded.FolderZip to Color(0xFF94A3B8)
        entry.extension in setOf("jpg", "jpeg", "png", "webp") -> Icons.Rounded.Image to Color(0xFF14B8A6)
        entry.extension in setOf("mp3", "wav", "m4a", "ogg", "flac") -> Icons.Rounded.MusicNote to Color(0xFFEC4899)
        entry.extension in setOf("html", "htm", "py", "js", "css", "kt", "json") -> Icons.Rounded.Code to Color(0xFF6366F1)
        else -> Icons.Rounded.Description to Color(0xFF38BDF8)
    }
