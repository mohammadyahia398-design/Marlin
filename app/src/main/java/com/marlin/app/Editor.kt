package com.marlin.app

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min

private val PieceColors = longArrayOf(0xFF1F2937, 0xFFF59E0B, 0xFF0D9488, 0xFF7C3AED, 0xFF64748B)

/** Editor state. Screen position = world * scale + offset. */
class Editor {
    var shapes by mutableStateOf(listOf<Shape>())
        private set

    /** In selection order: the first one is the base for subtraction. */
    var selectedIds by mutableStateOf(listOf<Long>())
        private set
    var draft by mutableStateOf<Shape?>(null)
        private set
    var tool by mutableStateOf(Tool.Line)
    var multiSelect by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var snapMark by mutableStateOf<Offset?>(null)
        private set
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    var allCorners by mutableStateOf(false)
        private set

    var guidesOn by mutableStateOf(true)
        private set
    var guides by mutableStateOf(listOf<Guide>())
        private set

    private var cornerStart: Shape? = null
    private var history by mutableStateOf(listOf<List<Shape>>())
    private var moveStart = listOf<Shape>()
    private var viewSize = Size.Zero
    private var fitted = false
    private var nextId = 1L

    val canUndo: Boolean get() = history.isNotEmpty()

    /** The selected shape when exactly one is selected. */
    val single: Shape?
        get() = if (selectedIds.size == 1) shapes.firstOrNull { it.id == selectedIds[0] } else null

    val selectedShapes: List<Shape>
        get() = selectedIds.mapNotNull { id -> shapes.firstOrNull { it.id == id } }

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

    fun toggleMultiSelect() {
        multiSelect = !multiSelect
        if (multiSelect) tool = Tool.Select else selectedIds = selectedIds.takeLast(1)
        message = null
    }

    fun selectOnly(id: Long) {
        selectedIds = listOf(id)
    }

    fun addToSelection(id: Long) {
        if (id !in selectedIds) selectedIds = selectedIds + id
    }

    fun deselect(id: Long) {
        selectedIds = selectedIds - id
    }

    fun clearSelection() {
        selectedIds = emptyList()
    }

    /** radiusPx and tolPx are screen pixels (converted from dp by the caller). */
    fun hitHandle(p: Offset, radiusPx: Float): Boolean {
        val s = single ?: return false
        val toHandle = (p - s.b).getDistance()
        // On small shapes, touches nearer the center move instead of resize.
        return toHandle <= radiusPx / scale && toHandle < (p - s.center).getDistance()
    }

    fun hitTest(p: Offset, tolPx: Float): Shape? =
        shapes.lastOrNull { it.contains(p, 0f) }
            ?: shapes.lastOrNull { it.contains(p, tolPx / scale) }

    // ---- editing ----

    private fun remember() {
        history = (history + listOf(shapes)).takeLast(50)
        message = null
    }

    fun undo() {
        val last = history.lastOrNull() ?: return
        history = history.dropLast(1)
        shapes = last
        selectedIds = emptyList()
        message = null
    }

    fun beginMove() {
        remember()
        moveStart = shapes
    }

    /** total = finger travel since the move began, in world units. */
    fun moveSelected(anchorId: Long, total: Offset, snapPx: Float) {
        val anchor = moveStart.firstOrNull { it.id == anchorId } ?: return
        val others = moveStart.filter { it.id !in selectedIds }
        val tol = snapPx / scale
        val moved = anchor.moved(total)
        val snap = snapShape(moved, others, tol)
        var d = total + (snap?.shift ?: Offset.Zero)
        snapMark = snap?.point
        var found = emptyList<Guide>()
        if (snap == null && guidesOn) {
            val al = alignShape(moved, others, tol)
            if (al != null) {
                d += al.shift
                found = al.guides
            }
        }
        guides = found
        shapes = moveStart.map { if (it.id in selectedIds) it.moved(d) else it }
    }

    fun beginResize() = remember()

    fun resizeSelected(worldPoint: Offset, snapPx: Float) {
        val s = single ?: return
        val others = shapes.filter { it.id != s.id }
        val target = snapped(worldPoint, snapPx, others, if (s.kind == ShapeKind.Line) s.a else null)
        val resized = s.withEnd(target)
        // Never collapse a shape to a size that can no longer be grabbed.
        if ((resized.b - resized.a).getDistance() * scale < 12f) return
        shapes = shapes.map { if (it.id == s.id) resized else it }
    }

    // ---- corners ----

    fun toggleAllCorners() {
        allCorners = !allCorners
    }

    fun useCornerTool() {
        tool = Tool.Corner
        multiSelect = false
        selectedIds = selectedIds.takeLast(1)
        message = null
    }

    fun cornerAt(p: Offset, radiusPx: Float): Int? {
        val list = single?.cornerList ?: return null
        val i = list.indices.minByOrNull { (list[it].at - p).getDistance() } ?: return null
        return if ((list[i].at - p).getDistance() <= radiusPx / scale) i else null
    }

