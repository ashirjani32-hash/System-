package com.example.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.WinDanger
import com.example.ui.theme.WinSuccess
import kotlin.random.Random

private const val MINE_ROWS = 7
private const val MINE_COLS = 9
private const val MINE_COUNT = 10

private data class MineCell(
    val isMine: Boolean = false,
    val revealed: Boolean = false,
    val flagged: Boolean = false,
    val adjacent: Int = 0
)

private fun generateBoard(): List<List<MineCell>> {
    val mines = mutableSetOf<Pair<Int, Int>>()
    while (mines.size < MINE_COUNT) {
        mines.add(Random.nextInt(MINE_ROWS) to Random.nextInt(MINE_COLS))
    }
    return List(MINE_ROWS) { r ->
        List(MINE_COLS) { c ->
            val adj = (-1..1).sumOf { dr ->
                (-1..1).count { dc -> (dr != 0 || dc != 0) && (r + dr to c + dc) in mines }
            }
            MineCell(isMine = (r to c) in mines, adjacent = adj)
        }
    }
}

@Composable
fun MinesweeperApp() {
    var board by remember { mutableStateOf(generateBoard()) }
    var flagMode by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }
    var flagsPlaced by remember { mutableIntStateOf(0) }

    fun reset() {
        board = generateBoard()
        gameOver = false
        won = false
        flagsPlaced = 0
    }

    fun revealCell(r: Int, c: Int) {
        if (gameOver || won) return
        val cell = board[r][c]
        if (cell.revealed) return
        if (flagMode) {
            val next = board.mapIndexed { ri, row ->
                row.mapIndexed { ci, mc ->
                    if (ri == r && ci == c) mc.copy(flagged = !mc.flagged) else mc
                }
            }
            board = next
            flagsPlaced = next.flatten().count { it.flagged }
            return
        }
        if (cell.flagged) return
        if (cell.isMine) {
            board = board.map { row -> row.map { if (it.isMine) it.copy(revealed = true) else it } }
            gameOver = true
            return
        }
        val mutable = board.map { it.toMutableList() }
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(r to c)
        while (queue.isNotEmpty()) {
            val (cr, cc) = queue.removeFirst()
            if (cr !in 0 until MINE_ROWS || cc !in 0 until MINE_COLS) continue
            val mc = mutable[cr][cc]
            if (mc.revealed || mc.flagged || mc.isMine) continue
            mutable[cr][cc] = mc.copy(revealed = true)
            if (mc.adjacent == 0) {
                for (dr in -1..1) for (dc in -1..1) queue.add(cr + dr to cc + dc)
            }
        }
        board = mutable.map { it.toList() }
        val unrevealedSafe = board.flatten().count { !it.isMine && !it.revealed }
        if (unrevealedSafe == 0) won = true
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    won -> "You Won!"
                    gameOver -> "Boom! Game Over"
                    else -> "Mines: ${MINE_COUNT - flagsPlaced}"
                },
                style = MaterialTheme.typography.titleSmall,
                color = when {
                    won -> WinSuccess
                    gameOver -> WinDanger
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { flagMode = !flagMode }) {
                    Text(if (flagMode) "Flag: ON" else "Flag: OFF")
                }
                Button(onClick = { reset() }) { Text("New Game") }
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            for (r in 0 until MINE_ROWS) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    for (c in 0 until MINE_COLS) {
                        val mc = board[r][c]
                        val bg = when {
                            mc.revealed && mc.isMine -> WinDanger
                            mc.revealed -> Color(0x2894A3B8)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bg, RoundedCornerShape(4.dp))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .clickable { revealCell(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            val label = when {
                                mc.revealed && mc.isMine -> "✕"
                                mc.revealed && mc.adjacent > 0 -> mc.adjacent.toString()
                                mc.flagged -> "⚑"
                                else -> ""
                            }
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = when {
                                    mc.flagged -> WinDanger
                                    mc.adjacent == 1 -> Color(0xFF38BDF8)
                                    mc.adjacent == 2 -> Color(0xFF22C55E)
                                    mc.adjacent >= 3 -> WinDanger
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
