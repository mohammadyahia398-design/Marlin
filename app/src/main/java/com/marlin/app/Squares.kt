package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.floor
import kotlin.math.max

const val SQUARES_MIN = 2
const val SQUARES_MAX = 60

/** A centered grid of equal squares; a cell is numbered row * cols + column. */
data class SquareGrid(val cols: Int, val rows: Int) {
    val cell: Float get() = ARTBOARD / max(cols, rows)
    val origin: Offset get() = Offset((ARTBOARD - cols * cell) / 2f, (ARTBOARD - rows * cell) / 2f)

    fun cellAt(p: Offset): Int? {
        val c = floor((p.x - origin.x) / cell).toInt()
        val r = floor((p.y - origin.y) / cell).toInt()
        return if (c in 0 until cols && r in 0 until rows) r * cols + c else null
    }

    fun corner(x: Int, y: Int): Offset = origin + Offset(x * cell, y * cell)

    private fun neighbours(i: Int): List<Int> {
        val c = i % cols
        val r = i / cols
        return listOfNotNull(
            if (c > 0) i - 1 else null,
            if (c + 1 < cols) i + 1 else null,
            if (r > 0) i - cols else null,
            if (r + 1 < rows) i + cols else null,
        )
    }

    /** Groups of cells joined by a side (touching at a corner does not join). */
    fun groups(cells: Set<Int>): List<Set<Int>> {
        val left = cells.toMutableSet()
        val out = ArrayList<Set<Int>>()
        while (left.isNotEmpty()) {
            val first = left.minOf { it }
            left.remove(first)
            val group = mutableSetOf(first)
            val queue = ArrayList<Int>()
            queue.add(first)
            while (queue.isNotEmpty()) {
                for (n in neighbours(queue.removeAt(queue.size - 1))) {
                    if (left.remove(n)) {
                        group.add(n)
                        queue.add(n)
                    }
                }
            }
            out.add(group)
        }
        return out
    }

    /**
     * The border of a group as closed loops that keep only real corners. Outer borders run
     * clockwise on screen and holes the other way, so the nonzero fill rule leaves holes open.
     */
    fun outline(group: Set<Int>): List<List<Offset>> {
        val width = cols + 1
        // Directed unit edges: start vertex to end vertices, the filled cell on the right.
        val edges = LinkedHashMap<Int, MutableList<Int>>()
        fun edge(x0: Int, y0: Int, x1: Int, y1: Int) {
            edges.getOrPut(y0 * width + x0) { ArrayList() }.add(y1 * width + x1)
        }
        fun filled(c: Int, r: Int) = c in 0 until cols && r in 0 until rows && r * cols + c in group
        for (i in group) {
            val c = i % cols
            val r = i / cols
            if (!filled(c, r - 1)) edge(c, r, c + 1, r)
            if (!filled(c + 1, r)) edge(c + 1, r, c + 1, r + 1)
            if (!filled(c, r + 1)) edge(c + 1, r + 1, c, r + 1)
            if (!filled(c - 1, r)) edge(c, r + 1, c, r)
        }
        val loops = ArrayList<List<Offset>>()
        while (edges.isNotEmpty()) {
            val start = edges.keys.first()
            val path = ArrayList<Int>()
            var from = start
            var dx = 0
            var dy = 0
            while (true) {
                val options = edges[from] ?: break
                // Where two cells touch at a corner, turning right stays with the same cell.
                val to = options.firstOrNull {
                    it % width - from % width == -dy && it / width - from / width == dx
                } ?: options[0]
                options.remove(to)
                if (options.isEmpty()) edges.remove(from)
                path.add(from)
                dx = to % width - from % width
                dy = to / width - from / width
                from = to
                if (from == start) break
            }
            val corners = path.indices.filter { k ->
                val a = path[(k + path.size - 1) % path.size]
                val b = path[k]
                val n = path[(k + 1) % path.size]
                (b % width - a % width) != (n % width - b % width) ||
                    (b / width - a / width) != (n / width - b / width)
            }
            loops.add(corners.map { corner(path[it] % width, path[it] / width) })
        }
        return loops
    }
}