    fun beginCorner() {
        remember()
        cornerStart = single
    }

    /** Dragging from a corner toward the middle of the shape rounds it; dragging back sharpens it. */
    fun dragCorner(index: Int, travel: Offset) {
        val s = cornerStart ?: return
        val corner = s.cornerList.getOrNull(index) ?: return
        val inward = s.center - corner.at
        val len = inward.getDistance()
        val amount = if (len < 0.001f) {
            travel.getDistance()
        } else {
            (travel.x * inward.x + travel.y * inward.y) / len
        }
        val radius = ((s.corners[index] ?: 0f).coerceAtMost(corner.maxRadius) + amount * 1.5f)
            .coerceAtLeast(0f)
        val targets = if (allCorners) s.cornerList.indices.toList() else listOf(index)
        val updated = s.corners + targets.associateWith { radius.coerceAtMost(s.cornerList[it].maxRadius) }
        shapes = shapes.map { if (it.id == s.id) s.copy(corners = updated) else it }
    }

    fun sharpenCorners() {
        val s = single ?: return
        if (s.corners.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id == s.id) s.copy(corners = emptyMap()) else it }
    }

    fun toggleGuides() {
        guidesOn = !guidesOn
        guides = emptyList()
    }

    fun endGesture() {
        snapMark = null
        guides = emptyList()
    }

    // ---- repeat, mirror, numbers ----

    /** Union of the selected shapes' outlines, or null with nothing selected. */
    fun selectionBounds(): RectF? {
        val list = selectedShapes
        if (list.isEmpty()) return null
        val out = RectF(boundsOf(list[0].path))
        for (s in list.drop(1)) out.union(boundsOf(s.path))
        return out
    }

    /** The selection becomes [n] copies placed round a ring (VectorCraft's radial repeat). */
    fun radialRepeat(n: Int, radius: Float, start: Float, end: Float, cx: Float, cy: Float) {
        val source = selectedShapes
        val bounds = selectionBounds() ?: return
        if (n < 1 || n > 100) {
            message = "عدد النسخ من 1 إلى 100"
            return
        }
        if (n * source.size > 400) {
            message = "العدد كبير: قلّل النسخ أو الأشكال"
            return
        }
        val matrices = radialMatrices(bounds, n, radius, cx, cy, start, end)
        remember()
        val copies = ArrayList<Shape>()
        for (m in matrices) for (s in source) copies.add(transformedCopy(nextId++, s, m))
        val at = shapes.indexOfFirst { it.id in selectedIds }
        val rest = shapes.filter { it.id !in selectedIds }
        shapes = rest.take(at) + copies + rest.drop(at)
        selectedIds = copies.map { it.id }
        multiSelect = false
    }

    /** Keeps the selection and adds its reflection across an axis. */
    fun mirrorRepeat(angle: Float, cx: Float, cy: Float) {
        val source = selectedShapes
        if (source.isEmpty()) return
        val m = mirrorMatrix(cx, cy, angle)
        remember()
        val copies = source.map { transformedCopy(nextId++, it, m) }
        shapes = shapes + copies
        selectedIds = source.map { it.id } + copies.map { it.id }
        multiSelect = false
    }

    /** Sets position and size of the single selected shape from typed numbers. */
    fun setBox(values: List<Float>) {
        val s = single ?: return
        val updated = s.withBox(values)
        if (updated == null) {
            message = "قيم غير صالحة"
            return
        }
        remember()
        shapes = shapes.map { if (it.id == s.id) updated else it }
    }

    /** Replaces the whole drawing (opening a project). Undo brings the old drawing back. */
    fun loadProject(list: List<Shape>) {
        remember()
        shapes = list
        selectedIds = emptyList()
        multiSelect = false
        draft = null
        // Only ever grows, so ids restored by undo can never collide with new ones.
        nextId = maxOf(nextId, (list.maxOfOrNull { it.id } ?: 0L) + 1L)
        fit()
    }

    /** Turns the selection about the center of its bounds; positive is clockwise on screen. */
    fun rotateSelected(deg: Float) {
        if (deg % 360f == 0f) return
        val b = selectionBounds() ?: return
        val m = Matrix()
        m.setRotate(deg, b.centerX(), b.centerY())
        applyToSelection(m, keepSquare = false)
    }

    /** Reflects the selection across the vertical axis (horizontal = true) or the horizontal one. */
    fun flipSelected(horizontal: Boolean) {
        val b = selectionBounds() ?: return
        val m = Matrix()
        if (horizontal) {
            m.setScale(-1f, 1f, b.centerX(), b.centerY())
        } else {
            m.setScale(1f, -1f, b.centerX(), b.centerY())
        }
        applyToSelection(m, keepSquare = true)
    }

    private fun applyToSelection(m: Matrix, keepSquare: Boolean) {
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id in ids) transformInPlace(it, m, keepSquare) else it }
    }

    fun deleteSelected() {
        if (selectedIds.isEmpty()) return
        remember()
        shapes = shapes.filter { it.id !in selectedIds }
        selectedIds = emptyList()
    }

    fun duplicateSelected() {
        val source = selectedShapes
        if (source.isEmpty()) return
        remember()
        val copies = source.map { it.moved(Offset(40f, 40f)).copy(id = nextId++) }
        shapes = shapes + copies
        selectedIds = copies.map { it.id }
    }

    fun cycleStyle() {
        val targets = selectedShapes.filter { it.kind != ShapeKind.Line }
        val first = targets.firstOrNull() ?: return
        remember()
        val next = PaintStyle.entries[(first.style.ordinal + 1) % PaintStyle.entries.size]
        val ids = targets.map { it.id }
        shapes = shapes.map { if (it.id in ids) it.copy(style = next) else it }
    }

    fun combine(type: BoolOp) {
        val source = selectedShapes
        if (source.size < 2) return
        if (type == BoolOp.Split && source.size > 4) {
            message = "التقسيم يعمل على 4 أشكال كحد أقصى"
            return
        }
        val results = combinePaths(source.map { it.path }, type)
        if (results == null) {
            message = "تعذّرت العملية، حرّك أحد الأشكال قليلًا وأعد المحاولة"
            return
        }
        if (results.isEmpty()) {
            message = "النتيجة فارغة: تأكد من تداخل الأشكال"
            return
        }
        remember()
        val base = source.first()
        val style = if (base.kind == ShapeKind.Line) PaintStyle.Fill else base.style
        val created = results.mapIndexed { i, path ->
            val color = if (type == BoolOp.Split) PieceColors[i % PieceColors.size] else base.color
            customShape(nextId++, path, style, color)
        }
        val at = shapes.indexOfFirst { it.id in selectedIds }
        val rest = shapes.filter { it.id !in selectedIds }
        shapes = rest.take(at) + created + rest.drop(at)
        selectedIds = if (type == BoolOp.Split) emptyList() else created.map { it.id }
        multiSelect = false
        if (type == BoolOp.Split) message = "تم التقسيم: حرّك أو احذف أي قطعة"
    }

    // ---- drawing ----

    /** Priority: shape points and edges, then 15-degree line angles, then alignment guides. */
    private fun snapped(
        p: Offset,
        snapPx: Float,
        others: List<Shape> = shapes,
        lineFrom: Offset? = null,
    ): Offset {
        val tol = snapPx / scale
        val snap = snapPoint(p, others, tol)
        snapMark = snap?.point
        if (snap != null) {
            guides = emptyList()
            return snap.point
        }
        if (lineFrom != null) {
            val ang = angleSnap(lineFrom, p)
            if (ang != null) {
                guides = emptyList()
                return ang
            }
        }
        val al = if (guidesOn) alignPoint(p, others, tol) else null
        guides = al?.guides ?: emptyList()
        return if (al != null) p + al.shift else p
    }

    fun beginDraw(t: Tool, p: Offset, snapPx: Float) {
        val kind = when (t) {
            Tool.Circle -> ShapeKind.Circle
            Tool.Square -> ShapeKind.Square
            Tool.Line -> ShapeKind.Line
            Tool.Select, Tool.Corner -> return
        }
        selectedIds = emptyList()
        multiSelect = false
        val start = snapped(p, snapPx)
        draft = Shape(0L, kind, start, start)
    }

    fun updateDraw(p: Offset, snapPx: Float) {
        val d = draft ?: return
        draft = d.withEnd(snapped(p, snapPx, shapes, if (d.kind == ShapeKind.Line) d.a else null))
    }

    fun cancelDraw() {
        draft = null
    }

    /** A tap (no real drag) selects the shape under the finger instead of drawing. */
    fun endDraw(slopPx: Float, tolPx: Float) {
        val d = draft ?: return
        draft = null
        if ((d.b - d.a).getDistance() * scale < slopPx) {
            val hit = hitTest(d.a, tolPx) ?: return
            selectedIds = listOf(hit.id)
        } else {
            remember()
            val s = d.copy(id = nextId++)
            shapes = shapes + s
            selectedIds = listOf(s.id)
            if (s.kind == ShapeKind.Line) closeLoop(s)
        }
        tool = Tool.Select
    }

    private fun closeLoop(last: Shape) {
        val lines = shapes.filter { it.kind == ShapeKind.Line }
        val (used, corners) = findLoop(lines, last) ?: return
        val outline = polygon(corners)
        if (isSliver(outline)) return
        val ids = used.map { it.id } + last.id
        val closed = customShape(nextId++, outline, PaintStyle.Fill, SHAPE_COLOR)
        shapes = shapes.filter { it.id !in ids } + closed
        selectedIds = listOf(closed.id)
        message = "أُغلقت الخطوط وصارت شكلًا واحدًا"
    }
}
