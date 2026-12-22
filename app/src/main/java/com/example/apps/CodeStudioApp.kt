package com.example.apps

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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ui.SafeWebView
import com.example.core.ui.htmlEscape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

@Composable
fun CodeStudioApp(
    vm: DesktopViewModel,
    initialPath: String? = null
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current

    val projectFiles = remember(state.fsVersion) { vm.fs.listProjectsTree() }
    var currentFile by remember(initialPath) { mutableStateOf(initialPath ?: "Projects/dashboard.html") }
    var code by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(true) }
    var previewNonce by remember { mutableIntStateOf(0) }
    var showNewDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("app.html") }

    LaunchedEffect(currentFile) {
        code = runCatching { vm.fs.readText(currentFile) }.getOrDefault("")
    }

    val isHtml = currentFile.endsWith(".html", ignoreCase = true) || currentFile.endsWith(".htm", ignoreCase = true)
    val previewHtml = remember(code, isHtml, previewNonce) {
        if (isHtml) code
        else {
            val safeCode = htmlEscape(code)
            val safeTitle = htmlEscape(currentFile)
            """
                <!DOCTYPE html><html><head><meta charset="UTF-8"><style>
                body{margin:0;background:#0d1117;color:#c9d1d9;font-family:monospace;padding:14px;font-size:12px;}
                .hdr{color:#58a6ff;margin-bottom:8px;font-weight:bold;}
                pre{white-space:pre-wrap;word-break:break-word;margin:0;line-height:1.5;}
                </style></head><body><div class="hdr">Preview: $safeTitle</div><pre>$safeCode</pre></body></html>
            """.trimIndent()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = currentFile,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showNewDialog = true }) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "New File", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    if (vm.fs.writeText(currentFile, code)) {
                        vm.bumpFsVersion()
                        vm.showToast("Saved $currentFile")
                    }
                },
                modifier = Modifier.testTag("code_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { previewNonce++ }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run preview", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showPreview = !showPreview }) {
                Icon(
                    Icons.Rounded.Visibility,
                    contentDescription = "Toggle preview",
                    tint = if (showPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = glass.divider)

        Row(modifier = Modifier.fillMaxSize()) {
            // Projects sidebar
            LazyColumn(
                modifier = Modifier
                    .width(128.dp)
                    .fillMaxHeight()
                    .background(glass.cardBg.copy(alpha = 0.5f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(projectFiles, key = { it.relativePath }) { file ->
                    val active = currentFile == file.relativePath
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { currentFile = file.relativePath }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }

            // Editor pane
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("code_editor_input")
            )

            // Live split preview pane
            if (showPreview) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 2.dp)
                ) {
                    SafeWebView(
                        htmlContent = previewHtml,
                        reloadNonce = previewNonce,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("New Project File") },
            text = {
                OutlinedTextField(value = newFileName, onValueChange = { newFileName = it }, label = { Text("File name") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val path = "Projects/${newFileName.trim().replace('/', '_')}"
                    if (vm.fs.createFile(path, if (path.endsWith(".html")) "<h1>Hello WinPocket</h1>" else "")) {
                        vm.bumpFsVersion()
                        currentFile = path
                    }
                    showNewDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewDialog = false }) { Text("Cancel") } }
        )
    }
}
