package com.example.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.fs.formatFileSize
import com.example.core.telemetry.formatUptime
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

@Composable
fun TerminalApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    var cwd by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    val history = remember {
        mutableStateListOf(
            "WinPocket PowerShell v2.0",
            "Type 'help' for available commands (ls, cd, cat, sysinfo, open store, zip, calc...)."
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.lastIndex)
    }

    fun resolveCwdPath(arg: String): String {
        return if (arg.startsWith("/")) vm.fs.normalizeRelative(arg)
        else vm.fs.normalizeRelative(if (cwd.isEmpty()) arg else "$cwd/$arg")
    }

    fun execute(raw: String) {
        val line = raw.trim()
        if (line.isEmpty()) return
        history.add("PS C:\\${cwd.replace('/', '\\')}> $line")
        val parts = line.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()
        val args = parts.drop(1)

        when (cmd) {
            "help" -> history.add("Commands: ls, cd, pwd, cat, mkdir, touch, rm, cp, mv, echo, clear, sysinfo, ps, kill, open/run, winver, uptime, free, df, zip, unzip, wc, calc, store, explorer, browser, code")
            "clear", "cls" -> history.clear()
            "pwd" -> history.add("C:\\${cwd.replace('/', '\\')}")
            "winver" -> history.add("WinPocket PC OS 11.2026 (Android Landscape Shell)")
            "uptime" -> history.add("Uptime: ${formatUptime(state.telemetry.uptimeMillis)}")
            "free" -> {
                val t = state.telemetry
                history.add("RAM Used: ${formatFileSize(t.ramUsedBytes)} / ${formatFileSize(t.ramTotalBytes)} (${t.ramPercent}%) | JVM: ${t.jvmUsedMb}MB / ${t.jvmMaxMb}MB")
            }
            "df" -> {
                val t = state.telemetry
                history.add("Storage Used: ${formatFileSize(t.storageUsedBytes)} / ${formatFileSize(t.storageTotalBytes)} (${t.storagePercent}%)")
            }
            "sysinfo" -> {
                val t = state.telemetry
                history.add("OS: WinPocket PC | CPU: ${t.cpuCores} cores (${t.cpuEstimatePercent}%) | RAM: ${t.ramPercent}% | Battery: ${t.batteryPercent}% ${t.batteryTempC}C | Net: ${t.networkType}")
            }
            "ps" -> {
                if (state.windows.isEmpty()) history.add("No active window processes.")
                else state.windows.forEachIndexed { idx, w ->
                    history.add("PID ${1000 + idx}  ${w.appId.name.padEnd(16)} ${if (w.isMinimized) "Minimized" else "Running  "}  ${w.title}")
                }
            }
            "kill" -> {
                val target = args.firstOrNull()
                val idx = target?.toIntOrNull()?.minus(1000)
                val win = when {
                    idx != null && idx in state.windows.indices -> state.windows[idx]
                    target != null -> state.windows.firstOrNull { it.appId.name.equals(target, true) || it.title.contains(target, true) }
                    else -> null
                }
                if (win != null) {
                    vm.closeWindow(win.instanceId)
                    history.add("Terminated ${win.title}")
                } else history.add("Usage: kill <pid|appName>")
            }
            "ls", "dir" -> {
                val target = if (args.isNotEmpty()) resolveCwdPath(args[0]) else cwd
                val entries = vm.fs.list(target, showHidden = false)
                if (entries.isEmpty()) history.add("(empty)")
                else entries.forEach { e ->
                    val prefix = if (e.isDirectory) "[DIR]" else "[FILE]"
                    history.add("$prefix  ${e.name.padEnd(24)} ${if (e.isDirectory) "" else formatFileSize(e.sizeBytes)}")
                }
            }
            "cd" -> {
                val arg = args.firstOrNull() ?: ""
                val next = if (arg == "..") cwd.substringBeforeLast('/', "").let { if (cwd.contains('/')) it else "" }
                else resolveCwdPath(arg)
                val dir = runCatching { vm.fs.resolveSafe(next) }.getOrNull()
                if (dir != null && dir.exists() && dir.isDirectory) cwd = next
                else history.add("Directory not found: $arg")
            }
            "cat", "type" -> {
                val arg = args.firstOrNull() ?: ""
                if (arg.isEmpty()) history.add("Usage: cat <file>")
                else {
                    val content = runCatching { vm.fs.readText(resolveCwdPath(arg)) }.getOrNull()
                    if (content.isNullOrEmpty()) history.add("File not found or empty: $arg")
                    else history.addAll(content.lines().take(60))
                }
            }
            "mkdir" -> {
                val arg = args.firstOrNull()
                if (arg != null && vm.fs.createFolder(resolveCwdPath(arg))) {
                    vm.bumpFsVersion()
                    history.add("Created folder $arg")
                } else history.add("Failed to create folder")
            }
            "touch" -> {
                val arg = args.firstOrNull()
                if (arg != null && vm.fs.createFile(resolveCwdPath(arg), "")) {
                    vm.bumpFsVersion()
                    history.add("Created file $arg")
                } else history.add("Failed to create file")
            }
            "rm", "del" -> {
                val arg = args.firstOrNull()
                if (arg != null && vm.fs.moveToRecycleBin(resolveCwdPath(arg))) {
                    vm.bumpFsVersion()
                    history.add("Moved $arg to Recycle Bin")
                } else history.add("File not found: $arg")
            }
            "cp" -> {
                if (args.size >= 2 && vm.fs.copy(resolveCwdPath(args[0]), resolveCwdPath(args[1]))) {
                    vm.bumpFsVersion()
                    history.add("Copied ${args[0]} -> ${args[1]}")
                } else history.add("Usage: cp <src> <destFolder>")
            }
            "mv" -> {
                if (args.size >= 2 && vm.fs.move(resolveCwdPath(args[0]), resolveCwdPath(args[1]))) {
                    vm.bumpFsVersion()
                    history.add("Moved ${args[0]} -> ${args[1]}")
                } else history.add("Usage: mv <src> <destFolder>")
            }
            "echo" -> history.add(args.joinToString(" "))
            "wc" -> {
                val arg = args.firstOrNull() ?: ""
                val text = runCatching { vm.fs.readText(resolveCwdPath(arg)) }.getOrDefault("")
                history.add("Lines: ${text.lines().size}  Words: ${text.split(Regex("\\s+")).filter { it.isNotBlank() }.size}  Chars: ${text.length}")
            }
            "zip" -> {
                val arg = args.firstOrNull() ?: return
                vm.fs.compressToZip(resolveCwdPath(arg))
                    .onSuccess { vm.bumpFsVersion(); history.add("Created ZIP: $it") }
                    .onFailure { history.add("ZIP error: ${it.message}") }
            }
            "unzip" -> {
                val arg = args.firstOrNull() ?: return
                vm.fs.extractZip(resolveCwdPath(arg))
                    .onSuccess { vm.bumpFsVersion(); history.add("Extracted to: $it") }
                    .onFailure { history.add("Unzip error: ${it.message}") }
            }
            "calc" -> {
                val expr = args.joinToString("")
                val result = evalSafeExpression(expr)
                history.add(result?.let { "= $it" } ?: "Invalid expression")
            }
            "open", "run", "start" -> {
                val target = args.joinToString(" ")
                if (vm.runCommand(target)) history.add("Launched $target")
                else history.add("Could not open: $target")
            }
            else -> {
                if (!vm.runCommand(line)) {
                    history.add("'$cmd' is not recognized. Type 'help'.")
                } else {
                    history.add("Launched $line")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.terminalBg)
            .padding(10.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(history) { line ->
                Text(
                    text = line,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = if (line.startsWith("PS ")) Color(0xFF60CDFF) else glass.terminalFg
                    )
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PS C:\\${cwd.replace('/', '\\')}> ",
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, color = Color(0xFF22C55E))
            )
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = glass.terminalFg),
                cursorBrush = SolidColor(Color(0xFF60CDFF)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    execute(input)
                    input = ""
                }),
                modifier = Modifier.weight(1f).testTag("terminal_input")
            )
            Spacer(Modifier.width(6.dp))
            Button(onClick = { execute(input); input = "" }) {
                Text("Run", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
