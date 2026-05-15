package ru.hse.smartnotes.presentation.graph.layout

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

interface LayoutStrategy {
    fun layout(
        nodeIds: List<Long>,
        edges: List<Pair<Long, Long>>,
        width: Float,
        height: Float,
        focusId: Long? = null
    ): Map<Long, Offset>
}

class SpiralLayoutStrategy : LayoutStrategy {
    override fun layout(
        nodeIds: List<Long>,
        edges: List<Pair<Long, Long>>,
        width: Float,
        height: Float,
        focusId: Long?
    ): Map<Long, Offset> {
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val cx = w / 2f
        val cy = h / 2f

        val n = nodeIds.size.coerceAtLeast(1)
        val maxR = min(w, h) * 0.40f

        val degree = HashMap<Long, Int>()
        for ((a, b) in edges) {
            degree[a] = (degree[a] ?: 0) + 1
            degree[b] = (degree[b] ?: 0) + 1
        }

        val ordered = nodeIds.sortedWith(compareByDescending<Long> { degree[it] ?: 0 }.thenBy { it })

        val out = LinkedHashMap<Long, Offset>(n)
        for ((i, id) in ordered.withIndex()) {
            val t = i.toFloat() / n.toFloat()
            val r = maxR * sqrt(t)
            val angle = (i.toFloat() * 0.85f)
            val x = cx + r * cos(angle)
            val y = cy + r * sin(angle)
            out[id] = Offset(x, y)
        }
        return out
    }
}

class RadialFocusLayoutStrategy : LayoutStrategy {
    override fun layout(
        nodeIds: List<Long>,
        edges: List<Pair<Long, Long>>,
        width: Float,
        height: Float,
        focusId: Long?
    ): Map<Long, Offset> {
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val cx = w / 2f
        val cy = h / 2f

        val focus = focusId ?: nodeIds.firstOrNull() ?: return emptyMap()

        val neighbors = HashSet<Long>()
        for ((a, b) in edges) {
            if (a == focus) neighbors.add(b)
            if (b == focus) neighbors.add(a)
        }

        val out = LinkedHashMap<Long, Offset>(nodeIds.size)
        out[focus] = Offset(cx, cy)

        val ring1 = neighbors.toList().sorted()
        val remaining = nodeIds.filter { it != focus && it !in neighbors }.sorted()

        val r1 = min(w, h) * 0.22f
        for ((i, id) in ring1.withIndex()) {
            val ang = (2.0 * Math.PI * i / ring1.size.coerceAtLeast(1)).toFloat()
            out[id] = Offset(cx + r1 * cos(ang), cy + r1 * sin(ang))
        }

        val r2 = min(w, h) * 0.36f
        for ((i, id) in remaining.withIndex()) {
            val ang = (2.0 * Math.PI * i / remaining.size.coerceAtLeast(1)).toFloat()
            out[id] = Offset(cx + r2 * cos(ang), cy + r2 * sin(ang))
        }

        return out
    }
}