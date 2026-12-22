package com.example.core.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun htmlEscape(raw: String): String = buildString(raw.length + 16) {
    for (ch in raw) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(ch)
        }
    }
}

fun decodeBitmapSafe(absolutePath: String, sampleSize: Int = 2): Bitmap? = runCatching {
    val file = File(absolutePath)
    if (!file.exists() || !file.isFile) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()

@Composable
fun rememberDownsampledBitmap(absolutePath: String?, sampleSize: Int = 2): State<ImageBitmap?> {
    return produceState<ImageBitmap?>(initialValue = null, key1 = absolutePath, key2 = sampleSize) {
        if (absolutePath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodeBitmapSafe(absolutePath, sampleSize)?.asImageBitmap()
        }
    }
}
