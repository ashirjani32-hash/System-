package com.example.apps

import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.core.model.AppId
import com.example.core.model.WindowState
import com.example.core.ui.SafeWebView
import com.example.vm.DesktopViewModel

@Composable
fun AppWindowContent(
    window: WindowState,
    vm: DesktopViewModel,
    rootView: View
) {
    when (window.appId) {
        AppId.THIS_PC -> ThisPcApp(vm)
        AppId.FILE_EXPLORER -> FileExplorerApp(vm, window.initialPath)
        AppId.SOFTWARE_CENTER -> SoftwareCenterApp(vm)
        AppId.BROWSER -> EdgeBrowserApp(window.initialUrl)
        AppId.CODE_STUDIO -> CodeStudioApp(vm, window.initialPath)
        AppId.TERMINAL -> TerminalApp(vm)
        AppId.WORDPAD -> WordPadApp(vm, window.initialPath)
        AppId.EXCEL_SHEETS -> ExcelSheetsApp(vm, window.initialPath)
        AppId.NOTEPAD -> NotepadApp(vm, window.initialPath)
        AppId.STICKY_NOTES -> StickyNotesApp(vm)
        AppId.TASKS -> TasksApp(vm)
        AppId.MEDIA_PLAYER -> MediaPlayerApp(vm, window.initialPath)
        AppId.PAINT -> PaintStudioApp(vm)
        AppId.PHOTOS -> PhotosApp(vm, window.initialPath)
        AppId.SNIPPING_TOOL -> SnippingToolApp(vm, rootView)
        AppId.CALCULATOR -> CalculatorApp()
        AppId.CLOCK -> ClockApp()
        AppId.TASK_MANAGER -> TaskManagerApp(vm)
        AppId.MINESWEEPER -> MinesweeperApp()
        AppId.SETTINGS -> SettingsApp(vm)
        AppId.RECYCLE_BIN -> RecycleBinApp(vm)
        AppId.WEB_APP -> {
            if (!window.initialPath.isNullOrBlank()) {
                val html = remember(window.initialPath) {
                    runCatching { vm.fs.readText(window.initialPath) }.getOrDefault("<p>File not found.</p>")
                }
                SafeWebView(htmlContent = html, modifier = Modifier.fillMaxSize())
            } else {
                SafeWebView(url = window.initialUrl, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
