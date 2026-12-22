package com.example.core.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.Color

object AppCatalog {
    val builtInApps: List<BuiltInAppMeta> = listOf(
        BuiltInAppMeta(
            id = AppId.THIS_PC,
            title = "This PC",
            shortTitle = "This PC",
            subtitle = "Drives, storage & system overview",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Computer,
            tint = Color(0xFF0EA5E9),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("thispc", "pc", "mycomputer", "computer")
        ),
        BuiltInAppMeta(
            id = AppId.FILE_EXPLORER,
            title = "File Explorer",
            shortTitle = "Explorer",
            subtitle = "Browse files, ZIP archives & folders",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Folder,
            tint = Color(0xFFF59E0B),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("explorer", "files", "dir")
        ),
        BuiltInAppMeta(
            id = AppId.SOFTWARE_CENTER,
            title = "Software Center",
            shortTitle = "Software",
            subtitle = "Lightweight PC web & offline apps",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Apps,
            tint = Color(0xFF0284C7),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("store", "software", "winget", "apps", "appstore")
        ),
        BuiltInAppMeta(
            id = AppId.BROWSER,
            title = "Edge Browser",
            shortTitle = "Edge",
            subtitle = "Multi-tab web browser",
            category = AppCategory.CODE_WEB,
            icon = Icons.Rounded.Language,
            tint = Color(0xFF06B6D4),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("browser", "edge", "chrome", "web", "internet")
        ),
        BuiltInAppMeta(
            id = AppId.CODE_STUDIO,
            title = "Code Studio",
            shortTitle = "Code",
            subtitle = "IDE editor with live HTML preview",
            category = AppCategory.CODE_WEB,
            icon = Icons.Rounded.Code,
            tint = Color(0xFF6366F1),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("code", "vscode", "ide", "studio")
        ),
        BuiltInAppMeta(
            id = AppId.TERMINAL,
            title = "Terminal",
            shortTitle = "Terminal",
            subtitle = "PowerShell-style command prompt",
            category = AppCategory.CODE_WEB,
            icon = Icons.Rounded.Terminal,
            tint = Color(0xFF334155),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("cmd", "terminal", "powershell", "pwsh", "shell", "bash")
        ),
        BuiltInAppMeta(
            id = AppId.WORDPAD,
            title = "WordPad Docs",
            shortTitle = "WordPad",
            subtitle = "Rich text document editor",
            category = AppCategory.OFFICE,
            icon = Icons.AutoMirrored.Rounded.Article,
            tint = Color(0xFF2563EB),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("wordpad", "docs", "word", "write")
        ),
        BuiltInAppMeta(
            id = AppId.EXCEL_SHEETS,
            title = "Excel Sheets",
            shortTitle = "Sheets",
            subtitle = "Spreadsheet with live formulas",
            category = AppCategory.OFFICE,
            icon = Icons.Rounded.GridOn,
            tint = Color(0xFF16A34A),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("sheets", "excel", "calc_sheet", "csv")
        ),
        BuiltInAppMeta(
            id = AppId.NOTEPAD,
            title = "Notepad",
            shortTitle = "Notepad",
            subtitle = "Fast plain text editor",
            category = AppCategory.OFFICE,
            icon = Icons.Rounded.Description,
            tint = Color(0xFF38BDF8),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("notepad", "note", "txt")
        ),
        BuiltInAppMeta(
            id = AppId.STICKY_NOTES,
            title = "Sticky Notes",
            shortTitle = "Notes",
            subtitle = "Color board quick reminders",
            category = AppCategory.OFFICE,
            icon = Icons.Rounded.StickyNote2,
            tint = Color(0xFFEAB308),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("stickynotes", "notes", "sticky")
        ),
        BuiltInAppMeta(
            id = AppId.TASKS,
            title = "Tasks & Plan",
            shortTitle = "Tasks",
            subtitle = "Daily to-do checklist planner",
            category = AppCategory.OFFICE,
            icon = Icons.Rounded.CheckCircle,
            tint = Color(0xFF10B981),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("tasks", "todo", "plan")
        ),
        BuiltInAppMeta(
            id = AppId.MEDIA_PLAYER,
            title = "Media Player",
            shortTitle = "Media",
            subtitle = "Local audio & media playback",
            category = AppCategory.MEDIA_ART,
            icon = Icons.Rounded.PlayCircle,
            tint = Color(0xFFEC4899),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("media", "player", "music", "audio")
        ),
        BuiltInAppMeta(
            id = AppId.PAINT,
            title = "Paint Studio",
            shortTitle = "Paint",
            subtitle = "Canvas sketch & PNG export",
            category = AppCategory.MEDIA_ART,
            icon = Icons.Rounded.Brush,
            tint = Color(0xFFA855F7),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("paint", "mspaint", "draw", "art")
        ),
        BuiltInAppMeta(
            id = AppId.PHOTOS,
            title = "Photos",
            shortTitle = "Photos",
            subtitle = "Gallery & wallpaper setter",
            category = AppCategory.MEDIA_ART,
            icon = Icons.Rounded.PhotoLibrary,
            tint = Color(0xFF14B8A6),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("photos", "gallery", "pictures", "images")
        ),
        BuiltInAppMeta(
            id = AppId.SNIPPING_TOOL,
            title = "Snipping Tool",
            shortTitle = "Snip",
            subtitle = "Capture desktop screenshot PNG",
            category = AppCategory.MEDIA_ART,
            icon = Icons.Rounded.ContentCut,
            tint = Color(0xFFEF4444),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("snip", "snippingtool", "screenshot", "capture")
        ),
        BuiltInAppMeta(
            id = AppId.CALCULATOR,
            title = "Calculator",
            shortTitle = "Calc",
            subtitle = "Standard & scientific math",
            category = AppCategory.TOOLS_GAME,
            icon = Icons.Rounded.Calculate,
            tint = Color(0xFF0EA5E9),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("calc", "calculator", "math")
        ),
        BuiltInAppMeta(
            id = AppId.CLOCK,
            title = "Clock",
            shortTitle = "Clock",
            subtitle = "World clock, stopwatch & timer",
            category = AppCategory.TOOLS_GAME,
            icon = Icons.Rounded.Schedule,
            tint = Color(0xFF64748B),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("clock", "timer", "stopwatch", "time")
        ),
        BuiltInAppMeta(
            id = AppId.TASK_MANAGER,
            title = "Task Manager",
            shortTitle = "Task Mgr",
            subtitle = "Live CPU, RAM & process list",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Memory,
            tint = Color(0xFF22C55E),
            pinnedByDefault = false,
            showOnDesktop = false,
            runAliases = listOf("taskmgr", "taskmanager", "perf", "monitor")
        ),
        BuiltInAppMeta(
            id = AppId.MINESWEEPER,
            title = "Minesweeper",
            shortTitle = "Mines",
            subtitle = "Classic logic puzzle game",
            category = AppCategory.TOOLS_GAME,
            icon = Icons.Rounded.SportsEsports,
            tint = Color(0xFFF97316),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("minesweeper", "mines", "game", "winmine")
        ),
        BuiltInAppMeta(
            id = AppId.SETTINGS,
            title = "Settings",
            shortTitle = "Settings",
            subtitle = "Theme, wallpaper & system prefs",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Settings,
            tint = Color(0xFF475569),
            pinnedByDefault = true,
            showOnDesktop = true,
            runAliases = listOf("settings", "control", "config", "prefs")
        ),
        BuiltInAppMeta(
            id = AppId.RECYCLE_BIN,
            title = "Recycle Bin",
            shortTitle = "Recycle Bin",
            subtitle = "Restore or permanently delete files",
            category = AppCategory.SYSTEM,
            icon = Icons.Rounded.Delete,
            tint = Color(0xFF94A3B8),
            pinnedByDefault = false,
            showOnDesktop = true,
            runAliases = listOf("recycle", "bin", "trash", "recyclebin")
        )
    )

