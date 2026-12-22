package com.example.core.fs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.core.model.InstalledSoftware
import com.example.core.model.VirtualFileEntry
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class StickyNoteRecord(
    val id: String,
    val title: String,
    val body: String,
    val colorIndex: Int
)

data class PcTaskRecord(
    val id: String,
    val text: String,
    val done: Boolean,
    val priority: String
)

class WinPocketFS(private val context: Context) {
    val rootDir: File = File(context.filesDir, "WinPocketFS").apply { mkdirs() }

    val defaultFolders = listOf(
        "Desktop",
        "Documents",
        "Downloads",
        "Pictures",
        "Music",
        "Projects",
        ".RecycleBin"
    )

    private val recycleManifestFile: File get() = File(rootDir, ".recycle_manifest.tsv")
    private val installedSoftwareFile: File get() = File(rootDir, ".installed_software.tsv")
    private val stickyNotesFile: File get() = File(rootDir, ".sticky_notes.tsv")
    private val pcTasksFile: File get() = File(rootDir, ".pc_tasks.tsv")

    init {
        ensureSeeded()
    }

    private fun ensureSeeded() {
        defaultFolders.forEach { File(rootDir, it).mkdirs() }

        val welcome = File(rootDir, "Documents/Welcome.txt")
        if (!welcome.exists()) {
            welcome.writeText(
                """
                Welcome to WinPocket PC!
                ========================
                Your smooth, lightweight landscape desktop PC environment for Android.

                Tips:
                - Drag window title bars to move; drag the bottom-right corner to resize.
                - Double-tap a title bar to maximize or restore.
                - Use Snap Left / Snap Right buttons for instant split-screen multitasking.
                - Open Software Center to install lightweight PC web tools & offline HTML apps.
                - Open Terminal (cmd) to run real file commands and inspect live telemetry.
                """.trimIndent()
            )
        }

        val meeting = File(rootDir, "Documents/Meeting_Notes.md")
        if (!meeting.exists()) {
            meeting.writeText(
                """
                # Product Sync — 2026 Roadmap
                
                - [x] Smooth multi-window manager (up to 8 windows)
                - [x] Virtual filesystem with ZIP compress/extract
                - [x] Curated lightweight Software Center (no heavy games)
                - [x] Real-time device telemetry in Task Manager
                - [ ] Import personal documents from Android storage
                """.trimIndent()
            )
        }

        val budget = File(rootDir, "Documents/Budget_2026.csv")
        if (!budget.exists()) {
            budget.writeText(
                """
                Item,Jan,Feb,Mar,Apr,Total
                Hosting,45,45,50,50,=SUM(B2:E2)
                Domains,12,0,0,15,=SUM(B3:E3)
                Software,30,30,35,35,=SUM(B4:E4)
                Hardware,120,0,80,40,=SUM(B5:E5)
                Reserve,100,100,100,100,=SUM(B6:E6)
                Monthly Total,=SUM(B2:B6),=SUM(C2:C6),=SUM(D2:D6),=SUM(E2:E6),=SUM(F2:F6)
                """.trimIndent()
            )
        }

        val todo = File(rootDir, "Desktop/Todo_List.txt")
        if (!todo.exists()) {
            todo.writeText(
                """
                WinPocket PC Quick Checklist
                [x] Explore Start Menu & Run (Win+R)
                [ ] Try Code Studio live preview on dashboard.html
                [ ] Open Excel Sheets & load Budget_2026.csv
                [ ] Create a sketch in Paint Studio & save PNG
                [ ] Check live stats in Task Manager
                """.trimIndent()
            )
        }

        val helloPy = File(rootDir, "Projects/hello.py")
        if (!helloPy.exists()) {
            helloPy.writeText(
                """
                # WinPocket PC Starter Python Script
                def greet(name="WinPocket User"):
                    print(f"Hello, {name}! Welcome to your pocket desktop.")

                if __name__ == "__main__":
                    greet()
                    numbers = [1, 2, 3, 4, 5]
                    print("Sum of squares:", sum(n * n for n in numbers))
                """.trimIndent()
            )
        }

        val dashboardHtml = File(rootDir, "Projects/dashboard.html")
        if (!dashboardHtml.exists()) {
            dashboardHtml.writeText(
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>Mini Dashboard</title>
                  <style>
                    body { margin:0; font-family: system-ui, sans-serif; background:#0f172a; color:#f8fafc; padding:18px; }
                    .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(140px,1fr)); gap:12px; margin-top:14px; }
                    .card { background:#1e293b; border:1px solid rgba(148,163,184,.25); border-radius:12px; padding:14px; }
                    .num { font-size:24px; font-weight:700; color:#38bdf8; margin-top:4px; }
                    button { margin-top:16px; background:#0284c7; color:#fff; border:none; border-radius:8px; padding:10px 14px; font-weight:600; }
                  </style>
                </head>
                <body>
                  <h2 style="margin:0">WinPocket Local Dashboard</h2>
                  <p style="opacity:.75;font-size:13px;">Runs 100% offline inside Code Studio &amp; Software Center.</p>
                  <div class="grid">
                    <div class="card"><div>Status</div><div class="num">Online</div></div>
                    <div class="card"><div>Theme</div><div class="num">Glass</div></div>
                    <div class="card"><div>Clicks</div><div class="num" id="cnt">0</div></div>
                  </div>
                  <button onclick="const el=document.getElementById('cnt');el.textContent=+el.textContent+1;">Test Live JS</button>
                </body>
                </html>
                """.trimIndent()
            )
        }

        // Seed bundled wallpapers into Pictures/ for Photos app and Set as Wallpaper
        seedDrawableToPictures("Sapphire_Bloom.jpg", R.drawable.img_wallpaper_sapphire)
        seedDrawableToPictures("Night_Aurora.jpg", R.drawable.img_wallpaper_aurora)
        seedDrawableToPictures("Glass_Horizon.jpg", R.drawable.img_wallpaper_horizon)

        // Seed initial sticky notes & tasks if missing
        if (!stickyNotesFile.exists()) {
            saveStickyNotes(
                listOf(
                    StickyNoteRecord("n1", "Welcome", "Double-tap a title bar to maximize windows quickly.", 0),
                    StickyNoteRecord("n2", "Shortcuts", "Use Run (Win+R): explorer, cmd, store, calc, paint, browser.", 1),
                    StickyNoteRecord("n3", "Software Center", "Install lightweight web tools or offline HTML apps from Projects/.", 2)
                )
            )
        }
        if (!pcTasksFile.exists()) {
            saveTasks(
                listOf(
                    PcTaskRecord("t1", "Customize wallpaper & accent in Settings", false, "High"),
                    PcTaskRecord("t2", "Open Budget_2026.csv in Excel Sheets", false, "Medium"),
                    PcTaskRecord("t3", "Test live HTML preview in Code Studio", true, "Low")
                )
            )
        }
    }

    private fun seedDrawableToPictures(fileName: String, resId: Int) {
        val target = File(rootDir, "Pictures/$fileName")
        if (target.exists() && target.length() > 0) return
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return
            FileOutputStream(target).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bmp.recycle()
        }
    }

    fun normalizeRelative(path: String): String {
        val cleaned = path.replace('\\', '/').trim().trim('/')
        if (cleaned.isEmpty() || cleaned == ".") return ""
        val parts = mutableListOf<String>()
        for (segment in cleaned.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(segment)
            }
        }
        return parts.joinToString("/")
    }

    fun resolveSafe(relativePath: String): File {
        val norm = normalizeRelative(relativePath)
        val candidate = if (norm.isEmpty()) rootDir else File(rootDir, norm)
        val rootCanonical = rootDir.canonicalPath
        val candCanonical = candidate.canonicalPath
        if (candCanonical != rootCanonical && !candCanonical.startsWith(rootCanonical + File.separator)) {
            throw SecurityException("Path escapes WinPocketFS sandbox: $relativePath")
        }
        return candidate
    }

    fun relativeOf(file: File): String {
        val rootPath = rootDir.canonicalPath
        val filePath = file.canonicalPath
        return if (filePath == rootPath) ""
        else filePath.removePrefix(rootPath + File.separator).replace('\\', '/')
    }

    fun list(folderPath: String, showHidden: Boolean = false): List<VirtualFileEntry> {
        val dir = runCatching { resolveSafe(folderPath) }.getOrNull() ?: return emptyList()
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return (dir.listFiles() ?: emptyArray())
            .filter { showHidden || !it.name.startsWith('.') }
            .map { file ->
                VirtualFileEntry(
                    name = file.name,
                    relativePath = relativeOf(file),
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) (file.listFiles()?.size?.toLong() ?: 0L) else file.length(),
                    lastModified = file.lastModified(),
                    extension = if (file.isDirectory) "" else file.extension.lowercase()
                )
            }
            .sortedWith(compareByDescending<VirtualFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun listFilesByExtensions(folderPath: String, extensions: Set<String>): List<VirtualFileEntry> {
        val root = runCatching { resolveSafe(folderPath) }.getOrNull() ?: return emptyList()
        if (!root.exists()) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && !it.name.startsWith('.') && it.extension.lowercase() in extensions }
            .map { file ->
                VirtualFileEntry(
                    name = file.name,
                    relativePath = relativeOf(file),
                    isDirectory = false,
                    sizeBytes = file.length(),
                    lastModified = file.lastModified(),
                    extension = file.extension.lowercase()
                )
            }
            .sortedByDescending { it.lastModified }
            .toList()
    }

    fun listPictures(): List<VirtualFileEntry> =
        listFilesByExtensions("Pictures", setOf("jpg", "jpeg", "png", "webp"))

    fun listAudioMedia(): List<VirtualFileEntry> {
        val fromMusic = listFilesByExtensions("Music", setOf("mp3", "wav", "m4a", "ogg", "flac"))
        val fromDownloads = listFilesByExtensions("Downloads", setOf("mp3", "wav", "m4a", "ogg", "flac"))
        return (fromMusic + fromDownloads).distinctBy { it.relativePath }
    }

    fun listOfflineHtmlApps(): List<VirtualFileEntry> {
        return listFilesByExtensions("Projects", setOf("html", "htm"))
    }

    fun listProjectsTree(): List<VirtualFileEntry> {
        return listFilesByExtensions("Projects", setOf("html", "htm", "css", "js", "py", "kt", "json", "md", "txt", "csv", "xml"))
    }

    fun readText(relativePath: String): String {
        val file = resolveSafe(relativePath)
        if (!file.exists() || !file.isFile) return ""
        return file.readText()
    }

    fun writeText(relativePath: String, content: String): Boolean = runCatching {
        val file = resolveSafe(relativePath)
        file.parentFile?.mkdirs()
        file.writeText(content)
        true
    }.getOrDefault(false)

    fun createFolder(relativePath: String): Boolean = runCatching {
        val dir = resolveSafe(relativePath)
        if (dir.exists()) false else dir.mkdirs()
    }.getOrDefault(false)

    fun createFile(relativePath: String, initialContent: String = ""): Boolean = runCatching {
        val file = resolveSafe(relativePath)
        file.parentFile?.mkdirs()
        if (!file.exists()) file.writeText(initialContent)
        true
    }.getOrDefault(false)

    fun rename(relativePath: String, newName: String): Boolean = runCatching {
        val cleanName = newName.trim().replace("/", "").replace("\\", "")
        if (cleanName.isEmpty() || cleanName == "." || cleanName == "..") return false
        val src = resolveSafe(relativePath)
        if (!src.exists()) return false
        val dst = File(src.parentFile, cleanName)
        if (dst.exists()) return false
        src.renameTo(dst)
    }.getOrDefault(false)

    fun copy(sourcePath: String, targetFolderPath: String): Boolean = runCatching {
        val src = resolveSafe(sourcePath)
        val dstDir = resolveSafe(targetFolderPath)
        if (!src.exists() || !dstDir.isDirectory) return false
        val dst = uniqueTarget(dstDir, src.name)
        if (src.isDirectory) src.copyRecursively(dst, overwrite = false)
        else src.copyTo(dst, overwrite = false)
        true
    }.getOrDefault(false)

    fun move(sourcePath: String, targetFolderPath: String): Boolean = runCatching {
        val src = resolveSafe(sourcePath)
        val dstDir = resolveSafe(targetFolderPath)
        if (!src.exists() || !dstDir.isDirectory) return false
        val dst = uniqueTarget(dstDir, src.name)
        if (src.renameTo(dst)) return true
        if (src.isDirectory) src.copyRecursively(dst, overwrite = false)
        else src.copyTo(dst, overwrite = false)
        src.deleteRecursively()
        true
    }.getOrDefault(false)

    private fun uniqueTarget(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists() && i < 100) {
            candidate = File(dir, "${base}_($i)$ext")
            i++
        }
        return candidate
    }

    fun moveToRecycleBin(relativePath: String): Boolean = runCatching {
        val src = resolveSafe(relativePath)
        if (!src.exists()) return false
        if (relativeOf(src).startsWith(".RecycleBin")) return src.deleteRecursively()
        val binDir = resolveSafe(".RecycleBin").apply { mkdirs() }
        val binName = "${System.currentTimeMillis()}_${src.name}"
        val dst = File(binDir, binName)
        val moved = src.renameTo(dst) || run {
            if (src.isDirectory) src.copyRecursively(dst, overwrite = false)
            else src.copyTo(dst, overwrite = false)
            src.deleteRecursively()
        }
        if (moved) {
            val map = readRecycleManifest().toMutableMap()
            map[binName] = relativeOf(src)
            writeRecycleManifest(map)
        }
        moved
    }.getOrDefault(false)

    fun listRecycleBin(): List<Pair<VirtualFileEntry, String>> {
        val binDir = resolveSafe(".RecycleBin").apply { mkdirs() }
        val manifest = readRecycleManifest()
        return (binDir.listFiles() ?: emptyArray())
            .map { file ->
                val orig = manifest[file.name] ?: "Desktop/${file.name.substringAfter('_')}"
                VirtualFileEntry(
                    name = orig.substringAfterLast('/'),
                    relativePath = relativeOf(file),
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModified = file.lastModified(),
                    extension = file.extension.lowercase()
                ) to orig
            }
            .sortedByDescending { it.first.lastModified }
    }

    fun restoreFromRecycleBin(binRelativePath: String): Boolean = runCatching {
        val file = resolveSafe(binRelativePath)
        if (!file.exists()) return false
        val manifest = readRecycleManifest().toMutableMap()
        val origRel = manifest.remove(file.name) ?: "Desktop/${file.name.substringAfter('_')}"
        val target = resolveSafe(origRel)
        target.parentFile?.mkdirs()
        val finalTarget = if (target.exists()) uniqueTarget(target.parentFile ?: rootDir, target.name) else target
        val ok = file.renameTo(finalTarget) || run {
            if (file.isDirectory) file.copyRecursively(finalTarget, overwrite = false)
            else file.copyTo(finalTarget, overwrite = false)
            file.deleteRecursively()
        }
        writeRecycleManifest(manifest)
        ok
    }.getOrDefault(false)

    fun deletePermanently(relativePath: String): Boolean = runCatching {
        val file = resolveSafe(relativePath)
        val manifest = readRecycleManifest().toMutableMap()
        manifest.remove(file.name)
        writeRecycleManifest(manifest)
        file.deleteRecursively()
    }.getOrDefault(false)

    fun emptyRecycleBin(): Int {
        val binDir = resolveSafe(".RecycleBin")
        val files = binDir.listFiles() ?: return 0
        var count = 0
        files.forEach {
            if (it.deleteRecursively()) count++
        }
        writeRecycleManifest(emptyMap())
        return count
    }

    private fun readRecycleManifest(): Map<String, String> {
        if (!recycleManifestFile.exists()) return emptyMap()
        return recycleManifestFile.readLines()
            .mapNotNull { line ->
                val idx = line.indexOf('\t')
                if (idx > 0) line.substring(0, idx) to line.substring(idx + 1) else null
            }.toMap()
    }

    private fun writeRecycleManifest(map: Map<String, String>) {
        recycleManifestFile.writeText(map.entries.joinToString("\n") { "${it.key}\t${it.value}" })
    }

    fun compressToZip(sourcePath: String): Result<String> = runCatching {
        val src = resolveSafe(sourcePath)
        if (!src.exists()) error("Source not found")
        val parent = src.parentFile ?: rootDir
        val zipFile = uniqueTarget(parent, "${src.nameWithoutExtension.ifEmpty { src.name }}.zip")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            if (src.isDirectory) {
                src.walkTopDown().filter { it.isFile }.forEach { child ->
                    val entryName = child.relativeTo(src).path.replace('\\', '/')
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(child)).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            } else {
                zos.putNextEntry(ZipEntry(src.name))
                BufferedInputStream(FileInputStream(src)).use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        relativeOf(zipFile)
    }

    fun extractZip(zipRelativePath: String): Result<String> = runCatching {
        val zipFile = resolveSafe(zipRelativePath)
        if (!zipFile.exists() || !zipFile.isFile) error("ZIP file not found")
        val outDir = uniqueTarget(zipFile.parentFile ?: rootDir, zipFile.nameWithoutExtension)
        outDir.mkdirs()
        val outCanonical = outDir.canonicalPath
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            var entry = zis.nextEntry
            var totalBytes = 0L
            val maxBytes = 100L * 1024L * 1024L
            while (entry != null) {
                val target = File(outDir, entry.name)
                val targetCanonical = target.canonicalPath
                if (!targetCanonical.startsWith(outCanonical + File.separator) && targetCanonical != outCanonical) {
                    throw SecurityException("Blocked unsafe ZIP entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { out ->
                        val buf = ByteArray(8192)
                        while (true) {
                            val read = zis.read(buf)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > maxBytes) error("ZIP archive exceeds safe extraction limit")
                            out.write(buf, 0, read)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        relativeOf(outDir)
    }

    fun importFromUri(uri: Uri, targetFolder: String = "Downloads"): Result<String> = runCatching {
        val resolver = context.contentResolver
        var displayName = "imported_${System.currentTimeMillis()}"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    cursor.getString(idx)?.let { if (it.isNotBlank()) displayName = it }
                }
            }
        }
        val cleanName = displayName.replace("/", "_").replace("\\", "_")
        val destDir = resolveSafe(targetFolder).apply { mkdirs() }
        val dest = uniqueTarget(destDir, cleanName)
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        } ?: error("Unable to open selected document")
        relativeOf(dest)
    }

    fun saveBitmapToPictures(bitmap: Bitmap, prefix: String = "Capture"): Result<String> = runCatching {
        val dir = resolveSafe("Pictures").apply { mkdirs() }
        val target = uniqueTarget(dir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        relativeOf(target)
    }

    fun saveCustomWallpaperFromUri(uri: Uri): Result<String> = runCatching {
        val dir = resolveSafe("Pictures").apply { mkdirs() }
        val target = File(dir, "Custom_Wallpaper.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1920 || bounds.outHeight / sample > 1080) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: error("Could not decode image")
            FileOutputStream(target).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            bmp.recycle()
        } ?: error("Unable to read selected image")
        relativeOf(target)
    }

    fun getAbsolutePath(relativePath: String): String = resolveSafe(relativePath).absolutePath

    fun folderTotalSize(relativePath: String): Long {
        val file = runCatching { resolveSafe(relativePath) }.getOrNull() ?: return 0L
        if (!file.exists()) return 0L
        return if (file.isDirectory) file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        else file.length()
    }

    // ---- Installed Software TSV Persistence ----
    fun loadInstalledSoftware(): List<InstalledSoftware> {
        if (!installedSoftwareFile.exists()) return emptyList()
        return installedSoftwareFile.readLines().mapNotNull { line ->
            val cols = line.split('\t')
            if (cols.size >= 6) {
                InstalledSoftware(
                    id = cols[0],
                    name = unescapeTsv(cols[1]),
                    description = unescapeTsv(cols[2]),
                    url = unescapeTsv(cols[3]),
                    category = unescapeTsv(cols[4]),
                    isLocalOffline = cols[5] == "1",
                    colorHex = cols.getOrNull(6)?.toLongOrNull() ?: 0xFF0067C0
                )
            } else null
        }
    }

    fun saveInstalledSoftware(items: List<InstalledSoftware>) {
        installedSoftwareFile.writeText(
            items.joinToString("\n") { sw ->
                listOf(
                    sw.id,
                    escapeTsv(sw.name),
                    escapeTsv(sw.description),
                    escapeTsv(sw.url),
                    escapeTsv(sw.category),
                    if (sw.isLocalOffline) "1" else "0",
                    sw.colorHex.toString()
                ).joinToString("\t")
            }
        )
    }

    // ---- Sticky Notes TSV Persistence ----
    fun loadStickyNotes(): List<StickyNoteRecord> {
        if (!stickyNotesFile.exists()) return emptyList()
        return stickyNotesFile.readLines().mapNotNull { line ->
            val cols = line.split('\t')
            if (cols.size >= 4) {
                StickyNoteRecord(
                    id = cols[0],
                    title = unescapeTsv(cols[1]),
                    body = unescapeTsv(cols[2]),
                    colorIndex = cols[3].toIntOrNull() ?: 0
                )
            } else null
        }
    }

    fun saveStickyNotes(notes: List<StickyNoteRecord>) {
        stickyNotesFile.writeText(
            notes.joinToString("\n") { n ->
                listOf(n.id, escapeTsv(n.title), escapeTsv(n.body), n.colorIndex.toString()).joinToString("\t")
            }
        )
    }

    // ---- Tasks & Plan TSV Persistence ----
    fun loadTasks(): List<PcTaskRecord> {
        if (!pcTasksFile.exists()) return emptyList()
        return pcTasksFile.readLines().mapNotNull { line ->
            val cols = line.split('\t')
            if (cols.size >= 4) {
                PcTaskRecord(
                    id = cols[0],
                    text = unescapeTsv(cols[1]),
                    done = cols[2] == "1",
                    priority = unescapeTsv(cols[3])
                )
            } else null
        }
    }

    fun saveTasks(tasks: List<PcTaskRecord>) {
        pcTasksFile.writeText(
            tasks.joinToString("\n") { t ->
                listOf(t.id, escapeTsv(t.text), if (t.done) "1" else "0", escapeTsv(t.priority)).joinToString("\t")
            }
        )
    }

    private fun escapeTsv(text: String): String =
        text.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")

    private fun unescapeTsv(text: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                when (text[i + 1]) {
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    '\\' -> sb.append('\\')
                    else -> sb.append(text[i + 1])
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
