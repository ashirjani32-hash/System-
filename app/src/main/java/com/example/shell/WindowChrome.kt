package com.example.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.model.AppCatalog
import com.example.core.model.SnapMode
import com.example.core.model.WindowState
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import kotlin.math.roundToInt

@Composable
fun FloatingWindowFrame(
    window: WindowState,
    isFocused: Boolean,
    areaWidthDp: Float,
    areaHeightDp: Float,
    onFocus: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onSnap: (SnapMode) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val glass = LocalWinGlass.current
    val density = LocalDensity.current
    val meta = AppCatalog.byId[window.appId]
    val latestWin by rememberUpdatedState(window)
    val latestMaxW by rememberUpdatedState(areaWidthDp)
    val latestMaxH by rememberUpdatedState(areaHeightDp)

    val (effX, effY, effW, effH) = when (window.snapMode) {
        SnapMode.MAXIMIZED -> Quad(0f, 0f, areaWidthDp, areaHeightDp)
        SnapMode.LEFT -> Quad(0f, 0f, areaWidthDp * 0.5f, areaHeightDp)
        SnapMode.RIGHT -> Quad(areaWidthDp * 0.5f, 0f, areaWidthDp * 0.5f, areaHeightDp)
        SnapMode.NONE -> Quad(
            window.xDp.coerceIn(-window.widthDp + 110f, (areaWidthDp - 80f).coerceAtLeast(0f)),
            window.yDp.coerceIn(0f, (areaHeightDp - 44f).coerceAtLeast(0f)),
            window.widthDp.coerceIn(260f, areaWidthDp.coerceAtLeast(280f)),
            window.heightDp.coerceIn(190f, areaHeightDp.coerceAtLeast(200f))
        )
    }

    val cornerRadius = if (window.snapMode == SnapMode.MAXIMIZED) 0.dp else 12.dp
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) glass.windowBorderActive else glass.windowBorder,
        label = "window_border"
    )
    val elevation = if (isFocused && window.snapMode == SnapMode.NONE) 14.dp else 6.dp

    val xPx = with(density) { effX.dp.toPx() }.roundToInt()
    val yPx = with(density) { effY.dp.toPx() }.roundToInt()

    Surface(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset { IntOffset(xPx, yPx) }
            .width(effW.dp)
            .height(effH.dp)
            .shadow(elevation, RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFocus
            )
            .testTag("window_${window.appId.name.lowercase()}"),
        shape = RoundedCornerShape(cornerRadius),
        color = glass.windowBg,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(glass.windowTitleBarBg)
                        .pointerInput(window.instanceId) {
                            detectTapGestures(
                                onTap = { onFocus() },
                                onDoubleTap = { onSnap(SnapMode.MAXIMIZED) }
                            )
                        }
                        .pointerInput(window.instanceId) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (latestWin.snapMode == SnapMode.NONE) {
                                        val dxDp = dragAmount.x / density.density
                                        val dyDp = dragAmount.y / density.density
                                        onMove(latestWin.xDp + dxDp, latestWin.yDp + dyDp)
                                    }
                                }
                            )
                        }
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(
                                (meta?.tint ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.2f),
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = meta?.icon ?: Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = meta?.tint ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSnap(SnapMode.LEFT) },
                            modifier = Modifier.testTag("btn_snap_left_${window.appId.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.desc_window_snap_left),
                                tint = if (window.snapMode == SnapMode.LEFT) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSnap(SnapMode.RIGHT) },
                            modifier = Modifier.testTag("btn_snap_right_${window.appId.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.desc_window_snap_right),
                                tint = if (window.snapMode == SnapMode.RIGHT) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier.testTag("btn_minimize_${window.appId.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.desc_window_minimize),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSnap(SnapMode.MAXIMIZED) },
                            modifier = Modifier.testTag("btn_maximize_${window.appId.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = if (window.snapMode == SnapMode.MAXIMIZED)
                                    Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                contentDescription = stringResource(R.string.desc_window_maximize),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("btn_close_${window.appId.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.desc_window_close),
                                tint = WinDanger,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(glass.divider)
                )

                // App content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            // Bottom-right resize handle for floating windows
            if (window.snapMode == SnapMode.NONE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .pointerInput(window.instanceId) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    onResize(
                                        (latestWin.widthDp + dxDp).coerceIn(260f, latestMaxW),
                                        (latestWin.heightDp + dyDp).coerceIn(190f, latestMaxH)
                                    )
                                }
                            )
                        }
                        .testTag("resize_handle_${window.appId.name.lowercase()}"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SouthEast,
                        contentDescription = stringResource(R.string.desc_window_resize),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .padding(2.dp)
                            .size(13.dp)
                    )
                }
            }
        }
    }
}

private data class Quad(val x: Float, val y: Float, val w: Float, val h: Float)
