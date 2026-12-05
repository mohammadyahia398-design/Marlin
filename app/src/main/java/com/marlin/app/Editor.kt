package com.marlin.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min

/** Editor state. Screen position = world * scale + offset. */
class Editor {
    var shapes by mutableStateOf(listOf<Shape>())
        private set
    var selectedId by mutableStateOf<Long?>(null)
        private set
    var draft by mutableStateOf<Shape?>(null)
        private set
    var tool by mutableStateOf(Tool.Select)
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    private var viewSize = Size.Zero
    private var fitted = false
    private var nextId = 1L

    val selected: Shape? get() = shapes.firstOrNull { it.id == selectedId }

    fun toWorld(p: Offset): Offset = Offset((p.x - offset.x) / scale, (p.y - offset.y) / scale)

    // ---- view ----

    fun onViewSize(size: Size) {
        if (size.width <= 0f || size.height <= 0f) return
        viewSize = size
        if (!fitted) {
            fitted = true
            fit()
        }
    }

    fun fit() {
        if (viewSize.width <= 0f) return
        val s = min(viewSize.width, viewSize.height) * 0.9f / ARTBOARD
        scale = s
        offset = Offset(
            (viewSize.width - ARTBOARD * s) / 2f,
            (viewSize.height - ARTBOARD * s) / 2f,
        )
    }

    fun zoomPan(zoom: Float, pan: Offset, centroid: Offset) {
        val newScale = (scale * zoom).coerceIn(0.05f, 30f)
        val z = newScale / scale
        offset = Offset(
            centroid.x + pan.x - (centroid.x - offset.x) * z,
            centroid.y + pan.y - (centroid.y - offset.y) * z,
        )
        scale = newScale
    }

    fun pan(delta: Offset) {
        offset = Offset(offset.x + delta.x, offset.y + delta.y)
    }

    // ---- selection ----

    fun select(id: Long?) {
        selectedId = id
    }

    fun hitHandle(p: Offset): Boolean {
        val s = selected ?: return false
        return (p - s.b).getDistance() <= 28f / scale
    }

    fun hitTest(p: Offset): Shape? {
        val tol = 14f / scale
        return shapes.lastOrNull { it.contains(p, tol) }
    }

    fun moveSelected(worldDelta: Offset) {
        val id = selectedId ?: return
        shapes = shapes.map { if (it.id == id) it.moved(worldDelta) else it }
    }

    fun resizeSelected(worldPoint: Offset) {
        val id = selectedId ?: return
        shapes = shapes.map { if (it.id == id) it.withEnd(worldPoint) else it }
    }

    fun deleteSelected() {
        val id = selectedId ?: return
        shapes = shapes.filter { it.id != id }
        selectedId = null
    }

    // ---- drawing ----

    fun beginDraw(t: Tool, p: Offset) {
        val kind = when (t) {
            Tool.Circle -> ShapeKind.Circle
            Tool.Square -> ShapeKind.Square
            Tool.Line -> ShapeKind.Line
            Tool.Select -> return
        }
        selectedId = null
        draft = Shape(0L, kind, p, p)
    }

    fun updateDraw(p: Offset) {
        draft = draft?.withEnd(p)
    }

    fun cancelDraw() {
        draft = null
    }

    fun endDraw() {
        val d = draft ?: return
        draft = null
        if ((d.b - d.a).getDistance() * scale < 6f) return
        val s = d.copy(id = nextId++)
        shapes = shapes + s
        selectedId = s.id
    }
}
