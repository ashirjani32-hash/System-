package com.example.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.fs.PcTaskRecord
import com.example.core.fs.StickyNoteRecord
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import com.example.vm.DesktopViewModel
import java.util.UUID

private val noteColors = listOf(
    Color(0xFFFEF08A),
    Color(0xFFBFDBFE),
    Color(0xFFBBF7D0),
    Color(0xFFFBCFE8),
    Color(0xFFDDD6FE)
)

@Composable
fun StickyNotesApp(vm: DesktopViewModel) {
    val notes = remember { mutableStateListOf<StickyNoteRecord>().apply { addAll(vm.fs.loadStickyNotes()) } }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }

    fun persist() = vm.fs.saveStickyNotes(notes.toList())

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, placeholder = { Text("Title") }, singleLine = true, modifier = Modifier.weight(0.35f))
            OutlinedTextField(value = newBody, onValueChange = { newBody = it }, placeholder = { Text("Quick note…") }, singleLine = true, modifier = Modifier.weight(0.65f))
            Button(onClick = {
                if (newBody.isNotBlank() || newTitle.isNotBlank()) {
                    notes.add(0, StickyNoteRecord(UUID.randomUUID().toString(), newTitle.ifBlank { "Note" }, newBody, colorIdx % noteColors.size))
                    colorIdx++
                    newTitle = ""
                    newBody = ""
                    persist()
                }
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add note", modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 155.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(notes, key = { it.id }) { note ->
                val bg = noteColors[note.colorIndex % noteColors.size]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, color = Color(0xFF1E293B), modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                notes.removeAll { it.id == note.id }
                                persist()
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(note.body, style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                    }
                }
            }
        }
    }
}

@Composable
fun TasksApp(vm: DesktopViewModel) {
    val glass = LocalWinGlass.current
    val tasks = remember { mutableStateListOf<PcTaskRecord>().apply { addAll(vm.fs.loadTasks()) } }
    var text by remember { mutableStateOf("") }
    fun persist() = vm.fs.saveTasks(tasks.toList())

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Add a new task…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (text.isNotBlank()) {
                    tasks.add(0, PcTaskRecord(UUID.randomUUID().toString(), text.trim(), false, "Medium"))
                    text = ""
                    persist()
                }
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add task", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tasks, key = { it.id }) { task ->
                Surface(shape = RoundedCornerShape(10.dp), color = glass.cardBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.done,
                            onCheckedChange = { checked ->
                                val idx = tasks.indexOfFirst { it.id == task.id }
                                if (idx >= 0) {
                                    tasks[idx] = task.copy(done = checked)
                                    persist()
                                }
                            }
                        )
                        Text(
                            text = task.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            tasks.removeAll { it.id == task.id }
                            persist()
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = WinDanger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