    val byId: Map<AppId, BuiltInAppMeta> = builtInApps.associateBy { it.id }

    fun findByCommand(command: String): BuiltInAppMeta? {
        val clean = command.trim().lowercase()
        return builtInApps.firstOrNull { meta ->
            meta.runAliases.contains(clean) ||
                meta.shortTitle.lowercase() == clean ||
                meta.title.lowercase() == clean
        }
    }

    val curatedSoftwareCatalog: List<InstalledSoftware> = listOf(
        InstalledSoftware(
            id = "photopea",
            name = "Photopea",
            description = "Pro PSD, PNG & vector raster image editor in browser.",
            url = "https://www.photopea.com",
            category = "Design",
            colorHex = 0xFF18A497
        ),
        InstalledSoftware(
            id = "vscode_web",
            name = "VS Code Web",
            description = "Lightweight Visual Studio Code editor right in a window.",
            url = "https://vscode.dev",
            category = "Developer",
            colorHex = 0xFF007ACC
        ),
        InstalledSoftware(
            id = "excalidraw",
            name = "Excalidraw",
            description = "Hand-drawn style virtual whiteboard and diagramming.",
            url = "https://excalidraw.com",
            category = "Diagram",
            colorHex = 0xFF6965DB
        ),
        InstalledSoftware(
            id = "drawio",
            name = "Draw.io Diagrams",
            description = "Flowcharts, architecture diagrams, UML & org charts.",
            url = "https://app.diagrams.net",
            category = "Diagram",
            colorHex = 0xFFF08705
        ),
        InstalledSoftware(
            id = "desmos",
            name = "Desmos Graphing",
            description = "Fast interactive scientific & graphing calculator suite.",
            url = "https://www.desmos.com/calculator",
            category = "Math",
            colorHex = 0xFF2D70B3
        ),
        InstalledSoftware(
            id = "ilovepdf",
            name = "iLovePDF Tools",
            description = "Merge, split, compress, convert & annotate PDF files.",
            url = "https://www.ilovepdf.com",
            category = "Office",
            colorHex = 0xFFE5322D
        ),
        InstalledSoftware(
            id = "stackedit",
            name = "StackEdit Docs",
            description = "In-browser Markdown document writer with live preview.",
            url = "https://stackedit.io/app",
            category = "Office",
            colorHex = 0xFF4B5563
        ),
        InstalledSoftware(
            id = "codepen",
            name = "CodePen IDE",
            description = "Social front-end playground for HTML, CSS & JS.",
            url = "https://codepen.io/pen",
            category = "Developer",
            colorHex = 0xFF1E1F26
        ),
        InstalledSoftware(
            id = "canva",
            name = "Canva Design",
            description = "Posters, slides, social cards & quick graphic layouts.",
            url = "https://www.canva.com",
            category = "Design",
            colorHex = 0xFF00C4CC
        ),
        InstalledSoftware(
            id = "github",
            name = "GitHub",
            description = "Browse repositories, pull requests, issues & code.",
            url = "https://github.com",
            category = "Developer",
            colorHex = 0xFF24292F
        )
    )
}
