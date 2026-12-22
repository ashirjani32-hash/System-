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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

fun evalSafeExpression(exprRaw: String): Double? = runCatching {
    val expr = exprRaw.replace("×", "*").replace("÷", "/").replace(" ", "")
    var pos = -1
    var ch = -1
    fun nextChar() { ch = if (++pos < expr.length) expr[pos].code else -1 }
    fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) { nextChar(); return true }
        return false
    }
    lateinit var parseExpr: () -> Double
    lateinit var parseTerm: () -> Double
    lateinit var parseFactor: () -> Double
    parseFactor = {
        if (eat('+'.code)) parseFactor()
        else if (eat('-'.code)) -parseFactor()
        else {
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpr()
                eat(')'.code)
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = expr.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = expr.substring(startPos, pos).lowercase()
                x = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(x)
                    "sin" -> sin(Math.toRadians(x))
                    "cos" -> cos(Math.toRadians(x))
                    else -> throw IllegalArgumentException("Unknown func: $func")
                }
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            x
        }
    }
    parseTerm = {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> x /= parseFactor()
                else -> break
            }
        }
        x
    }
    parseExpr = {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> break
            }
        }
        x
    }
    nextChar()
    val res = parseExpr()
    if (pos < expr.length || res.isNaN() || res.isInfinite()) null else res
}.getOrNull()

@Composable
fun CalculatorApp() {
    val glass = LocalWinGlass.current
    var expr by remember { mutableStateOf("") }
    var display by remember { mutableStateOf("0") }
    var scientific by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }

    fun press(key: String) {
        when (key) {
            "C" -> { expr = ""; display = "0" }
            "⌫" -> { expr = expr.dropLast(1); display = expr.ifEmpty { "0" } }
            "=" -> {
                val res = evalSafeExpression(expr)
                if (res != null) {
                    val out = if (res % 1.0 == 0.0) res.toLong().toString() else String.format("%.6f", res).trimEnd('0').trimEnd('.')
                    history.add(0, "$expr = $out")
                    display = out
                    expr = out
                } else display = "Error"
            }
            else -> {
                expr += key
                display = expr
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (history.isNotEmpty()) history.first() else "Standard",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (scientific) "SCI" else "STD",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { scientific = !scientific }.padding(6.dp)
            )
        }
        Text(
            text = display,
            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFontFamily, textAlign = TextAlign.End),
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().background(glass.cardBg, RoundedCornerShape(8.dp)).padding(10.dp).testTag("calc_display")
        )
        Spacer(Modifier.height(6.dp))
        val rows = if (scientific) {
            listOf(
                listOf("sqrt(", "sin(", "cos(", "^", "C"),
                listOf("7", "8", "9", "÷", "("),
                listOf("4", "5", "6", "×", ")"),
                listOf("1", "2", "3", "-", "⌫"),
                listOf("0", ".", "=", "+")
            )
        } else {
            listOf(
                listOf("C", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "⌫", "=")
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { key ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { press(key) },
                            color = if (key == "=") MaterialTheme.colorScheme.primary else glass.cardBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Text(
                                    text = key,
                                    color = if (key == "=") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClockApp() {
    val glass = LocalWinGlass.current
    var tab by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    var timerRunning by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(60) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swElapsedMs += 100L
        }
    }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec--
            if (timerSec == 0) timerRunning = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("World Clock") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Stopwatch") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Timer") })
        }
        when (tab) {
            0 -> {
                val zones = listOf("Local" to TimeZone.getDefault().id, "London" to "Europe/London", "New York" to "America/New_York", "Tokyo" to "Asia/Tokyo", "Karachi" to "Asia/Karachi")
                LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(zones) { (city, tzId) ->
                        val fmt = SimpleDateFormat("HH:mm:ss  •  EEE, MMM d", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone(tzId)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = glass.cardBg, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(city, style = MaterialTheme.typography.titleSmall)
                                Text(fmt.format(Date(nowMs)), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                            }
                        }
                    }
                }
            }
            1 -> {
                val sec = swElapsedMs / 1000
                val tenths = (swElapsedMs % 1000) / 100
                val display = String.format("%02d:%02d.%d", sec / 60, sec % 60, tenths)
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(display, style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { swRunning = !swRunning }) { Text(if (swRunning) "Pause" else "Start") }
                        OutlinedButton(onClick = { if (swElapsedMs > 0) laps.add(0, display) }) { Text("Lap") }
                        OutlinedButton(onClick = { swRunning = false; swElapsedMs = 0L; laps.clear() }) { Text("Reset") }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(laps) { lap ->
                            Text("Lap: $lap", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
            2 -> {
                val display = String.format("%02d:%02d", timerSec / 60, timerSec % 60)
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(display, style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { timerSec += 30 }) { Text("+30s") }
                        OutlinedButton(onClick = { timerSec += 60 }) { Text("+1m") }
                        Button(onClick = { if (timerSec > 0) timerRunning = !timerRunning }) { Text(if (timerRunning) "Pause" else "Start") }
                        OutlinedButton(onClick = { timerRunning = false; timerSec = 60 }) { Text("Reset") }
                    }
                }
            }
        }
    }
}
