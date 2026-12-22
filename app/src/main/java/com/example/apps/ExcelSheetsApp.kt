package com.example.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

private const val COLS = 6 // A-F
private const val ROWS = 12

@Composable
fun ExcelSheetsApp(vm: DesktopViewModel, initialPath: String?) {
    val glass = LocalWinGlass.current
    var filePath by remember(initialPath) { mutableStateOf(initialPath ?: "Documents/Budget_2026.csv") }
    val cells = remember { mutableStateListOf<String>().apply { repeat(COLS * ROWS) { add("") } } }
    var selectedRow by remember { mutableIntStateOf(0) }
    var selectedCol by remember { mutableIntStateOf(0) }
    var formulaInput by remember { mutableStateOf("") }

    fun loadCsv(path: String) {
        val raw = runCatching { vm.fs.readText(path) }.getOrDefault("")
        for (i in cells.indices) cells[i] = ""
        val lines = raw.lines().filter { it.isNotBlank() }
        lines.take(ROWS).forEachIndexed { r, line ->
            line.split(',').take(COLS).forEachIndexed { c, value ->
                cells[r * COLS + c] = value.trim()
            }
        }
        formulaInput = cells[selectedRow * COLS + selectedCol]
    }

    LaunchedEffect(filePath) {
        loadCsv(filePath)
    }

    fun evaluateCell(raw: String, depth: Int = 0): String {
        if (depth > 4) return "#ERR"
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return trimmed
        val expr = trimmed.drop(1).trim().uppercase()
        return runCatching {
            when {
                expr.startsWith("SUM(") && expr.endsWith(")") -> {
                    val nums = parseRangeValues(expr.removePrefix("SUM(").removeSuffix(")"), cells, depth + 1)
                    formatNum(nums.sum())
                }
                expr.startsWith("AVG(") && expr.endsWith(")") -> {
                    val nums = parseRangeValues(expr.removePrefix("AVG(").removeSuffix(")"), cells, depth + 1)
                    if (nums.isEmpty()) "0" else formatNum(nums.average())
                }
                expr.startsWith("MIN(") && expr.endsWith(")") -> {
                    val nums = parseRangeValues(expr.removePrefix("MIN(").removeSuffix(")"), cells, depth + 1)
                    formatNum(nums.minOrNull() ?: 0.0)
                }
                expr.startsWith("MAX(") && expr.endsWith(")") -> {
                    val nums = parseRangeValues(expr.removePrefix("MAX(").removeSuffix(")"), cells, depth + 1)
                    formatNum(nums.maxOrNull() ?: 0.0)
                }
                else -> {
                    val evaluated = evalSafeExpression(expr)
                    evaluated?.let { formatNum(it) } ?: "#ERR"
                }
            }
        }.getOrDefault("#ERR")
    }

    val colLabels = listOf("A", "B", "C", "D", "E", "F")

    Column(modifier = Modifier.fillMaxSize()) {
        // Formula bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${colLabels[selectedCol]}${selectedRow + 1}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(34.dp)
            )
            OutlinedTextField(
                value = formulaInput,
                onValueChange = { v ->
                    formulaInput = v
                    cells[selectedRow * COLS + selectedCol] = v
                },
                placeholder = { Text("Value or =SUM(B2:E2)", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { loadCsv("Documents/Budget_2026.csv"); filePath = "Documents/Budget_2026.csv" }) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Reload CSV", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = {
                val csv = (0 until ROWS).joinToString("\n") { r ->
                    (0 until COLS).joinToString(",") { c -> cells[r * COLS + c] }
                }
                if (vm.fs.writeText(filePath, csv)) {
                    vm.bumpFsVersion()
                    vm.showToast("Saved $filePath")
                }
            }) {
                Icon(Icons.Rounded.Save, contentDescription = "Save CSV", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = glass.divider)

        // Grid
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
        ) {
            Column {
                // Header row
                Row {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(28.dp)
                            .background(glass.cardBg)
                            .border(0.5.dp, glass.divider)
                    )
                    colLabels.forEach { label ->
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .height(28.dp)
                                .background(glass.cardBg)
                                .border(0.5.dp, glass.divider),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                for (r in 0 until ROWS) {
                    Row {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(30.dp)
                                .background(glass.cardBg)
                                .border(0.5.dp, glass.divider),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${r + 1}", style = MaterialTheme.typography.labelSmall)
                        }
                        for (c in 0 until COLS) {
                            val isSel = r == selectedRow && c == selectedCol
                            val raw = cells[r * COLS + c]
                            val display = evaluateCell(raw)
                            Box(
                                modifier = Modifier
                                    .width(92.dp)
                                    .height(30.dp)
                                    .background(if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent)
                                    .border(if (isSel) 1.5.dp else 0.5.dp, if (isSel) MaterialTheme.colorScheme.primary else glass.divider)
                                    .clickable {
                                        selectedRow = r
                                        selectedCol = c
                                        formulaInput = raw
                                    }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = display,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseRangeValues(range: String, cells: List<String>, depth: Int): List<Double> {
    val parts = range.split(':')
    if (parts.size != 2) return emptyList()
    val start = parseCellRef(parts[0]) ?: return emptyList()
    val end = parseCellRef(parts[1]) ?: return emptyList()
    val out = mutableListOf<Double>()
    val rMin = minOf(start.first, end.first).coerceIn(0, ROWS - 1)
    val rMax = maxOf(start.first, end.first).coerceIn(0, ROWS - 1)
    val cMin = minOf(start.second, end.second).coerceIn(0, COLS - 1)
    val cMax = maxOf(start.second, end.second).coerceIn(0, COLS - 1)
    for (r in rMin..rMax) {
        for (c in cMin..cMax) {
            val raw = cells[r * COLS + c].trim()
            if (raw.startsWith("=") && depth < 3) {
                continue
            }
            raw.toDoubleOrNull()?.let { out.add(it) }
        }
    }
    return out
}

private fun parseCellRef(ref: String): Pair<Int, Int>? {
    val clean = ref.trim().uppercase()
    if (clean.length < 2) return null
    val col = clean[0] - 'A'
    val row = clean.drop(1).toIntOrNull()?.minus(1) ?: return null
    if (col !in 0 until COLS || row !in 0 until ROWS) return null
    return row to col
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.2f", value)
