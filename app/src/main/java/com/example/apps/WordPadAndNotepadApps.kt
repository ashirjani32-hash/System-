package com.example.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

@Composable
fun WordPadApp(vm: DesktopViewModel, initialPath: String?) {
    val glass = LocalWinGlass.current
    var filePath by remember(initialPath) { mutableStateOf(initialPath ?: "Documents/Meeting_Notes.md") }
    var text by remember { mutableStateOf("") }
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var centered by remember { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(14f) }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var pathInput by remember { mutableStateOf(filePath) }

    LaunchedEffect(filePath) {
        text = runCatching { vm.fs.readText(filePath) }.getOrDefault("")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showOpenDialog = true }) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { pathInput = filePath; showSaveDialog = true }) {
                Icon(Icons.Rounded.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { isBold = !isBold }) {
                Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = if (isBold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { isItalic = !isItalic }) {
                Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = if (isItalic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { centered = !centered }) {
                Icon(
                    if (centered) Icons.Rounded.FormatAlignCenter else Icons.AutoMirrored.Rounded.FormatAlignLeft,
                    contentDescription = "Alignment"
                )
            }
            IconButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(10f) }) {
                Icon(Icons.Rounded.TextDecrease, contentDescription = "Smaller")
            }
            IconButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(28f) }) {
                Icon(Icons.Rounded.TextIncrease, contentDescription = "Larger")
            }
            Spacer(Modifier.weight(1f))
            Text(filePath.substringAfterLast('/'), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = glass.divider)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = fontSize.sp,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxSize().padding(8.dp)
        )
    }

    if (showOpenDialog) {
        val docs = remember { vm.fs.listFilesByExtensions("Documents", setOf("txt", "md", "csv")) }
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Open Document") },
            text = {
                LazyColumn(modifier = Modifier.height(160.dp)) {
                    items(docs) { doc ->
                        Text(
                            doc.relativePath,
                            modifier = Modifier.fillMaxWidth().clickable {
                                filePath = doc.relativePath
                                showOpenDialog = false
                            }.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Close") } }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Document") },
            text = { OutlinedTextField(value = pathInput, onValueChange = { pathInput = it }, label = { Text("Path") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (vm.fs.writeText(pathInput, text)) {
                        filePath = pathInput
                        vm.bumpFsVersion()
                        vm.showToast("Saved $pathInput")
                    }
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotepadApp(vm: DesktopViewModel, initialPath: String?) {
    val glass = LocalWinGlass.current
    var filePath by remember(initialPath) { mutableStateOf(initialPath ?: "Documents/Welcome.txt") }
    var text by remember { mutableStateOf("") }
    var useMono by remember { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(13f) }
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var pathInput by remember { mutableStateOf(filePath) }

    LaunchedEffect(filePath) {
        text = runCatching { vm.fs.readText(filePath) }.getOrDefault("")
        undoStack.clear()
        redoStack.clear()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showOpenDialog = true }) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = { pathInput = filePath; showSaveDialog = true },
                modifier = Modifier.testTag("notepad_save")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    if (undoStack.isNotEmpty()) {
                        redoStack.add(text)
                        text = undoStack.removeAt(undoStack.lastIndex)
                    }
                },
                enabled = undoStack.isNotEmpty()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    if (redoStack.isNotEmpty()) {
                        undoStack.add(text)
                        text = redoStack.removeAt(redoStack.lastIndex)
                    }
                },
                enabled = redoStack.isNotEmpty()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { useMono = !useMono }) {
                Icon(
                    Icons.Rounded.Code,
                    contentDescription = "Toggle monospace",
                    tint = if (useMono) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(10f) }) {
                Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(24f) }) {
                Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${text.length} chars",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
        }
        HorizontalDivider(color = glass.divider)
        OutlinedTextField(
            value = text,
            onValueChange = { next ->
                if (undoStack.size > 40) undoStack.removeAt(0)
                undoStack.add(text)
                redoStack.clear()
                text = next
            },
            textStyle = TextStyle(
                fontFamily = if (useMono) JetBrainsMonoFontFamily else InterFontFamily,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.4f).sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .testTag("notepad_editor")
        )
    }

    if (showOpenDialog) {
        val files = remember { vm.fs.listFilesByExtensions("", setOf("txt", "md", "csv", "py", "json")) }
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Open Text File") },
            text = {
                LazyColumn(modifier = Modifier.height(170.dp)) {
                    items(files) { f ->
                        Text(
                            f.relativePath,
                            modifier = Modifier.fillMaxWidth().clickable {
                                filePath = f.relativePath
                                showOpenDialog = false
                            }.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Close") } }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save As") },
            text = { OutlinedTextField(value = pathInput, onValueChange = { pathInput = it }, label = { Text("File path") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (vm.fs.writeText(pathInput, text)) {
                        filePath = pathInput
                        vm.bumpFsVersion()
                        vm.showToast("Saved $pathInput")
                    }
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}
