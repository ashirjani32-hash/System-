package com.example.apps

import android.media.MediaPlayer
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.fs.formatFileSize
import com.example.core.ui.rememberDownsampledBitmap
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

@Composable
fun MediaPlayerApp(vm: DesktopViewModel, initialPath: String?) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val tracks = remember(state.fsVersion) { vm.fs.listAudioMedia() }
    var activePath by remember(initialPath) { mutableStateOf(initialPath ?: tracks.firstOrNull()?.relativePath) }
    var isPlaying by remember { mutableStateOf(false) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                playerRef?.stop()
                playerRef?.release()
            }
            playerRef = null
        }
    }

    fun playPath(relPath: String) {
        runCatching {
            playerRef?.stop()
            playerRef?.release()
            val mp = MediaPlayer().apply {
                setDataSource(vm.fs.getAbsolutePath(relPath))
                prepare()
                setOnCompletionListener { isPlaying = false }
                start()
            }
            playerRef = mp
            activePath = relPath
            isPlaying = true
        }.onFailure {
            vm.showToast("Could not play audio: ${it.message}")
            isPlaying = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = glass.cardBg, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFEC4899), modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activePath?.substringAfterLast('/') ?: "No media selected",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isPlaying) "Playing" else "Ready • Import audio in File Explorer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val mp = playerRef
                    if (isPlaying && mp != null) {
                        runCatching { mp.pause() }
                        isPlaying = false
                    } else if (mp != null) {
                        runCatching { mp.start(); isPlaying = true }
                    } else if (activePath != null) {
                        playPath(activePath!!)
                    }
                }) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause")
                }
                IconButton(onClick = {
                    runCatching { playerRef?.stop(); playerRef?.release() }
                    playerRef = null
                    isPlaying = false
                }) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No audio files in Music/ or Downloads/. Use File Explorer → Import to add MP3/WAV/M4A.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tracks, key = { it.relativePath }) { track ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { playPath(track.relativePath) },
                        color = if (activePath == track.relativePath) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else glass.cardBg
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(track.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(formatFileSize(track.sizeBytes), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotosApp(vm: DesktopViewModel, initialPath: String?) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val pictures = remember(state.fsVersion) { vm.fs.listPictures() }
    var viewingPath by remember(initialPath) { mutableStateOf(initialPath) }

    if (viewingPath != null) {
        val abs = remember(viewingPath) { runCatching { vm.fs.getAbsolutePath(viewingPath!!) }.getOrNull() }
        val fullBmp by rememberDownsampledBitmap(abs, sampleSize = 2)
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(glass.cardBg).padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewingPath = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back to gallery")
                }
                Text(viewingPath!!.substringAfterLast('/'), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Button(onClick = { vm.setWallpaperFromPicture(viewingPath!!) }) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Set Wallpaper")
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                fullBmp?.let {
                    Image(bitmap = it, contentDescription = viewingPath, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 130.dp),
            contentPadding = PaddingValues(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(pictures, key = { it.relativePath }) { pic ->
                val abs = remember(pic.relativePath) { runCatching { vm.fs.getAbsolutePath(pic.relativePath) }.getOrNull() }
                val thumb by rememberDownsampledBitmap(abs, sampleSize = 4)
                Surface(
                    modifier = Modifier
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewingPath = pic.relativePath },
                    shape = RoundedCornerShape(10.dp),
                    color = glass.cardBg
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        thumb?.let {
                            Image(bitmap = it, contentDescription = pic.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        ) {
                            Text(
                                text = pic.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SnippingToolApp(vm: DesktopViewModel, rootView: View) {
    var lastSaved by remember { mutableStateOf<String?>(null) }
    val abs = remember(lastSaved) { lastSaved?.let { runCatching { vm.fs.getAbsolutePath(it) }.getOrNull() } }
    val preview by rememberDownsampledBitmap(abs, sampleSize = 2)

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Snipping Tool", style = MaterialTheme.typography.titleLarge)
        Text("Captures the full desktop screen directly to Pictures/ as PNG.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
            onClick = {
                vm.captureDesktopScreenshot(rootView) { res ->
                    res.onSuccess { lastSaved = it }
                }
            },
            modifier = Modifier.testTag("snip_capture_button")
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Capture Desktop PNG")
        }
        if (preview != null) {
            Image(
                bitmap = preview!!,
                contentDescription = "Captured screenshot preview",
                modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit
            )
            Text("Saved: $lastSaved", style = MaterialTheme.typography.labelSmall)
        }
    }
}
