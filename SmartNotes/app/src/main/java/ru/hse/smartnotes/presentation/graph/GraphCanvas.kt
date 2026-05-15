package ru.hse.smartnotes.presentation.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

data class Viewport(
    val scale: Float = 1f,
    val pan: Offset = Offset.Zero
)

@Composable
fun GraphCanvas(
    nodePositions: Map<Long, Offset>,
    edges: List<Triple<Long, Long, String>>, // (from,to,typeLabel)
    selectedId: Long?,
    showLabels: Boolean,
    labels: Map<Long, String>,
    resetSignal: Int,
    centerOnNodeId: Long?,
    centerSignal: Int,
    zoomInSignal: Int,
    zoomOutSignal: Int,
    onNodeTap: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewport by remember { mutableStateOf(Viewport(scale = 1f, pan = Offset.Zero)) }

    // reset
    LaunchedEffect(resetSignal) {
        viewport = Viewport(scale = 1f, pan = Offset.Zero)
    }

    // center request (applied inside draw where size is known)
    var pendingCenter by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(centerSignal, centerOnNodeId) {
        pendingCenter = centerOnNodeId
    }

    // zoom buttons (applied inside draw where size is known)
    var pendingZoomDelta by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(zoomInSignal) { pendingZoomDelta = +1f }
    LaunchedEffect(zoomOutSignal) { pendingZoomDelta = -1f }

    val screenPos = remember { mutableStateMapOf<Long, Offset>() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (viewport.scale * zoom).coerceIn(0.6f, 3.0f)
                    viewport = viewport.copy(scale = newScale, pan = viewport.pan + pan)
                }
            }
            .pointerInput(nodePositions, viewport) {
                detectTapGestures { tap ->
                    val hit = findHitNode(screenPos, tap, radius = 26f)
                    if (hit != null) onNodeTap(hit)
                }
            }
    ) {
        // apply pending zoom (zoom around center of canvas)
        val dz = pendingZoomDelta
        if (dz != null) {
            val factor = if (dz > 0) 1.15f else 0.87f
            val newScale = (viewport.scale * factor).coerceIn(0.6f, 3.0f)

            val cx = size.width / 2f
            val cy = size.height / 2f
            // Keep center stable during zoom: adjust pan accordingly
            val center = Offset(cx, cy)
            val oldScale = viewport.scale
            val oldPan = viewport.pan
            val worldAtCenter = (center - oldPan) / oldScale
            val newPan = center - worldAtCenter * newScale

            viewport = viewport.copy(scale = newScale, pan = newPan)
            pendingZoomDelta = null
        }

        // apply centering if requested
        val centerId = pendingCenter
        if (centerId != null) {
            val world = nodePositions[centerId]
            if (world != null) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                viewport = viewport.copy(
                    pan = Offset(cx, cy) - (world * viewport.scale)
                )
            }
            pendingCenter = null
        }

        screenPos.clear()
        for ((id, pos) in nodePositions) {
            screenPos[id] = toScreen(pos, viewport)
        }

        drawEdges(edges, screenPos, selectedId)
        drawNodes(screenPos, selectedId, showLabels, labels)
    }
}

private fun toScreen(world: Offset, vp: Viewport): Offset =
    (world * vp.scale) + vp.pan

private fun DrawScope.drawEdges(
    edges: List<Triple<Long, Long, String>>,
    pos: Map<Long, Offset>,
    selectedId: Long?
) {
    for ((a, b, type) in edges) {
        val p1 = pos[a] ?: continue
        val p2 = pos[b] ?: continue

        val isSelectedEdge = selectedId != null && (a == selectedId || b == selectedId)
        val alpha = if (isSelectedEdge) 0.70f else 0.18f
        val stroke = when (type) {
            "HYPERLINK" -> if (isSelectedEdge) 3.2f else 1.6f
            else -> if (isSelectedEdge) 3.8f else 2.2f
        }

        drawLine(
            color = Color.Black.copy(alpha = alpha),
            start = p1,
            end = p2,
            strokeWidth = stroke
        )
    }
}

private fun DrawScope.drawNodes(
    pos: Map<Long, Offset>,
    selectedId: Long?,
    showLabels: Boolean,
    labels: Map<Long, String>
) {
    for ((id, p) in pos) {
        val isSelected = (id == selectedId)
        val radius = if (isSelected) 13f else 9.5f

        drawCircle(
            color = Color.Black.copy(alpha = if (isSelected) 0.95f else 0.72f),
            radius = radius,
            center = p
        )

        if (showLabels) {
            val title = labels[id].orEmpty()
            val short = if (title.length <= 14) title else title.take(14) + "…"

            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = 12.sp.toPx()
                    color = android.graphics.Color.BLACK
                    alpha = if (isSelected) 240 else 170
                }
                drawText(
                    short,
                    p.x + radius + 6f,
                    p.y - radius - 6f,
                    paint
                )
            }
        }
    }
}

private fun findHitNode(pos: Map<Long, Offset>, tap: Offset, radius: Float): Long? {
    var bestId: Long? = null
    var bestDist = Float.MAX_VALUE
    for ((id, p) in pos) {
        val d = hypot(tap.x - p.x, tap.y - p.y)
        if (d <= radius && d < bestDist) {
            bestDist = d
            bestId = id
        }
    }
    return bestId
}