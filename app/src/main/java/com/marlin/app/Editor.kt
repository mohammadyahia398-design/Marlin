package com.marlin.app

import androidx.compose.runtime.mutableIntStateOf
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Path as APath
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val PieceColors = longArrayOf(0xFF1F2937, 0xFFF59E0B, 0xFF0D9488, 0xFF7C3AED, 0xFF64748B)

const val CANVAS_WHITE = 0xFFFFFFFFL

/** Editor state. Screen position = offset + turn(viewAngle, world * scale). */
class Editor {
    private var shapesState by mutableStateOf(listOf<Shape>())

    /** Every change passes through [settle]: new art lands in the current layer and the list stays in layer order. */
    var shapes: List<Shape>
        get() = shapesState
        set(v) {
            val old = shapesState
            shapesState = settle(v)
            if (!lpBusy) lpWatch(old, shapesState)
        }

    /** Live Paint groups whose ink moved while the faces stayed: they are cut again once the finger lifts. */
    private val lpStale = HashSet<Long>()
    private var lpBusy = false

    /** The artboards, left to right. The first is the one every drawing starts with. */
    var boards by mutableStateOf(DEFAULT_BOARDS)

    /** Index of the board that is fitted, exported by default and shown as current. */
    var activeBoard by mutableStateOf(0)
        private set

    /** In selection order: the first one is the base for subtraction. */
    var selectedIds by mutableStateOf(listOf<Long>())
        internal set
    /** The key object of Align: the shape the others line up with; it stays still. */
    var keyId by mutableStateOf<Long?>(null)
        private set
    var draft by mutableStateOf<Shape?>(null)
        private set
    /** Shows the size label under the selection and while drawing. */
    var showDims by mutableStateOf(true)
    var tool by mutableStateOf(Tool.Line)
    val pick = PickState()
    var multiSelect by mutableStateOf(false)
        private set
    /** The app's resources: set by the screen, so the messages this editor says come from `strings.xml`. */
    var res: android.content.res.Resources? = null

    /** The string [id] formatted with [a]; with no arguments it is read as it is, so a «%» in it stays. */
    fun str(id: Int, vararg a: Any): String {
        val r = res ?: return ""
        return if (a.isEmpty()) r.getString(id) else r.getString(id, *a)
    }

    private var messageText by mutableStateOf<String?>(null)

    /** Grows with every message, so the same words said again show again. */
    var messageStamp by mutableIntStateOf(0)
        private set
    var message: String?
        get() = messageText
        internal set(value) {
            messageText = value
            if (value != null) messageStamp++
        }

    /** True while three or more fingers are down: they are a gesture, not a pinch. */
    var holdView = false

    /** The copy and paste menu that three fingers swiping down open. */
    var clipMenu by mutableStateOf(false)

    /** The dragged color and where it is on the screen; null while nothing is dragged. */
    var colorDragAt by mutableStateOf<Offset?>(null)
    var colorDragColor = 0L

    /** Where the canvas sits on the screen, for the drop. */
    var canvasOrigin = Offset.Zero
    var canvasSize = Size.Zero

    /** Two fingers move the view without zooming it. */
    var zoomLocked by mutableStateOf(false)
    var snapMark by mutableStateOf<Offset?>(null)
        private set

    /** The kind of the point [snapMark] shows, kept with its place so a stale kind is never drawn. */
    var snapKindMark by mutableStateOf<Pair<Offset, SnapKind>?>(null)

    /** Smart snap: crossings, tangents and middles besides the key points and edges. */
    var smartSnapOn by mutableStateOf(true)

    fun toggleSmartSnap() {
        smartSnapOn = !smartSnapOn
        message = if (smartSnapOn) str(R.string.ed_002) else str(R.string.ed_001)
    }
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    var allCorners by mutableStateOf(false)
        private set

    // ---- pencil ----
    var pencilWidth by mutableFloatStateOf(LINE_WIDTH)
        private set
    var pencilSmooth by mutableFloatStateOf(3f)
        private set

    /** A new stroke joins the selected shape (one shape, edited as a whole). */
    var pencilMerge by mutableStateOf(true)
        private set
    var pencilPoints by mutableStateOf(listOf<Offset>())
    /** One width multiplier per ink point (the stylus's pressure and tilt; 1 for a finger). */
    var pencilForce by mutableStateOf(listOf<Float>())
    /** The pencil follows the stylus's pressure and tilt. */
    var pencilPressureOn by mutableStateOf(true)
        private set

    /** Live preview of a path effect: shapes drawn in place of the real ones, by id. Not in the history. */
    var preview by mutableStateOf<Map<Long, Shape>>(emptyMap())
        private set

    /** Copies a dialog shows before they are made (grid repeat). Not in the history. */
    var previewExtra by mutableStateOf<List<Shape>>(emptyList())

    /** The shapes a blend would add, shown while its dialog is open. */
    var previewBlend by mutableStateOf<List<Shape>>(emptyList())

    /** Pencil strokes that look like a circle, square, triangle, polygon or star become that shape. */
    var shaperOn by mutableStateOf(false)
        private set

    /** The shape the Shaper just made, while its «تحرير الشكل» bar is open; null once dismissed or the next stroke starts. */
    var shapeEdit by mutableStateOf<ShapeEdit?>(null)
        private set

    /** The bar shows only while that shape still exists and is the one selected, with the pen on. */
    val shapeEditOpen: Boolean
        get() = tool == Tool.Pencil && shapeEdit?.let { e -> selectedIds == listOf(e.id) && shapes.any { it.id == e.id } } == true

    fun dismissShapeEdit() {
        shapeEdit = null
    }

    /** «تراجع» in the bar: takes the shape back and closes the bar. */
    fun undoShapeEdit() {
        shapeEdit = null
        undo()
    }

    /** Groups entered for isolation, outermost first. Not in the history. */
    private var entered by mutableStateOf(listOf<Long>())

    /** The groups really entered: a group that no longer exists is left automatically. */
    val scope: List<Long> by derivedStateOf {
        val keep = ArrayList<Long>()
        for (g in entered) {
            val d = keep.size
            val ok = shapes.any { s ->
                s.groups.size > d && s.groups[d].id == g && (0 until d).all { s.groups[it].id == keep[it] }
            }
            if (!ok) break
            keep.add(g)
        }
        keep.toList()
    }

    /** The path being drawn with the knife, in world units: two ends, or every point when free. */
    var knifeStroke by mutableStateOf(listOf<Offset>())
        private set

    var guidesOn by mutableStateOf(true)
        private set
    var guides by mutableStateOf(listOf<Guide>())
        private set

    var spacingOn by mutableStateOf(true)
        private set
    var gaps by mutableStateOf(listOf<GapMark>())
        private set

    private var cornerStart: Shape? = null

    /** The corner (shape id, index) whose cut the type button changes; null = whole shape. */
    var pickedCorner by mutableStateOf<Pair<Long, Int>?>(null)

    // ---- shape builder ----
    var build by mutableStateOf<BuildState?>(null)
        private set
    private var buildPast by mutableStateOf(listOf<BuildState>())
    var buildMode by mutableStateOf(BuildMode.Merge)
        private set

    /** Null keeps the color of the first piece touched. */
    var buildColor by mutableStateOf<Long?>(null)
        private set

    /** A long press turned the stroke into a passing delete; lifting the finger goes back to [buildMode]. */
    var buildHeld by mutableStateOf(false)
        private set

    /** What the stroke under the finger does now. */
    val buildActing: BuildMode get() = if (buildHeld) BuildMode.Delete else buildMode

    /** Where the finger is (world), for the color circle beside it; null when no finger is down. */
    var buildAt by mutableStateOf<Offset?>(null)
        private set

    /** The piece under the finger, framed before anything is applied. */
    var buildHover by mutableStateOf<Int?>(null)
        private set

    /** A stroke takes the pieces on a straight line from where it began. */
    var buildStraight by mutableStateOf(false)
        private set

    /** A merge takes the chosen swatch color (true) or the color of the drawing (false). */
    var buildMergeSwatch by mutableStateOf(true)
        private set

    /** Every stroke is written into the drawing at once, without «تم». */
    var buildInstant by mutableStateOf(false)
        private set

    /** The line edge under the finger, marked before anything is applied. */
    var buildHoverEdge by mutableStateOf<Int?>(null)
        private set

    /** The two pieces whose shared border a tap in delete mode would remove. */
    var buildHoverBorder by mutableStateOf<List<Int>>(emptyList())
        private set

    /** Line edges under the current finger stroke, in touch order. */
    var buildEdgeStroke by mutableStateOf(listOf<Int>())
        private set

    /** An open path with a fill counts as closed (a piece); off, it counts as a line. */
    var buildOpenClosed by mutableStateOf(true)
        private set

    /** How the piece or edge under the finger is marked, and in which color (null = automatic). */
    var buildMark by mutableStateOf(BuildMark.Shade)
        private set
    var buildMarkColor by mutableStateOf<Long?>(null)
        private set

    /** The color the stroke gives: none for a merge that keeps the drawing's color. */
    val buildInk: Long? get() = if (buildActing == BuildMode.Merge && !buildMergeSwatch) null else buildColor

    /** Beside [buildPast]: whether that step also wrote into the drawing (instant apply). */
    private var buildSaved = listOf<Boolean>()

    /** Openings up to this wide count as closed in the builder; 0 = off. */
    var gapSize by mutableFloatStateOf(0f)
        private set

    // ---- live paint bucket ----
    var lpMode by mutableStateOf(LivePaintMode.Fill)
        private set

    /** The width of an edge painted with the Live Paint bucket. */
    var lpWidth by mutableFloatStateOf(4f)
        private set

    /** Pieces under the current finger stroke, in touch order. */
    var buildStroke by mutableStateOf(listOf<Int>())
        private set

    /** Live preview of a merge: the union of the pieces under the stroke (null when none). */
    var buildPreview by mutableStateOf<android.graphics.Path?>(null)
        private set

    /** Live preview of a gap size typed in the dialog: the pieces the builder would find with it. */
    var buildTrial by mutableStateOf<BuildState?>(null)
        private set

    // ---- square grid ----
    var squares by mutableStateOf(SquareGrid(10, 10))
        private set
    var filled by mutableStateOf(setOf<Int>())
        private set
    private var filledPast by mutableStateOf(listOf<Set<Int>>())
    private var filledStart = setOf<Int>()
    var erasing by mutableStateOf(false)
        private set

    // ---- several points ----
    var pointMulti by mutableStateOf(false)
        private set
    private var pointSet by mutableStateOf(setOf<AnchorRef>())

    // ---- point tool and pen ----
    private var pointSel by mutableStateOf<AnchorRef?>(null)
    private var pointShapeId = -1L
    private var pStart: List<Contour> = emptyList()
    private var pStartShape: Shape? = null
    private var penPlaced = false
    var penAnchors by mutableStateOf(listOf<Anchor>())
        private set
    /** أداة «انحناء» (0.62): القلم نفسه لكن المنحنى يُحسب من النقاط بقاعدة Curvature. */
    var curvature by mutableStateOf(false)
        private set
    private var curvePts = listOf<Pair<Offset, Boolean>>()
    // ---- dot grid ----
    var boardPoints by mutableStateOf(listOf<Offset>())
        private set

    /** bulges[i] belongs to the segment from boardPoints[i] to boardPoints[i + 1]. */
    var boardBulges by mutableStateOf(listOf<Float>())
        private set

    /** Bulge of the segment that will close the shape. */
    var boardClosing by mutableFloatStateOf(0f)
        private set
    /** Corner style of the dot grid shapes: an index into [BOARD_CORNER_NAMES]. */
    var boardCorner by mutableIntStateOf(0)
        private set

    /** How much of the shorter side a rounded corner cuts, from [BOARD_CUT_MIN] to [BOARD_CUT_MAX]. */
    var boardCut by mutableFloatStateOf(BOARD_CUT_DEFAULT)
        private set

    /** The fill of the boards on screen (opaque); exports are not affected. */
    var canvasColor by mutableStateOf(CANVAS_WHITE)
        private set

    fun chooseCanvasColor(c: Long) {
        canvasColor = c or 0xFF000000L
    }

    /** Color of the dot grid; null keeps the usual gray. */
    var gridColor by mutableStateOf<Long?>(null)
        private set

    fun changeBoardCorner(style: Int, cut: Float) {
        if (style in BOARD_CORNER_NAMES.indices) boardCorner = style
        if (cut.isFinite()) boardCut = cut.coerceIn(BOARD_CUT_MIN, BOARD_CUT_MAX)
    }

    fun chooseGridColor(c: Long?) {
        gridColor = c
    }

    /** Puts back the corner style, its cut and the dot color kept on the device. */
    fun restoreBoardLook(style: Int, cut: Float, color: Long?) {
        changeBoardCorner(style, cut)
        gridColor = color
    }

    var gridStep by mutableFloatStateOf(50f)
        private set
    var gridKind by mutableStateOf(GridKind.Square)
        private set
    var gridAngle by mutableFloatStateOf(0f)
        private set

    private var history by mutableStateOf(listOf<List<Shape>>())
    private var future by mutableStateOf(listOf<List<Shape>>())

    /** The box angles that go with each step of [history] and [future]. */
    private var historyAngles = listOf<Map<Long, Float>>()
    private var futureAngles = listOf<Map<Long, Float>>()
    private var moveStart = listOf<Shape>()
    private var viewSize = Size.Zero
    private var fitted = false
    private var nextId = 1L

    val canRedo: Boolean get() = build == null && future.isNotEmpty()

    val visibleShapes: List<Shape> get() = shapes.filter { !it.hidden }

    val canUndo: Boolean
        get() = if (build != null) {
            buildPast.isNotEmpty()
        } else if (tool == Tool.Squares && filledPast.isNotEmpty()) {
            true
        } else {
            history.isNotEmpty() || penAnchors.isNotEmpty() || boardPoints.isNotEmpty()
        }

    /** The selected shape when exactly one is selected. */
    val single: Shape?
        get() = if (selectedIds.size == 1) shapes.firstOrNull { it.id == selectedIds[0] } else null

    val selectedShapes: List<Shape>
        get() = selectedIds.mapNotNull { id -> shapes.firstOrNull { it.id == id } }

    /** How far the view is turned, in degrees clockwise, between -180 and 180. Only the view turns: the drawing does not. */
    var viewAngle by mutableFloatStateOf(0f)
        private set

    /** Two fingers that twist also turn the view; off by default so a zoom never turns it by accident. */
    var twoFingerRotate by mutableStateOf(false)
        private set

    fun toggleTwoFingerRotate() {
        twoFingerRotate = !twoFingerRotate
    }

    fun toWorld(p: Offset): Offset {
        val r = Math.toRadians(viewAngle.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        val dx = p.x - offset.x
        val dy = p.y - offset.y
        return Offset((dx * c + dy * s) / scale, (-dx * s + dy * c) / scale)
    }

    fun toScreen(w: Offset): Offset {
        val r = Math.toRadians(viewAngle.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        val x = w.x * scale
        val y = w.y * scale
        return Offset(x * c - y * s + offset.x, x * s + y * c + offset.y)
    }

    /** Turns the view by [delta] degrees about the screen point [about], as vectorcraft's Rotate View turns about a point. */
    fun turnView(delta: Float, about: Offset) {
        if (delta == 0f || !delta.isFinite()) return
        val r = Math.toRadians(delta.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        val dx = offset.x - about.x
        val dy = offset.y - about.y
        offset = Offset(about.x + dx * c - dy * s, about.y + dx * s + dy * c)
        var a = viewAngle + delta
        while (a > 180f) a -= 360f
        while (a <= -180f) a += 360f
        viewAngle = a
    }

    /** Turns the view to [angle] degrees about the middle of the canvas (vectorcraft's `view.rotate`). */
    fun rotateViewTo(angle: Float) {
        if (viewSize.width <= 0f || !angle.isFinite()) return
        turnView(angle - viewAngle, Offset(viewSize.width / 2f, viewSize.height / 2f))
        var a = angle
        while (a > 180f) a -= 360f
        while (a <= -180f) a += 360f
        viewAngle = a
    }

    fun turnViewBy(delta: Float) = rotateViewTo(viewAngle + delta)

    /** Turns the view so the longest straight edge of the selected shape lies level on the screen. */
    fun rotateViewToSelection() {
        val s = selectedShapes.firstOrNull()
        if (s == null) {
            message = str(R.string.ed_003)
            return
        }
        val a = longestEdgeAngle(s.path)
        if (a == null) {
            message = str(R.string.ed_004)
            return
        }
        rotateViewTo(-a)
        message = null
    }

    // ---- view ----

    fun onViewSize(size: Size) {
        if (size.width <= 0f || size.height <= 0f) return
        viewSize = size
        if (!fitted) {
            fitted = true
            fit()
            if (pendingViewAngle != 0f) rotateViewTo(pendingViewAngle)
            pendingViewAngle = 0f
        }
    }

    /** A saved view angle waiting for the canvas to get its size. */
    private var pendingViewAngle = 0f

    /** Turns the view to the angle saved with a project, now or once the canvas has its size. */
    fun loadViewAngle(deg: Float) {
        if (!deg.isFinite()) return
        if (fitted && viewSize.width > 0f) rotateViewTo(deg) else pendingViewAngle = deg
    }

    /** Brings back the gap size and the Live Paint edge width kept on the device. */
    fun restoreToolSizes(gap: Float, edge: Float) {
        if (gap.isFinite() && gap >= 0f && gap <= GAP_SIZE_MAX) gapSize = gap
        if (edge.isFinite() && edge >= 1f && edge <= LP_WIDTH_MAX) lpWidth = edge
    }

    fun fit() {
        val b = boards.getOrNull(activeBoard) ?: boards.first()
        fitRect(b.x, b.y, b.w, b.h)
    }

    /** Shows every board at once. */
    fun fitAll() {
        val x0 = boards.minOf { it.x }
        val y0 = boards.minOf { it.y }
        val x1 = boards.maxOf { it.x + it.w }
        val y1 = boards.maxOf { it.y + it.h }
        fitRect(x0, y0, x1 - x0, y1 - y0)
    }

    /** Width in pixels of the floating tool columns, which «fit» leaves free. */
    var leftInset = 0f

    private fun fitRect(x: Float, y: Float, w: Float, h: Float) {
        if (viewSize.width <= 0f || viewSize.height <= 0f) return
        val left = if (leftInset < viewSize.width / 2f) leftInset else 0f
        val room = viewSize.width - left
        val s = min(room / w, viewSize.height / h) * 0.9f
        scale = s
        viewAngle = 0f
        offset = Offset(
            left + (room - w * s) / 2f - x * s,
            (viewSize.height - h * s) / 2f - y * s,
        )
    }

    /** Adds a board [w] by [h] to the right of the last one and shows it. */
    fun addBoard(w: Float, h: Float) {
        if (boards.size >= MAX_BOARDS) {
            message = str(R.string.ed_005, MAX_BOARDS)
            return
        }
        if (w < BOARD_MIN || h < BOARD_MIN || w > BOARD_MAX || h > BOARD_MAX) {
            message = str(R.string.ed_006, BOARD_MIN.toInt(), BOARD_MAX.toInt())
            return
        }
        boards = boards + boardAfter(boards, w, h)
        activeBoard = boards.size - 1
        fit()
    }

    /** Removes the current board; the shapes on it stay where they are. */
    fun deleteActiveBoard() {
        if (boards.size <= 1) {
            message = str(R.string.ed_007)
            return
        }
        val i = activeBoard.coerceIn(0, boards.size - 1)
        boards = boards.filterIndexed { k, _ -> k != i }
        activeBoard = i.coerceAtMost(boards.size - 1)
        fit()
        message = str(R.string.ed_008)
    }

    /** Moves to the next ([step] = 1) or previous (-1) board and shows it. */
    fun stepBoard(step: Int) {
        if (boards.size <= 1) return
        activeBoard = (activeBoard + step + boards.size) % boards.size
        fit()
    }

    fun renameActiveBoard(name: String) {
        val t = name.trim()
        if (t.isEmpty()) return
        val i = activeBoard
        boards = boards.mapIndexed { k, b -> if (k == i) b.copy(name = t.take(40)) else b }
    }

    /** The boards saved last time; only used when the drawing has not been touched yet. */
    fun restoreBoards(list: List<Artboard>) {
        if (shapes.isNotEmpty() || history.isNotEmpty() || list.isEmpty()) return
        boards = list
        activeBoard = 0
        fit()
    }

    /** Opening a project brings its boards with it. */
    fun loadBoards(list: List<Artboard>) {
        boards = list.ifEmpty { DEFAULT_BOARDS }
        activeBoard = 0
    }

    fun zoomPan(zoom: Float, pan: Offset, centroid: Offset) {
        if (holdView) return
        val newScale = if (zoomLocked) scale else (scale * zoom).coerceIn(0.05f, 30f)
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

    /** Keeps what was being drawn with the pen or on the dot grid before another tool takes over. */
    private fun leavePen() {
        if (tool == Tool.Builder) finishBuild()
        if (tool == Tool.Squares) finishSquares()
        if (tool == Tool.Board) {
            if (boardPoints.size >= 2) finishBoard(false) else cancelBoard()
        }
        if (tool != Tool.Pen) return
        if (penAnchors.size >= 2) finishPen(false) else cancelPen()
    }

    fun toggleMultiSelect() {
        leavePen()
        multiSelect = !multiSelect
        if (multiSelect) {
            tool = Tool.Select
        } else {
            val last = selectedIds.lastOrNull()
            selectedIds = if (last == null) emptyList() else unitOf(last)
        }
        message = null
    }

    /** True when the shape is inside the group entered (always true outside isolation). */
    fun inScope(s: Shape): Boolean {
        val e = scope
        if (s.groups.size < e.size) return false
        for (i in e.indices) if (s.groups[i].id != e[i]) return false
        return true
    }

    /** Shapes that are picked together with [id]: its group at the depth entered, or itself. */
    private fun unitOf(id: Long): List<Long> {
        val s = shapes.firstOrNull { it.id == id } ?: return listOf(id)
        val d = scope.size
        val key = s.groups.getOrNull(d)?.id ?: return listOf(id)
        return shapes
            .filter { it.touchable && inScope(it) && it.groups.getOrNull(d)?.id == key }
            .map { it.id }
            .ifEmpty { listOf(id) }
    }

    /** [alone] picks just this shape even if it sits in a group (point and corner tools). */
    fun selectOnly(id: Long, alone: Boolean = false) {
        selectedIds = if (alone) listOf(id) else unitOf(id)
    }

    fun addToSelection(id: Long) {
        val add = unitOf(id).filter { it !in selectedIds }
        if (add.isNotEmpty()) selectedIds = selectedIds + add
    }

    fun deselect(id: Long) {
        val gone = unitOf(id).toSet()
        selectedIds = selectedIds.filter { it !in gone }
    }

    fun clearSelection() {
        selectedIds = emptyList()
        pickedCorner = null
        pickedExtra = emptySet()
    }

    // ---- select menu ----

    /** Shapes that can be picked now: visible, unlocked and inside the group entered. */
    internal fun pickable(): List<Shape> = shapes.filter { it.touchable && inScope(it) }

    fun selectAll() {
        selectedIds = pickable().map { it.id }
        message = null
    }

    fun invertSelection() {
        val now = selectedIds.toSet()
        selectedIds = pickable().map { it.id }.filter { it !in now }
        message = null
    }

    /** Picks every shape that has the same color, gradient, borders and paint style as the first one selected. */
    fun selectSame() {
        val first = selectedShapes.firstOrNull() ?: return
        val same = pickable().filter {
            it.color == first.color && it.gradient == first.gradient &&
                it.appearance == first.appearance && it.style == first.style
        }
        selectedIds = same.map { it.id }
        message = if (same.size > 1) null else str(R.string.ed_009)
    }

    /** Moves the selection to the shape just above (or below) it in the stacking order. */
    fun selectNext(above: Boolean) {
        val list = pickable()
        val at = list.indices.filter { list[it].id in selectedIds }
        if (at.isEmpty()) return
        val target = if (above) list.getOrNull(at.max() + 1) else list.getOrNull(at.min() - 1)
        if (target == null) {
            message = if (above) str(R.string.ed_011) else str(R.string.ed_010)
            return
        }
        selectOnly(target.id)
        message = null
    }

    /** radiusPx and tolPx are screen pixels (converted from dp by the caller). */
    fun hitHandle(p: Offset, radiusPx: Float): Boolean {
        val s = single ?: return false
        val toHandle = (p - s.b).getDistance()
        // On small shapes, touches nearer the center move instead of resize.
        return toHandle <= radiusPx / scale && toHandle < (p - s.center).getDistance()
    }

    fun hitTest(p: Offset, tolPx: Float): Shape? {
        val masks = activeMasks()
        val maskIds = masks.values.map { it.id }.toHashSet()
        // The part of a shape its mask cuts away cannot be touched.
        fun seen(s: Shape, tol: Float) = s.touchable && inScope(s) && s.contains(p, tol) &&
            clipsFor(s.layer, masks).all { it.id == s.id || it.contains(p, tol) }
        val near = tolPx / scale
        // A mask lies over its content, so the content is picked first.
        return shapes.lastOrNull { it.id !in maskIds && seen(it, 0f) }
            ?: shapes.lastOrNull { seen(it, 0f) }
            ?: shapes.lastOrNull { seen(it, near) }
    }

    // ---- editing ----

    private fun remember() {
        history = (history + listOf(shapes)).takeLast(50)
        historyAngles = (historyAngles + listOf(boxAngles)).takeLast(50)
        future = emptyList()
        futureAngles = emptyList()
        message = null
    }

    /** [saved] limited to the shapes of [list]. */
    private fun anglesFor(list: List<Shape>, saved: Map<Long, Float>?): Map<Long, Float> {
        if (saved.isNullOrEmpty()) return emptyMap()
        val ids = list.map { it.id }.toSet()
        return saved.filterKeys { it in ids }
    }

    fun undo() {
        if (perspCorners != null) cancelPerspective()
        if (warpNodes != null) cancelWarp()
        pointSet = emptySet()
        if (tool == Tool.Squares && filledPast.isNotEmpty()) {
            filled = filledPast.last()
            filledPast = filledPast.dropLast(1)
            message = null
            return
        }
        if (build != null) {
            val before = buildPast.lastOrNull() ?: return
            val wrote = buildSaved.lastOrNull() == true
            buildPast = buildPast.dropLast(1)
            buildSaved = buildSaved.dropLast(1)
            if (wrote) undoShapes()
            build = before
            message = null
            return
        }
        if (tool == Tool.Board && boardPoints.isNotEmpty()) {
            boardPoints = boardPoints.dropLast(1)
            boardBulges = boardBulges.take((boardPoints.size - 1).coerceAtLeast(0))
            boardClosing = 0f
            message = null
            return
        }
        if (tool == Tool.Pen && penAnchors.isNotEmpty()) {
            if (curvature) curveSet(curvePts.dropLast(1)) else penAnchors = penAnchors.dropLast(1)
            penPlaced = false
            return
        }
        val last = history.lastOrNull() ?: return
        val lastAngles = historyAngles.lastOrNull()
        history = history.dropLast(1)
        historyAngles = historyAngles.dropLast(1)
        future = (future + listOf(shapes)).takeLast(50)
        futureAngles = (futureAngles + listOf(boxAngles)).takeLast(50)
        shapes = last
        selectedIds = emptyList()
        boxAngles = anglesFor(last, lastAngles)
        message = null
    }

    /** Takes the drawing one step back without a redo step (an instant builder stroke). */
    private fun undoShapes() {
        val last = history.lastOrNull() ?: return
        val lastAngles = historyAngles.lastOrNull()
        history = history.dropLast(1)
        historyAngles = historyAngles.dropLast(1)
        shapes = last
        selectedIds = emptyList()
        boxAngles = anglesFor(last, lastAngles)
    }

    fun redo() {
        if (build != null) return
        if (perspCorners != null) cancelPerspective()
        if (warpNodes != null) cancelWarp()
        pointSet = emptySet()
        val next = future.lastOrNull() ?: return
        val nextAngles = futureAngles.lastOrNull()
        future = future.dropLast(1)
        futureAngles = futureAngles.dropLast(1)
        history = (history + listOf(shapes)).takeLast(50)
        historyAngles = (historyAngles + listOf(boxAngles)).takeLast(50)
        shapes = next
        selectedIds = emptyList()
        boxAngles = anglesFor(next, nextAngles)
        message = null
    }

    fun beginMove() {
        remember()
        moveStart = shapes
    }

    /** total = finger travel since the move began, in world units. */
    fun moveSelected(anchorId: Long, total: Offset, snapPx: Float) {
        val anchor = moveStart.firstOrNull { it.id == anchorId } ?: return
        val others = moveStart.filter { it.id !in selectedIds && !it.hidden }
        val tol = snapPx / scale
        val moved = anchor.moved(total)
        val snap = snapShape(moved, others, tol)
        var d = total + (snap?.shift ?: Offset.Zero)
        snapMark = snap?.point
        var found = emptyList<Guide>()
        if (snap == null) {
            val box = moved.box
            val al = withGrid(
                if (guidesOn) alignShape(moved, others, tol) else null,
                floatArrayOf(box.left, box.centerX(), box.right),
                floatArrayOf(box.top, box.centerY(), box.bottom),
                tol,
            )
            if (al != null) {
                d += al.shift
                found = al.guides
            }
        }
        var marks = emptyList<GapMark>()
        if (snap == null && spacingOn) {
            val boxes = others.map { it.box }
            val r0 = RectF(moved.box)
            r0.offset(d.x - total.x, d.y - total.y)
            val lx = found.any { it.vertical }
            val ly = found.any { !it.vertical }
            val sx = if (lx) null else evenSpacing(r0, boxes, true, tol)
            val sy = if (ly) null else evenSpacing(r0, boxes, false, tol)
            if (sx != null || sy != null) {
                d += Offset(sx?.shift ?: 0f, sy?.shift ?: 0f)
                val done = RectF(r0)
                done.offset(sx?.shift ?: 0f, sy?.shift ?: 0f)
                if (!lx) evenSpacing(done, boxes, true, tol)?.let { marks = marks + it.marks }
                if (!ly) evenSpacing(done, boxes, false, tol)?.let { marks = marks + it.marks }
            }
        }
        guides = found
        gaps = marks
        shapes = moveStart.map { if (it.id in selectedIds) it.moved(d) else it }
    }

    fun beginResize() = remember()

    fun resizeSelected(worldPoint: Offset, snapPx: Float) {
        val s = single ?: return
        val others = shapes.filter { it.id != s.id && !it.hidden }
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
        leavePen()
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

    /** The picked corner of the selected shape, or null. */
    val activeCorner: Int?
        get() {
            val p = pickedCorner ?: return null
            val s = single ?: return null
            return if (p.first == s.id && p.second in s.cornerList.indices) p.second else null
        }

    fun pickCorner(index: Int) {
        val s = single ?: return
        if (cornerMulti) {
            val all = cornerGroup()
            if (index in all) {
                val rest = all - index
                val next = rest.lastOrNull()
                pickedCorner = if (next == null) null else s.id to next
                pickedExtra = if (next == null) emptySet() else rest - next
            } else {
                pickedExtra = all
                pickedCorner = s.id to index
            }
            return
        }
        pickedExtra = emptySet()
        pickedCorner = if (pickedCorner == s.id to index) null else s.id to index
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
        pickedCorner = s.id to index
        val group = cornerGroup()
        val targets = if (allCorners) s.cornerList.indices.toList() else if (index in group) group.toList() else listOf(index)
        val updated = s.corners + targets.associateWith { radius.coerceAtMost(s.cornerList[it].maxRadius) }
        shapes = shapes.map { if (it.id == s.id) s.copy(corners = updated) else it }
    }

    fun sharpenCorners() {
        val s = single ?: return
        if (s.corners.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id == s.id) s.copy(corners = emptyMap(), cornerKinds = emptyMap(), cornersOff = emptySet()) else it }
    }

    /** Round, chamfer and inverted round take turns as the cut of the selected shape's corners. */
    fun cycleCornerKind() {
        val s = single ?: return
        remember()
        val one = activeCorner
        if (one != null && !allCorners) {
            val cur = s.cornerKinds[one] ?: s.cornerKind
            val next = CornerKind.entries[(cur.ordinal + 1) % CornerKind.entries.size]
            shapes = shapes.map {
                if (it.id == s.id) s.copy(cornerKinds = s.cornerKinds + cornerGroup().associateWith { _ -> next }) else it
            }
            if ((s.corners[one] ?: 0f) <= 0f) message = str(R.string.ed_012)
            return
        }
        val next = CornerKind.entries[(s.cornerKind.ordinal + 1) % CornerKind.entries.size]
        shapes = shapes.map { if (it.id == s.id) s.copy(cornerKind = next, cornerKinds = emptyMap()) else it }
        if (s.corners.isEmpty()) message = str(R.string.ed_013)
    }

    // ---- live corner handles ----

    /** Blue handles on the corners of one shape in the select tool; off until asked for. */
    var cornerHandlesOn by mutableStateOf(false)
        private set
    private var cornerShape = 0L

    /** True while the handles belong to the shape selected now; picking another shape turns them off. */
    val cornerHandlesShown: Boolean get() = cornerHandlesOn && single?.id == cornerShape

    fun toggleCornerHandles() {
        if (cornerHandlesShown) {
            cornerHandlesOn = false
            pickedCorner = null
            return
        }
        val s = single
        if (s == null) {
            message = str(R.string.ed_014)
            return
        }
        cornerShape = s.id
        cornerHandlesOn = true
    }

    /** The handles showing now: one shape selected, the plain select tool, big enough on screen. */
    fun cornerHandlesFor(insetPx: Float): List<CornerHandle> {
        if (!cornerHandlesShown || tool != Tool.Select || pick.mode != PickMode.Off || eyedropperOn) return emptyList()
        val s = single ?: return emptyList()
        if (!s.touchable || s.kind == ShapeKind.Line) return emptyList()
        return cornerHandlesOf(s, scale, insetPx)
    }

    /** The handle under a touch, unless [rival] (the frame handle's point) is nearer to the touch. */
    fun hitCornerHandle(p: Offset, radiusPx: Float, insetPx: Float, rival: Offset?): Int? {
        val best = cornerHandlesFor(insetPx).minByOrNull { (it.at - p).getDistance() } ?: return null
        val d = (best.at - p).getDistance()
        if (d > radiusPx / scale) return null
        if (rival != null && (rival - p).getDistance() < d) return null
        return best.index
    }

    /** The radius follows the finger along the corner's bisector; every corner of the picked group changes by the same amount. */
    fun dragCornerHandle(index: Int, travel: Offset) {
        val s = cornerStart ?: return
        val c = s.cornerList.getOrNull(index) ?: return
        val change = cornerRadiusChange(c, travel)
        val group = cornerGroup()
        if (index !in group) {
            pickedExtra = emptySet()
            pickedCorner = s.id to index
        }
        val targets = if (index in group) group else setOf(index)
        var corners = s.corners
        var off = s.cornersOff
        for (i in targets) {
            val ci = s.cornerList.getOrNull(i) ?: continue
            val start = (s.corners[i] ?: 0f).coerceAtMost(ci.maxRadius)
            corners = corners + (i to (start + change).coerceIn(0f, ci.maxRadius))
            off = off - i
        }
        shapes = shapes.map {
            if (it.id == s.id) s.copy(corners = corners, cornersOff = off) else it
        }
    }

    fun closeCornerPanel() {
        pickedCorner = null
        pickedExtra = emptySet()
    }

    /** Several corners picked at once: the multi switch adds a tapped handle to the group instead of replacing it. */
    var cornerMulti by mutableStateOf(false)
        private set

    private var pickedExtra by mutableStateOf<Set<Int>>(emptySet())

    fun toggleCornerMulti() {
        cornerMulti = !cornerMulti
        if (!cornerMulti) pickedExtra = emptySet()
    }

    /** The picked corners (the active one and, with the multi switch on, the others); empty while none is picked. */
    fun cornerGroup(): Set<Int> {
        val one = activeCorner ?: return emptySet()
        if (!cornerMulti) return setOf(one)
        val s = single ?: return setOf(one)
        return pickedExtra.filter { it in s.cornerList.indices }.toSet() + one
    }

    /** Like [editCorner], but the change goes to every corner of the picked group when [index] is in it. */
    private fun editCorners(index: Int, again: Boolean = false, change: (Shape, Int, Corner) -> Shape) {
        val s = single ?: return
        val group = cornerGroup()
        val targets = if (index in group) group.sorted() else listOf(index)
        if (targets.none { it in s.cornerList.indices }) return
        if (!again) remember()
        if (index !in group) {
            pickedExtra = emptySet()
            pickedCorner = s.id to index
        }
        var ns = s
        for (i in targets) {
            val c = s.cornerList.getOrNull(i) ?: continue
            ns = change(ns, i, c)
        }
        shapes = shapes.map { if (it.id == s.id) ns else it }
    }

    private fun editCorner(index: Int, change: (Shape, Corner) -> Shape) {
        val s = single ?: return
        val c = s.cornerList.getOrNull(index) ?: return
        remember()
        pickedCorner = s.id to index
        val ns = change(s, c)
        shapes = shapes.map { if (it.id == s.id) ns else it }
    }

    /** A corner with no radius yet gets a small one, so the new cut can be seen. */
    private fun starterRadius(c: Corner): Float = minOf(c.maxRadius, c.side * 0.2f)

    fun setCornerKind(index: Int, kind: CornerKind) = editCorners(index) { s, index, c ->
        val r = s.corners[index] ?: 0f
        s.copy(
            cornerKinds = s.cornerKinds + (index to kind),
            corners = if (r > 0f) s.corners else s.corners + (index to starterRadius(c)),
            cornersOff = s.cornersOff - index,
        )
    }

    fun cycleKindAt(index: Int) {
        val s = single ?: return
        val cur = s.cornerKinds[index] ?: s.cornerKind
        setCornerKind(index, CornerKind.entries[(cur.ordinal + 1) % CornerKind.entries.size])
    }

    private var cornerLive = false

    /** Like the plain radius setter, while a slider moves: only the first change of one gesture is undoable. */
    fun setCornerRadiusLive(index: Int, value: Float) {
        editCorners(index, again = cornerLive) { s, i, c ->
            s.copy(corners = s.corners + (i to value.coerceIn(0f, c.maxRadius)), cornersOff = s.cornersOff - i)
        }
        cornerLive = true
    }

    /** The slider gesture is over; the next change is a new undo step. */
    fun endCornerLive() {
        cornerLive = false
    }

    fun nudgeCornerRadius(index: Int, delta: Float) = editCorners(index) { s, i, c ->
        val want = (s.corners[i] ?: 0f) + delta
        if (want > c.maxRadius) message = str(R.string.ed_015) + fmt(c.maxRadius)
        s.copy(corners = s.corners + (i to want.coerceIn(0f, c.maxRadius)), cornersOff = s.cornersOff - i)
    }

    fun toggleCornerOn(index: Int) {
        val turnOn = single?.cornersOff?.contains(index) == true
        editCorners(index) { s, index, c ->
        if (turnOn) {
            val r = s.corners[index] ?: 0f
            s.copy(
                cornersOff = s.cornersOff - index,
                corners = if (r > 0f) s.corners else s.corners + (index to starterRadius(c)),
            )
        } else {
            s.copy(cornersOff = s.cornersOff + index)
        }
        }
    }

    /** One corner goes back to sharp: no radius, no own cut, not switched off. */
    fun sharpenCornerAt(index: Int) = editCorners(index) { s, index, _ ->
        s.copy(corners = s.corners - index, cornerKinds = s.cornerKinds - index, cornersOff = s.cornersOff - index)
    }

    /** Every corner takes this corner's radius (within its own limit), cut and on/off state. */
    fun applyCornerToAll(index: Int) = editCorner(index) { s, _ ->
        val r = s.corners[index] ?: 0f
        val kind = s.cornerKinds[index] ?: s.cornerKind
        val all = s.cornerList.indices
        s.copy(
            corners = all.associateWith { minOf(r, s.cornerList[it].maxRadius) },
            cornerKind = kind,
            cornerKinds = emptyMap(),
            cornersOff = if (index in s.cornersOff) all.toSet() else emptySet(),
        )
    }

    // ---- outline view ----

    /** View only: shapes show as black hairlines without paint, effects or masks. Exports keep their paint. */
    var outlineOn by mutableStateOf(false)
        private set

    fun toggleOutline() {
        outlineOn = !outlineOn
    }

    /** View only: layers shown as hairlines while the rest keep their paint. Not saved with the project. */
    var outlineLayers by mutableStateOf<Set<Long>>(emptySet())
        private set

    fun toggleLayerOutline(id: Long) {
        outlineLayers = if (id in outlineLayers) outlineLayers - id else outlineLayers + id
    }

    fun clearLayerOutlines() {
        outlineLayers = emptySet()
    }

    // ---- free transform ----

    /** A mode over the select tool: the selection gets a box with eight handles and a turn handle. */
    var freeTransformOn by mutableStateOf(false)
    var transformShear by mutableStateOf(false)
    var transformRatio by mutableStateOf(false)
    private var ftStart: List<Shape> = emptyList()
    private var ftBox: RectF? = null
    private var ftHandle: FtHandle = FtHandle.BR
    private var ftAngle = 0f

    /** How far each shape's selection box is turned, in degrees clockwise. Undo and redo bring back the angles of their step. */
    private var boxAngles by mutableStateOf(mapOf<Long, Float>())

    /** The box angle of the selected shape; zero for several shapes. */
    val boxAngle: Float
        get() = single?.let { boxAngles[it.id] } ?: 0f

    /** The box angles to save with the project (shape id to degrees). */
    val boxAnglesSaved: Map<Long, Float> get() = boxAngles

    /** Brings back the saved box angles of a project that was just opened; ids with no shape are dropped. */
    fun loadBoxAngles(saved: Map<Long, Float>) {
        val ids = shapes.map { it.id }.toSet()
        boxAngles = saved.filter { (id, deg) -> id in ids && deg.isFinite() && kotlin.math.abs(deg) >= 0.01f }
    }

    private fun setBoxAngle(id: Long, deg: Float) {
        var v = deg % 360f
        if (v > 180f) v -= 360f
        if (v <= -180f) v += 360f
        boxAngles = if (kotlin.math.abs(v) < 0.01f) boxAngles - id else boxAngles + (id to v)
    }

    fun toggleFreeTransform() {
        if (freeTransformOn) {
            freeTransformOn = false
            message = null
            return
        }
        if (selectedIds.isEmpty()) {
            message = str(R.string.ed_016)
            return
        }
        tool = Tool.Select
        freeTransformOn = true
        message = str(R.string.ed_017)
    }

    fun toggleTransformShear() {
        transformShear = !transformShear
    }

    fun toggleTransformRatio() {
        transformRatio = !transformRatio
    }

    /** The selection box of the select tool. A single line keeps its end handle unless the mode is on. */
    fun transformBox(): RectF? {
        if (tool != Tool.Select || perspCorners != null || warpNodes != null) return null
        if (!freeTransformOn && single?.kind == ShapeKind.Line) return null
        val a = boxAngle
        val s = single
        if (a == 0f || s == null) return selectionBounds()
        // The box in the frame turned with the shape: its outline turned back, then measured.
        val m = Matrix()
        m.setRotate(-a)
        val p = android.graphics.Path(s.path)
        p.transform(m)
        return boundsOf(p)
    }

    /** The four corners of the selection box in world points, turned with the shape. */
    fun boxCorners(): List<Offset>? {
        val a = boxAngle
        val tb = if (a != 0f) transformBox() else null
        val b = tb ?: selectionBounds() ?: return null
        val k = if (tb != null) a else 0f
        return listOf(
            Offset(b.left, b.top), Offset(b.right, b.top), Offset(b.right, b.bottom), Offset(b.left, b.bottom),
        ).map { turnPoint(it, k) }
    }

    fun transformHandlePoint(h: FtHandle, rotatePx: Float): Offset? {
        val b = transformBox() ?: return null
        rotGrab?.let { if (h == FtHandle.Rot) return turnPoint(it, boxAngle) }
        return turnPoint(ftPoint(b, h, rotatePx / scale, rotTop(rotatePx)), boxAngle)
    }

    /** Where (box frame) a press in the rotate zone outside a corner took hold; null for the turn handle itself. */
    private var rotGrab: Offset? = null

    fun hitTransformHandle(p: Offset, radiusPx: Float, rotatePx: Float): FtHandle? {
        rotGrab = null
        val b = transformBox() ?: return null
        val r = radiusPx / scale
        val at = boxAngle
        val q = turnPoint(p, -at)
        val top = rotTop(rotatePx)
        var best: FtHandle? = null
        var bestD = Float.MAX_VALUE
        for (h in FtHandle.entries) {
            val d = (ftPoint(b, h, rotatePx / scale, top) - q).getDistance()
            // On small shapes, touches nearer the center move instead of resize.
            if (h != FtHandle.Rot && (q - Offset(b.centerX(), b.centerY())).getDistance() < d) continue
            if (d <= r && d < bestD) {
                best = h
                bestD = d
            }
        }
        if (best == null && inRotateZone(b, q, r, (radiusPx + rotatePx) / scale)) {
            rotGrab = q
            return FtHandle.Rot
        }
        return best
    }

    /** Height in px of the bottom bar over the canvas: the turn handle keeps clear of it. */
    var bottomInset by mutableFloatStateOf(0f)

    /** Where the finger is (canvas pixels) while it drags a point, a handle or the pen; the loupe floats above it. Null otherwise. */
    var loupeAt by mutableStateOf<Offset?>(null)

    /** True when the handle [h] is at least as near to [p] as the anchor [a]: the nearer of the two is the one grabbed. */
    fun handleBeatsAnchor(h: HandleHit, a: AnchorRef, p: Offset): Boolean {
        val s = single ?: return true
        val anchor = s.nodes.getOrNull(a.c)?.anchors?.getOrNull(a.i) ?: return true
        return (h.at - p).getDistance() <= (anchor.p - p).getDistance()
    }

    /** True while a finger drags on the canvas (a stroke, a move, a pan); the bars fade meanwhile. */
    private var draggingState by mutableStateOf(false)
    var dragging: Boolean
        get() = draggingState
        set(v) {
            draggingState = v
            if (!v && lpStale.isNotEmpty()) lpReliveAll()
        }

    private var rotTopLock: Boolean? = null

    private fun rotTopLive(rotatePx: Float): Boolean {
        val b = transformBox() ?: return false
        if (bottomInset <= 0f || viewSize.height <= 0f || scale <= 0f) return false
        val y = toScreen(turnPoint(ftPoint(b, FtHandle.Rot, rotatePx / scale), boxAngle)).y
        return y + rotatePx / 3f > viewSize.height - bottomInset
    }

    /** True when the turn handle sits outside the top right corner, because the bottom right one would hide under the bottom bar. */
    fun rotTop(rotatePx: Float): Boolean = rotTopLock ?: rotTopLive(rotatePx)

    fun endFreeTransform() {
        rotTopLock = null
        rotGrab = null
    }

    fun beginFreeTransform(h: FtHandle, rotatePx: Float) {
        rotTopLock = rotTopLive(rotatePx)
        remember()
        ftStart = shapes
        ftBox = transformBox() ?: selectionBounds()
        ftAngle = if (transformBox() != null) boxAngle else 0f
        ftHandle = h
        ftGrab = if (h == FtHandle.Rot) rotGrab else null
    }

    private var ftGrab: Offset? = null

    fun applyFreeTransform(world: Offset, rotatePx: Float) {
        val b = ftBox ?: return
        val a = ftAngle
        val r0 = freeTransformMatrix(b, ftHandle, turnPoint(world, -a), transformShear, transformRatio, rotatePx / scale, a, rotTop(rotatePx), ftGrab) ?: return
        val r = if (a == 0f) r0 else FtResult(turnedMatrix(r0.m, a), r0.uniform, r0.rotating, r0.deg)
        shapes = ftStart.map { if (it.id in selectedIds) ftShape(it, r) else it }
        if (r.rotating) {
            single?.let {
                setBoxAngle(it.id, a + r.deg)
                message = str(R.string.ed_018) + Math.round(boxAngle) + "°"
            }
        }
    }

    // ---- rotate / scale by dragging anywhere ----

    /** While on, a drag on the canvas turns or sizes the selection about its center. */
    var spin by mutableStateOf(SpinMode.Off)
        private set
    private var spinFrom = Offset.Zero

    fun toggleSpin(mode: SpinMode) {
        if (spin == mode) {
            spin = SpinMode.Off
            message = null
            return
        }
        if (selectedIds.isEmpty()) {
            message = str(R.string.ed_003)
            return
        }
        selectTool(Tool.Select)
        spin = mode
        message = if (mode == SpinMode.Rotate) {
            str(R.string.ed_019)
        } else {
            str(R.string.ed_020)
        }
    }

    fun beginSpin(from: Offset) {
        remember()
        ftStart = shapes
        ftBox = selectionBounds()
        ftAngle = boxAngle
        spinFrom = from
    }

    fun applySpin(to: Offset) {
        val b = ftBox ?: return
        val c = Offset(b.centerX(), b.centerY())
        val a = spinFrom - c
        val v = to - c
        val m = Matrix()
        val r = if (spin == SpinMode.Rotate) {
            val deg = Math.toDegrees((kotlin.math.atan2(v.y, v.x) - kotlin.math.atan2(a.y, a.x)).toDouble()).toFloat()
            m.setRotate(deg, c.x, c.y)
            FtResult(m, false, true, deg)
        } else {
            // Measured against at least 48px, so a drag that starts on the center does not leap in size.
            val grow = (1f + (v.getDistance() - a.getDistance()) / maxOf(a.getDistance(), 48f / scale)).coerceIn(0.02f, 50f)
            m.setScale(grow, grow, c.x, c.y)
            FtResult(m, true, false)
        }
        shapes = ftStart.map { if (it.id in selectedIds) ftShape(it, r) else it }
        if (r.rotating) single?.let { setBoxAngle(it.id, ftAngle + r.deg) }
    }

    // ---- measure ----

    /** The two ends of the distance being measured, in artboard pixels. */
    var measureLine by mutableStateOf<Pair<Offset, Offset>?>(null)
        private set

    /** Both ends snap to shapes; the second also snaps to 15-degree angles. */
    fun measureDrag(from: Offset, to: Offset, snapPx: Float) {
        val a = snapped(from, snapPx)
        val b = snapped(to, snapPx, visibleShapes, a)
        measureLine = a to b
    }

    fun restoreMeasure(old: Pair<Offset, Offset>?) {
        measureLine = old
    }

    /** The measured distance becomes a drawn dimension line: one ordinary shape. */
    fun pinDimension() {
        val (a, b) = measureLine ?: return
        if ((b - a).getDistance() < 1f) return
        val outline = dimensionOutline(a, b)
        if (outline.isEmpty) return
        remember()
        shapes = shapes + customShape(nextId++, outline, PaintStyle.Fill, SHAPE_COLOR).copy(name = "بُعد")
        measureLine = null
        message = str(R.string.ed_021)
    }

    // ---- slices ----

    /** Export areas drawn with the slice tool, in artboard pixels. Saved with the project. */
    var slices by mutableStateOf<List<SliceArea>>(emptyList())
        private set

    /** The slice being dragged out; null once the finger lifts. */
    var sliceDraft by mutableStateOf<SliceArea?>(null)
        private set

    /** Index of the slice picked by a tap, or -1. */
    var sliceSel by mutableStateOf(-1)
        private set

    fun sliceDrag(from: Offset, to: Offset, snapPx: Float) {
        sliceDraft = SliceArea.of(snapped(from, snapPx), snapped(to, snapPx))
    }

    fun sliceCancel() {
        sliceDraft = null
    }

    /** Keeps the dragged area as a new slice when it is big enough. */
    fun sliceEnd() {
        val d = sliceDraft ?: return
        sliceDraft = null
        if (d.width < SLICE_MIN || d.height < SLICE_MIN) return
        if (slices.size >= SLICE_MAX) {
            message = str(R.string.ed_022, SLICE_MAX)
            return
        }
        slices = slices + d
        sliceSel = slices.lastIndex
        message = null
    }

    fun sliceTap(p: Offset) {
        sliceSel = slices.indexOfLast { it.contains(p) }
    }

    fun deleteSlice() {
        val i = sliceSel
        if (i !in slices.indices) return
        slices = slices.filterIndexed { k, _ -> k != i }
        sliceSel = -1
    }

    fun clearSlices() {
        slices = emptyList()
        sliceSel = -1
        sliceDraft = null
    }

    /** The picked slice as it was when the finger came down, and the corner that stays put while sizing. */
    private var sliceFrom: SliceArea? = null
    private var sliceFixed = Offset.Zero

    /** What a touch at [p] takes hold of on the picked slice: 0 the body, 1 to 4 a corner, -1 nothing. */
    fun sliceGrab(p: Offset, radiusPx: Float): Int {
        val sl = slices.getOrNull(sliceSel) ?: return -1
        val r = radiusPx / scale
        val corners = listOf(
            Offset(sl.left, sl.top), Offset(sl.right, sl.top),
            Offset(sl.right, sl.bottom), Offset(sl.left, sl.bottom),
        )
        val i = corners.indexOfFirst { (it - p).getDistance() <= r }
        if (i >= 0) {
            sliceFrom = sl
            sliceFixed = corners[(i + 2) % 4]
            return i + 1
        }
        if (sl.contains(p)) {
            sliceFrom = sl
            return 0
        }
        return -1
    }

    /** Moves the picked slice by [d] from where it was when grabbed. */
    fun sliceMoveBy(d: Offset) {
        val sl = sliceFrom ?: return
        putSlice(SliceArea(sl.left + d.x, sl.top + d.y, sl.right + d.x, sl.bottom + d.y))
    }

    /** Sizes the picked slice: the grabbed corner follows [to], the opposite one stays. */
    fun sliceResize(to: Offset, snapPx: Float) {
        if (sliceFrom == null) return
        val n = SliceArea.of(sliceFixed, snapped(to, snapPx))
        if (n.width >= SLICE_MIN && n.height >= SLICE_MIN) putSlice(n)
    }

    /** Puts the slice back as it was when grabbed (a second finger came down). */
    fun sliceRestore() {
        sliceFrom?.let { putSlice(it) }
    }

    fun sliceRelease() {
        sliceFrom = null
    }

    private fun putSlice(n: SliceArea) {
        val i = sliceSel
        if (i !in slices.indices) return
        slices = slices.mapIndexed { k, s -> if (k == i) n else s }
    }

    /** Brings back the slices saved with a project. */
    fun loadSlices(list: List<SliceArea>) {
        slices = list.filter { it.width >= SLICE_MIN && it.height >= SLICE_MIN }.take(SLICE_MAX)
        sliceSel = -1
        sliceDraft = null
        sliceFrom = null
    }

    // ---- free perspective ----

    /** The four corners of the free perspective (top left, top right, bottom right, bottom left) in world units; null when it is off. */
    var perspCorners by mutableStateOf<List<Offset>?>(null)
        private set
    private var perspBox: RectF? = null
    private var perspCorner = -1
    private var perspEdgeFrom: Offset = Offset.Zero
    private var perspEdgeStart: List<Offset> = emptyList()

    /** Puts four free corners on the selection; dragging them bends it in perspective. */
    fun startPerspective() {
        val b = selectionBounds()
        if (b == null || b.width() < 1f || b.height() < 1f) {
            message = str(R.string.ed_003)
            return
        }
        selectTool(Tool.Select)
        clearPreview()
        perspBox = RectF(b)
        perspCorners = listOf(
            Offset(b.left, b.top), Offset(b.right, b.top),
            Offset(b.right, b.bottom), Offset(b.left, b.bottom),
        )
        perspCorner = -1
        message = str(R.string.ed_023)
    }

    /** The handle within [radiusPx] screen pixels of [p]: a corner (0–3), else the middle of an edge (4–7, edge k lies between corners k and k+1), or -1. */
    fun perspectiveHit(p: Offset, radiusPx: Float): Int {
        val cs = perspCorners ?: return -1
        var best = -1
        var bestD = radiusPx / scale
        cs.forEachIndexed { i, c ->
            val d = (c - p).getDistance()
            if (d <= bestD) {
                best = i
                bestD = d
            }
        }
        if (best >= 0) return best
        for (k in cs.indices) {
            val mid = (cs[k] + cs[(k + 1) % cs.size]) / 2f
            val d = (mid - p).getDistance()
            if (d <= bestD) {
                best = 4 + k
                bestD = d
            }
        }
        return best
    }

    /** Takes hold of handle [i] (see [perspectiveHit]) with the finger at [p]. */
    fun perspectiveBegin(i: Int, p: Offset) {
        perspCorner = i
        perspEdgeFrom = p
        perspEdgeStart = perspCorners.orEmpty()
    }

    /** Moves the held corner to [p] and shows the result; a corner that would fold the frame stays where it was. */
    fun perspectiveDrag(p: Offset) {
        val cs = perspCorners ?: return
        val i = perspCorner
        if (i < 0 || i >= 8) return
        val next = cs.toMutableList()
        if (i < 4) {
            next[i] = p
        } else {
            // An edge slides as a whole, tilting the shape; with snapping on it can only slide along itself.
            val k = i - 4
            val a = perspEdgeStart[k]
            val b = perspEdgeStart[(k + 1) % 4]
            var d = p - perspEdgeFrom
            val len = (b - a).getDistance()
            if (smartSnapOn && len > 1e-3f) {
                val u = (b - a) / len
                d = u * (d.x * u.x + d.y * u.y)
            }
            next[k] = a + d
            next[(k + 1) % 4] = b + d
        }
        if (!isConvexQuad(next)) return
        val made = perspectiveShapes(next) ?: return
        perspCorners = next
        preview = made
    }

    fun perspectiveEnd() {
        perspCorner = -1
    }

    /** Keeps the bent shapes as one undo step. */
    fun applyPerspective() {
        val cs = perspCorners
        val made = cs?.let { perspectiveShapes(it) }
        cancelPerspective()
        if (made.isNullOrEmpty()) return
        remember()
        boxAngles = boxAngles - made.keys
        shapes = shapes.map { made[it.id] ?: it }
        message = null
    }

    fun cancelPerspective() {
        perspCorners = null
        perspBox = null
        perspCorner = -1
        clearPreview()
    }

    /** The selected shapes mapped from their bounds onto the quad [cs]; null when it cannot be done. */
    private fun perspectiveShapes(cs: List<Offset>): Map<Long, Shape>? {
        val b = perspBox ?: return null
        val src = floatArrayOf(b.left, b.top, b.right, b.top, b.right, b.bottom, b.left, b.bottom)
        val dst = floatArrayOf(cs[0].x, cs[0].y, cs[1].x, cs[1].y, cs[2].x, cs[2].y, cs[3].x, cs[3].y)
        val m = Matrix()
        if (!m.setPolyToPoly(src, 0, dst, 0, 4)) return null
        val out = HashMap<Long, Shape>()
        for (s in selectedShapes) {
            val p = APath(s.path)
            p.transform(m)
            val style = if (s.kind == ShapeKind.Line) PaintStyle.Fill else s.style
            out[s.id] = customShape(s.id, p, style, s.color, s.gradient, s.appearance).copy(
                groups = s.groups, shadows = s.shadows, mix = s.mix, layer = s.layer,
                hidden = s.hidden, locked = s.locked, name = s.name, mask = s.mask,
            )
        }
        return out
    }

    // ---- warp mesh ----

    /** The nodes of the warp mesh (see [warpGrid]) in world units; null when the warp is off. */
    var warpNodes by mutableStateOf<List<Offset>?>(null)
        private set
    private var warpBox: RectF? = null
    private var warpFrom: Offset = Offset.Zero
    private var warpStart: List<Offset> = emptyList()
    private var warpWeights: List<Float> = emptyList()

    /** True when every node of the mesh has its own handle; false when only the corners do and a drag in the mesh moves its neighbourhood. */
    var warpAdvanced by mutableStateOf(false)
        private set

    fun toggleWarpAdvanced() {
        if (warpNodes != null) warpAdvanced = !warpAdvanced
    }

    /** Lays a mesh of nodes over the selection; dragging them bends it. */
    fun startWarp() {
        val b = selectionBounds()
        if (b == null || b.width() < 1f || b.height() < 1f) {
            message = str(R.string.ed_003)
            return
        }
        selectTool(Tool.Select)
        clearPreview()
        warpBox = RectF(b)
        warpNodes = warpGrid(b)
        warpAdvanced = false
        warpWeights = emptyList()
        message = str(R.string.ed_warp_hint)
    }

    /** The handle within [radiusPx] screen pixels of [p] (the nearest): any node, or only the four corners unless the mesh is advanced; -1 if none. */
    fun warpHit(p: Offset, radiusPx: Float): Int {
        val ns = warpNodes ?: return -1
        var best = -1
        var bestD = radiusPx / scale
        ns.forEachIndexed { i, c ->
            if (!warpAdvanced && i != 0 && i != WARP_N - 1 && i != WARP_N * (WARP_N - 1) && i != WARP_N * WARP_N - 1) return@forEachIndexed
            val d = (c - p).getDistance()
            if (d <= bestD) {
                best = i
                bestD = d
            }
        }
        return best
    }

    /** Takes hold of node [i] with the finger at [p]; the node follows the finger's movement from there. */
    fun warpBegin(i: Int, p: Offset) {
        val ns = warpNodes ?: return
        if (i !in ns.indices) return
        warpFrom = p
        warpStart = ns
        warpWeights = List(ns.size) { if (it == i) 1f else 0f }
    }

    /** Takes hold of the mesh itself at [p] (simple mode only): the nodes around it follow the finger. False when [p] is off the mesh. */
    fun warpGrab(p: Offset): Boolean {
        val ns = warpNodes ?: return false
        if (warpAdvanced || !meshInside(ns, p)) return false
        val (u, v) = meshLocate(ns, p)
        warpFrom = p
        warpStart = ns
        warpWeights = meshWeights(u, v)
        return true
    }

    fun warpDrag(p: Offset) {
        val ns = warpNodes ?: return
        if (warpWeights.size != ns.size || warpStart.size != ns.size) return
        val d = p - warpFrom
        val next = List(ns.size) { warpStart[it] + d * warpWeights[it] }
        val made = warpShapes(next) ?: return
        warpNodes = next
        preview = made
    }

    fun warpEnd() {
        warpWeights = emptyList()
    }

    /** Keeps the warped shapes as one undo step. */
    fun applyWarp() {
        val ns = warpNodes
        val made = ns?.let { warpShapes(it) }
        cancelWarp()
        if (made.isNullOrEmpty()) return
        remember()
        boxAngles = boxAngles - made.keys
        shapes = shapes.map { made[it.id] ?: it }
        message = null
    }

    fun cancelWarp() {
        warpNodes = null
        warpBox = null
        warpAdvanced = false
        warpWeights = emptyList()
        clearPreview()
    }

    /** The selected shapes pushed through the mesh [nodes]; null when it cannot be done. */
    private fun warpShapes(nodes: List<Offset>): Map<Long, Shape>? {
        val b = warpBox ?: return null
        val picked = selectedShapes
        val all = picked.map { pathToContours(it.path) }
        val bent = meshWarp(all.flatten(), b, nodes)
        val out = HashMap<Long, Shape>()
        var at = 0
        for ((i, s) in picked.withIndex()) {
            val n = all[i].size
            if (n == 0) continue
            val path = contoursToPath(bent.subList(at, at + n), s.path.fillType)
            at += n
            val style = if (s.kind == ShapeKind.Line) PaintStyle.Fill else s.style
            out[s.id] = customShape(s.id, path, style, s.color, s.gradient, s.appearance).copy(
                groups = s.groups, shadows = s.shadows, mix = s.mix, layer = s.layer,
                hidden = s.hidden, locked = s.locked, name = s.name, mask = s.mask,
            )
        }
        return out
    }

    // ---- curvature path, edited after it is drawn ----

    private class CurveEdit(val id: Long, val pts: List<Pair<Offset, Boolean>>, val closed: Boolean, val shape: Shape)

    /** The last path drawn with «منحنى»; its points stay draggable until the tool changes or the shape changes some other way. */
    private var curveEdit by mutableStateOf<CurveEdit?>(null)
    private var curveIdx = -1

    private fun liveCurve(): CurveEdit? {
        val c = curveEdit ?: return null
        if (tool != Tool.Pen || !curvature || penAnchors.isNotEmpty()) return null
        return if (shapes.any { it === c.shape }) c else null
    }

    /** The points of the last «منحنى» path that can still be dragged; empty when none. */
    val curveEditPoints: List<Offset>
        get() = liveCurve()?.pts?.map { it.first } ?: emptyList()

    /** The curve point within [radiusPx] screen pixels of [p], or -1. */
    fun curveEditHit(p: Offset, radiusPx: Float): Int {
        val c = liveCurve() ?: return -1
        val r = radiusPx / scale
        var best = -1
        var bestD = r
        c.pts.forEachIndexed { i, (q, _) ->
            val d = (q - p).getDistance()
            if (d <= bestD) {
                best = i
                bestD = d
            }
        }
        return best
    }

    fun curveEditBegin(i: Int) {
        if (liveCurve() == null) return
        remember()
        curveIdx = i
    }

    /** Moves the held point to [p] and draws the path again through all its points. */
    fun curveEditDrag(p: Offset) {
        val c = curveEdit ?: return
        val i = curveIdx
        if (i !in c.pts.indices) return
        val pts = c.pts.mapIndexed { k, q -> if (k == i) p to q.second else q }
        val raw = contoursToPath(listOf(curvatureSpline(pts, c.closed)), APath.FillType.WINDING)
        val outline = if (c.closed) raw else strokeOutline(raw)
        if (outline.isEmpty) return
        val old = shapes.firstOrNull { it.id == c.id } ?: return
        val made = customShape(c.id, outline, old.style, old.color, old.gradient, old.appearance).copy(
            groups = old.groups, shadows = old.shadows, mix = old.mix, layer = old.layer,
            hidden = old.hidden, locked = old.locked, name = old.name, mask = old.mask,
        )
        shapes = shapes.map { if (it.id == c.id) made else it }
        curveEdit = CurveEdit(c.id, pts, c.closed, shapes.firstOrNull { it.id == c.id } ?: made)
    }

    fun curveEditEnd() {
        curveIdx = -1
    }

    // ---- live spiral ----

    private class SpiralEdit(
        val id: Long, val r: Float, val turns: Float, val divergence: Float, val inner: Float,
        val width: Float, val cw: Boolean, val cx: Float, val cy: Float, val handleDeg: Float, val shape: Shape,
    )

    /** The last spiral added; its handle stays until the shape changes some other way. */
    private var spiralEdit by mutableStateOf<SpiralEdit?>(null)
    private var spiralFrom: SpiralEdit? = null
    private var spiralTurned = 0f
    private var spiralLastDeg = 0f

    private fun liveSpiral(): SpiralEdit? {
        val e = spiralEdit ?: return null
        if (tool != Tool.Select || single?.id != e.id) return null
        return if (shapes.any { it === e.shape }) e else null
    }

    /** Where the spiral's handle sits: on its outer circle; null when there is none. */
    val spiralHandle: Offset?
        get() = liveSpiral()?.let { e ->
            val a = Math.toRadians(e.handleDeg.toDouble())
            Offset(e.cx + e.r * cos(a).toFloat(), e.cy + e.r * sin(a).toFloat())
        }

    fun spiralHit(p: Offset, radiusPx: Float): Boolean {
        val h = spiralHandle ?: return false
        return (h - p).getDistance() <= radiusPx / scale
    }

    fun spiralBegin() {
        val e = liveSpiral() ?: return
        remember()
        spiralFrom = e
        spiralTurned = 0f
        spiralLastDeg = e.handleDeg
    }

    /** The handle follows [p]: its distance from the center sets the size, going round adds or removes turns. */
    fun spiralDrag(p: Offset) {
        val e = spiralFrom ?: return
        val v = p - Offset(e.cx, e.cy)
        val r = v.getDistance()
        if (r < 1f) return
        val deg = Math.toDegrees(kotlin.math.atan2(v.y, v.x).toDouble()).toFloat()
        var step = deg - spiralLastDeg
        while (step > 180f) step -= 360f
        while (step < -180f) step += 360f
        spiralTurned += step
        spiralLastDeg = deg
        val turns = (e.turns + (if (e.cw) spiralTurned else -spiralTurned) / 360f).coerceIn(0.25f, 50f)
        val line = spiralPath(e.cx, e.cy, r, turns, e.divergence, e.inner, e.cw)
        val outline = strokeOutline(line, e.width)
        if (outline.isEmpty) return
        val old = shapes.firstOrNull { it.id == e.id } ?: return
        val made = customShape(e.id, outline, old.style, old.color, old.gradient, old.appearance).copy(
            groups = old.groups, shadows = old.shadows, mix = old.mix, layer = old.layer,
            hidden = old.hidden, locked = old.locked, name = old.name, mask = old.mask,
        )
        shapes = shapes.map { if (it.id == e.id) made else it }
        spiralEdit = SpiralEdit(e.id, r, turns, e.divergence, e.inner, e.width, e.cw, e.cx, e.cy, deg, shapes.firstOrNull { it.id == e.id } ?: made)
        message = str(R.string.ed_025) + fmt(turns) + str(R.string.ed_024) + fmt(r)
    }

    fun spiralEnd() {
        spiralFrom = null
    }

    // ---- transform values ----

    /**
     * Moves, sizes and turns the selection about a reference point ([fx], [fy]: 0, 0.5 or 1 of the box).
     * Absolute: [v] is X, Y of that point, width, height and angle. Otherwise: move X, move Y, width %, height % and turn.
     */
    fun transformSelection(v: List<Float>, fx: Float, fy: Float, absolute: Boolean) {
        val b = selectionBounds() ?: return
        if (v.size < 5 || v.any { !it.isFinite() }) return
        val rx = b.left + b.width() * fx
        val ry = b.top + b.height() * fy
        val sx: Float
        val sy: Float
        val deg: Float
        val tx: Float
        val ty: Float
        if (absolute) {
            sx = if (b.width() < 0.001f) 1f else v[2] / b.width()
            sy = if (b.height() < 0.001f) 1f else v[3] / b.height()
            deg = v[4] - boxAngle
            tx = v[0] - rx
            ty = v[1] - ry
        } else {
            tx = v[0]
            ty = v[1]
            sx = v[2] / 100f
            sy = v[3] / 100f
            deg = v[4]
        }
        if (sx <= 0f || sy <= 0f || sx > 1000f || sy > 1000f) {
            message = str(R.string.ed_026)
            return
        }
        if (sx == 1f && sy == 1f && deg == 0f && tx == 0f && ty == 0f) return
        val m = Matrix()
        m.setScale(sx, sy, rx, ry)
        m.postRotate(deg, rx, ry)
        m.postTranslate(tx, ty)
        val id = single?.id
        val was = boxAngle
        applyToSelection(m, keepSquare = sx == sy)
        if (id != null && deg != 0f) setBoxAngle(id, was + deg)
        message = null
    }

    private fun isConvexQuad(cs: List<Offset>): Boolean {
        var sign = 0
        for (i in 0 until 4) {
            val a = cs[i]
            val b = cs[(i + 1) % 4]
            val c = cs[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            if (kotlin.math.abs(cross) < 0.01f) return false
            val s = if (cross > 0f) 1 else -1
            if (sign == 0) sign = s else if (s != sign) return false
        }
        return true
    }

    // ---- tool switching ----

    fun selectTool(t: Tool) {
        if (t != tool) leavePen()
        if (perspCorners != null) cancelPerspective()
        if (warpNodes != null) cancelWarp()
        if (t != Tool.Pen) curveEdit = null
        freeTransformOn = false
        spin = SpinMode.Off
        tool = t
        if (t == Tool.Knife || t == Tool.Gradient) multiSelect = false
        gradLine = null
        measureLine = null
        sliceDraft = null
        if (t == Tool.Slice) multiSelect = false
        if (t == Tool.Measure) {
            multiSelect = false
            selectedIds = emptyList()
        }
        if (t == Tool.Point || t == Tool.Pen || t == Tool.Board) {
            multiSelect = false
            selectedIds = if (t == Tool.Point) selectedIds.takeLast(1) else emptyList()
        }
        message = null
    }

    // ---- point tool ----

    /** The selected anchor of the selected shape, if it still exists. */
    val activeAnchor: AnchorRef?
        get() {
            val s = single ?: return null
            val ref = pointSel ?: return null
            if (s.id != pointShapeId) return null
            val a = s.nodes.getOrNull(ref.c)?.anchors?.getOrNull(ref.i)
            return if (a == null) null else ref
        }

    val activeAnchorData: Anchor?
        get() {
            val ref = activeAnchor ?: return null
            return single?.nodes?.get(ref.c)?.anchors?.get(ref.i)
        }

    /** The chosen points when several can be chosen; empty if another shape is selected now. */
    val chosenPoints: Set<AnchorRef>
        get() {
            val s = single ?: return emptySet()
            if (!pointMulti || s.id != pointShapeId) return emptySet()
            return pointSet.filter { s.nodes.getOrNull(it.c)?.anchors?.getOrNull(it.i) != null }.toSet()
        }

    fun togglePointMulti() {
        val current = activeAnchor
        pointMulti = !pointMulti
        pointSet = if (pointMulti && current != null) setOf(current) else emptySet()
        pointSel = null
        message = null
    }

    fun chooseAllPoints() {
        val s = single ?: return
        pointShapeId = s.id
        pointSet = s.nodes.flatMapIndexed { ci, c -> c.anchors.indices.map { AnchorRef(ci, it) } }.toSet()
    }

    fun clearPoints() {
        pointSet = emptySet()
    }

    /** A press on a point adds it; returns true when it was already chosen (a tap then removes it). */
    fun pressPoint(ref: AnchorRef): Boolean {
        val had = ref in chosenPoints
        val base = chosenPoints
        pointShapeId = single?.id ?: return false
        pointSet = base + ref
        return had
    }

    fun unchoosePoint(ref: AnchorRef) {
        pointSet = pointSet - ref
    }

    fun deleteChosenPoints() {
        val s = single ?: return
        val chosen = chosenPoints
        if (chosen.isEmpty()) return
        var refused = false
        val cs = s.nodes.mapIndexed { ci, c ->
            val kept = c.anchors.filterIndexed { ai, _ -> AnchorRef(ci, ai) !in chosen }
            if (kept.size == c.anchors.size) {
                c
            } else if (kept.size < (if (c.closed) 3 else 2)) {
                refused = true
                c
            } else {
                c.copy(anchors = kept)
            }
        }
        if (cs == s.nodes) {
            message = str(R.string.ed_027)
            return
        }
        remember()
        applyContours(s, cs)
        pointSet = emptySet()
        if (refused) message = str(R.string.ed_028)
    }

    fun selectAnchor(ref: AnchorRef) {
        pointShapeId = single?.id ?: return
        pointSel = ref
    }

    fun pointHandleAt(p: Offset, radiusPx: Float): HandleHit? {
        val a = activeAnchorData ?: return null
        val r = radiusPx / scale
        var best: HandleHit? = null
        var bestD = r
        if (a.hasOut && (a.hOut - p).getDistance() <= bestD) {
            bestD = (a.hOut - p).getDistance()
            best = HandleHit(true, a.hOut)
        }
        if (a.hasIn && (a.hIn - p).getDistance() <= bestD) {
            best = HandleHit(false, a.hIn)
        }
        return best
    }

    fun pointAnchorAt(p: Offset, radiusPx: Float): AnchorRef? {
        val s = single ?: return null
        val r = radiusPx / scale
        var best: AnchorRef? = null
        var bestD = r
        s.nodes.forEachIndexed { ci, c ->
            c.anchors.forEachIndexed { ai, a ->
                val d = (a.p - p).getDistance()
                if (d <= bestD) {
                    bestD = d
                    best = AnchorRef(ci, ai)
                }
            }
        }
        return best
    }

    fun pointSegmentAt(p: Offset, tolPx: Float): SegHit? {
        val s = single ?: return null
        var bestD = tolPx / scale
        var best: SegHit? = null
        s.nodes.forEachIndexed { ci, c ->
            for (i in 0 until c.segmentCount) {
                val (t, d) = c.segment(i).nearest(p)
                if (d <= bestD && t > 0.02f && t < 0.98f) {
                    bestD = d
                    best = SegHit(ci, i, t)
                }
            }
        }
        return best
    }

    /** Writes edited anchors back as the shape's outline (rounded corners are reset). */
    private fun applyContours(s0: Shape, cs: List<Contour>) {
        val path = contoursToPath(cs, s0.sharpPath.fillType)
        val ns = customShape(s0.id, path, s0.style, s0.color, s0.gradient, s0.appearance).keepFrom(s0)
        shapes = shapes.map { if (it.id == s0.id) ns else it }
        if (s0.corners.isNotEmpty()) message = str(R.string.ed_029)
    }

    fun beginPointEdit() {
        val s = single ?: return
        remember()
        pStartShape = s
        pStart = s.nodes
    }

    /** travel = finger travel since the drag began, in world units. */
    fun dragAnchor(ref: AnchorRef, travel: Offset, snapPx: Float) {
        val s0 = pStartShape ?: return
        val c = pStart.getOrNull(ref.c) ?: return
        val a0 = c.anchors.getOrNull(ref.i) ?: return
        val others = shapes.filter { it.id != s0.id && !it.hidden }
        val q = snapped(a0.p + travel, snapPx, others)
        val d = q - a0.p
        val moving = if (pointMulti && ref in pointSet) pointSet else setOf(ref)
        val cs = pStart.mapIndexed { ci, contour ->
            contour.copy(
                anchors = contour.anchors.mapIndexed { ai, a ->
                    if (AnchorRef(ci, ai) in moving) a.moved(d) else a
                },
            )
        }
        applyContours(s0, cs)
    }

    fun dragHandle(ref: AnchorRef, out: Boolean, pos: Offset) {
        val s0 = pStartShape ?: return
        val c = pStart.getOrNull(ref.c) ?: return
        val a0 = c.anchors.getOrNull(ref.i) ?: return
        val cs = pStart.toMutableList()
        cs[ref.c] = c.replace(ref.i, a0.withHandle(out, pos))
        applyContours(s0, cs)
    }

    fun addPointAt(hit: SegHit) {
        val s = single ?: return
        val cs = s.nodes.toMutableList()
        val c = cs.getOrNull(hit.c) ?: return
        if (hit.seg >= c.segmentCount) return
        remember()
        val (nc, idx) = c.inserted(hit.seg, hit.t)
        cs[hit.c] = nc
        applyContours(s, cs)
        pointShapeId = s.id
        pointSet = emptySet()
        pointSel = AnchorRef(hit.c, idx)
    }

    /** Adds a point in the middle of the segment after the active point. */
    fun addPointAfterActive() {
        val s = single ?: return
        val ref = activeAnchor ?: run {
            message = str(R.string.ed_030)
            return
        }
        val c = s.nodes.getOrNull(ref.c) ?: return
        if (ref.i >= c.segmentCount) {
            message = str(R.string.ed_031)
            return
        }
        addPointAt(SegHit(ref.c, ref.i, 0.5f))
    }

    fun deleteSelectedPoint() {
        val s = single ?: return
        val ref = activeAnchor ?: return
        val cs = s.nodes.toMutableList()
        val c = cs[ref.c]
        val least = if (c.closed) 3 else 2
        if (c.anchors.size <= least) {
            message = str(R.string.ed_027)
            return
        }
        remember()
        cs[ref.c] = c.copy(anchors = c.anchors.filterIndexed { i, _ -> i != ref.i })
        applyContours(s, cs)
        pointSel = null
    }

    /** The points the convert button acts on: every chosen point, or the active one. */
    private fun convertTargets(): List<AnchorRef> {
        val many = chosenPoints
        if (many.isNotEmpty()) return many.sortedWith(compareBy({ it.c }, { it.i }))
        return listOfNotNull(activeAnchor)
    }

    val canConvert: Boolean
        get() = convertTargets().isNotEmpty()

    val convertLabel: String
        get() {
            val s = single ?: return "نقطة ناعمة"
            val refs = convertTargets()
            val allSmooth = refs.isNotEmpty() && refs.all { s.nodes[it.c].anchors[it.i].smooth }
            val name = if (allSmooth) "نقطة حادة" else "نقطة ناعمة"
            return if (refs.size > 1) "$name (${refs.size})" else name
        }

    /** Smooth points become sharp ones without handles (all smooth already); otherwise every point becomes smooth. */
    fun toggleSmooth() {
        val s = single ?: return
        val refs = convertTargets()
        if (refs.isEmpty()) return
        val sharp = refs.all { s.nodes[it.c].anchors[it.i].smooth }
        val cs = s.nodes.toMutableList()
        var changed = false
        for (ref in refs) {
            val c = cs[ref.c]
            val a = c.anchors[ref.i]
            val updated = if (sharp) {
                Anchor.corner(a.p)
            } else if (a.smooth) {
                a
            } else {
                val (prev, next) = c.neighbours(ref.i)
                a.smoothed(prev, next)
            }
            if (updated == null) continue
            cs[ref.c] = c.replace(ref.i, updated)
            changed = true
        }
        if (!changed) {
            message = str(R.string.ed_032)
            return
        }
        remember()
        applyContours(s, cs)
    }

    /** The two handles of a smooth point stop following each other. */
    fun breakHandles() {
        val s = single ?: return
        val ref = activeAnchor ?: return
        val cs = s.nodes.toMutableList()
        val c = cs[ref.c]
        val a = c.anchors[ref.i]
        if (!a.smooth) return
        remember()
        cs[ref.c] = c.replace(ref.i, a.copy(smooth = false))
        applyContours(s, cs)
    }

    // ---- node numbers, equal handles, delete keeping the shape, add points ----

    /** X, Y, then length and angle (degrees) of the in handle and of the out handle of the active point. */
    fun nodeInitial(): List<Float> {
        val a = activeAnchorData ?: return emptyList()
        val din = a.hIn - a.p
        val dout = a.hOut - a.p
        fun deg(d: Offset) = Math.toDegrees(kotlin.math.atan2(d.y, d.x).toDouble()).toFloat()
        return listOf(
            a.p.x, a.p.y,
            if (a.hasIn) din.getDistance() else 0f, if (a.hasIn) deg(din) else 0f,
            if (a.hasOut) dout.getDistance() else 0f, if (a.hasOut) deg(dout) else 0f,
        )
    }

    private fun nodeContours(s: Shape, ref: AnchorRef, v: List<Float>): List<Contour>? {
        if (v.size < 6 || v.any { !it.isFinite() }) return null
        if (v[2] < 0f || v[4] < 0f || v[2] > 100_000f || v[4] > 100_000f) return null
        val c = s.nodes.getOrNull(ref.c) ?: return null
        if (ref.i !in c.anchors.indices) return null
        val p = Offset(v[0], v[1])
        fun handle(len: Float, deg: Float): Offset {
            if (len < 0.5f) return p
            val r = Math.toRadians(deg.toDouble())
            return p + Offset(cos(r).toFloat(), sin(r).toFloat()) * len
        }
        val raw = Anchor(p, handle(v[2], v[3]), handle(v[4], v[5]), false)
        val a = markSmooth(listOf(raw)).first()
        return s.nodes.toMutableList().also { it[ref.c] = c.replace(ref.i, a) }
    }

    private fun nodeShape(s0: Shape, cs: List<Contour>): Shape =
        customShape(s0.id, contoursToPath(cs, s0.sharpPath.fillType), s0.style, s0.color, s0.gradient, s0.appearance).keepFrom(s0)

    fun previewNodes(v: List<Float>?) {
        val s = single ?: return
        val ref = activeAnchor ?: return
        val cs = v?.let { nodeContours(s, ref, it) }
        if (cs == null) clearPreview() else preview = mapOf(s.id to nodeShape(s, cs))
    }

    fun applyNodes(v: List<Float>) {
        clearPreview()
        val s = single ?: return
        val ref = activeAnchor ?: return
        val cs = nodeContours(s, ref, v)
        if (cs == null) {
            message = str(R.string.ed_033)
            return
        }
        remember()
        applyContours(s, cs)
    }

    fun cancelNodes() {
        clearPreview()
    }

    /** Both handles of the chosen (or active) points get one length and opposite directions. */
    fun equalizeHandles() {
        val s = single ?: return
        val refs = convertTargets()
        if (refs.isEmpty()) {
            message = str(R.string.ed_030)
            return
        }
        val cs = s.nodes.toMutableList()
        var done = 0
        for (ref in refs) {
            val c = cs[ref.c]
            val e = c.anchors[ref.i].equalized() ?: continue
            cs[ref.c] = c.replace(ref.i, e)
            done++
        }
        if (done == 0) {
            message = str(R.string.ed_034)
            return
        }
        remember()
        applyContours(s, cs)
        message = str(R.string.ed_035, done)
    }

    /** Deletes the chosen (or active) points; the curve is refitted across each gap so the shape stays. */
    fun deleteKeepingShape() {
        val s = single ?: return
        val refs = convertTargets()
        if (refs.isEmpty()) {
            message = str(R.string.ed_030)
            return
        }
        val cs = s.nodes.toMutableList()
        var done = 0
        for (ci in cs.indices) {
            val gone = refs.filter { it.c == ci }.map { it.i }.toSet()
            if (gone.isEmpty()) continue
            val r = cs[ci].withoutKeepingShape(gone)
            if (r == null) {
                message = str(R.string.ed_027)
                return
            }
            cs[ci] = r
            done += gone.size
        }
        remember()
        applyContours(s, cs)
        pointSel = null
        pointSet = emptySet()
        message = str(R.string.ed_036, done)
    }

    /** One chosen point: a point after it; several: a point in the middle of each segment between two neighbouring chosen points. */
    fun addPointsBetween() {
        val s = single ?: return
        val refs = convertTargets()
        if (refs.isEmpty()) {
            message = str(R.string.ed_030)
            return
        }
        val cs = s.nodes.toMutableList()
        var added = 0
        for (ci in cs.indices) {
            val idx = refs.filter { it.c == ci }.map { it.i }.toSet()
            if (idx.isEmpty()) continue
            val c0 = cs[ci]
            val n = c0.anchors.size
            val segs = (0 until c0.segmentCount)
                .filter { sg -> if (idx.size == 1) sg in idx else sg in idx && (sg + 1) % n in idx }
                .sortedDescending()
            var c = c0
            for (sg in segs) {
                c = c.inserted(sg, 0.5f).first
                added++
            }
            cs[ci] = c
        }
        if (added == 0) {
            message = str(R.string.ed_037)
            return
        }
        remember()
        applyContours(s, cs)
        pointSel = null
        pointSet = emptySet()
        message = str(R.string.ed_038, added)
    }

    // ---- pen ----

    /** يختار «قلم» (curved=false) أو «انحناء» (curved=true). */
    fun usePen(curved: Boolean) {
        if (tool == Tool.Pen && curvature != curved) leavePen()
        curvature = curved
        selectTool(Tool.Pen)
    }

    private fun curveSet(pts: List<Pair<Offset, Boolean>>) {
        curvePts = pts
        penAnchors = if (pts.isEmpty()) emptyList() else curvatureSpline(pts, false).anchors
    }

    /** Returns true when the press closed the path (the gesture is then over). */
    fun penDown(p: Offset, snapPx: Float, closePx: Float): Boolean {
        if (selectedIds.isNotEmpty()) selectedIds = emptyList()
        val first = penAnchors.firstOrNull()
        if (first != null && penAnchors.size >= 3 && (p - first.p).getDistance() <= closePx / scale) {
            finishPen(true)
            return true
        }
        val q = snapped(p, snapPx)
        if (curvature) curveSet(curvePts + (q to false)) else penAnchors = penAnchors + Anchor.corner(q)
        penPlaced = true
        return false
    }

    /** Dragging after a press pulls out symmetric handles: a smooth point. */
    fun penDrag(p: Offset) {
        if (!penPlaced) return
        if (curvature) {
            curveSet(curvePts.dropLast(1) + (p to false))
            return
        }
        val a = penAnchors.lastOrNull() ?: return
        penAnchors = penAnchors.dropLast(1) + Anchor(a.p, a.p * 2f - p, p, true)
    }

    fun penCancelPress() {
        if (penPlaced) {
            if (curvature) curveSet(curvePts.dropLast(1)) else penAnchors = penAnchors.dropLast(1)
            penPlaced = false
        }
    }

    fun penUp() {
        penPlaced = false
    }

    fun cancelPen() {
        curvePts = listOf()
        penAnchors = emptyList()
        penPlaced = false
    }

    fun finishPen(closed: Boolean) {
        val list = if (curvature) curvatureSpline(curvePts, closed).anchors else penAnchors
        if (list.size < (if (closed) 3 else 2)) {
            message = if (closed) str(R.string.ed_040) else str(R.string.ed_039)
            return
        }
        val raw = contoursToPath(listOf(Contour(list, closed)), APath.FillType.WINDING)
        val outline = if (closed) raw else strokeOutline(raw)
        if (outline.isEmpty) {
            message = str(R.string.ed_041)
            return
        }
        remember()
        val s = customShape(nextId++, outline, PaintStyle.Fill, SHAPE_COLOR)
        shapes = shapes + s
        selectedIds = listOf(s.id)
        val kept = shapes.lastOrNull { it.id == s.id }
        curveEdit = if (curvature && kept != null) CurveEdit(s.id, curvePts, closed, kept) else null
        curvePts = listOf()
        penAnchors = emptyList()
        penPlaced = false
        message = when {
            curvature -> str(R.string.ed_042)
            closed -> null
            else -> str(R.string.ed_043)
        }
    }

    // ---- pencil ----

    fun pencilBegin(p: Offset) {
        pencilPoints = listOf(p)
        pencilForce = listOf(Stylus.force())
        message = null
    }

    fun pencilMove(p: Offset) {
        val last = pencilPoints.lastOrNull() ?: return
        if ((p - last).getDistance() * scale < 2f || pencilPoints.size >= 4000) return
        pencilPoints = pencilPoints + p
        pencilForce = pencilForce + Stylus.force()
    }

    fun pencilCancel() {
        pencilPoints = emptyList()
        pencilForce = emptyList()
    }

    fun togglePencilPressure() {
        pencilPressureOn = !pencilPressureOn
    }

    fun toggleShaper() {
        shaperOn = !shaperOn
        message = if (shaperOn) str(R.string.ed_044) else null
    }

    fun togglePencilMerge() {
        pencilMerge = !pencilMerge
    }

    /** The next stroke starts a shape of its own. */
    fun newPencilShape() {
        selectedIds = emptyList()
    }

    fun changePencil(width: Float, smooth: Float) {
        if (width < 1f || width > 200f || smooth < 0.5f || smooth > 30f) {
            message = str(R.string.ed_045)
            return
        }
        pencilWidth = width
        pencilSmooth = smooth
        message = null
    }

    /** The stroke becomes a filled outline; with a shape selected it is united with it as one shape. */
    fun pencilEnd(tapTolPx: Float) {
        val pts = pencilPoints
        val force = pencilForce
        pencilPoints = emptyList()
        pencilForce = emptyList()
        shapeEdit = null
        if (pts.size < 2) {
            if (brush.mode == BrushMode.Scissors) {
                pts.firstOrNull()?.let { scissorsTap(it, tapTolPx) }
                return
            }
            // A tap without drawing selects the shape under the finger (or clears the selection).
            val hit = pts.firstOrNull()?.let { hitTest(it, tapTolPx) }
            selectedIds = if (hit != null) listOf(hit.id) else emptyList()
            return
        }
        if (brush.mode != BrushMode.Pencil) {
            brushEnd(pts)
            return
        }
        if (shaperOn) {
            val found = recogniseShape(pts)
            if (found != null) {
                remember()
                val made = found.make(nextId++)
                shapes = shapes + made
                selectedIds = listOf(made.id)
                message = "Shaper: ${found.name}"
                shapeEdit = ShapeEdit(made.id, found.kind)
                return
            }
        }
        val contour = fitStroke(pts, pencilSmooth) ?: return
        val raw = contoursToPath(listOf(contour), APath.FillType.WINDING)
        // A stylus makes the line wider where it pressed firmly or leaned; a finger keeps it even.
        val profile = if (pencilPressureOn && forceVaries(force, pts.size)) forceProfile(pts, force) else null
        val stroke = (if (profile != null) pressureOutline(raw) { t -> pencilWidth * profile(t) } else null)
            ?: strokeOutline(raw, pencilWidth)
        if (stroke.isEmpty || isSliver(stroke)) {
            message = str(R.string.ed_046)
            return
        }
        val target = single
        if (pencilMerge && target != null && target.touchable) {
            val path = combinePaths(listOf(target.path, stroke), BoolOp.Union)?.firstOrNull()
            if (path == null) {
                message = str(R.string.ed_047)
                return
            }
            remember()
            val merged = customShape(target.id, path, target.style, target.color, target.gradient, target.appearance)
                .copy(groups = target.groups)
            shapes = shapes.map { if (it.id == target.id) merged else it }
            return
        }
        remember()
        val s = customShape(nextId++, stroke, PaintStyle.Fill, SHAPE_COLOR)
        shapes = shapes + s
        selectedIds = listOf(s.id)
        if (pencilMerge) message = str(R.string.ed_048)
    }

    // ---- eraser, path eraser and blob brush (share the free-hand tool) ----

    val brush = BrushState()

    fun useBrush(mode: BrushMode) {
        selectTool(Tool.Pencil)
        brush.mode = mode
        message = when (mode) {
            BrushMode.Pencil -> null
            BrushMode.Blob -> str(R.string.ed_049)
            BrushMode.Eraser -> str(R.string.ed_050)
            BrushMode.PathEraser -> str(R.string.ed_051)
            BrushMode.Scissors -> str(R.string.ed_052)
            BrushMode.Scallop -> str(R.string.ed_053)
            BrushMode.Crystallize -> str(R.string.ed_054)
            BrushMode.Wrinkle -> str(R.string.ed_055)
            BrushMode.Warp -> str(R.string.ed_056)
            BrushMode.Twirl -> str(R.string.ed_057)
            BrushMode.Pucker -> str(R.string.ed_058)
            BrushMode.Bloat -> str(R.string.ed_059)
        }
        if (mode != BrushMode.Eraser) brush.invert = false
    }

    fun cycleBrushSize() {
        brush.size = BRUSH_SIZES[(BRUSH_SIZES.indexOf(brush.size) + 1) % BRUSH_SIZES.size]
    }

    fun brushSizeLabel(): String = BRUSH_SIZE_LABELS.getOrElse(BRUSH_SIZES.indexOf(brush.size)) { Math.round(brush.size).toString() }

    /** The selected shapes, or every touchable shape when nothing is selected. */
    private fun brushTargets(): List<Shape> {
        val sel = selectedShapes.filter { it.touchable }
        return if (sel.isNotEmpty()) sel else pickable()
    }

    private fun applyBrushEdits(edits: Map<Long, APath?>, asLines: Boolean) {
        remember()
        shapes = shapes.mapNotNull { s ->
            if (!edits.containsKey(s.id)) return@mapNotNull s
            val p = edits[s.id]
            if (p == null || p.isEmpty) return@mapNotNull null
            val made = if (asLines) {
                customShape(s.id, p, PaintStyle.Fill, s.appearance?.fills?.firstOrNull()?.color ?: s.color)
            } else {
                customShape(s.id, p, s.style, s.color, s.gradient, s.appearance)
            }
            made.keepFrom(s)
        }
        selectedIds = selectedIds.filter { id -> shapes.any { it.id == id } }
    }

    /** The shape the blob stroke joins: the closest one within [snap] of an end, or one it overlaps. */
    private fun blobTarget(line: List<Offset>, size: Float, snap: Float): Shape? {
        val stroke = strokeOutline(polyPath(line), size)
        val box = boundsOf(stroke)
        box.inset(-snap, -snap)
        var best: Shape? = null
        var bestD = Float.MAX_VALUE
        for (t in brushTargets()) {
            if (!RectF.intersects(boundsOf(t.path), box)) continue
            val touched = combinePaths(listOf(t.path, stroke), BoolOp.Intersect)
            val d = if (touched != null && touched.isNotEmpty()) {
                0f
            } else {
                val o = outlinePoints(t.path, size)
                minOf(nearestDist(line.first(), o), nearestDist(line.last(), o))
            }
            if (d <= snap && d < bestD) {
                best = t
                bestD = d
            }
        }
        return best
    }

    private fun brushEnd(pts: List<Offset>) {
        val size = brush.size
        when (brush.mode) {
            BrushMode.Pencil -> return
            BrushMode.Eraser -> {
                val contour = fitStroke(pts, 3f) ?: return
                val stroke = strokeOutline(contoursToPath(listOf(contour), APath.FillType.WINDING), size)
                if (stroke.isEmpty) return
                val box = boundsOf(stroke)
                val edits = HashMap<Long, APath?>()
                for (t in brushTargets()) {
                    if (!RectF.intersects(boundsOf(t.path), box)) continue
                    val touched = combinePaths(listOf(t.path, stroke), BoolOp.Intersect)
                    if (touched == null || touched.isEmpty()) continue
                    val rest = if (brush.invert) touched else combinePaths(listOf(t.path, stroke), BoolOp.Difference) ?: continue
                    edits[t.id] = rest.firstOrNull()?.let { tidy(it) }
                }
                if (edits.isEmpty()) {
                    message = str(R.string.ed_060)
                    return
                }
                applyBrushEdits(edits, false)
                message = null
            }
            BrushMode.Scissors -> {
                message = str(R.string.ed_061)
            }
            BrushMode.Scallop, BrushMode.Crystallize, BrushMode.Wrinkle,
            BrushMode.Warp, BrushMode.Twirl, BrushMode.Pucker, BrushMode.Bloat -> {
                val line = brushCenterline(pts) ?: return
                val kind = when (brush.mode) {
                    BrushMode.Scallop -> LiquifyKind.Scallop
                    BrushMode.Crystallize -> LiquifyKind.Crystallize
                    BrushMode.Warp -> LiquifyKind.Warp
                    BrushMode.Twirl -> LiquifyKind.Twirl
                    BrushMode.Pucker -> LiquifyKind.Pucker
                    BrushMode.Bloat -> LiquifyKind.Bloat
                    else -> LiquifyKind.Wrinkle
                }
                val diameter = size * 4f
                val box = RectF(boundsOf(polyPath(line)))
                box.inset(-diameter / 2f, -diameter / 2f)
                val edits = HashMap<Long, APath?>()
                for (t in brushTargets()) {
                    if (!RectF.intersects(boundsOf(t.path), box)) continue
                    val done = liquifyStroke(pathToContours(t.path), line, kind, diameter, t.id) ?: continue
                    edits[t.id] = contoursToPath(done, t.path.fillType)
                }
                if (edits.isEmpty()) {
                    message = str(R.string.ed_062)
                    return
                }
                applyBrushEdits(edits, false)
                message = null
            }
            BrushMode.PathEraser -> {
                val line = brushCenterline(pts) ?: return
                val radius = size / 2f
                val box = RectF(boundsOf(polyPath(line)))
                box.inset(-radius, -radius)
                val edits = HashMap<Long, APath?>()
                for (t in brushTargets()) {
                    if (!RectF.intersects(boundsOf(t.path), box)) continue
                    val runs = pathEraseRuns(t.path, line, radius) ?: continue
                    edits[t.id] = if (runs.isEmpty()) null else runsToOutline(runs)
                }
                if (edits.isEmpty()) {
                    message = str(R.string.ed_063)
                    return
                }
                applyBrushEdits(edits, true)
                message = str(R.string.ed_064)
            }
            BrushMode.Blob -> {
                val line = brushCenterline(pts) ?: return
                val snap = size * 1.2f + 16f / scale
                val target = blobTarget(line, size, snap)
                val fitted = if (target != null) {
                    snapEnds(line, outlinePoints(target.path, size), snap, maxOf(size * 2.5f, 20f))
                } else {
                    line
                }
                val merged = blobMerge(target?.path, fitted, size)?.let { tidy(it) }
                if (merged == null || merged.isEmpty || isSliver(merged)) {
                    message = str(R.string.ed_065)
                    return
                }
                remember()
                if (target != null) {
                    val s = customShape(target.id, merged, target.style, target.color, target.gradient, target.appearance)
                        .copy(groups = target.groups, shadows = target.shadows, mix = target.mix)
                    shapes = shapes.map { if (it.id == target.id) s else it }
                    selectedIds = listOf(target.id)
                } else {
                    val s = customShape(nextId++, merged, PaintStyle.Fill, SHAPE_COLOR)
                    shapes = shapes + s
                    selectedIds = listOf(s.id)
                }
            }
        }
    }

    // ---- shape builder ----

    /** Works on the selected shapes when there are two or more, otherwise on the whole drawing. */
    fun useBuilder() {
        if (tool == Tool.Builder) return
        val picked = selectedIds.toSet()
        leavePen()
        val usable = shapes.filter { it.touchable }
        val sources = if (picked.size >= 2) usable.filter { it.id in picked } else usable
        if (sources.isEmpty()) {
            message = str(R.string.ed_066)
            return
        }
        if (sources.size > BUILD_MAX_SHAPES) {
            message = str(R.string.ed_067, BUILD_MAX_SHAPES, sources.size)
            return
        }
        buildWalls = sources.filter { isWall(it) }.map { it.id }
        val state = builderStart(sources.map { it.id }.toSet(), gapSize)
        if (state == null) {
            message = str(R.string.ed_068, BUILD_MAX_REGIONS)
            return
        }
        build = state
        buildPast = emptyList()
        buildSaved = emptyList()
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        buildHeld = false
        buildMode = BuildMode.Merge
        selectedIds = emptyList()
        multiSelect = false
        tool = Tool.Builder
        message = null
    }

    /** Lines in the builder: they cut the pieces but stay lines. */
    private var buildWalls = listOf<Long>()

    /** A line or an open path with no fill (or with one, when [buildOpenClosed] is off): a wall for the builder, not a piece. */
    private fun isWall(s: Shape): Boolean {
        val open = s.kind == ShapeKind.Line || pathToContours(s.path).all { !it.closed }
        return open && (!s.isFilled() || !buildOpenClosed)
    }

    /** Starts the builder on the shapes [ids] (the open session's ones and its lines) with gap size [gap]. */
    private fun builderStart(ids: Set<Long>, gap: Float): BuildState? {
        val list = shapes.filter { it.id in ids || it.id in buildWalls }
        val walls = list.filter { it.id in buildWalls }
        return try {
            startBuild(list.filter { it.id !in buildWalls }, buildColor ?: SHAPE_COLOR, gap, walls)
        } catch (e: Exception) {
            null
        }
    }

    /** A ready gap size; the one already on turns it off. */
    fun pickGapPreset(v: Float) {
        changeGapSize(if (gapSize == v) 0f else v)
    }

    fun chooseBuildMode(m: BuildMode) {
        buildMode = m
        message = null
    }

    /** Sets the gap size; while a session is open and untouched, the pieces are found again with it. */
    /** Shows what the builder would find with gap size [v] behind the dialog; null clears it. */
    fun previewGapSize(v: Float?) {
        val state = build
        if (v == null || state == null || state.changed || v < 0f || v > GAP_SIZE_MAX || v == gapSize) {
            buildTrial = null
            return
        }
        buildTrial = builderStart(state.sources, v)
    }

    fun changeGapSize(v: Float) {
        buildTrial = null
        if (v < 0f || v > GAP_SIZE_MAX) {
            message = str(R.string.ed_069, GAP_SIZE_MAX.toInt())
            return
        }
        val state = build
        if (state == null) {
            gapSize = v
            message = null
            return
        }
        if (state.changed) {
            message = str(R.string.ed_070)
            return
        }
        val next = builderStart(state.sources, v)
        if (next == null) {
            message = str(R.string.ed_071)
            return
        }
        gapSize = v
        build = next
        buildPast = emptyList()
        buildSaved = emptyList()
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        message = null
    }

    fun chooseBuildColor(c: Long?) {
        buildColor = c
        message = null
    }

    /** Steps through [palette] by [step]; from automatic the first step lands on an end. */
    fun cycleBuildColor(palette: List<Long>, step: Int) {
        if (palette.isEmpty()) return
        val i = buildColor?.let { palette.indexOf(it) } ?: -1
        val n = palette.size
        val next = if (i < 0) (if (step > 0) 0 else n - 1) else ((i + step) % n + n) % n
        chooseBuildColor(palette[next])
    }

    fun toggleBuildStraight() {
        buildStraight = !buildStraight
        message = null
    }

    fun toggleBuildMergeSwatch() {
        buildMergeSwatch = !buildMergeSwatch
        message = null
    }

    fun toggleBuildInstant() {
        buildInstant = !buildInstant
        message = null
    }

    /** An open filled path as a piece (on) or as a line (off); while the session is untouched it is started again with it. */
    fun toggleBuildOpenClosed() {
        val state = build
        if (state == null) {
            buildOpenClosed = !buildOpenClosed
            message = null
            return
        }
        if (state.changed) {
            message = str(R.string.ed_072)
            return
        }
        val ids = state.sources + buildWalls
        val oldWalls = buildWalls
        buildOpenClosed = !buildOpenClosed
        buildWalls = shapes.filter { it.id in ids && isWall(it) }.map { it.id }
        val next = builderStart(ids, gapSize)
        if (next == null) {
            buildOpenClosed = !buildOpenClosed
            buildWalls = oldWalls
            message = str(R.string.ed_073)
            return
        }
        build = next
        buildPast = emptyList()
        buildSaved = emptyList()
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        message = null
    }

    fun chooseBuildMark(m: BuildMark) {
        buildMark = m
        message = null
    }

    fun chooseBuildMarkColor(c: Long?) {
        buildMarkColor = c
        message = null
    }

    /** Brings back the builder options kept on the device. */
    fun restoreBuilder(
        straight: Boolean,
        swatch: Boolean,
        instant: Boolean,
        openClosed: Boolean,
        mark: BuildMark,
        markColor: Long?,
    ) {
        buildStraight = straight
        buildMergeSwatch = swatch
        buildInstant = instant
        buildOpenClosed = openClosed
        buildMark = mark
        buildMarkColor = markColor
    }

    /**
     * The finger lands at [p] (world). Returns 2 on a line edge (an edge stroke begins), 1 on a piece
     * (a piece stroke begins), 0 on nothing. In delete mode the two pieces sharing the border under
     * the finger are kept in [buildHoverBorder] for a tap. The tolerances are in screen pixels.
     */
    fun buildBegin(p: Offset, edgeTol: Float, borderTol: Float): Int {
        val state = build ?: return 0
        buildAt = p
        val edge = state.edgeAt(p, edgeTol / scale)
        if (edge != null) {
            buildEdgeStroke = listOf(edge.id)
            buildHoverEdge = edge.id
            buildHover = null
            buildHoverBorder = emptyList()
            return 2
        }
        val on = buildTouch(p)
        buildHoverEdge = null
        buildHoverBorder = if (buildMode == BuildMode.Delete) state.borderAt(p, borderTol / scale) else emptyList()
        buildHover = state.regionAt(p)?.id
        return if (on) 1 else 0
    }

    /** The finger at [p] (world), or lifted (null): frames the piece under it. */
    fun buildPoint(p: Offset?) {
        buildAt = p
        if (p == null) {
            buildHover = null
            buildHoverEdge = null
            buildHoverBorder = emptyList()
            return
        }
        buildHover = if (buildEdgeStroke.isNotEmpty()) null else build?.regionAt(p)?.id
    }

    /** The edges the finger passes over from [from] to [to] join the edge stroke. */
    fun buildEdgeDrag(from: Offset, to: Offset, tol: Float) {
        val state = build ?: return
        for (q in strokeSamples(from, to, 4f / scale)) {
            val e = state.edgeAt(q, tol / scale) ?: continue
            if (e.id !in buildEdgeStroke) {
                buildEdgeStroke = buildEdgeStroke + e.id
                buildHoverEdge = e.id
            }
        }
    }

    /** A straight edge stroke from [a] to [b]: the edges on the line, in order. */
    fun buildEdgeLine(a: Offset, b: Offset, tol: Float) {
        val state = build ?: return
        val ids = ArrayList<Int>()
        for (q in listOf(a) + strokeSamples(a, b, 4f / scale)) {
            val e = state.edgeAt(q, tol / scale) ?: continue
            if (e.id !in ids) ids.add(e.id)
        }
        if (ids.isEmpty() || ids == buildEdgeStroke) return
        buildEdgeStroke = ids
        buildHoverEdge = ids.last()
    }

    /** A long press: the stroke deletes until the finger lifts. */
    fun buildHold(on: Boolean) {
        buildHeld = on
        buildPreview = null
        message = null
    }

    /** A straight stroke from [a] to [b]: the pieces on the line, in order. */
    fun buildLine(a: Offset, b: Offset) {
        val state = build ?: return
        val ids = ArrayList<Int>()
        for (q in listOf(a) + strokeSamples(a, b, 4f / scale)) {
            val r = state.regionAt(q) ?: continue
            if (r.id !in ids) ids.add(r.id)
        }
        if (ids == buildStroke) return
        var acc: android.graphics.Path? = null
        if (buildActing == BuildMode.Merge) {
            for (k in 2..ids.size) acc = state.previewGrow(acc, ids.take(k)) ?: break
        }
        buildStroke = ids
        buildPreview = acc
    }

    /** Adds the piece under [p] to the stroke; false when there is none there. */
    fun buildTouch(p: Offset): Boolean {
        val state = build ?: return false
        buildHoverBorder = emptyList()
        val r = state.regionAt(p) ?: return false
        if (r.id !in buildStroke) {
            buildStroke = buildStroke + r.id
            buildPreview = if (buildActing == BuildMode.Merge) state.previewGrow(buildPreview, buildStroke) else null
        }
        return true
    }

    fun buildDrag(from: Offset, to: Offset) {
        for (q in strokeSamples(from, to, 4f / scale)) buildTouch(q)
    }

    /** Every piece the rectangle from [a] to [b] reaches, as one stroke. */
    fun buildRect(a: Offset, b: Offset) {
        val state = build ?: return
        val box = android.graphics.RectF(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
        val ids = state.regions.filter { r ->
            r.rings.any { ring -> ring.any { box.contains(it.x, it.y) } } ||
                inRings(r.rings, Offset(box.left, box.top)) || inRings(r.rings, Offset(box.centerX(), box.centerY()))
        }.map { it.id }
        buildStroke = ids
        buildRelease()
    }

    fun buildCancelStroke() {
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        buildHoverBorder = emptyList()
        buildPreview = null
        buildHeld = false
    }

    fun buildRelease() {
        val state = build ?: return
        val mode = buildActing
        val color = buildInk
        buildHeld = false
        val ids = buildStroke
        val edgeIds = buildEdgeStroke
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        buildHoverBorder = emptyList()
        buildPreview = null
        if (ids.isEmpty() && edgeIds.isEmpty()) return
        if (mode == BuildMode.Paint && color == null) {
            message = str(R.string.ed_074)
            return
        }
        val next = if (edgeIds.isNotEmpty()) state.applyEdges(edgeIds, mode, color) else state.apply(ids, mode, color)
        if (next == null) {
            message = str(R.string.ed_075)
            return
        }
        buildStep(state, next)
    }

    /** A tap in delete mode on the border shared by the pieces [ids]: the border goes and they become one piece. */
    fun buildBorderDelete(ids: List<Int>) {
        val state = build ?: return
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        buildHoverBorder = emptyList()
        buildPreview = null
        buildHeld = false
        val next = state.apply(ids, BuildMode.Merge, null)
        if (next == null) {
            message = str(R.string.ed_076)
            return
        }
        buildStep(state, next)
    }

    /** Takes the session from [state] to [next] as one step (written into the drawing at once when instant). */
    private fun buildStep(state: BuildState, next: BuildState) {
        if (buildInstant && next.changed) {
            val past = buildPast
            val saved = buildSaved
            message = null
            if (!buildCommit(next)) {
                message = str(R.string.ed_077)
                return
            }
            if (build != null) {
                buildPast = (past + state).takeLast(50)
                buildSaved = (saved + true).takeLast(50)
            }
            return
        }
        buildPast = (buildPast + state).takeLast(50)
        buildSaved = (buildSaved + false).takeLast(50)
        build = next
        message = null
    }

    /**
     * Instant apply: writes [state] into the drawing as one undo step and goes on in the same session
     * (same mode) over what came out. False when the result cannot be written.
     */
    private fun buildCommit(state: BuildState): Boolean {
        val (list, made) = state.finish(shapes, nextId) ?: return false
        remember()
        nextId += made.size
        shapes = list
        val alive = shapes.map { it.id }.toSet()
        val ids = (state.sources + state.walls).filter { it in alive }.toSet() + made
        // Lines set free by the step are walls of the next one too.
        buildWalls = shapes.filter { it.id in ids && isWall(it) }.map { it.id }
        val next = if (ids.isEmpty()) null else builderStart(ids, gapSize)
        if (next == null) {
            cancelBuild()
            selectedIds = made
            message = str(R.string.ed_078)
            return true
        }
        build = next
        return true
    }

    fun cancelBuild() {
        build = null
        buildPast = emptyList()
        buildSaved = emptyList()
        buildStroke = emptyList()
        buildEdgeStroke = emptyList()
        buildHeld = false
        buildAt = null
        buildHover = null
        buildHoverEdge = null
        buildHoverBorder = emptyList()
        buildPreview = null
        buildTrial = null
        if (tool == Tool.Builder) tool = Tool.Select
        message = null
    }

    /** Writes the result into the drawing as one undo step. */
    fun finishBuild() {
        val state = build
        cancelBuild()
        if (state == null || !state.changed) return
        val result = state.finish(shapes, nextId)
        if (result == null) {
            message = str(R.string.ed_077)
            return
        }
        val (list, made) = result
        remember()
        nextId += made.size
        shapes = list
        selectedIds = made
    }

    // ---- square grid ----

    fun useSquares() {
        if (tool == Tool.Squares) return
        leavePen()
        selectedIds = emptyList()
        multiSelect = false
        tool = Tool.Squares
        erasing = false
        message = null
    }

    /** On: each square from «مربعات» and each closed shape from «بورد» ends up as its own shape, ready to edit alone. */
    var soloPick by mutableStateOf(false)
        private set

    fun toggleSoloPick() {
        soloPick = !soloPick
        message = null
    }

    fun toggleErasing() {
        erasing = !erasing
        message = null
    }

    fun resizeSquares(cols: Int, rows: Int) {
        if (cols !in SQUARES_MIN..SQUARES_MAX || rows !in SQUARES_MIN..SQUARES_MAX) {
            message = str(R.string.ed_079, SQUARES_MIN, SQUARES_MAX)
            return
        }
        if (filled.isNotEmpty()) {
            message = str(R.string.ed_080)
            return
        }
        squares = SquareGrid(cols, rows)
        filledPast = emptyList()
        message = null
    }

    fun squareDown() {
        filledStart = filled
        message = null
    }

    private fun paintSquare(p: Offset) {
        val i = squares.cellAt(p) ?: return
        filled = if (erasing) filled - i else filled + i
    }

    fun squareTap(p: Offset) = paintSquare(p)

    fun squareDrag(from: Offset, to: Offset) {
        paintSquare(from)
        for (q in strokeSamples(from, to, squares.cell / 4f)) paintSquare(q)
    }

    /** A second finger arrived: the stroke was really the start of a zoom. */
    fun squareCancelStroke() {
        filled = filledStart
    }

    fun squareUp() {
        if (filled != filledStart) filledPast = (filledPast + listOf(filledStart)).takeLast(100)
        filledStart = filled
    }

    fun clearSquares() {
        if (filled.isEmpty()) return
        filledPast = (filledPast + listOf(filled)).takeLast(100)
        filled = emptySet()
        filledStart = filled
    }

    fun cancelSquares() {
        filled = emptySet()
        filledPast = emptyList()
        filledStart = emptySet()
        if (tool == Tool.Squares) tool = Tool.Select
    }

    /** Cells that share a side become one shape; a single result opens ready for dragging its corners. */
    fun finishSquares() {
        val grid = squares
        val solo = soloPick
        val groups = if (solo) filled.sorted().map { setOf(it) } else grid.groups(filled)
        cancelSquares()
        if (groups.isEmpty()) return
        val made = groups.map { group ->
            val loops = grid.outline(group).map { Contour(it.map { p -> Anchor.corner(p) }, true) }
            customShape(nextId++, contoursToPath(loops, APath.FillType.WINDING), PaintStyle.Fill, SHAPE_COLOR)
        }
        remember()
        shapes = shapes + made
        selectedIds = made.map { it.id }
        if (solo) {
            selectTool(Tool.Select)
            selectedIds = if (made.size == 1) listOf(made[0].id) else emptyList()
            message = if (made.size == 1) str(R.string.ed_082) else str(R.string.ed_081, made.size)
        } else if (made.size == 1) {
            tool = Tool.Point
            message = str(R.string.ed_083)
        } else {
            message = str(R.string.ed_084, made.size)
        }
    }

    // ---- layers ----

    fun selectLayer(id: Long) {
        val s = shapes.firstOrNull { it.id == id } ?: return
        if (!s.touchable) return
        if (!inScope(s)) {
            val sc = scope
            var n = 0
            while (n < sc.size && n < s.groups.size && s.groups[n].id == sc[n]) n++
            entered = sc.take(n)
        }
        selectedIds = if (!multiSelect) {
            listOf(id)
        } else if (id in selectedIds) {
            selectedIds - id
        } else {
            selectedIds + id
        }
    }

    /**
     * Drop from the layers list. [onGroup] false: the shape lands next to the shape row [targetId]
     * (above it when [down] is false) and takes its groups. [onGroup] true: moving down enters the
     * group at its top, moving up lands above the whole group, beside it.
     */
    fun dropLayer(id: Long, targetId: Long, onGroup: Boolean, down: Boolean) {
        val s = shapes.firstOrNull { it.id == id } ?: return
        val rest = shapes.filter { it.id != id }
        val path: List<GroupRef>
        val at: Int
        val layer: Long
        if (!onGroup) {
            val t = rest.firstOrNull { it.id == targetId } ?: return
            val i = rest.indexOf(t)
            path = t.groups
            layer = t.layer
            at = if (down) i else i + 1
        } else {
            val inside = rest.filter { m -> m.groups.any { it.id == targetId } }
            if (inside.isEmpty()) return
            val k = inside.first().groups.indexOfFirst { it.id == targetId }
            path = inside.first().groups.take(if (down) k + 1 else k)
            layer = inside.first().layer
            at = rest.indexOf(inside.last()) + 1
        }
        placeLayer(s, rest, path, at, layer)
    }

    /** Drop above the top row or below the bottom row: out of every group. */
    fun dropLayerRoot(id: Long, top: Boolean) {
        val s = shapes.firstOrNull { it.id == id } ?: return
        val rest = shapes.filter { it.id != id }
        placeLayer(s, rest, emptyList(), if (top) rest.size else 0, if (top) layers.last().id else layers.first().id)
    }

    private fun placeLayer(s: Shape, rest: List<Shape>, path: List<GroupRef>, at: Int, layer: Long) {
        val list = rest.toMutableList()
        list.add(at.coerceIn(0, list.size), s.copy(groups = path, layer = layer))
        if (path == s.groups && layer == s.layer && list.map { it.id } == shapes.map { it.id }) return
        remember()
        shapes = list
    }

    /** Drop of a whole group from the layers list; same targets as [dropLayer]. */
    fun dropGroup(gid: Long, targetId: Long, onGroup: Boolean, down: Boolean) {
        val members = groupMembers(gid)
        if (members.isEmpty()) return
        val gone = members.map { it.id }.toHashSet()
        val rest = shapes.filter { it.id !in gone }
        val path: List<GroupRef>
        val at: Int
        val layer: Long
        if (!onGroup) {
            val t = rest.firstOrNull { it.id == targetId } ?: return
            val i = rest.indexOf(t)
            path = t.groups
            layer = t.layer
            at = if (down) i else i + 1
        } else {
            val inside = rest.filter { m -> m.groups.any { it.id == targetId } }
            if (inside.isEmpty()) return
            val k = inside.first().groups.indexOfFirst { it.id == targetId }
            path = inside.first().groups.take(if (down) k + 1 else k)
            layer = inside.first().layer
            at = rest.indexOf(inside.last()) + 1
        }
        placeGroup(members, rest, gid, path, at, layer)
    }

    /** A whole group dropped on a layer row: out of its groups, on top of (or under all of) that layer. */
    fun dropGroupOnLayer(gid: Long, layerId: Long, top: Boolean) {
        val members = groupMembers(gid)
        if (members.isEmpty() || layers.none { it.id == layerId }) return
        val gone = members.map { it.id }.toHashSet()
        val rest = shapes.filter { it.id !in gone }
        placeGroup(members, rest, gid, emptyList(), if (top) rest.size else 0, layerId)
    }

    /** A whole group dropped above the top row or below the bottom row. */
    fun dropGroupRoot(gid: Long, top: Boolean) =
        dropGroupOnLayer(gid, if (top) layers.last().id else layers.first().id, top)

    private fun placeGroup(members: List<Shape>, rest: List<Shape>, gid: Long, path: List<GroupRef>, at: Int, layer: Long) {
        val k = members.first().groups.indexOfFirst { it.id == gid }
        if (k < 0) return
        val ref = members.first().groups[k]
        val moved = members.map { it.copy(groups = path + ref + it.groups.drop(k + 1), layer = layer) }
        val list = rest.toMutableList()
        list.addAll(at.coerceIn(0, list.size), moved)
        val same = list.map { it.id } == shapes.map { it.id } &&
            moved.indices.all { moved[it].groups == members[it].groups && moved[it].layer == members[it].layer }
        if (same) return
        remember()
        shapes = list
    }

    fun toggleHidden(id: Long) = changeLayer(id) { it.copy(hidden = !it.hidden) }

    fun toggleLocked(id: Long) = changeLayer(id) { it.copy(locked = !it.locked) }

    private fun changeLayer(id: Long, f: (Shape) -> Shape) {
        if (shapes.none { it.id == id }) return
        remember()
        shapes = shapes.map { if (it.id == id) f(it) else it }
        if (shapes.any { it.id == id && !it.touchable }) selectedIds = selectedIds - id
    }

    // ---- align and mask ----

    /** The key object while it is still selected with at least one other shape. */
    val key: Shape?
        get() {
            val k = keyId ?: return null
            if (selectedIds.size < 2) return null
            return if (k in selectedIds) shapes.firstOrNull { it.id == k } else null
        }

    /** Without a key the front shape of two or more selected becomes it; with one, it is dropped. */
    fun toggleKey() {
        if (key != null) {
            keyId = null
            return
        }
        val ids = selectedIds.toSet()
        val top = shapes.lastOrNull { it.id in ids }
        if (ids.size < 2 || top == null) {
            message = str(R.string.ed_085)
            return
        }
        keyId = top.id
    }

    /** A long press on [id] in a selection of two or more makes it the key; on the key itself, drops it. */
    fun holdKey(id: Long) {
        if (keyId == id && key != null) {
            keyId = null
            message = str(R.string.ed_086)
            return
        }
        keyId = id
        message = str(R.string.ed_087)
    }

    private fun alignToKey(edge: Edge, k: Shape) {
        // The key's own group stays with it.
        val still = unitOf(k.id).toSet() + k.id
        val boxes = selectedShapes.filter { it.id !in still }.associate { it.id to boundsOf(it.path) }
        val shifts = keyShifts(edge, boundsOf(k.path), boxes)
        if (shifts.values.all { it.getDistance() < 0.001f }) return
        remember()
        shapes = shapes.map { s -> shifts[s.id]?.let { s.moved(it) } ?: s }
    }

    /** One shape lines up with the board, several with the bounds of the selection or the key. */
    fun alignSelected(edge: Edge) {
        key?.let { alignToKey(edge, it); return }
        val list = selectedShapes
        if (list.isEmpty()) return
        val frame = if (list.size == 1) RectF(0f, 0f, ARTBOARD, ARTBOARD) else selectionBounds() ?: return
        val shifts = list.associate { it.id to alignShift(edge, boundsOf(it.path), frame) }
        if (shifts.values.all { it.getDistance() < 0.001f }) return
        remember()
        shapes = shapes.map { s -> shifts[s.id]?.let { s.moved(it) } ?: s }
    }

    /** The front shape of the selection is the window: the others keep only what lies inside it. */
    fun clipSelected() {
        val ids = selectedIds.toSet()
        val list = shapes.filter { it.id in ids }
        if (list.size < 2) return
        val mask = list.last()
        val made = HashMap<Long, Shape>()
        for (s in list.dropLast(1)) {
            // An outline-only shape is clipped as the border that is seen.
            val seen = if (s.kind == ShapeKind.Line || s.style == PaintStyle.Fill) {
                s.path
            } else {
                borderOutline(s.path, s.style) ?: continue
            }
            val out = APath()
            if (!out.op(seen, mask.path, APath.Op.INTERSECT)) {
                message = str(R.string.ed_088)
                return
            }
            if (!isSliver(out)) made[s.id] = customShape(s.id, out, PaintStyle.Fill, s.color, s.gradient).keepFrom(s)
        }
        if (made.isEmpty()) {
            message = str(R.string.ed_089)
            return
        }
        remember()
        shapes = shapes.mapNotNull { if (it.id in ids) made[it.id] else it }
        selectedIds = made.keys.toList()
        multiSelect = false
        message = str(R.string.ed_090)
    }

    // ---- opacity mask ----

    /** Make Opacity Mask: the front shape of the selection is the mask art of the shapes behind it. */
    fun makeOpacityMask() {
        val ids = selectedIds.toSet()
        val list = shapes.filter { it.id in ids }
        if (list.size < 2) {
            message = str(R.string.ed_091)
            return
        }
        val art = list.last()
        val targets = list.dropLast(1)
        if (targets.any { it.mask != null }) {
            message = str(R.string.ed_092)
            return
        }
        val mk = OpacityMask(art)
        val ts = targets.map { it.id }.toSet()
        remember()
        shapes = shapes.mapNotNull {
            when {
                it.id == art.id -> null
                it.id in ts -> it.copy(mask = mk)
                else -> it
            }
        }
        selectedIds = targets.map { it.id }
        multiSelect = false
        message = str(R.string.ed_093)
    }

    /** Release Opacity Mask: the mask art comes back as a shape over its shape. */
    fun releaseOpacityMask() {
        val ids = selectedIds.toSet()
        if (shapes.none { it.id in ids && it.mask != null }) return
        remember()
        val out = ArrayList<Shape>()
        val sel = ArrayList<Long>()
        for (s in shapes) {
            val mk = s.mask
            if (s.id !in ids || mk == null) {
                out.add(s)
                continue
            }
            val back = mk.art.copy(id = nextId++, groups = s.groups)
            out.add(s.copy(mask = null))
            out.add(back)
            sel.add(s.id)
            sel.add(back.id)
        }
        shapes = out
        selectedIds = sel
        message = str(R.string.ed_094)
    }

    /** Flips the mask's invert, or its clip, on the selected shapes that have one. */
    fun editOpacityMask(invert: Boolean) {
        val ids = selectedIds.toSet()
        if (shapes.none { it.id in ids && it.mask != null }) return
        remember()
        shapes = shapes.map { s ->
            val mk = s.mask
            if (s.id !in ids || mk == null) s else s.copy(mask = if (invert) mk.copy(invert = !mk.invert) else mk.copy(clip = !mk.clip))
        }
    }

    /** While the mask art is out for editing: the shape it masks, the art, and the mask's settings. */
    var maskEdit by mutableStateOf<Triple<Long, Long, OpacityMask>?>(null)
        private set

    /** Edit Mask: the mask art of the one selected shape comes out over it, ready to move or reshape. */
    fun maskEditBegin() {
        val s = single
        val mk = s?.mask
        if (s == null || mk == null) {
            message = str(R.string.ed_095)
            return
        }
        val art = mk.art.copy(id = nextId++, groups = s.groups, layer = s.layer, hidden = false, locked = false)
        remember()
        val at = shapes.indexOfFirst { it.id == s.id } + 1
        shapes = shapes.take(at) + art + shapes.drop(at)
        maskEdit = Triple(s.id, art.id, mk)
        selectedIds = listOf(art.id)
        multiSelect = false
        message = str(R.string.ed_096)
    }

    /** Puts the edited art back as the mask. */
    fun maskEditDone() {
        val (tid, aid, mk) = maskEdit ?: return
        maskEdit = null
        val art = shapes.firstOrNull { it.id == aid }
        if (art == null || shapes.none { it.id == tid }) {
            selectedIds = if (shapes.any { it.id == tid }) listOf(tid) else emptyList()
            message = null
            return
        }
        remember()
        shapes = shapes.mapNotNull {
            when (it.id) {
                aid -> null
                tid -> it.copy(mask = mk.copy(art = art.copy(groups = mk.art.groups, layer = mk.art.layer)))
                else -> it
            }
        }
        selectedIds = listOf(tid)
        message = null
    }

    // ---- golden ratio ----

    var golden by mutableStateOf(GoldenMode.Off)
        private set

    fun cycleGolden() {
        golden = GoldenMode.entries[(golden.ordinal + 1) % GoldenMode.entries.size]
        guides = emptyList()
    }

    // ---- dot grid ----

    fun changeGrid(kind: GridKind, step: Float, angle: Float) {
        if (step < 20f || step > 250f) {
            message = str(R.string.ed_097)
            return
        }
        if (!angle.isFinite() || angle < -180f || angle > 180f) {
            message = str(R.string.ed_098)
            return
        }
        gridKind = kind
        gridStep = step
        gridAngle = angle
        message = null
    }

    /** Puts back the grid shape kept on the device. */
    fun restoreGrid(kind: GridKind, angle: Float) {
        gridKind = kind
        if (angle.isFinite() && angle >= -180f && angle <= 180f) gridAngle = angle
    }

    /** A tap adds the nearest dot; tapping the first dot again closes the shape. */
    fun boardTap(p: Offset) {
        if (selectedIds.isNotEmpty()) selectedIds = emptyList()
        message = null
        val q = gridDot(p, gridStep, gridKind, gridAngle)
        val first = boardPoints.firstOrNull()
        if (first == null) {
            boardPoints = listOf(q)
            return
        }
        if ((q - boardPoints.last()).getDistance() < 0.5f) return
        if ((q - first).getDistance() < 0.5f) {
            val curved = boardClosing != 0f || boardBulges.any { it != 0f }
            if (boardPoints.size >= 3 || curved) finishBoard(true) else message = str(R.string.ed_040)
            return
        }
        boardPoints = boardPoints + q
        boardBulges = boardBulges + 0f
        boardClosing = 0f
    }

    /** The segment under [p]; index boardPoints.size - 1 is the closing one. */
    fun boardSegmentAt(p: Offset, tolPx: Float): Int? {
        val pts = boardPoints
        if (pts.size < 2) return null
        var best: Int? = null
        var bestD = tolPx / scale
        val count = if (pts.size >= 3) pts.size else pts.size - 1
        for (i in 0 until count) {
            val c = boardContour(
                listOf(pts[i], pts[(i + 1) % pts.size]),
                listOf(boardBulge(i)),
                false,
                0f,
            )
            for (k in 0 until c.segmentCount) {
                val d = c.segment(k).nearest(p).second
                if (d <= bestD) {
                    bestD = d
                    best = i
                }
            }
        }
        return best
    }

    fun boardBulge(i: Int): Float =
        if (i == boardPoints.size - 1) boardClosing else boardBulges.getOrElse(i) { 0f }

    private fun setBulge(i: Int, v: Float) {
        if (i == boardPoints.size - 1) {
            boardClosing = v
        } else if (i in boardBulges.indices) {
            boardBulges = boardBulges.toMutableList().also { it[i] = v }
        }
    }

    /** Long press: a straight segment becomes a half circle, an arc becomes straight. */
    fun boardLongPress(i: Int) {
        if (boardBulge(i) != 0f) {
            setBulge(i, 0f)
            return
        }
        val pts = boardPoints
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        // Bulge away from the middle of what has been drawn.
        var middle = Offset.Zero
        for (q in pts) middle += q
        middle /= pts.size.toFloat()
        val away = bulgeToward(a, b, (a + b) - middle)
        setBulge(i, if (away < 0f) -1f else 1f)
    }

    /** Keeps dragging after the long press to set the depth and side of the arc. */
    fun boardBend(i: Int, finger: Offset) {
        val pts = boardPoints
        if (i >= pts.size) return
        setBulge(i, bulgeToward(pts[i], pts[(i + 1) % pts.size], finger))
    }

    fun cancelBoard() {
        boardPoints = emptyList()
        boardBulges = emptyList()
        boardClosing = 0f
    }

    fun finishBoard(closed: Boolean) {
        if (boardPoints.size < 2) {
            message = str(R.string.ed_099)
            return
        }
        val round = roundBoardCorners(boardPoints, boardBulges, closed, if (closed) boardClosing else 0f, boardCorner, boardCut)
        val contour = boardContour(round.first, round.second, closed, if (closed) round.third else 0f)
        val raw = contoursToPath(listOf(contour), APath.FillType.WINDING)
        val outline = if (closed) raw else strokeOutline(raw)
        if (outline.isEmpty || (closed && isSliver(outline))) {
            message = str(R.string.ed_100)
            return
        }
        remember()
        val made = customShape(nextId++, outline, PaintStyle.Fill, SHAPE_COLOR)
        shapes = shapes + made
        cancelBoard()
        if (soloPick && closed) {
            selectTool(Tool.Select)
            selectedIds = listOf(made.id)
            message = str(R.string.ed_101)
            return
        }
        message = if (closed) str(R.string.ed_103) else str(R.string.ed_102)
    }

    // ---- text ----

    fun addText(
        text: String,
        size: Float,
        face: Typeface,
        letters: Boolean,
        onPath: Boolean = false,
        reverse: Boolean = false,
        inArea: Boolean = false,
        margin: Float = 8f,
        place: TextPlace = TextPlace(),
    ) {
        if (inArea) {
            val area = single
            if (area == null || area.kind == ShapeKind.Line) {
                message = str(R.string.ed_104)
                return
            }
            val res = textInArea(text, size, face, letters, area.path, margin)
            if (res.shapes.isEmpty()) {
                message = str(R.string.ed_105)
                return
            }
            leavePen()
            remember()
            val made = res.shapes.map { customShape(nextId++, it, PaintStyle.Fill, SHAPE_COLOR) }
            shapes = shapes + made
            selectedIds = made.map { it.id }
            multiSelect = false
            tool = Tool.Select
            message = if (res.complete) str(R.string.ed_107) else str(R.string.ed_106)
            return
        }
        val guide = if (onPath) single else null
        if (onPath && guide == null) {
            message = str(R.string.ed_108)
            return
        }
        val outlines = if (guide != null) {
            textOnPath(text, size, face, guide.path, reverse, place.offset, place.lift, place.tracking)
        } else {
            textOutlines(text, size, face, letters, ARTBOARD / 2f, ARTBOARD / 2f, place.tracking)
        }
        if (outlines.isEmpty()) {
            message = if (guide != null) str(R.string.ed_110) else str(R.string.ed_109)
            return
        }
        leavePen()
        remember()
        val made = outlines.map { customShape(nextId++, it, PaintStyle.Fill, SHAPE_COLOR) }
        shapes = shapes + made
        selectedIds = made.map { it.id }
        multiSelect = false
        tool = Tool.Select
        message = str(R.string.ed_111)
    }

    // ---- construction grid ----

    var guideGridOn by mutableStateOf(false)
        private set
    var guideStep by mutableFloatStateOf(100f)
        private set

    // ---- rulers, guides and the eyedropper ----

    var rulersOn by mutableStateOf(false)
        private set
    var guidesLocked by mutableStateOf(false)
        private set
    var rulerGuides by mutableStateOf(listOf<RulerGuide>())
        private set
    private var nextGuideId = 1
    var eyedropperOn by mutableStateOf(false)
        internal set

    /** The color of the reference picture at a point of the board (null when there is none); set by the screen. */
    var referenceSampler: ((Offset) -> Long?)? = null

    fun toggleRulers() {
        rulersOn = !rulersOn
        message = null
    }

    fun toggleGuidesLock() {
        guidesLocked = !guidesLocked
    }

    fun clearRulerGuides() {
        rulerGuides = emptyList()
        nextGuideId = 1
    }

    /** Brings back the guides of a saved or opened project; they show up with the rulers. */
    fun loadGuides(list: List<RulerGuide>) {
        rulerGuides = list.mapIndexed { i, g -> g.copy(id = i + 1) }
        nextGuideId = list.size + 1
        if (list.isNotEmpty()) rulersOn = true
    }

    /** The guide under [p] (world), if it can be grabbed: nothing while the guides are locked. */
    fun guideAt(p: Offset, tolPx: Float): RulerGuide? =
        if (guidesLocked) null else nearestGuide(rulerGuides, p, tolPx / scale)

    fun guideNew(vertical: Boolean, at: Float): Int? {
        if (guidesLocked) {
            message = str(R.string.ed_112)
            return null
        }
        val id = nextGuideId++
        rulerGuides = rulerGuides + RulerGuide(id, vertical, at)
        return id
    }

    /** The guide being dragged and the finger on screen, for its position label; null otherwise. */
    var guideLabel by mutableStateOf<Pair<Int, Offset>?>(null)
        internal set

    fun guideMove(id: Int, at: Float) {
        rulerGuides = rulerGuides.map { if (it.id == id) it.copy(at = at) else it }
    }

    fun guideDrop(id: Int) {
        rulerGuides = rulerGuides.filter { it.id != id }
    }

    fun toggleEyedropper() {
        if (eyedropperOn) {
            eyedropperOn = false
            message = null
            return
        }
        dropAt = null
        dropShot = null
        eyedropperOn = true
        message = str(R.string.ed_114)
    }

    /** The finger of a live eyedropper drag (canvas pixels) and the color under it; null between drags. */
    var dropAt by mutableStateOf<Offset?>(null)
        internal set
    var dropColor by mutableStateOf<Long?>(null)
        internal set

    /** The canvas as drawn, read by the eyedropper pixel by pixel; taken by [EyedropperOverlay]. */
    internal var dropShot: android.graphics.Bitmap? = null

    fun sampleShot(at: Offset): Long? {
        val shot = dropShot ?: return null
        val x = at.x.toInt()
        val y = at.y.toInt()
        if (x !in 0 until shot.width || y !in 0 until shot.height) return null
        return shot.getPixel(x, y).toLong() and 0xFFFFFFFFL
    }

    /** The color taken by a drag: it goes to the selected shapes, or to new shapes when none is selected. */
    fun eyedropperApply(c: Long) {
        eyedropperOn = false
        if (selectedIds.isEmpty()) {
            UiPrefs.keepShapeColor(c)
            message = str(R.string.ed_115)
            return
        }
        recolorSelected(c)
        message = str(R.string.ed_eyedrop_taken)
    }

    private fun recolorSelected(c: Long) {
        val targets = selectedIds.toSet()
        remember()
        shapes = shapes.map { s ->
            when {
                s.id !in targets -> s
                s.kind == ShapeKind.Line -> s.copy(color = c)
                else -> s.copy(color = c, gradient = null, appearance = null)
            }
        }
    }

    /**
     * A press held on the canvas is an eyedropper: with a selection it copies the look of the shape
     * at [p] onto it; with none it makes that shape's color the one new shapes get.
     */
    fun holdEyedrop(p: Offset, tolPx: Float) {
        val src = hitTest(p, tolPx)
        val ref = if (src == null) referenceSampler?.invoke(p) else null
        if (src == null && ref == null) return
        if (selectedIds.isNotEmpty()) {
            eyedropperPick(p, tolPx)
            return
        }
        UiPrefs.keepShapeColor(src?.color ?: ref ?: return)
        message = str(R.string.ed_115)
    }

    /** Gives the selected shapes the look (color, gradient, borders, shadows, mixing) of the shape at [p]. */
    fun eyedropperPick(p: Offset, tolPx: Float) {
        val src = hitTest(p, tolPx)
        if (src == null) {
            val c = referenceSampler?.invoke(p)
            if (c == null) {
                message = str(R.string.ed_116)
                return
            }
            eyedropperOn = false
            recolorSelected(c)
            message = str(R.string.ed_117)
            return
        }
        val ids = selectedIds.filter { it != src.id }
        eyedropperOn = false
        if (ids.isEmpty()) {
            message = str(R.string.ed_118)
            return
        }
        remember()
        shapes = shapes.map { s ->
            when {
                s.id !in ids -> s
                s.kind == ShapeKind.Line -> s.copy(color = src.color, shadows = src.shadows, mix = src.mix)
                else -> s.copy(
                    style = src.style,
                    color = src.color,
                    gradient = src.gradient,
                    appearance = src.appearance,
                    shadows = src.shadows,
                    mix = src.mix,
                )
            }
        }
        message = str(R.string.ed_119)
    }

    fun toggleGuideGrid() {
        guideGridOn = !guideGridOn
        guides = emptyList()
    }

    fun changeGuideStep(v: Float) {
        if (v < 10f || v > 500f) {
            message = str(R.string.ed_120)
            return
        }
        guideStep = v
        guideGridOn = true
        message = null
    }

    /** Alignment with other shapes first; grid and golden lines fill whichever axis is still free. */
    private fun withGrid(al: Align?, xs: FloatArray, ys: FloatArray, tol: Float): Align? {
        val ruled = rulersOn && rulerGuides.isNotEmpty()
        if (!guideGridOn && !golden.lines && !ruled) return al
        var dx = al?.shift?.x ?: 0f
        var dy = al?.shift?.y ?: 0f
        val extra = ArrayList(al?.guides ?: emptyList())
        if (ruled) {
            // The guides the user pulled out win over alignment, the grid and the golden lines.
            guidePull(rulerGuides, true, xs, tol)?.let {
                extra.removeAll { g -> g.vertical }
                dx = it.first
                extra.add(Guide(true, it.second))
            }
            guidePull(rulerGuides, false, ys, tol)?.let {
                extra.removeAll { g -> !g.vertical }
                dy = it.first
                extra.add(Guide(false, it.second))
            }
        }
        fun pull(values: FloatArray): Pair<Float, Float>? =
            (if (golden.lines) goldenPull(values, tol) else null)
                ?: (if (guideGridOn) gridPull(values, guideStep, tol) else null)
        if (extra.none { it.vertical }) {
            pull(xs)?.let {
                dx = it.first
                extra.add(Guide(true, it.second))
            }
        }
        if (extra.none { !it.vertical }) {
            pull(ys)?.let {
                dy = it.first
                extra.add(Guide(false, it.second))
            }
        }
        return if (extra.isEmpty()) null else Align(Offset(dx, dy), extra)
    }

    // ---- color and distribution ----

    /** Opacity in percent for every selected shape, its gradient's second color included. */
    fun setOpacity(percent: Float) = setOpacityOf(selectedIds, percent)

    /** The same for the shapes of [ids], selected or not (the layer rows). */
    fun setOpacityOf(ids: List<Long>, percent: Float) {
        if (ids.isEmpty()) return
        val a = Math.round(percent.coerceIn(0f, 100f) * 2.55f).toLong()
        fun withAlpha(c: Long): Long = (c and 0x00FFFFFFL) or (a shl 24)
        remember()
        shapes = shapes.map { s ->
            if (s.id !in ids) {
                s
            } else {
                s.copy(
                    color = withAlpha(s.color),
                    gradient = s.gradient?.mapColors { c -> withAlpha(c) },
                    appearance = s.appearance?.withAlpha(a),
                )
            }
        }
    }

    /** Gives every selected shape these fills and borders; null returns to the single color. */
    fun setAppearance(ap: Appearance?) {
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        val first = ap?.fills?.firstOrNull()?.color ?: ap?.borders?.firstOrNull()?.color
        shapes = shapes.map { s ->
            if (s.id !in ids) s else s.copy(appearance = ap, color = first ?: s.color)
        }
    }

    fun paintSelected(color: Long, gradient: Gradient?, alpha: Long? = null) {
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        // A new color keeps the opacity each shape already has, unless [alpha] sets one.
        fun keep(c: Long, alpha: Long): Long = (c and 0x00FFFFFFL) or (alpha shl 24)
        shapes = shapes.map { s ->
            if (s.id !in ids) {
                s
            } else {
                val a = alpha ?: ((s.color shr 24) and 0xFFL)
                val g = gradient?.mapColors { c -> keep(c, a) }
                // A shape with its own layers keeps them: the first fill and the first border take the color
                // (each keeps its own opacity); widths, positions and the other layers stay.
                val ap = s.appearance
                val next = ap?.let { old ->
                    Appearance(
                        old.fills.mapIndexed { i, f -> if (i == 0) f.copy(color = keep(color, alpha ?: ((f.color shr 24) and 0xFFL)), gradient = g) else f },
                        old.borders.mapIndexed { i, b -> if (i == 0) b.copy(color = keep(color, alpha ?: ((b.color shr 24) and 0xFFL)), gradient = g) else b },
                    )
                }
                s.copy(
                    color = keep(color, a),
                    gradient = g,
                    appearance = next,
                )
            }
        }
    }

    /** Which layer of the selected shapes the color dialog changes: the first border or the first fill. */
    fun paintLayer(color: Long, border: Boolean, width: Float? = null, alpha: Long? = null) {
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { s ->
            if (s.id !in ids || s.kind == ShapeKind.Line) {
                s
            } else {
                val ap = s.appearanceOrDefault()
                val old = if (border) ap.borders.firstOrNull()?.color else ap.fills.firstOrNull()?.color
                val a = alpha ?: (((old ?: color) shr 24) and 0xFFL)
                val c = (color and 0x00FFFFFFL) or (a shl 24)
                val next = if (border) {
                    val first = ap.borders.firstOrNull()
                    val layer = first?.let { it.copy(color = c, gradient = null, width = width ?: it.width) }
                        ?: BorderLayer(c, width ?: STROKE_WIDTH, PaintStyle.Center)
                    Appearance(ap.fills, listOf(layer) + ap.borders.drop(1))
                } else {
                    val first = ap.fills.firstOrNull()
                    val layer = first?.copy(color = c, gradient = null) ?: FillLayer(c)
                    Appearance(listOf(layer) + ap.fills.drop(1), ap.borders)
                }
                s.copy(appearance = next, color = next.fills.firstOrNull()?.color ?: next.borders.firstOrNull()?.color ?: s.color)
            }
        }
    }

    /** Ends a color drag: fills the shape under the finger, keeping its border and the selection. */
    fun endDrop(cancel: Boolean, tolerancePx: Float) {
        val at = colorDragAt ?: return
        colorDragAt = null
        val p = at - canvasOrigin
        if (cancel || p.x < 0f || p.y < 0f || p.x > canvasSize.width || p.y > canvasSize.height) return
        if (perspCorners != null || warpNodes != null || build != null) return
        val hit = hitTest(toWorld(p), tolerancePx)
        if (hit == null) {
            message = str(R.string.drop_miss)
            return
        }
        val kept = selectedIds
        selectedIds = listOf(hit.id)
        if (hit.kind == ShapeKind.Line) paintSelected(colorDragColor, null) else paintLayer(colorDragColor, border = false)
        selectedIds = kept
    }

    /** The width of the first border of the first selected shape, for the dialog to start from. */
    fun layerWidth(): Float {
        val s = selectedShapes.firstOrNull { it.kind != ShapeKind.Line } ?: return STROKE_WIDTH
        return s.appearanceOrDefault().borders.firstOrNull()?.width ?: STROKE_WIDTH
    }

    /** The color of the first border or fill of the first selected shape, for the dialog to start from; null when it has none. */
    fun layerColor(border: Boolean): Long? {
        val s = selectedShapes.firstOrNull { it.kind != ShapeKind.Line } ?: return null
        val ap = s.appearanceOrDefault()
        return if (border) ap.borders.firstOrNull()?.color else ap.fills.firstOrNull()?.color
    }

    /** Equal gaps between the selected shapes; the two outermost stay where they are. */
    fun distributeSelected(horizontal: Boolean) {
        val list = selectedShapes
        if (list.size < 3) {
            message = str(R.string.ed_121)
            return
        }
        val boxes = list.map { s ->
            val r = boundsOf(s.path)
            if (horizontal) Span(s.id, r.left, r.right) else Span(s.id, r.top, r.bottom)
        }
        val shifts = evenGaps(boxes)
        remember()
        shapes = shapes.map { s ->
            val d = shifts[s.id]
            if (d == null) s else s.moved(if (horizontal) Offset(d, 0f) else Offset(0f, d))
        }
    }

    /** The drawing saved automatically last time; it is not a step to undo. */
    fun restore(list: List<Shape>) {
        if (shapes.isNotEmpty() || history.isNotEmpty()) return
        shapes = list
        entered = emptyList()
        nextId = maxOf(nextId, maxIdOf(list) + 1L)
    }

    /** The biggest id used by a shape or a group. */
    private fun maxIdOf(list: List<Shape>): Long =
        list.maxOfOrNull { s -> maxOf(s.id, s.groups.maxOfOrNull { it.id } ?: 0L) } ?: 0L

    fun toggleGuides() {
        guidesOn = !guidesOn
        guides = emptyList()
    }

    fun toggleSpacing() {
        spacingOn = !spacingOn
        gaps = emptyList()
    }

    fun endGesture() {
        loupeAt = null
        snapMark = null
        guides = emptyList()
        gaps = emptyList()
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
            message = str(R.string.ed_122)
            return
        }
        if (n * source.size > 400) {
            message = str(R.string.ed_123)
            return
        }
        val matrices = radialMatrices(bounds, n, radius, cx, cy, start, end)
        remember()
        val copies = ArrayList<Shape>()
        for (m in matrices) copies.addAll(regroup(source.map { transformedCopy(nextId++, it, m) }))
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
        val copies = regroup(source.map { transformedCopy(nextId++, it, m) })
        shapes = shapes + copies
        selectedIds = source.map { it.id } + copies.map { it.id }
        multiSelect = false
    }

    // ---- grid repeat ----

    /** Copies of the selection laid out on a grid, or null when the numbers cannot be used. */
    private fun gridCopies(v: List<Float>, newId: () -> Long, fresh: Boolean): List<Shape>? {
        if (v.size < 7) return null
        val source = selectedShapes
        val bounds = selectionBounds() ?: return null
        val cols = v[0].toInt()
        val rows = v[1].toInt()
        if (cols !in 1..50 || rows !in 1..50 || cols * rows < 2) return null
        if (cols * rows * source.size > 400) return null
        val out = ArrayList<Shape>()
        for (m in gridMatrices(bounds, cols, rows, v[2], v[3], v[4], v[5], v[6])) {
            val batch = source.map { transformedCopy(newId(), it, m) }
            out.addAll(if (fresh) regroup(batch) else batch)
        }
        return out
    }

    /** Shows the grid while its dialog is open; null (a field is not a number) shows nothing. */
    fun previewGrid(v: List<Float>?) {
        if (v == null) {
            clearGridPreview()
            return
        }
        var t = 0L
        val out = try {
            gridCopies(v, { t -= 1L; t }, false)
        } catch (e: Exception) {
            null
        }
        previewExtra = out ?: emptyList()
    }

    fun clearGridPreview() {
        if (previewExtra.isNotEmpty()) previewExtra = emptyList()
    }

    /** The selection becomes a grid of ordinary copies, kept together as one group. */
    fun gridRepeat(v: List<Float>) {
        clearGridPreview()
        val source = selectedShapes
        if (source.isEmpty() || v.size < 7) return
        val cols = v[0].toInt()
        val rows = v[1].toInt()
        if (cols !in 1..50 || rows !in 1..50 || cols * rows < 2) {
            message = str(R.string.ed_124)
            return
        }
        if (cols * rows * source.size > 400) {
            message = str(R.string.ed_125)
            return
        }
        val copies = gridCopies(v, { nextId++ }, true) ?: return
        val made = withNewGroup(copies, "تكرار شبكي")
        remember()
        replaceSelection(made)
        message = str(R.string.ed_126)
    }


    /** Lens flare at the selection's center (or the artboard's), as one new group of ordinary shapes. */
    fun flare(v: List<Float>) {
        if (v.size < 7) return
        val rays = v[2].toInt()
        val rings = v[4].toInt()
        if (v[0] < 2f || v[1] < v[0] || rays !in 2..60 || v[3] < v[0] || rings !in 0..12) {
            message = str(R.string.ed_127)
            return
        }
        val b = selectionBounds()
        val cx = b?.centerX() ?: (ARTBOARD / 2f)
        val cy = b?.centerY() ?: (ARTBOARD / 2f)
        val made = withNewGroup(flareShapes(cx, cy, v[0], v[1], rays, v[3], rings, v[5], v[6]) { nextId++ }, "توهج العدسة")
        remember()
        shapes = shapes + made
        selectedIds = made.map { it.id }
        multiSelect = false
        message = str(R.string.ed_128)
    }

    /** The frontmost selected shape (the path or area) and the shapes behind it (the source), or null with a message. */
    private fun sourceAndGuide(): Pair<List<Shape>, Shape>? {
        val ordered = shapes.filter { it.id in selectedIds }
        if (ordered.size < 2) {
            message = str(R.string.ed_129)
            return null
        }
        return ordered.dropLast(1) to ordered.last()
    }

    /** Puts [matrices] copies of [source] on the canvas as one new group, selected. */
    private fun addSpread(source: List<Shape>, matrices: List<Matrix>, name: String) {
        if (matrices.isEmpty()) {
            message = str(R.string.ed_130)
            return
        }
        val copies = ArrayList<Shape>()
        for (m in matrices) copies.addAll(regroup(source.map { transformedCopy(nextId++, it, m) }))
        val made = withNewGroup(copies, name)
        remember()
        shapes = shapes + made
        selectedIds = made.map { it.id }
        multiSelect = false
        message = str(R.string.ed_131, name)
    }

    /** Objects on path: the frontmost selected shape is the path; the shapes behind it are copied along it. */
    fun objectsOnPath(v: List<Float>) {
        if (v.size < 3) return
        val (source, guide) = sourceAndGuide() ?: return
        val n = v[0].toInt()
        if (n !in 2..200 || n * source.size > 400) {
            message = str(R.string.ed_132)
            return
        }
        val b = RectF(boundsOf(source[0].path))
        for (s in source.drop(1)) b.union(boundsOf(s.path))
        addSpread(source, pathMatrices(b, guide.path, n, v[1] != 0f, v[2]), "أشياء على مسار")
    }

    /** Symbol sprayer: copies of the shapes behind the frontmost selected shape fall at random inside it. */
    fun spray(v: List<Float>) {
        if (v.size < 4) return
        val (source, guide) = sourceAndGuide() ?: return
        val n = v[0].toInt()
        if (n !in 1..200 || n * source.size > 400) {
            message = str(R.string.ed_133)
            return
        }
        val b = RectF(boundsOf(source[0].path))
        for (s in source.drop(1)) b.union(boundsOf(s.path))
        addSpread(source, sprayMatrices(b, guide.path, n, v[1], v[2], v[3].toInt()), "رش")
    }

    // ---- logo geometry ----

    private fun discOf(s: Shape) = Disc(s.a, (s.b - s.a).getDistance())

    /** Construction circles are outlines, so the shapes they touch stay visible; «تعبئة» fills them. */
    private fun ring(c: Disc, name: String) =
        Shape(nextId++, ShapeKind.Circle, c.c, c.c + Offset(c.r, 0f), style = PaintStyle.Center, color = SHAPE_COLOR).copy(name = name)

    private fun addMade(list: List<Shape>, note: String) {
        remember()
        shapes = shapes + list
        selectedIds = list.map { it.id }
        multiSelect = false
        message = note
    }

    /** Common tangents of the two selected circles; [kind] 1 = outer, 2 = inner, 0 = all. */
    fun commonTangentLines(v: List<Float>) {
        val sel = selectedShapes
        if (sel.size != 2 || sel.any { it.kind != ShapeKind.Circle }) {
            message = str(R.string.ed_134)
            return
        }
        val kind = v.getOrNull(0)?.toInt() ?: 0
        val segs = commonTangents(discOf(sel[0]), discOf(sel[1]), kind != 2, kind != 1)
        if (segs.isEmpty()) {
            message = str(R.string.ed_135)
            return
        }
        val made = segs.map { (p, q) -> Shape(nextId++, ShapeKind.Line, p, q).copy(name = "مماس") }
        addMade(made, str(R.string.ed_136, made.size))
    }

    /** The circle inside ([inner]) or around the selected shape that has three corners. */
    fun triangleCircle(inner: Boolean) {
        val pts = single?.takeIf { it.kind == ShapeKind.Custom }?.cornerList?.map { it.at }
        if (pts == null || pts.size != 3) {
            message = str(R.string.ed_137)
            return
        }
        val c = if (inner) incircle(pts[0], pts[1], pts[2]) else circumcircle(pts[0], pts[1], pts[2])
        if (c == null) {
            message = str(R.string.ed_138)
            return
        }
        addMade(listOf(ring(c, if (inner) "دائرة محاطة" else "دائرة محيطة")), str(R.string.ed_139))
    }

    /** True when the selection is two circles, or a circle and a line: what «دائرة مماس» works on. */
    val canTangentCircle: Boolean
        get() {
            val sel = selectedShapes
            val circles = sel.count { it.kind == ShapeKind.Circle }
            return sel.size == 2 && (circles == 2 || (circles == 1 && sel.any { it.kind == ShapeKind.Line }))
        }

    /** A circle of radius v[0] touching the two selected shapes; v[1] 1 = from outside, 0 = around; v[2] picks one of the solutions. */
    fun tangentCircle(v: List<Float>) {
        if (v.size < 3) return
        if (!canTangentCircle) {
            message = str(R.string.ed_140)
            return
        }
        val r = v[0]
        if (r < 0.5f || r > 100_000f) {
            message = str(R.string.ed_141)
            return
        }
        val sel = selectedShapes
        val around = v[1] == 0f
        val circles = sel.filter { it.kind == ShapeKind.Circle }
        val centres = if (circles.size == 2) {
            tangentCentres(discOf(circles[0]), discOf(circles[1]), r, around)
        } else {
            val line = sel.first { it.kind == ShapeKind.Line }
            tangentCentres(discOf(circles[0]), line.a, line.b, r, around)
        }
        if (centres.isEmpty()) {
            message = str(R.string.ed_142)
            return
        }
        val k = ((v[2].toInt() - 1) % centres.size + centres.size) % centres.size
        addMade(listOf(ring(Disc(centres[k], r), "دائرة مماس")), str(R.string.ed_143, k + 1, centres.size))
    }

    /** Replaces shapes by their pieces, each set in the place of its source, as one undo step. */
    private fun swapShapes(repl: Map<Long, List<Shape>>, note: String) {
        remember()
        shapes = shapes.flatMap { repl[it.id] ?: listOf(it) }
        selectedIds = repl.values.flatten().map { it.id }
        multiSelect = false
        message = note
    }

    /** A smooth curve between the nearest ends of the two selected lines; v[0] is the handle length in % of the gap. */
    fun smoothBridge(v: List<Float>) {
        val sel = selectedShapes
        if (sel.size != 2 || sel.any { it.kind != ShapeKind.Line }) {
            message = str(R.string.ed_144)
            return
        }
        val tension = v.getOrNull(0) ?: 40f
        if (tension < 5f || tension > 200f) {
            message = str(R.string.ed_145)
            return
        }
        val path = bridgeCurve(sel[0].a, sel[0].b, sel[1].a, sel[1].b, tension / 100f)
        if (path == null) {
            message = str(R.string.ed_146)
            return
        }
        val made = customShape(nextId++, strokeOutline(path), PaintStyle.Fill, sel[0].color).copy(name = "جسر")
        addMade(listOf(made), str(R.string.ed_147))
    }

    /** Cuts the selected lines where they cross one another; pieces at the ends shorter than v[0] go. */
    fun trimAtCrossings(v: List<Float>) {
        val minLen = v.getOrNull(0) ?: 20f
        val lines = selectedShapes.filter { it.kind == ShapeKind.Line }
        if (lines.size < 2) {
            message = str(R.string.ed_148)
            return
        }
        if (minLen < 0f || minLen > 100_000f) {
            message = str(R.string.ed_149)
            return
        }
        val pieces = trimPieces(lines.map { it.a to it.b }, minLen)
        val repl = HashMap<Long, List<Shape>>()
        for ((i, s) in lines.withIndex()) {
            val ps = pieces[i] ?: continue
            repl[s.id] = ps.map { (p, q) -> s.copy(id = nextId++, a = p, b = q) }
        }
        if (repl.isEmpty()) {
            message = str(R.string.ed_150)
            return
        }
        swapShapes(repl, str(R.string.ed_151))
    }

    /** Lengthens the selected lines. v[0]: 1 by a length, 2 to the nearest line or circle, 3 two lines meet; v[1] length; v[2] end: 1 first, 2 second, 0 both. */
    fun extendPath(v: List<Float>) {
        if (v.size < 3) return
        val mode = v[0].toInt()
        val len = v[1]
        val end = v[2].toInt()
        val lines = selectedShapes.filter { it.kind == ShapeKind.Line }
        if (lines.isEmpty()) {
            message = str(R.string.ed_152)
            return
        }
        if (mode !in 1..3 || end !in 0..2) {
            message = str(R.string.ed_153)
            return
        }
        if (mode == 1 && (kotlin.math.abs(len) < 0.01f || kotlin.math.abs(len) > 100_000f)) {
            message = str(R.string.ed_154)
            return
        }
        val out = HashMap<Long, Shape>()
        if (mode == 3) {
            if (lines.size != 2) {
                message = str(R.string.ed_155)
                return
            }
            val hit = segCross(lines[0].a, lines[0].b, lines[1].a, lines[1].b)
            if (hit == null) {
                message = str(R.string.ed_156)
                return
            }
            val at = lines[0].a + (lines[0].b - lines[0].a) * hit.first
            for (s in lines) {
                val ext = extendTo(s.a, s.b, at) ?: continue
                out[s.id] = s.copy(a = ext.first, b = ext.second)
            }
        } else {
            val picked = lines.map { it.id }.toSet()
            val others = shapes.filter { it.id !in picked && !it.hidden }
            val segs = others.filter { it.kind == ShapeKind.Line }.map { it.a to it.b }
            val discs = others.filter { it.kind == ShapeKind.Circle }.map { discOf(it) }
            fun reach(from: Offset, dir: Offset): Float? =
                if (mode == 1) len else rayHit(from, dir, segs, discs)
            for (s in lines) {
                val dq = (s.b - s.a) / kotlin.math.max(1e-6f, (s.b - s.a).getDistance())
                val dp = Offset(-dq.x, -dq.y)
                val nb = if (end != 1) reach(s.b, dq)?.let { s.b + dq * it } else null
                val na = if (end != 2) reach(s.a, dp)?.let { s.a + dp * it } else null
                val a2 = na ?: s.a
                val b2 = nb ?: s.b
                if (a2 == s.a && b2 == s.b) continue
                if ((b2 - a2).getDistance() < 1f) continue
                out[s.id] = s.copy(a = a2, b = b2)
            }
        }
        if (out.isEmpty()) {
            message = if (mode == 1) str(R.string.ed_158) else str(R.string.ed_157)
            return
        }
        remember()
        shapes = shapes.map { out[it.id] ?: it }
        message = str(R.string.ed_159, out.size)
    }

    /** Breaks the selected lines and circles into separate dashes: v[0] dash, v[1] gap, v[2] where the pattern starts. */
    fun dashSplit(v: List<Float>) {
        if (v.size < 3) return
        val dash = v[0]
        val gap = v[1]
        val start = v[2]
        val targets = selectedShapes.filter { it.kind == ShapeKind.Line || it.kind == ShapeKind.Circle }
        if (targets.isEmpty()) {
            message = str(R.string.ed_160)
            return
        }
        if (dash < 0.5f || gap < 0.5f || dash > 100_000f || gap > 100_000f) {
            message = str(R.string.ed_161)
            return
        }
        val period = dash + gap
        val repl = HashMap<Long, List<Shape>>()
        var count = 0
        for (s in targets) {
            val rad = s.radius
            val total = if (s.kind == ShapeKind.Line) (s.b - s.a).getDistance() else 2f * Math.PI.toFloat() * rad
            if (total / period > 400f) {
                message = str(R.string.ed_162)
                return
            }
            val runs = dashRuns(total, dash, gap, start)
            if (runs.isEmpty()) continue
            count += runs.size
            if (count > 800) {
                message = str(R.string.ed_162)
                return
            }
            if (s.kind == ShapeKind.Line) {
                val u = (s.b - s.a) / kotlin.math.max(1e-6f, total)
                repl[s.id] = runs.map { (r0, r1) -> s.copy(id = nextId++, a = s.a + u * r0, b = s.a + u * r1, name = "شرطة") }
            } else {
                val width = s.appearanceOrDefault().borders.firstOrNull()?.width ?: STROKE_WIDTH
                val box = RectF(s.a.x - rad, s.a.y - rad, s.a.x + rad, s.a.y + rad)
                repl[s.id] = runs.map { (r0, r1) ->
                    val deg = (180.0 / Math.PI).toFloat() / rad
                    val arc = APath()
                    arc.arcTo(box, r0 * deg, (r1 - r0) * deg, true)
                    customShape(nextId++, strokeOutline(arc, width), PaintStyle.Fill, s.color)
                        .copy(name = "شرطة", layer = s.layer, groups = s.groups)
                }
            }
        }
        if (repl.isEmpty()) {
            message = str(R.string.ed_163)
            return
        }
        swapShapes(repl, str(R.string.ed_164, count))
    }

    // ---- layers ----

    /** The layers, bottom first. Not in the history (like symbols); undo of a delete brings the layer back with its shapes. */
    var layers by mutableStateOf(listOf(Layer(LAYER_FIRST, "طبقة 1")))
        private set

    /** Where new art goes. */
    var currentLayer by mutableStateOf(LAYER_FIRST)
        private set

    /** Deleted layers with their place, so an undo can restore the name and position. */
    private val layerGraveyard = HashMap<Long, Pair<Layer, Int>>()

    /** Puts new shapes in the current layer, recreates layers that shapes still point to, keeps layer order (stable). */
    private fun settle(list: List<Shape>): List<Shape> {
        var cur = layers
        var out = list
        if (out.any { it.layer == LAYER_UNSET }) {
            val into = if (cur.any { it.id == currentLayer }) currentLayer else cur.last().id
            out = out.map { if (it.layer == LAYER_UNSET) it.copy(layer = into) else it }
        }
        val known = cur.map { it.id }.toHashSet()
        val missing = out.map { it.layer }.distinct().filter { it !in known }
        if (missing.isNotEmpty()) {
            val grown = cur.toMutableList()
            for (id in missing) {
                val dead = layerGraveyard[id]
                if (dead != null) {
                    grown.add(dead.second.coerceIn(0, grown.size), dead.first)
                } else {
                    grown.add(Layer(id, "طبقة ${grown.size + 1}"))
                }
            }
            cur = grown
        }
        val order = HashMap<Long, Int>()
        cur.forEachIndexed { i, l -> order[l.id] = i }
        var sorted = true
        for (i in 1 until out.size) {
            if ((order[out[i - 1].layer] ?: 0) > (order[out[i].layer] ?: 0)) {
                sorted = false
                break
            }
        }
        if (!sorted) out = out.sortedBy { order[it.layer] ?: 0 }
        if (cur !== layers) layers = cur
        return out
    }

    /** Opening a project brings its layers with it. */
    fun loadLayers(list: List<Layer>) {
        for ((i, l) in layers.withIndex()) if (list.none { it.id == l.id }) layerGraveyard[l.id] = l to i
        layers = sanitizeLayers(list.ifEmpty { listOf(Layer(LAYER_FIRST, "طبقة 1")) })
        currentLayer = layers.last().id
        nextId = maxOf(nextId, layers.maxOf { it.id } + 1L)
    }

    fun restoreLayers(list: List<Layer>) {
        if (shapes.isNotEmpty() || history.isNotEmpty() || list.isEmpty()) return
        loadLayers(list)
    }

    fun layerShapes(id: Long): List<Shape> = shapes.filter { it.layer == id }

    /** The opacity the layer's art is drawn with: its own times that of every parent. */
    fun layerAlpha(layerId: Long): Float {
        var id = layerId
        var a = 1f
        var steps = 0
        while (id != 0L && steps < 16) {
            val l = layers.firstOrNull { it.id == id } ?: break
            a *= l.opacity
            id = l.parent
            steps++
        }
        return a
    }

    /** Not an undo step, like the other layer settings. */
    fun setLayerOpacity(id: Long, percent: Int) {
        val v = percent.coerceIn(0, 100) / 100f
        layers = layers.map { if (it.id == id) it.copy(opacity = v) else it }
    }

    /**
     * The masks in effect, by layer id. A mask that is hidden, deleted or moved out of its layer does
     * nothing. [list] is the shapes as drawn now, so a mask follows its own drag.
     */
    fun activeMasks(list: List<Shape> = shapes): Map<Long, Shape> {
        if (layers.none { it.mask != 0L }) return emptyMap()
        val out = HashMap<Long, Shape>()
        for (l in layers) {
            if (l.mask == 0L) continue
            val m = list.firstOrNull { it.id == l.mask } ?: continue
            if (!m.hidden && m.layer in layerTreeIds(l.id)) out[l.id] = m
        }
        return out
    }

    /** The masks that clip art in this layer: its own and every parent's. */
    fun clipsFor(layerId: Long, masks: Map<Long, Shape>): List<Shape> {
        if (masks.isEmpty()) return emptyList()
        val out = ArrayList<Shape>()
        var id = layerId
        var steps = 0
        while (id != 0L && steps < 16) {
            masks[id]?.let { out.add(it) }
            id = layers.firstOrNull { it.id == id }?.parent ?: 0L
            steps++
        }
        return out
    }

    /** The layer's front visible shape becomes its mask, or the mask is taken off. Not an undo step. */
    fun toggleLayerMask(id: Long) {
        val l = layers.firstOrNull { it.id == id } ?: return
        var mask = 0L
        if (activeMasks()[id] == null) {
            val art = layerTreeShapes(id).filter { !it.hidden }
            if (art.size < 2) {
                message = str(R.string.ed_165)
                return
            }
            mask = art.last().id
            message = str(R.string.ed_166)
        }
        layers = layers.map { if (it.id == l.id) it.copy(mask = mask) else it }
    }

    /** What export, share and preview draw: visible shapes with their layer's opacity and masks; masks themselves are left out. */
    val artShapes: List<Shape>
        get() {
            val masks = activeMasks()
            val maskIds = masks.values.map { it.id }.toHashSet()
            return visibleShapes.filter { it.id !in maskIds }.map { s ->
                val a = layerAlpha(s.layer)
                val clips = clipsFor(s.layer, masks).map { it.path }
                if (a < 1f || clips.isNotEmpty()) s.copy(fade = a, clips = clips) else s
            }
        }

    /** The layer and every layer nested in it, however deep. */
    fun layerTreeIds(id: Long): Set<Long> {
        val ids = hashSetOf(id)
        var grew = true
        while (grew) {
            grew = false
            for (l in layers) if (l.parent in ids && ids.add(l.id)) grew = true
        }
        return ids
    }

    /** The shapes of the layer and of its sublayers. */
    fun layerTreeShapes(id: Long): List<Shape> {
        val ids = layerTreeIds(id)
        return shapes.filter { it.layer in ids }
    }

    fun layerHidden(l: Layer): Boolean {
        val m = layerTreeShapes(l.id)
        return if (m.isEmpty()) l.hidden else m.all { it.hidden }
    }

    fun layerLocked(l: Layer): Boolean {
        val m = layerTreeShapes(l.id)
        return if (m.isEmpty()) l.locked else m.all { it.locked }
    }

    /** Layers whose sublayers do not sit right below them, or whose parent is missing, become plain layers. */
    private fun sanitizeLayers(list: List<Layer>): List<Layer> {
        val ids = list.map { it.id }.toHashSet()
        val fixed = list.map { if (it.parent != 0L && (it.parent == it.id || it.parent !in ids)) it.copy(parent = 0L) else it }
        val byId = fixed.associateBy { it.id }
        fun inside(l: Layer, top: Long): Boolean {
            var p = l.parent
            var n = 0
            while (p != 0L && n++ < 64) {
                if (p == top) return true
                p = byId[p]?.parent ?: 0L
            }
            return false
        }
        for ((i, l) in fixed.withIndex()) {
            if (l.parent == 0L) continue
            val pi = fixed.indexOfFirst { it.id == l.parent }
            if (pi <= i) return fixed.map { it.copy(parent = 0L) }
            for (k in i + 1 until pi) if (!inside(fixed[k], l.parent)) return fixed.map { it.copy(parent = 0L) }
        }
        return fixed
    }

    /** Index where the layer's block (its sublayers, then itself) begins. */
    private fun blockStart(i: Int): Int = blockStartIn(layers, i)

    private fun blockStartIn(list: List<Layer>, i: Int): Int {
        val ids = hashSetOf(list[i].id)
        var k = i - 1
        while (k >= 0 && list[k].parent in ids) {
            ids.add(list[k].id)
            k--
        }
        return k + 1
    }

    /** The layer (with its sublayers) becomes the top sublayer of [parentId]. Not an undo step. */
    fun nestLayer(id: Long, parentId: Long) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0 || layers.none { it.id == parentId } || parentId in layerTreeIds(id)) return
        val bs = blockStart(i)
        val block = layers.subList(bs, i + 1).toMutableList()
        block[block.lastIndex] = block.last().copy(parent = parentId)
        val rest = layers.subList(0, bs) + layers.subList(i + 1, layers.size)
        val at = rest.indexOfFirst { it.id == parentId }
        if (at < 0) return
        layers = rest.subList(0, at) + block + rest.subList(at, rest.size)
        shapes = shapes.toList()
    }

    /** The layer (with its sublayers) lands next to [targetId], above it when [above], with the same parent. Not an undo step. */
    fun placeLayerBeside(id: Long, targetId: Long, above: Boolean) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0 || targetId in layerTreeIds(id)) return
        val target = layers.firstOrNull { it.id == targetId } ?: return
        val bs = blockStart(i)
        val block = layers.subList(bs, i + 1).toMutableList()
        block[block.lastIndex] = block.last().copy(parent = target.parent)
        val rest = layers.subList(0, bs) + layers.subList(i + 1, layers.size)
        val ti = rest.indexOfFirst { it.id == targetId }
        if (ti < 0) return
        val at = if (above) ti + 1 else blockStartIn(rest, ti)
        layers = rest.subList(0, at) + block + rest.subList(at, rest.size)
        shapes = shapes.toList()
    }

    /** The layer (with its sublayers) goes to the very top or bottom of the list, out of its parent. Not an undo step. */
    fun moveLayerToEdge(id: Long, top: Boolean) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0) return
        val bs = blockStart(i)
        val block = layers.subList(bs, i + 1).toMutableList()
        block[block.lastIndex] = block.last().copy(parent = 0L)
        val rest = layers.subList(0, bs) + layers.subList(i + 1, layers.size)
        layers = if (top) rest + block else block + rest
        shapes = shapes.toList()
    }

    /** Copies the layer with its sublayers and shapes right above it; the copy becomes the current layer. Keeps opacity, mask and colour tag. */
    fun duplicateLayer(id: Long) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0) return
        val block = layers.subList(blockStart(i), i + 1).toList()
        val fresh = HashMap<Long, Long>()
        for (l in block) fresh[l.id] = nextId++
        val copies = ArrayList<Shape>()
        val maskOf = HashMap<Long, Long>()
        for (l in block) {
            for (s in layerShapes(l.id)) {
                val nid = nextId++
                maskOf[s.id] = nid
                copies.add(s.copy(id = nid, layer = fresh.getValue(l.id)))
            }
        }
        val made = block.map { l ->
            l.copy(
                id = fresh.getValue(l.id),
                name = if (l.id == id) "${l.name} نسخة".take(40) else l.name,
                parent = if (l.id == id) l.parent else (fresh[l.parent] ?: l.parent),
                mask = maskOf[l.mask] ?: 0L,
            )
        }
        val grown = layers.toMutableList()
        grown.addAll(i + 1, made)
        layers = grown
        if (copies.isNotEmpty()) {
            remember()
            shapes = shapes + regroup(copies)
        }
        currentLayer = fresh.getValue(id)
        message = str(R.string.ed_167, copies.size)
    }

    /** Colour tag of the layer's row; 0 takes it off. Not an undo step. */
    fun setLayerColor(id: Long, color: Int) {
        layers = layers.map { if (it.id == id) it.copy(color = color) else it }
    }

    fun chooseLayer(id: Long) {
        if (layers.any { it.id == id }) currentLayer = id
    }

    /** A new layer directly above the current one; it becomes the current layer. */
    fun addLayer() {
        val i = layers.indexOfFirst { it.id == currentLayer }.let { if (it < 0) layers.lastIndex else it }
        val id = nextId++
        val grown = layers.toMutableList()
        grown.add(i + 1, Layer(id, "طبقة ${layers.size + 1}", parent = layers[i].parent))
        layers = grown
        currentLayer = id
    }

    /** A new layer inside [parentId], on top of its other sublayers; it becomes the current layer. */
    fun addSublayer(parentId: Long = currentLayer) {
        val i = layers.indexOfFirst { it.id == parentId }
        if (i < 0) return
        val id = nextId++
        val grown = layers.toMutableList()
        grown.add(i, Layer(id, "طبقة ${layers.size + 1}", parent = parentId))
        layers = grown
        currentLayer = id
    }

    /** Takes the layer (with its sublayers) out of its parent, to sit right above it. Not an undo step. */
    fun unnestLayer(id: Long) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0 || layers[i].parent == 0L) return
        val pi = layers.indexOfFirst { it.id == layers[i].parent }
        if (pi <= i) return
        val bs = blockStart(i)
        val block = layers.subList(bs, i + 1).toMutableList()
        block[block.lastIndex] = block.last().copy(parent = layers[pi].parent)
        val rest = layers.subList(0, bs) + layers.subList(i + 1, layers.size)
        val at = pi - block.size + 1
        layers = rest.subList(0, at) + block + rest.subList(at, rest.size)
        shapes = shapes.toList()
    }

    fun renameLayer(id: Long, name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        layers = layers.map { if (it.id == id) it.copy(name = clean) else it }
    }

    /** Deletes the layer with its shapes ("تراجع" brings them back). The last layer stays. */
    fun deleteLayer(id: Long) {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0) return
        if (layers.size <= 1) {
            message = str(R.string.ed_168)
            return
        }
        layerGraveyard[id] = layers[i] to i
        if (layerShapes(id).isNotEmpty()) {
            remember()
            shapes = shapes.filter { it.layer != id }
            selectedIds = selectedIds.filter { sid -> shapes.any { it.id == sid } }
        }
        val up = layers[i].parent
        // Its sublayers move up to its parent and keep their shapes.
        layers = layers.filter { it.id != id }.map { if (it.parent == id) it.copy(parent = up) else it }
        if (currentLayer == id) currentLayer = layers[(i - 1).coerceAtLeast(0)].id
    }

    fun toggleLayerHidden(id: Long) {
        val l = layers.firstOrNull { it.id == id } ?: return
        val hide = !layerHidden(l)
        val ids = layerTreeIds(id)
        layers = layers.map { if (it.id in ids) it.copy(hidden = hide) else it }
        if (shapes.none { it.layer in ids }) return
        remember()
        shapes = shapes.map { if (it.layer in ids) it.copy(hidden = hide) else it }
        selectedIds = selectedIds.filter { sid -> shapes.firstOrNull { it.id == sid }?.touchable == true }
    }

    fun toggleLayerLocked(id: Long) {
        val l = layers.firstOrNull { it.id == id } ?: return
        val lock = !layerLocked(l)
        val ids = layerTreeIds(id)
        layers = layers.map { if (it.id in ids) it.copy(locked = lock) else it }
        if (shapes.none { it.layer in ids }) return
        remember()
        shapes = shapes.map { if (it.layer in ids) it.copy(locked = lock) else it }
        selectedIds = selectedIds.filter { sid -> shapes.firstOrNull { it.id == sid }?.touchable == true }
    }

    /** From the layers list: picks the layer's shapes (and makes it the current layer). */
    fun selectLayerShapes(id: Long) {
        val members = layerTreeShapes(id).filter { it.touchable }
        chooseLayer(id)
        if (members.isEmpty()) return
        entered = emptyList()
        selectedIds = members.map { it.id }
        multiSelect = false
    }

    /** The selected shapes move to the top of layer [id]. */
    fun moveSelectedToLayer(id: Long) {
        val sel = selectedShapes
        if (sel.isEmpty() || layers.none { it.id == id }) return
        val ids = sel.map { it.id }.toSet()
        remember()
        shapes = shapes.filter { it.id !in ids } + sel.map { it.copy(layer = id) }
    }

    /** One step up (front) or down (back) among the layers. Not an undo step. */
    fun moveLayerOrder(id: Long, up: Boolean) {
        val moved = movedLayers(id, up) ?: return
        layers = moved
        shapes = shapes.toList()
    }

    /** Whether the layer has a layer of the same parent to pass in that direction. */
    fun canMoveLayer(id: Long, up: Boolean): Boolean = movedLayers(id, up) != null

    /** The list with the layer's block swapped with its neighbour's (same parent); null when there is none. */
    private fun movedLayers(id: Long, up: Boolean): List<Layer>? {
        val i = layers.indexOfFirst { it.id == id }
        if (i < 0) return null
        val bs = blockStart(i)
        val parent = layers[i].parent
        val mine = layers.subList(bs, i + 1)
        return if (up) {
            val r = (i + 1..layers.lastIndex).firstOrNull { layers[it].parent == parent } ?: return null
            layers.subList(0, bs) + layers.subList(i + 1, r + 1) + mine + layers.subList(r + 1, layers.size)
        } else {
            if (bs - 1 < 0 || layers[bs - 1].parent != parent) return null
            val ps = blockStart(bs - 1)
            layers.subList(0, ps) + mine + layers.subList(ps, bs) + layers.subList(i + 1, layers.size)
        }
    }

    /** Drop from the layers list onto a layer row: the shape leaves its groups and lands on top of (or under all of) that layer. */
    fun dropOnLayer(id: Long, layerId: Long, top: Boolean) {
        val s = shapes.firstOrNull { it.id == id } ?: return
        if (layers.none { it.id == layerId }) return
        val rest = shapes.filter { it.id != id }
        val moved = s.copy(layer = layerId, groups = emptyList())
        remember()
        shapes = if (top) rest + moved else listOf(moved) + rest
    }

    // ---- symbols ----

    /** The symbols of this drawing. Not in the history. */
    var symbols by mutableStateOf(listOf<SymbolDef>())
        private set

    /** Opening a project brings its symbols with it. */
    fun loadSymbols(list: List<SymbolDef>) {
        symbols = list
        nextId = maxOf(nextId, (list.maxOfOrNull { it.id } ?: 0L) + 1L)
    }

    fun restoreSymbols(list: List<SymbolDef>) {
        if (shapes.isNotEmpty() || history.isNotEmpty() || list.isEmpty()) return
        loadSymbols(list)
    }

    /** The innermost group of the shape that is a copy of a symbol. */
    private fun symbolRefOf(s: Shape): GroupRef? = s.groups.lastOrNull { it.symbol != 0L }

    val hasSymbolSelected: Boolean get() = selectedShapes.any { symbolRefOf(it) != null }

    private fun unionBounds(list: List<Shape>): RectF? {
        if (list.isEmpty()) return null
        val out = RectF(boundsOf(list[0].path))
        for (s in list.drop(1)) out.union(boundsOf(s.path))
        return out
    }

    /** The shapes as a symbol's master: the box starts at 0,0 and no group is kept. */
    private fun masterOf(list: List<Shape>, b: RectF): List<Shape> {
        val m = Matrix()
        m.setTranslate(-b.left, -b.top)
        return list.mapIndexed { i, s ->
            transformedCopy(i + 1L, s, m).copy(groups = emptyList(), hidden = false, locked = false)
        }
    }

    private fun instanceShapes(def: SymbolDef, dx: Float, dy: Float, prefix: List<GroupRef>, ref: GroupRef): List<Shape> {
        val m = Matrix()
        m.setTranslate(dx, dy)
        return def.shapes.map { transformedCopy(nextId++, it, m).copy(groups = prefix + ref, layer = LAYER_UNSET) }
    }

    /** The selection becomes a symbol, and stays in the drawing as its first copy. */
    fun makeSymbol(name: String) {
        val sel = selectedShapes
        if (sel.isEmpty()) {
            message = str(R.string.ed_169)
            return
        }
        if (symbols.size >= SYMBOLS_MAX) {
            message = str(R.string.ed_170, SYMBOLS_MAX)
            return
        }
        val b = unionBounds(sel) ?: return
        val clean = name.trim().take(40).ifEmpty { "رمز ${symbols.size + 1}" }
        val sid = nextId++
        val ref = GroupRef(newGroupId(), clean, sid)
        val d = scope.size
        val ids = sel.map { it.id }.toSet()
        remember()
        symbols = symbols + SymbolDef(sid, clean, masterOf(sel, b), b.width(), b.height())
        shapes = shapes.map { s -> if (s.id in ids) s.copy(groups = s.groups.take(d) + ref) else s }
        message = str(R.string.ed_171, clean)
    }

    /** A new copy of the symbol, centered in the view. */
    fun insertSymbol(id: Long) {
        val def = symbols.firstOrNull { it.id == id } ?: return
        if (scope.isNotEmpty()) {
            message = str(R.string.ed_172)
            return
        }
        val c = toWorld(Offset(viewSize.width / 2f, viewSize.height / 2f))
        val ref = GroupRef(newGroupId(), def.name, def.id)
        val made = instanceShapes(def, c.x - def.w / 2f, c.y - def.h / 2f, emptyList(), ref)
        remember()
        shapes = shapes + made
        selectedIds = made.map { it.id }
        multiSelect = false
    }

    /** The other copies of the symbol take the form of the selected copy, each keeping its center. */
    fun updateSymbol() {
        val ref = selectedShapes.firstNotNullOfOrNull { symbolRefOf(it) }
        if (ref == null) {
            message = str(R.string.ed_173)
            return
        }
        val def = symbols.firstOrNull { it.id == ref.symbol }
        if (def == null) {
            message = str(R.string.ed_174)
            return
        }
        val members = shapes.filter { s -> s.groups.any { it.id == ref.id } }
        val b = unionBounds(members) ?: return
        val fresh = def.copy(shapes = masterOf(members, b), w = b.width(), h = b.height())
        val others = shapes
            .flatMap { s -> s.groups.filter { it.symbol == def.id && it.id != ref.id }.map { it.id } }
            .distinct()
        remember()
        symbols = symbols.map { if (it.id == def.id) fresh else it }
        var list = shapes
        for (gid in others) list = replaceInstance(list, gid, fresh)
        shapes = list
        val alive = list.map { it.id }.toSet()
        selectedIds = selectedIds.filter { it in alive }
        message = if (others.isEmpty()) str(R.string.ed_176) else str(R.string.ed_175, others.size)
    }

    /** One copy rebuilt from the symbol at the same center and place in the stack. */
    private fun replaceInstance(list: List<Shape>, gid: Long, def: SymbolDef): List<Shape> {
        val idx = list.indexOfFirst { s -> s.groups.any { it.id == gid } }
        if (idx < 0) return list
        val old = list.filter { s -> s.groups.any { it.id == gid } }
        val ob = unionBounds(old) ?: return list
        val first = old.first()
        val gi = first.groups.indexOfFirst { it.id == gid }
        val prefix = first.groups.take(gi)
        val ref = first.groups[gi]
        val made = instanceShapes(def, ob.centerX() - def.w / 2f, ob.centerY() - def.h / 2f, prefix, ref)
        val rest = list.filter { s -> s.groups.none { it.id == gid } }
        val at = list.take(idx).count { s -> s.groups.none { it.id == gid } }
        return rest.take(at) + made + rest.drop(at)
    }

    /** The selected copy becomes an ordinary group. */
    fun unlinkSymbol() {
        val gids = selectedShapes.mapNotNull { symbolRefOf(it)?.id }.toSet()
        if (gids.isEmpty()) {
            message = str(R.string.ed_173)
            return
        }
        remember()
        shapes = shapes.map { s ->
            if (s.groups.any { it.id in gids }) {
                s.copy(groups = s.groups.map { r -> if (r.id in gids) r.copy(symbol = 0L) else r })
            } else {
                s
            }
        }
        message = str(R.string.ed_177)
    }

    fun deleteSymbol(id: Long) {
        if (symbols.none { it.id == id }) return
        remember()
        symbols = symbols.filter { it.id != id }
        shapes = shapes.map { s ->
            if (s.groups.any { it.symbol == id }) {
                s.copy(groups = s.groups.map { r -> if (r.symbol == id) r.copy(symbol = 0L) else r })
            } else {
                s
            }
        }
        message = str(R.string.ed_178)
    }

    // ---- recolor ----

    /** What recolor works on: the selection, or the whole drawing when nothing is selected. */
    private fun recolorTargets(): List<Shape> = selectedShapes.ifEmpty { shapes.filter { it.touchable } }

    val recolorScope: String get() = if (selectedIds.isEmpty()) str(R.string.ed_180) else str(R.string.ed_179)

    fun recolorColors(): List<Long> = collectColors(recolorTargets())

    /** Shows the new colors while the dialog is open; null shows nothing. */
    fun previewRecolor(map: Map<Long, Long>?) {
        if (map == null) {
            clearPreview()
            return
        }
        val out = HashMap<Long, Shape>()
        try {
            for (s in recolorTargets()) out[s.id] = s.recolored(map)
        } catch (e: Exception) {
            out.clear()
        }
        preview = out
    }

    fun applyRecolor(map: Map<Long, Long>) {
        clearPreview()
        val changed = map.filter { it.key != it.value }
        if (changed.isEmpty()) {
            message = str(R.string.ed_181)
            return
        }
        val ids = recolorTargets().map { it.id }.toSet()
        remember()
        shapes = shapes.map { if (it.id in ids) it.recolored(changed) else it }
        message = str(R.string.ed_182, changed.size)
    }

    // ---- brushes ----

    /** The front shape of the selection is the pattern; the shapes behind it are the paths. */
    private fun brushParts(): Pair<Shape, List<Shape>>? {
        val sel = shapes.filter { it.id in selectedIds }
        if (sel.size < 2) return null
        return sel.last() to sel.dropLast(1)
    }

    fun brushSpacing(): Float {
        val p = shapes.lastOrNull { it.id in selectedIds } ?: return 50f
        return (boundsOf(p.path).width() * 1.2f).coerceIn(5f, 2000f)
    }

    private fun brushCopies(v: List<Float>, newId: () -> Long): List<Shape>? {
        if (v.size < BRUSH_FIELDS) return null
        val parts = brushParts() ?: return null
        val spines = parts.second.map { brushSpine(it) }
        return if (v[0].toInt() == 2) {
            brushArt(parts.first, spines, v[1], v[3].toInt(), v[5], newId)
        } else {
            brushScatter(parts.first, spines, v[1], v[2], v[4] != 0f, v[5], v[6], v[7].toInt(), newId)
        }
    }

    /** Shows the brush while its dialog is open; null (a field is not a number) shows nothing. */
    fun previewBrush(v: List<Float>?) {
        if (v == null) {
            clearGridPreview()
            return
        }
        var t = 0L
        val out = try {
            brushCopies(v) { t -= 1L; t }
        } catch (e: Exception) {
            null
        }
        previewExtra = out ?: emptyList()
    }

    /** The front shape is laid along the other selected shapes; the result is ordinary shapes in one group. */
    fun applyBrush(v: List<Float>) {
        clearGridPreview()
        val parts = brushParts()
        if (parts == null) {
            message = str(R.string.ed_183)
            return
        }
        if (v.size < BRUSH_FIELDS || v[0].toInt() !in 1..2) {
            message = str(R.string.ed_184)
            return
        }
        val made = try {
            brushCopies(v) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_185)
            return
        }
        val prefix = parts.first.groups.take(scope.size)
        val grouped = withNewGroup(made.map { it.copy(groups = prefix) }, "فرشاة")
        val drop = HashSet<Long>()
        if (v[8] != 0f) drop.add(parts.first.id)
        if (v[9] != 0f) parts.second.forEach { drop.add(it.id) }
        remember()
        shapes = shapes.filter { it.id !in drop } + grouped
        selectedIds = grouped.map { it.id }
        multiSelect = false
        message = str(R.string.ed_186, grouped.size)
    }

    /**
     * A brush pattern from an SVG file: all its shapes become one path (the first shape's color), small, placed in front
     * of the selection so the brush dialog can use it. False (with a message) when nothing can be read or no path is selected.
     */
    fun importBrushSvg(text: String): Boolean {
        val sel = shapes.filter { it.id in selectedIds }
        if (sel.isEmpty()) {
            message = str(R.string.ed_187)
            return false
        }
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val made = try {
            svgShapes(text.removePrefix("\uFEFF"), board) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_188)
            return false
        }
        val merged = APath()
        for (m in made) merged.addPath(m.path)
        return placeBrushPattern(merged, made.first().color, made.first().gradient)
    }

    /** A brush pattern traced from a Procreate/PNG stamp; see [brushPatternFromFile]. */
    fun importBrushPath(path: APath, note: String): Boolean {
        if (shapes.none { it.id in selectedIds }) {
            message = str(R.string.ed_187)
            return false
        }
        val color = shapes.lastOrNull { it.id in selectedIds }?.color ?: SHAPE_COLOR
        if (!placeBrushPattern(path, color, null)) return false
        message = str(R.string.ed_189, note)
        return true
    }

    private fun placeBrushPattern(merged: APath, color: Long, gradient: Gradient?): Boolean {
        val sel = shapes.filter { it.id in selectedIds }
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val box = boundsOf(merged)
        val widest = maxOf(box.width(), box.height())
        if (widest.isNaN() || widest <= 0f) {
            message = str(R.string.ed_190)
            return false
        }
        val k = 0.08f * minOf(board.width(), board.height()) / widest
        val fit = Matrix()
        fit.setScale(k, k, box.centerX(), box.centerY())
        merged.transform(fit)
        val art = customShape(nextId++, merged, PaintStyle.Fill, color, gradient, null)
        remember()
        shapes = shapes + art
        selectedIds = sel.map { it.id } + art.id
        multiSelect = false
        message = str(R.string.ed_191)
        return true
    }

    // ---- variable width, arrowheads, live paint ----

    private fun widthShape(s: Shape, v: List<Float>): Shape? {
        if (v.size < WIDTH_FIELDS || v[0].toInt() !in 1..3) return null
        val out = varWidthOutline(brushSpine(s), v[0].toInt(), v[1], v[2], v[3], v[4]) ?: return null
        return customShape(s.id, out, PaintStyle.Fill, s.color, s.gradient, s.appearance)
    }

    /** Shows the new widths on the selected shapes while the dialog is open. */
    fun previewWidth(v: List<Float>?) {
        if (v == null) {
            clearPreview()
            return
        }
        val out = HashMap<Long, Shape>()
        try {
            for (s in selectedShapes) widthShape(s, v)?.let { out[s.id] = it }
        } catch (e: Exception) {
            out.clear()
        }
        preview = out
    }

    /** Strokes each selected line or path with a changing width and turns it into an ordinary shape. */
    fun applyWidth(v: List<Float>) {
        clearPreview()
        val n = replaceSelected { widthShape(it, v) }
        message = if (n == 0) str(R.string.ed_192) else null
    }

    fun previewArrows(v: List<Float>?) {
        if (v == null) {
            clearGridPreview()
            return
        }
        var t = 0L
        val heads = ArrayList<Shape>()
        try {
            for (s in selectedShapes.filter { it.kind == ShapeKind.Line }) {
                arrowParts(s, v) { t -= 1L; t }?.drop(1)?.let { heads.addAll(it) }
            }
        } catch (e: Exception) {
            heads.clear()
        }
        previewExtra = heads
    }

    /** Each selected line gets heads; the line and its heads become one group «سهم». */
    fun applyArrows(v: List<Float>) {
        clearGridPreview()
        val lines = selectedShapes.filter { it.kind == ShapeKind.Line }
        if (lines.isEmpty()) {
            message = str(R.string.ed_193)
            return
        }
        val made = HashMap<Long, List<Shape>>()
        for (s in lines) {
            val parts: List<Shape>? = try {
                arrowParts(s, v) { nextId++ }
            } catch (e: Exception) {
                null
            }
            if (parts == null) continue
            made[s.id] = withNewGroup(parts.map { it.copy(groups = s.groups) }, "سهم")
        }
        if (made.isEmpty()) {
            message = str(R.string.ed_194)
            return
        }
        remember()
        shapes = shapes.flatMap { old -> made[old.id] ?: listOf(old) }
        selectedIds = made.values.flatten().map { it.id }
        multiSelect = false
        message = str(R.string.ed_195, made.size)
    }

    /**
     * Cuts the selected shapes and lines into the faces they make (closed gaps included, openings up
     * to the gap size closed) as one group, then switches to the Live Paint bucket.
     */
    fun livePaint() {
        val picked = shapes.filter { it.id in selectedIds && it.touchable }
        val sel = picked.mapNotNull { lpSource(it) }
        if (sel.size < 2) {
            message = str(R.string.ed_196)
            return
        }
        val made = try {
            livePaintFaces(sel, gapSize) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_197)
            return
        }
        val ids = picked.map { it.id }.toSet()
        val base = sel.last().groups.take(scope.size)
        val lay = sel.last().layer
        // The shapes stay in the group as its ink: moving one cuts the faces again.
        val inkRef = GroupRef(newGroupId(), LP_INK)
        val inks = picked.map { lpInk(it).copy(groups = it.groups.take(scope.size) + inkRef, layer = lay) }
        val grouped = withNewGroup(made.map { it.copy(groups = base, layer = lay) } + inks, LP_GROUP)
        remember()
        val first = shapes.indexOfFirst { it.id in ids }
        shapes = shapes.take(first).filter { it.id !in ids } + grouped + shapes.drop(first).filter { it.id !in ids }
        selectedIds = grouped.map { it.id }
        multiSelect = false
        selectTool(Tool.LivePaint)
        message = str(R.string.ed_198, made.size)
    }

    /** True when [n] is not drawn where ink [o] was: another place, outline or border. */
    private fun inkMoved(o: Shape, n: Shape): Boolean =
        o.a != n.a || o.b != n.b || o.base !== n.base || o.kind != n.kind || o.corners != n.corners ||
            o.cornersOff != n.cornersOff || o.cornerKind != n.cornerKind || o.cornerKinds != n.cornerKinds ||
            o.hidden != n.hidden || o.style != n.style || o.appearance?.borders != n.appearance?.borders

    /** Marks the Live Paint groups whose ink changed from [old] to [next] while their faces did not. */
    private fun lpWatch(old: List<Shape>, next: List<Shape>) {
        if (old === next) return
        val oldInk = old.filter { lpIsInk(it) }
        if (oldInk.isEmpty()) return
        val byId = HashMap<Long, Shape>()
        for (n in next) byId[n.id] = n
        val groups = HashSet<Long>()
        for (o in oldInk) {
            val n = byId[o.id]
            if (n === o) continue
            val g = lpGroupOf(o) ?: continue
            if (n == null || !lpIsInk(n) || lpGroupOf(n) != g || inkMoved(o, n)) groups.add(g)
        }
        for (g in groups) {
            val before = old.filter { lpIsFace(it) && lpGroupOf(it) == g }
            val after = next.filter { lpIsFace(it) && lpGroupOf(it) == g }
            if (before.isNotEmpty() && before.size == after.size && before.indices.all { before[it] === after[it] }) lpStale.add(g)
        }
        if (lpStale.isNotEmpty() && !draggingState) lpReliveAll()
    }

    private fun lpReliveAll() {
        val gs = lpStale.toList()
        lpStale.clear()
        lpBusy = true
        try {
            for (g in gs) lpRelive(g)
        } finally {
            lpBusy = false
        }
    }

    /** Live Paint, live: group [g] is cut again from its ink; each new face keeps the paint of the old face it lies in. */
    private fun lpRelive(g: Long) {
        val list = shapesState
        val faces = list.filter { lpIsFace(it) && lpGroupOf(it) == g }
        val edges = list.filter { lpGroupOf(it) == g && it.name == LP_EDGE_NAME }
        val sources = list.filter { lpIsInk(it) && lpGroupOf(it) == g }.mapNotNull { lpSource(it) }
        if (faces.isEmpty() || sources.isEmpty()) return
        val cut = try {
            livePaintCut(sources, gapSize) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (cut.isNullOrEmpty()) {
            message = str(R.string.ed_199)
            return
        }
        val boxes = faces.map { boundsOf(it.path) }
        val tmpl = faces.first()
        val made = cut.map { (f, at) ->
            val i = if (at == null) -1 else faces.indices.lastOrNull { boxes[it].contains(at.x, at.y) && faces[it].contains(at, 0f) } ?: -1
            val old = faces.getOrNull(i)
            val painted = if (old != null) {
                f.copy(color = old.color, gradient = old.gradient, appearance = old.appearance, shadows = old.shadows)
            } else {
                f
            }
            painted.copy(groups = tmpl.groups, layer = tmpl.layer)
        }
        val gone = (faces + edges).map { it.id }.toHashSet()
        val at = list.indexOfFirst { it.id in gone }
        val kept = list.filter { it.id !in gone }
        shapesState = settle(kept.take(at) + made + kept.drop(at))
        val alive = shapesState.map { it.id }.toHashSet()
        selectedIds = selectedIds.filter { it in alive }
        if (edges.isNotEmpty()) message = str(R.string.ed_200)
    }

    /** The face or edge the finger now on the canvas would paint or clear; null when nothing is there. */
    var lpPreview by mutableStateOf<android.graphics.Path?>(null)
        private set

    fun livePaintHover(p: Offset, tolPx: Float) {
        val faces = shapes.filter { lpIsFace(it) && it.touchable }
        if (faces.isEmpty()) {
            lpPreview = null
            return
        }
        val reach = tolPx / scale
        lpPreview = try {
            when (lpMode) {
                LivePaintMode.Fill -> faces.lastOrNull { it.contains(p, 0f) }?.path
                LivePaintMode.Edge -> lpEdgeAt(faces, p, reach, lpWidth)?.band
                LivePaintMode.Clear -> shapes.lastOrNull {
                    lpGroupOf(it) != null && it.name == LP_EDGE_NAME && it.touchable && it.contains(p, reach)
                }?.path
            }
        } catch (e: Exception) {
            null
        }
    }

    fun livePaintHoverEnd() {
        lpPreview = null
    }

    fun chooseLivePaintMode(m: LivePaintMode) {
        lpMode = m
        message = null
    }

    fun changeLpWidth(v: Float) {
        if (v < 1f || v > LP_WIDTH_MAX) {
            message = str(R.string.ed_201, LP_WIDTH_MAX.toInt())
            return
        }
        lpWidth = v
        message = null
    }

    /** A tap of the Live Paint bucket at [p]: paints a face, paints an edge, or clears one. [tolPx] is in screen pixels. */
    fun livePaintTap(p: Offset, tolPx: Float) {
        val color = buildColor
        if (lpMode != LivePaintMode.Clear && color == null) {
            message = str(R.string.ed_074)
            return
        }
        val faces = shapes.filter { lpIsFace(it) && it.touchable }
        if (faces.isEmpty()) {
            message = str(R.string.ed_202)
            return
        }
        val reach = tolPx / scale
        when (lpMode) {
            LivePaintMode.Fill -> {
                val c = color ?: return
                val hit = faces.lastOrNull { it.contains(p, 0f) }
                if (hit == null) {
                    message = str(R.string.ed_203)
                    return
                }
                remember()
                shapes = shapes.map { if (it.id == hit.id) it.copy(color = c, gradient = null, appearance = null) else it }
            }
            LivePaintMode.Edge -> {
                val c = color ?: return
                val found = lpEdgeAt(faces, p, reach, lpWidth)
                if (found == null) {
                    message = str(R.string.ed_204)
                    return
                }
                val old = shapes.filter { lpGroupOf(it) == found.group && it.name == LP_EDGE_NAME && it.contains(p, reach) }.map { it.id }.toSet()
                val edge = customShape(nextId++, found.band, PaintStyle.Fill, c)
                    .copy(groups = found.lead.groups, layer = found.lead.layer, name = LP_EDGE_NAME)
                remember()
                val kept = shapes.filter { it.id !in old }
                val at = kept.indexOfLast { lpGroupOf(it) == found.group } + 1
                shapes = kept.take(at) + edge + kept.drop(at)
            }
            LivePaintMode.Clear -> {
                val gone = shapes.filter { lpGroupOf(it) != null && it.name == LP_EDGE_NAME && it.touchable && it.contains(p, reach) }.map { it.id }.toSet()
                if (gone.isEmpty()) {
                    message = str(R.string.ed_205)
                    return
                }
                remember()
                shapes = shapes.filter { it.id !in gone }
            }
        }
    }

    // ---- mesh gradient, charts ----

    /** The one selected shape becomes a grid of flat cells blended from four corner colors. */
    fun applyMesh(t: List<String>) {
        val s = single
        if (s == null) {
            message = str(R.string.ed_206)
            return
        }
        val rows = parseNumber(t.getOrElse(0) { "" })?.toInt()
        val cols = parseNumber(t.getOrElse(1) { "" })?.toInt()
        val cs = (2..5).map { parseHex(t.getOrElse(it) { "" }) }
        if (rows == null || cols == null || cs.any { it == null }) {
            message = str(R.string.ed_207)
            return
        }
        val made = try {
            meshCells(s, rows, cols, cs[0]!!, cs[1]!!, cs[2]!!, cs[3]!!) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_208)
            return
        }
        val grouped = withNewGroup(made.map { it.copy(groups = s.groups) }, "تدرج شبكة")
        remember()
        shapes = shapes.flatMap { if (it.id == s.id) grouped else listOf(it) }
        selectedIds = grouped.map { it.id }
        multiSelect = false
        message = str(R.string.ed_209, grouped.size)
    }

    /** A chart of the typed values in the middle of the current board, as ordinary shapes in one group. */
    fun applyChart(t: List<String>) {
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val made = try {
            chartFromTexts(t, board) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_210)
            return
        }
        val grouped = withNewGroup(made.map { it.copy(groups = emptyList()) }, "رسم بياني")
        remember()
        shapes = shapes + grouped
        selectedIds = grouped.map { it.id }
        multiSelect = false
        message = str(R.string.ed_211, grouped.size)
    }

    /** The drawing of an SVG file, fitted to the current board as ordinary shapes in one group. */
    fun importSvg(text: String) {
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val made = try {
            svgShapes(text.removePrefix("\uFEFF"), board) { nextId++ }
        } catch (e: Exception) {
            null
        }
        if (made.isNullOrEmpty()) {
            message = str(R.string.ed_212)
            return
        }
        val grouped = withNewGroup(made, "SVG")
        remember()
        shapes = shapes + grouped
        selectedIds = grouped.map { it.id }
        multiSelect = false
        message = str(R.string.ed_213, grouped.size)
    }

    // ---- groups ----

    private fun newGroupId(): Long = nextId++

    /** Copies must not join the groups of their sources: each old group gets a fresh id. */
    private fun regroup(copies: List<Shape>): List<Shape> {
        val fresh = HashMap<Long, Long>()
        return copies.map { s ->
            if (s.groups.isEmpty()) {
                s
            } else {
                s.copy(groups = s.groups.map { r -> GroupRef(fresh.getOrPut(r.id) { newGroupId() }, r.name, r.symbol) })
            }
        }
    }

    /** The shapes wrapped in one new group, made just inside the group entered. */
    private fun withNewGroup(list: List<Shape>, name: String): List<Shape> {
        val ref = GroupRef(newGroupId(), name)
        val d = scope.size
        return list.map { it.copy(groups = it.groups.take(d) + ref + it.groups.drop(d)) }
    }

    /** What a shape is picked as at the depth entered: its group, or itself. */
    private fun unitKey(s: Shape): Long = s.groups.getOrNull(scope.size)?.id ?: -s.id

    val canGroup: Boolean get() = selectedShapes.map { unitKey(it) }.distinct().size >= 2

    val canUngroup: Boolean get() = selectedShapes.any { it.groups.size > scope.size }

    /** The group every selected shape shares at the depth entered, or null. */
    private fun commonGroup(): GroupRef? {
        val d = scope.size
        val sel = selectedShapes
        val g = sel.firstOrNull()?.groups?.getOrNull(d) ?: return null
        return if (sel.all { it.groups.getOrNull(d)?.id == g.id }) g else null
    }

    val canEnter: Boolean get() = commonGroup() != null

    val currentGroupName: String? get() = commonGroup()?.name

    fun groupSelected() {
        val sel = selectedShapes
        if (sel.map { unitKey(it) }.distinct().size < 2) {
            message = str(R.string.ed_214)
            return
        }
        val ids = sel.map { it.id }.toSet()
        remember()
        val members = withNewGroup(shapes.filter { it.id in ids }, "مجموعة")
        val top = shapes.indexOfLast { it.id in ids }
        val rest = shapes.filter { it.id !in ids }
        val at = shapes.take(top).count { it.id !in ids }
        shapes = rest.take(at) + members + rest.drop(at)
        selectedIds = members.map { it.id }
        multiSelect = false
        message = str(R.string.ed_215)
    }

    /** Takes the selection out of the group it sits in (the outermost one at this depth). */
    fun ungroupSelected() {
        val d = scope.size
        if (selectedShapes.none { it.groups.size > d }) {
            message = str(R.string.ed_216)
            return
        }
        val ids = selectedIds.toSet()
        remember()
        shapes = shapes.map { s ->
            if (s.id in ids && s.groups.size > d) s.copy(groups = s.groups.take(d) + s.groups.drop(d + 1)) else s
        }
        message = str(R.string.ed_217)
    }

    /** Isolation mode: only the members of the selected group can be touched. */
    fun enterGroup() {
        val g = commonGroup()
        if (g == null) {
            message = str(R.string.ed_218)
            return
        }
        entered = scope + g.id
        message = str(R.string.ed_219, g.name)
    }

    fun exitGroup() {
        val sc = scope
        if (sc.isEmpty()) return
        val left = sc.last()
        entered = sc.dropLast(1)
        val d = entered.size
        val back = shapes.filter { it.touchable && it.groups.getOrNull(d)?.id == left }.map { it.id }
        selectedIds = back
        message = null
    }

    fun renameGroup(name: String) {
        val g = commonGroup() ?: return
        val clean = name.trim().take(40)
        if (clean.isEmpty() || clean == g.name) return
        remember()
        shapes = shapes.map { s ->
            if (s.groups.any { it.id == g.id }) {
                s.copy(groups = s.groups.map { r -> if (r.id == g.id) r.copy(name = clean) else r })
            } else {
                s
            }
        }
    }

    /** Layers list: gives one shape a name (empty brings back the default). */
    fun renameShape(id: Long, name: String) {
        val clean = name.trim().take(40)
        val s = shapes.firstOrNull { it.id == id } ?: return
        if (clean == s.name) return
        remember()
        shapes = shapes.map { if (it.id == id) it.copy(name = clean) else it }
    }

    /** Layers list: deletes one shape. */
    fun deleteShapeById(id: Long) {
        if (shapes.none { it.id == id }) return
        remember()
        shapes = shapes.filter { it.id != id }
        selectedIds = selectedIds.filter { it != id }
    }

    /** Layers list: copies one shape, offset, and selects the copy. */
    fun duplicateShapeById(id: Long) {
        selectedIds = listOf(id)
        duplicateSelected()
    }

    /** Layers list: isolation inside group [gid], whatever depth it sits at. */
    fun enterGroupById(gid: Long) {
        val members = groupMembers(gid)
        val first = members.firstOrNull() ?: return
        val i = first.groups.indexOfFirst { it.id == gid }
        if (i < 0) return
        entered = first.groups.take(i + 1).map { it.id }
        selectedIds = members.filter { it.touchable }.map { it.id }
        multiSelect = false
        message = str(R.string.ed_219, first.groups[i].name)
    }

    /** Layers list: selects [ids] (the ones that can be touched) and brings them into view. */
    fun locateShapes(ids: Set<Long>) {
        val list = shapes.filter { it.id in ids }
        if (list.isEmpty()) return
        val box = RectF(boundsOf(list[0].path))
        for (s in list.drop(1)) box.union(boundsOf(s.path))
        val pad = maxOf(box.width(), box.height(), 40f) * 0.25f
        fitRect(box.left - pad, box.top - pad, box.width() + 2 * pad, box.height() + 2 * pad)
        val free = list.filter { it.touchable }.map { it.id }
        if (free.isNotEmpty()) {
            selectedIds = free
            multiSelect = false
        }
    }

    /**
     * Merge Selected (vectorcraft layer.merge): the selected shapes move into the group of the front one,
     * keeping their stacking order. Shapes of a symbol copy stay where they are.
     */
    fun mergeSelected() {
        val ids = selectedIds.toSet()
        val sel = shapes.filter { it.id in ids }
        if (sel.size < 2) {
            message = str(R.string.ed_220)
            return
        }
        val into = sel.last().groups
        if (into.isEmpty()) {
            message = str(R.string.ed_221)
            return
        }
        if (into.any { it.symbol != 0L } || sel.any { s -> s.groups.any { it.symbol != 0L } }) {
            message = str(R.string.ed_222)
            return
        }
        if (sel.all { it.groups == into }) {
            message = str(R.string.ed_223)
            return
        }
        remember()
        shapes = shapes.map { if (it.id in ids) it.copy(groups = into) else it }
        message = str(R.string.ed_224)
    }

    /**
     * Reverse Order (vectorcraft layer.reverse): the stacking order of two or more selected shapes that
     * share a group (or none) is reversed; each keeps the places the others held.
     */
    fun reverseSelected() {
        val ids = selectedIds.toSet()
        val buckets = shapes.withIndex()
            .filter { it.value.id in ids }
            .groupBy { v -> v.value.groups.map { it.id } }
            .values
            .filter { it.size >= 2 }
        if (buckets.isEmpty()) {
            message = str(R.string.ed_225)
            return
        }
        remember()
        val out = shapes.toMutableList()
        for (b in buckets) {
            val nodes = b.map { it.value }.reversed()
            for ((k, item) in b.withIndex()) out[item.index] = nodes[k]
        }
        shapes = out
        message = str(R.string.ed_226)
    }

    /** Flatten Artwork (vectorcraft layer.flatten): every group opens up, hidden shapes are discarded. */
    fun flattenArtwork() {
        val hidden = shapes.count { it.hidden }
        val grouped = shapes.any { s -> s.groups.any { it.symbol == 0L } }
        if (hidden == 0 && !grouped) {
            message = str(R.string.ed_227)
            return
        }
        remember()
        shapes = shapes.filter { !it.hidden }.map { s ->
            if (s.groups.any { it.symbol == 0L }) s.copy(groups = s.groups.filter { it.symbol != 0L }) else s
        }
        selectedIds = selectedIds.filter { id -> shapes.firstOrNull { it.id == id }?.touchable == true }
        entered = emptyList()
        message = if (hidden > 0) str(R.string.ed_229, hidden) else str(R.string.ed_228)
    }

    /** Layers list: hides every shape outside [keep]. */
    fun hideOthers(keep: Set<Long>) {
        if (shapes.none { it.id !in keep && !it.hidden }) return
        remember()
        shapes = shapes.map { if (it.id !in keep) it.copy(hidden = true) else it }
        selectedIds = selectedIds.filter { id -> shapes.firstOrNull { it.id == id }?.touchable == true }
    }

    /** Layers list: locks every shape outside [keep]. */
    fun lockOthers(keep: Set<Long>) {
        if (shapes.none { it.id !in keep && !it.locked }) return
        remember()
        shapes = shapes.map { if (it.id !in keep) it.copy(locked = true) else it }
        selectedIds = selectedIds.filter { id -> shapes.firstOrNull { it.id == id }?.touchable == true }
    }

    /** Layers list: shows every hidden shape. */
    fun showAll() {
        if (shapes.none { it.hidden }) return
        remember()
        shapes = shapes.map { if (it.hidden) it.copy(hidden = false) else it }
    }

    /** Layers list: unlocks every locked shape. */
    fun unlockAll() {
        if (shapes.none { it.locked }) return
        remember()
        shapes = shapes.map { if (it.locked) it.copy(locked = false) else it }
    }

    /** Layers list: renames group [gid] wherever it sits. */
    fun renameGroupById(gid: Long, name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty() || groupMembers(gid).isEmpty()) return
        remember()
        shapes = shapes.map { s ->
            if (s.groups.any { it.id == gid }) s.copy(groups = s.groups.map { r -> if (r.id == gid) r.copy(name = clean) else r }) else s
        }
    }

    /** Layers list: deletes group [gid] with everything in it. */
    fun deleteGroupById(gid: Long) {
        val ids = groupMembers(gid).map { it.id }.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.filter { it.id !in ids }
        selectedIds = selectedIds.filter { it !in ids }
    }

    /** Layers list: copies group [gid] (nested groups get new ids) and selects the copy. */
    fun duplicateGroupById(gid: Long) {
        val members = groupMembers(gid)
        if (members.isEmpty()) return
        remember()
        val copies = regroup(members.map { it.moved(Offset(40f, 40f)).copy(id = nextId++) })
        shapes = shapes + copies
        selectedIds = copies.filter { it.touchable }.map { it.id }
        entered = emptyList()
        multiSelect = false
    }

    /** Layers list: dissolves group [gid]; its shapes stay where they are. */
    fun ungroupById(gid: Long) {
        if (groupMembers(gid).isEmpty()) return
        remember()
        shapes = shapes.map { s ->
            if (s.groups.any { it.id == gid }) s.copy(groups = s.groups.filter { it.id != gid }) else s
        }
        entered = emptyList()
    }

    /** Every shape that sits in group [gid] (at any depth). */
    fun groupMembers(gid: Long): List<Shape> = shapes.filter { s -> s.groups.any { it.id == gid } }

    /** From the layers list: picks the whole group, whatever isolation was on. */
    fun selectGroup(gid: Long) {
        val members = groupMembers(gid).filter { it.touchable }
        if (members.isEmpty()) return
        entered = emptyList()
        selectedIds = members.map { it.id }
        multiSelect = false
    }

    fun toggleGroupHidden(gid: Long) {
        val members = groupMembers(gid)
        if (members.isEmpty()) return
        val hide = members.any { !it.hidden }
        remember()
        shapes = shapes.map { s -> if (s.groups.any { it.id == gid }) s.copy(hidden = hide) else s }
        selectedIds = selectedIds.filter { id -> shapes.firstOrNull { it.id == id }?.touchable == true }
    }

    fun toggleGroupLocked(gid: Long) {
        val members = groupMembers(gid)
        if (members.isEmpty()) return
        val lock = members.any { !it.locked }
        remember()
        shapes = shapes.map { s -> if (s.groups.any { it.id == gid }) s.copy(locked = lock) else s }
        selectedIds = selectedIds.filter { id -> shapes.firstOrNull { it.id == id }?.touchable == true }
    }

    // ---- compound paths ----

    /** The selected shapes become one shape made of all their outlines (Even-Odd: overlaps are holes). */
    fun makeCompound() {
        val source = selectedShapes.sortedBy { s -> shapes.indexOfFirst { it.id == s.id } }
        if (source.size < 2) {
            message = str(R.string.ed_230)
            return
        }
        val base = source.first()
        val p = APath()
        for (s in source) p.addPath(s.path)
        p.fillType = APath.FillType.EVEN_ODD
        val style = if (base.kind == ShapeKind.Line) PaintStyle.Fill else base.style
        remember()
        val made = customShape(nextId++, p, style, base.color, base.gradient, base.appearance).keepFrom(base)
        replaceSelection(listOf(made))
        message = str(R.string.ed_231)
    }

    /** Each outline of a compound path becomes a shape of its own, with the same paint. */
    fun releaseCompound() {
        val ids = selectedIds.toSet()
        val result = ArrayList<Shape>()
        val sel = ArrayList<Long>()
        var released = 0
        for (s in shapes) {
            if (s.id in ids && s.kind == ShapeKind.Custom) {
                val cs = pathToContours(s.path)
                if (cs.size >= 2) {
                    for (c in cs) {
                        val part = contoursToPath(listOf(c.copy(closed = true)), APath.FillType.WINDING)
                        val ns = customShape(nextId++, part, s.style, s.color, s.gradient, s.appearance)
                            .copy(groups = s.groups, hidden = s.hidden, locked = s.locked)
                        result.add(ns)
                        sel.add(ns.id)
                    }
                    released++
                    continue
                }
            }
            result.add(s)
            if (s.id in ids) sel.add(s.id)
        }
        if (released == 0) {
            message = str(R.string.ed_232)
            return
        }
        remember()
        shapes = result
        selectedIds = sel
        message = str(R.string.ed_233)
    }

    /** Even-Odd or Non-Zero for the selected free-form shapes (it decides which parts are holes). */
    fun setFillRule(evenOdd: Boolean) {
        val want = if (evenOdd) APath.FillType.EVEN_ODD else APath.FillType.WINDING
        val changed = HashMap<Long, Shape>()
        for (s in selectedShapes) {
            val src = s.base ?: continue
            if (s.kind != ShapeKind.Custom || src.fillType == want) continue
            val b = APath(src)
            b.fillType = want
            changed[s.id] = s.copy(base = b)
        }
        if (changed.isEmpty()) {
            message = str(R.string.ed_234)
            return
        }
        remember()
        shapes = shapes.map { changed[it.id] ?: it }
        message = if (evenOdd) str(R.string.ed_236) else str(R.string.ed_235)
    }

    /** The shapes in front cut holes in the back-most selected shape, in one tap. */
    fun punchHole() {
        val source = selectedShapes.sortedBy { s -> shapes.indexOfFirst { it.id == s.id } }
        if (source.size < 2) {
            message = str(R.string.ed_237)
            return
        }
        val back = source.first()
        if (!back.isFilled()) {
            message = str(R.string.ed_238)
            return
        }
        val results = combinePaths(listOf(back.path) + source.drop(1).map { it.path }, BoolOp.Difference)
        if (results == null) {
            message = str(R.string.ed_239)
            return
        }
        if (results.isEmpty()) {
            message = str(R.string.ed_240)
            return
        }
        remember()
        val made = results.map { path ->
            customShape(nextId++, path, back.style, back.color, back.gradient, back.appearance).keepFrom(back)
        }
        replaceSelection(made)
        message = str(R.string.ed_241)
    }

    /** Sets position and size of the single selected shape from typed numbers. */
    fun setBox(values: List<Float>) {
        val s = single ?: return
        val updated = s.withBox(values)
        if (updated == null) {
            message = str(R.string.ed_242)
            return
        }
        remember()
        shapes = shapes.map { if (it.id == s.id) updated else it }
    }

    /** Replaces the whole drawing (opening a project). Undo brings the old drawing back. */
    fun loadProject(list: List<Shape>) {
        cancelPen()
        cancelBoard()
        cancelBuild()
        cancelSquares()
        pointSet = emptySet()
        remember()
        shapes = list
        selectedIds = emptyList()
        boxAngles = emptyMap()
        multiSelect = false
        draft = null
        entered = emptyList()
        // Only ever grows, so ids restored by undo can never collide with new ones.
        nextId = maxOf(nextId, maxIdOf(list) + 1L)
        fit()
    }

    /** Turns the selection about the center of its bounds; positive is clockwise on screen. */
    fun rotateSelected(deg: Float) {
        if (deg % 360f == 0f) return
        val b = selectionBounds() ?: return
        val m = Matrix()
        m.setRotate(deg, b.centerX(), b.centerY())
        val id = single?.id
        val was = boxAngle
        applyToSelection(m, keepSquare = false)
        if (id != null) setBoxAngle(id, was + deg)
    }

    /**
     * Moves and resizes the whole selection so its bounds become x, y, w, h (a null value stays as it is).
     * An equal stretch keeps every kind; an unequal one turns the shapes into free-form ones, as a circle cannot be squashed.
     */
    fun setSelectionBox(x: Float?, y: Float?, w: Float?, h: Float?) {
        val b = selectionBounds() ?: return
        val nx = x ?: b.left
        val ny = y ?: b.top
        val nw = w ?: b.width()
        val nh = h ?: b.height()
        if (nw <= 0f || nh <= 0f || nw > 1e6f || nh > 1e6f) {
            message = str(R.string.ed_242)
            return
        }
        val sx = if (b.width() > 0f) nw / b.width() else 1f
        val sy = if (b.height() > 0f) nh / b.height() else 1f
        if (sx == 1f && sy == 1f && nx == b.left && ny == b.top) return
        val m = Matrix()
        m.setScale(sx, sy, b.left, b.top)
        m.postTranslate(nx - b.left, ny - b.top)
        val equal = kotlin.math.abs(sx - sy) <= 1e-4f * kotlin.math.max(sx, sy)
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map {
            if (it.id !in ids) it else if (equal) transformInPlace(it, m, true) else transformedCopy(it.id, it, m)
        }
    }

    /** Scales the selection by one factor, keeping its proportions, until it fills the active board, and centers it there. */
    fun fitSelectionToBoard() {
        val b = selectionBounds() ?: return
        val r = (boards.getOrNull(activeBoard) ?: boards.firstOrNull())?.rect ?: return
        val sx = if (b.width() > 0f) r.width() / b.width() else Float.MAX_VALUE
        val sy = if (b.height() > 0f) r.height() / b.height() else Float.MAX_VALUE
        val s = kotlin.math.min(sx, sy)
        if (s == Float.MAX_VALUE || s * kotlin.math.max(b.width(), b.height()) > 1e6f) {
            message = str(R.string.ed_242)
            return
        }
        val m = Matrix()
        m.setScale(s, s, b.centerX(), b.centerY())
        m.postTranslate(r.centerX() - b.centerX(), r.centerY() - b.centerY())
        applyToSelection(m, keepSquare = true)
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
        val id = single?.id
        val was = boxAngle
        applyToSelection(m, keepSquare = true)
        if (id != null && was != 0f) setBoxAngle(id, -was)
    }

    private fun applyToSelection(m: Matrix, keepSquare: Boolean) {
        val ids = selectedIds
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id in ids) transformInPlace(it, m, keepSquare) else it }
    }

    /** Procreate's clear: the shapes of the current layer go, the hidden and locked ones stay; undo brings them back. */
    fun clearCurrentLayer() {
        val gone = layerShapes(currentLayer).filter { it.touchable }.map { it.id }.toHashSet()
        if (gone.isEmpty()) {
            message = str(R.string.gest_clear_empty)
            return
        }
        remember()
        shapes = shapes.filter { it.id !in gone }
        selectedIds = selectedIds.filter { it !in gone }
        pickedCorner = null
        pickedExtra = emptySet()
        message = str(R.string.gest_cleared)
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
        val copies = regroup(source.map { it.moved(Offset(40f, 40f)).copy(id = nextId++) })
        shapes = shapes + copies
        selectedIds = copies.map { it.id }
    }

    // ---- clipboard and zoom buttons ----

    /** How many shapes the clipboard holds (state, so the paste button follows it). */
    var clipCount by mutableStateOf(0)
        private set
    private var clip: List<Shape> = emptyList()
    private var pasteAt = 40f
    val canPaste: Boolean get() = clipCount > 0

    fun copySelected() {
        val source = selectedShapes
        if (source.isEmpty()) return
        clip = source
        clipCount = source.size
        pasteAt = 40f
    }

    fun cutSelected() {
        if (selectedIds.isEmpty()) return
        copySelected()
        deleteSelected()
        pasteAt = 0f
    }

    /** Paste in Place: the copies land exactly where the originals were. */
    fun pasteInPlace() {
        val step = pasteAt
        pasteAt = 0f
        pasteClip()
        pasteAt = step
    }

    fun pasteClip() {
        if (clip.isEmpty()) return
        remember()
        val d = pasteAt
        val copies = regroup(clip.map { it.moved(Offset(d, d)).copy(id = nextId++, layer = LAYER_UNSET) })
        shapes = shapes + copies
        selectedIds = copies.map { it.id }
        pasteAt += 40f
    }

    /** Sets the zoom (1 = 100%) around the middle of the view. */
    fun zoomTo(target: Float) {
        if (viewSize.width <= 0f || scale <= 0f) return
        // A chosen zoom works even while pinching is locked.
        val locked = zoomLocked
        zoomLocked = false
        zoomPan(target / scale, Offset.Zero, Offset(viewSize.width / 2f, viewSize.height / 2f))
        zoomLocked = locked
    }

    /** Fill on or off: an empty shape keeps its color as a middle border. */
    fun toggleFill() {
        val targets = selectedShapes.filter { it.kind != ShapeKind.Line }
        val first = targets.firstOrNull() ?: return
        remember()
        val next = if (first.style == PaintStyle.Fill) PaintStyle.Center else PaintStyle.Fill
        val ids = targets.map { it.id }
        shapes = shapes.map { if (it.id in ids) it.copy(style = next, appearance = null) else it }
    }

    /** The border moves inside, to the middle or outside; filled shapes are left alone. */
    fun cycleBorderPosition() {
        val targets = selectedShapes.filter { it.kind != ShapeKind.Line && it.style != PaintStyle.Fill }
        val first = targets.firstOrNull() ?: return
        remember()
        val next = when (first.style) {
            PaintStyle.Inside -> PaintStyle.Center
            PaintStyle.Center -> PaintStyle.Outside
            else -> PaintStyle.Inside
        }
        val ids = targets.map { it.id }
        shapes = shapes.map { s ->
            if (s.id !in ids) {
                s
            } else {
                val ap = s.appearanceOrDefault()
                s.copy(style = next, appearance = ap.copy(borders = ap.borders.map { it.copy(position = next) }))
            }
        }
    }

    /** The border width of the first empty shape selected; null when none is empty. */
    fun borderWidth(): Float? = selectedShapes
        .firstOrNull { hasBorder(it) }
        ?.appearanceOrDefault()?.borders?.firstOrNull()?.width

    /** An empty shape has a border; so does a filled one whose look carries a border layer. */
    private fun hasBorder(s: Shape): Boolean =
        s.kind != ShapeKind.Line && (s.style != PaintStyle.Fill || s.appearance?.borders?.isNotEmpty() == true)

    private var widthBase: List<Shape>? = null

    private fun withBorderWidth(list: List<Shape>, ids: Set<Long>, w: Float): List<Shape> = list.map { s ->
        if (s.id !in ids || !hasBorder(s)) {
            s
        } else {
            val ap = s.appearanceOrDefault()
            s.copy(appearance = ap.copy(borders = ap.borders.map { it.copy(width = w) }))
        }
    }

    /** A live look at a border width while the dialog is open; null shows the shapes as they were. */
    fun previewBorderWidth(w: Float?) {
        val base = widthBase ?: shapes.also { widthBase = it }
        shapes = if (w == null) base else withBorderWidth(base, selectedIds.toSet(), w.coerceIn(0.5f, 200f))
    }

    /** Closes the preview: a width keeps it (one undo step), null puts the shapes back. */
    fun endBorderPreview(width: Float?) {
        val base = widthBase ?: shapes
        widthBase = null
        shapes = base
        if (width == null) return
        remember()
        shapes = withBorderWidth(base, selectedIds.toSet(), width.coerceIn(0.5f, 200f))
    }


    // ---- offset, outline, simplify, cut, polygon, order ----

    /** Replaces each selected shape with f(shape) where it is not null; returns how many changed. */
    private fun replaceSelected(f: (Shape) -> Shape?): Int {
        val results = HashMap<Long, Shape>()
        for (s in selectedShapes) f(s)?.let { results[s.id] = it }
        if (results.isEmpty()) return 0
        remember()
        // A new outline starts with a level box.
        boxAngles = boxAngles - results.keys
        shapes = shapes.map { old ->
            val made = results[old.id]
            if (made == null) {
                old
            } else {
                made.keepFrom(old)
            }
        }
        return results.size
    }

    fun offsetSelected(delta: Float, miter: Boolean) {
        val n = replaceSelected { s ->
            offsetPath(s.path, delta, miter)?.let { customShape(s.id, it, s.style, s.color, s.gradient, s.appearance) }
        }
        message = if (n == 0) str(R.string.ed_243) else null
    }

    /** The selection bent as one block: all outlines share one box. */
    private fun warped(style: Int, bend: Float): Map<Long, Shape> {
        val picked = selectedShapes
        val all = picked.map { pathToContours(it.path) }
        val bent = envelope(all.flatten(), style, bend, 0f, 0f)
        val out = HashMap<Long, Shape>()
        var at = 0
        for ((i, s) in picked.withIndex()) {
            val n = all[i].size
            if (n == 0) continue
            val path = contoursToPath(bent.subList(at, at + n), s.path.fillType)
            at += n
            out[s.id] = customShape(s.id, path, s.style, s.color, s.gradient, s.appearance).copy(
                mix = s.mix, mask = s.mask, layer = s.layer, name = s.name, hidden = s.hidden,
                locked = s.locked, groups = s.groups, shadows = s.shadows,
            )
        }
        return out
    }

    fun previewWarp(style: Int, bend: Float) {
        preview = warped(style, bend)
    }

    fun warpSelected(style: Int, bend: Float) {
        clearPreview()
        val made = warped(style, bend)
        if (made.isEmpty() || bend == 0f) return
        remember()
        boxAngles = boxAngles - made.keys
        shapes = shapes.map { made[it.id] ?: it }
    }

    /** What the selection paints, as one outline; null (with a message) when it cannot be made. */
    fun selectionSilhouette(): APath? {
        var all = APath()
        var spare = -1L
        for (s in selectedShapes) {
            // The parts are only measured, so their ids are throwaway.
            val parts = pathParts(s) { spare-- }
            if (parts == null) {
                message = str(R.string.ed_244)
                return null
            }
            for (part in parts) {
                all = safeOp(all, part.path, APath.Op.UNION) ?: run {
                    message = str(R.string.ed_245)
                    return null
                }
            }
        }
        return if (all.isEmpty) null else all
    }

    /** Puts [path] as a new shape right behind the lowest selected one, and selects it. */
    private fun addBehind(path: APath, color: Long, name: String) {
        val ids = selectedIds.toSet()
        val at = shapes.indexOfFirst { it.id in ids }
        if (at < 0) return
        val low = shapes[at]
        val made = customShape(nextId++, path, PaintStyle.Fill, color).copy(layer = low.layer, name = name)
        remember()
        shapes = shapes.subList(0, at) + made + shapes.subList(at, shapes.size)
        selectedIds = listOf(made.id)
        multiSelect = false
        message = str(R.string.ed_246, name)
    }

    fun addOutlineBehind(width: Float) {
        val body = selectionSilhouette() ?: return
        val grown = offsetPath(body, width, false)
        if (grown == null) {
            message = str(R.string.ed_247)
            return
        }
        addBehind(grown, 0xFFF09A38, "حد خارجي")
    }

    /** The silhouette sealed by [gap] and its outline grown by [width]; null when it cannot be done. */
    private fun createdOutline(body: APath, v: List<Float>): Pair<APath, APath>? {
        val width = v[0].coerceIn(1f, 100f)
        val gap = v[1].coerceIn(0f, 50f)
        val miter = v[2] >= 0.5f
        var sealed = body
        if (gap > 0f) {
            sealed = offsetPath(body, gap / 2f, miter)?.let { offsetPath(it, -gap / 2f, miter) } ?: return null
        }
        val grown = offsetPath(sealed, width, miter) ?: return null
        return sealed to grown
    }

    /** Shows the outline band while «إنشاء حد» is open; null (a field is not a number) shows nothing. */
    fun previewCreatedOutline(v: List<Float>?) {
        if (v == null || v.size < 3) {
            clearGridPreview()
            return
        }
        val made = try {
            val body = selectionSilhouette()
            val pair = if (body == null) null else createdOutline(body, v)
            if (pair == null) null else safeOp(pair.second, pair.first, APath.Op.DIFFERENCE)
        } catch (e: Exception) {
            null
        }
        previewExtra = if (made == null || made.isEmpty) emptyList() else listOf(customShape(-1L, made, PaintStyle.Fill, 0xFFF09A38))
    }

    /** «إنشاء حد»: the outline becomes its own shape right behind the selection. */
    fun addCreatedOutline(v: List<Float>) {
        clearGridPreview()
        if (v.size < 3) return
        val body = selectionSilhouette() ?: return
        val pair = createdOutline(body, v)
        if (pair == null) {
            message = str(R.string.ed_247)
            return
        }
        addBehind(pair.second, 0xFFF09A38, "حد")
    }

    fun addCutShadow(distance: Float, angle: Float) {
        val body = selectionSilhouette() ?: return
        val rad = Math.toRadians(angle.toDouble())
        val m = Matrix()
        m.setTranslate((distance * cos(rad)).toFloat(), (distance * sin(rad)).toFloat())
        val moved = APath(body)
        moved.transform(m)
        // Cut: only what falls outside the art is kept.
        val cut = safeOp(moved, body, APath.Op.DIFFERENCE)
        if (cut == null || cut.isEmpty) {
            message = str(R.string.ed_248)
            return
        }
        addBehind(cut, 0xFF6B7280, "ظل مقطوع")
    }

    /** The selection becomes one shape with the lowest one's paint; [gap] seals narrow openings. */
    fun weldSelected(gap: Float) {
        var body = selectionSilhouette() ?: return
        if (gap > 0f) {
            val sealed = offsetPath(body, gap / 2f, false)?.let { offsetPath(it, -gap / 2f, false) }
            if (sealed == null) {
                message = str(R.string.ed_249)
                return
            }
            body = sealed
        }
        val ids = selectedIds.toSet()
        val low = shapes.firstOrNull { it.id in ids } ?: return
        val fill = low.appearance?.fills?.firstOrNull()
        val made = customShape(
            nextId++, body, PaintStyle.Fill, fill?.color ?: low.color,
            if (low.appearance != null) fill?.gradient else low.gradient,
        ).copy(layer = low.layer, name = low.name)
        remember()
        replaceSelection(listOf(made))
        message = str(R.string.ed_250)
    }

    /** A flat side behind the selection: the outline swept [depth] units towards [angle]. */
    fun addExtrude(depth: Float, angle: Float) {
        val body = selectionSilhouette() ?: return
        val rad = Math.toRadians(angle.toDouble())
        // Each union doubles the swept length, so 8 of them give 255 steps.
        var step = depth / 255f
        var swept = APath(body)
        repeat(8) {
            val m = Matrix()
            m.setTranslate((step * cos(rad)).toFloat(), (step * sin(rad)).toFloat())
            val moved = APath(swept)
            moved.transform(m)
            swept = safeOp(swept, moved, APath.Op.UNION) ?: run {
                message = str(R.string.ed_251)
                return
            }
            step *= 2f
        }
        val side = safeOp(swept, body, APath.Op.DIFFERENCE)
        if (side == null || side.isEmpty) {
            message = str(R.string.ed_252)
            return
        }
        addBehind(side, 0xFF4B5563, "بروز")
    }

    /** Cuts [count] empty bars, evenly spread, out of every selected shape. */
    fun cutStencil(width: Float, count: Int, angle: Float) {
        val picked = selectedShapes
        if (picked.isEmpty()) return
        val box = RectF(boundsOf(picked[0].path))
        for (s in picked.drop(1)) box.union(boundsOf(s.path))
        val rad = Math.toRadians(angle.toDouble())
        val across = (kotlin.math.abs(box.width() * sin(rad)) + kotlin.math.abs(box.height() * cos(rad))).toFloat()
        val long = box.width() + box.height()
        val bars = APath()
        for (i in 1..count) {
            val y = box.centerY() - across / 2f + across * i / (count + 1)
            bars.addRect(box.centerX() - long, y - width / 2f, box.centerX() + long, y + width / 2f, APath.Direction.CW)
        }
        val turn = Matrix()
        turn.setRotate(angle, box.centerX(), box.centerY())
        bars.transform(turn)
        val made = HashMap<Long, List<Shape>>()
        for (s in picked) {
            val parts = pathParts(s) { nextId++ }
            if (parts == null) {
                message = str(R.string.ed_244)
                return
            }
            val cut = ArrayList<Shape>()
            for (part in parts) {
                val out = safeOp(part.path, bars, APath.Op.DIFFERENCE)
                if (out == null) {
                    message = str(R.string.ed_253)
                    return
                }
                if (out.isEmpty) continue
                cut += customShape(part.id, out, PaintStyle.Fill, part.color, part.gradient).copy(
                    mix = part.mix, mask = part.mask, layer = part.layer, name = part.name, hidden = part.hidden,
                    locked = part.locked, groups = part.groups, shadows = part.shadows,
                )
            }
            val ref = if (cut.size > 1) GroupRef(newGroupId(), "ستنسل") else null
            made[s.id] = if (ref == null) cut else cut.map { it.copy(groups = it.groups + ref) }
        }
        remember()
        boxAngles = boxAngles - made.keys
        val ids = selectedIds.flatMap { id -> made[id]?.map { it.id } ?: listOf(id) }
        shapes = shapes.flatMap { made[it.id] ?: listOf(it) }
        selectedIds = ids
    }

    fun pathifySelected() {
        if (selectedIds.isEmpty()) return
        fun linkRef(r: GroupRef) = r.symbol != 0L || r.name == LP_GROUP || r.name == LP_INK
        // A symbol copy or a Live Paint group is one linked object: all of it is unlinked.
        val linked = selectedShapes.flatMap { s -> s.groups.filter { linkRef(it) } }.map { it.id }.toHashSet()
        val targets = shapes.filter { s -> s.id in selectedIds || s.groups.any { it.id in linked } }
        val targetIds = targets.map { it.id }.toHashSet()
        val masks = activeMasks()
        // A layer mask is applied only when everything it clips is being converted.
        val applied = masks.filter { (layerId, m) -> layerTreeShapes(layerId).all { it.id == m.id || it.id in targetIds } }
            .filter { (layerId, _) -> layerTreeShapes(layerId).any { it.id in targetIds } }
        val used = applied.values.map { it.id }.toHashSet()
        val kept = masks.values.map { it.id }.toHashSet() - used
        val trees = applied.keys.associateWith { layerTreeIds(it) }
        val made = HashMap<Long, List<Shape>>()
        var done = 0
        var plain = 0
        var left = 0
        for (s in targets) {
            if (s.id in used) continue
            if (s.id in kept) {
                left++
                continue
            }
            val clips = applied.filter { s.layer in trees.getValue(it.key) }.values.map { it.path }
            val unlink = s.groups.any { it.id in linked }
            var parts = pathParts(s) { nextId++ }
            if (parts == null) {
                if (clips.isNotEmpty()) {
                    message = str(R.string.ed_254)
                    return
                }
                left++
                if (unlink) parts = listOf(s) else continue
            } else if (isPlainPath(s) && clips.isEmpty() && !unlink) {
                plain++
                continue
            } else {
                done++
            }
            for (clip in clips) {
                parts = parts!!.mapNotNull { part ->
                    val out = safeOp(part.path, clip, APath.Op.INTERSECT)
                    if (out == null) {
                        message = str(R.string.ed_254)
                        return
                    }
                    if (out.isEmpty) {
                        null
                    } else {
                        customShape(part.id, out, PaintStyle.Fill, part.color, part.gradient).copy(
                            mix = part.mix, mask = part.mask, layer = part.layer, name = part.name, hidden = part.hidden,
                            locked = part.locked, groups = part.groups, shadows = part.shadows,
                        )
                    }
                }
            }
            val ref = if (parts!!.size > 1) GroupRef(newGroupId(), "محوّل إلى مسارات") else null
            made[s.id] = parts!!.map { part ->
                val groups = part.groups.map { r -> if (linkRef(r)) GroupRef(r.id, "محوّل") else r }
                part.copy(groups = if (ref == null) groups else groups + ref)
            }
        }
        val notes = (if (plain > 0) str(R.string.ed_256, plain) else "") + (if (left > 0) str(R.string.ed_255, left) else "")
        if (made.isEmpty() && used.isEmpty()) {
            message = str(R.string.ed_257) + notes
            return
        }
        remember()
        // A new outline starts with a level box.
        boxAngles = boxAngles - made.keys - used
        val picked = selectedIds.filter { it !in used }.flatMap { id -> made[id]?.map { it.id } ?: listOf(id) }
        // The mask shape goes; its layer then has nothing to clip with, and undo brings both back.
        shapes = shapes.flatMap { old -> if (old.id in used) emptyList() else made[old.id] ?: listOf(old) }
        selectedIds = picked
        message = str(R.string.ed_259, done) + notes + (if (used.isNotEmpty()) str(R.string.ed_258) else "")
    }

    fun outlineSelected() {
        val made = LinkedHashMap<Long, List<Shape>>()
        for (s in selectedShapes) outlinedParts(s)?.let { made[s.id] = it }
        if (made.isEmpty()) {
            message = str(R.string.ed_260)
            return
        }
        remember()
        // A new outline starts with a level box.
        boxAngles = boxAngles - made.keys
        shapes = shapes.flatMap { old -> made[old.id] ?: listOf(old) }
        val ids = made.values.flatten().map { it.id }
        selectedIds = selectedIds.filter { it !in made.keys } + ids
        message = if (ids.size == made.size) str(R.string.ed_263) else str(R.string.ed_262) + ids.size + str(R.string.ed_261)
    }

    /**
     * [s] with every border made a filled shape, as VectorCraft's Outline Stroke does: one shape
     * for a plain line or border; with several fills and borders, the fills stay one shape at the
     * back and each border becomes its own shape above it, all in one new group. Null when [s]
     * paints no border.
     */
    private fun outlinedParts(s: Shape): List<Shape>? {
        fun carry(x: Shape) = x.copy(
            mix = s.mix, mask = s.mask, layer = s.layer, name = s.name, hidden = s.hidden,
            locked = s.locked, groups = s.groups, shadows = s.shadows,
        )
        val ap = s.appearance
        if (ap == null || ap.borders.isEmpty()) {
            // A plain line is already a filled capsule: it becomes a free shape; with a border, the border does.
            val out = if (s.kind == ShapeKind.Line && s.style == PaintStyle.Fill) s.path else borderOutline(s.path, s.style)
            return out?.let { listOf(carry(customShape(s.id, it, PaintStyle.Fill, s.color, s.gradient))) }
        }
        val parts = ArrayList<Shape>()
        if (ap.fills.isNotEmpty()) {
            val f = ap.fills.first()
            val fill = if (ap.fills.size == 1 && f.pattern == null) {
                customShape(s.id, s.path, PaintStyle.Fill, f.color, f.gradient)
            } else {
                customShape(s.id, s.path, PaintStyle.Fill, f.color, f.gradient, Appearance(ap.fills, emptyList()))
            }
            parts += carry(fill)
        }
        for (bd in ap.borders) {
            val out = borderLayerOutline(s.path, bd) ?: continue
            val id = if (parts.isEmpty()) s.id else nextId++
            parts += carry(customShape(id, out, PaintStyle.Fill, bd.color, bd.gradient))
        }
        if (parts.isEmpty() || parts.size == 1 && ap.fills.isNotEmpty()) return null
        if (parts.size == 1) return parts
        val ref = GroupRef(newGroupId(), "حد محوّل")
        return parts.map { it.copy(groups = it.groups + ref) }
    }

    fun simplifySelected(tol: Float) {
        var before = 0
        var after = 0
        val n = replaceSelected { s ->
            val cs = pathToContours(s.path)
            if (cs.isEmpty()) {
                null
            } else {
                val out = simplifyContours(cs, tol)
                before += cs.sumOf { it.anchors.size }
                after += out.sumOf { it.anchors.size }
                customShape(s.id, contoursToPath(out, s.path.fillType), s.style, s.color, s.gradient, s.appearance)
            }
        }
        message = if (n == 0) str(R.string.ed_265) else str(R.string.ed_264, before, after)
    }

    /** [s] with the effect [key] applied to its outline; null when it cannot be done. */
    private fun reshaped(s: Shape, key: String, v: List<Float>): Shape? {
        val cs = pathToContours(s.path)
        if (cs.isEmpty()) return null
        val out = runEffect(key, v, cs) ?: return null
        return customShape(s.id, contoursToPath(out, s.path.fillType), s.style, s.color, s.gradient, s.appearance)
    }

    /** Shows the effect on the selected shapes without touching them; null clears it. */
    fun previewEffect(key: String, v: List<Float>?) {
        if (v == null) {
            clearPreview()
            return
        }
        val out = HashMap<Long, Shape>()
        try {
            for (s in selectedShapes) reshaped(s, key, v)?.let { out[s.id] = it }
        } catch (e: Exception) {
            out.clear()
        }
        preview = out
    }

    fun showPreview(made: List<Shape>) {
        preview = made.associateBy { it.id }
    }

    /** The selection, or its whole layer, carrying this blur; [sigma] 0 takes the blur off. */
    fun blurred(wholeLayer: Boolean, sigma: Float, angle: Float, stretch: Float, hard: Boolean): List<Shape> {
        val picked = selectedShapes
        val target = if (wholeLayer) {
            val layer = picked.firstOrNull()?.layer ?: return emptyList()
            shapes.filter { it.layer == layer && !it.hidden }
        } else {
            picked
        }
        val group = target.minOfOrNull { it.id } ?: return emptyList()
        val blur = if (sigma <= 0f) null else ShapeBlur(group, sigma, angle, stretch, hard)
        // In drawing order, so neighbours stay neighbours.
        val ids = target.map { it.id }.toHashSet()
        return shapes.filter { it.id in ids }.map { it.copy(blur = blur) }
    }

    /** [run] as the screen draws it: with its layer opacity. */
    fun asDrawn(run: List<Shape>): List<Shape> = run.map {
        val a = layerAlpha(it.layer)
        if (a < 1f) it.copy(fade = a) else it
    }

    fun applyBlur(made: List<Shape>) {
        clearPreview()
        val byId = made.associateBy { it.id }
        if (shapes.none { s -> byId[s.id]?.let { it.blur != s.blur } == true }) return
        remember()
        shapes = shapes.map { byId[it.id] ?: it }
    }

    fun applyScribble(p: Scribble) {
        clearPreview()
        val n = replaceSelected { scribbled(it, p) }
        message = if (n == 0) str(R.string.scribble_failed) else null
    }

    fun clearPreview() {
        if (preview.isNotEmpty()) preview = emptyMap()
    }

    /** Shows traced outlines as a shape while the picture dialog is open; null shows nothing. */
    fun previewTraced(cs: List<Contour>?) {
        previewExtra = if (cs.isNullOrEmpty()) {
            emptyList()
        } else {
            listOf(customShape(-1L, contoursToPath(cs, APath.FillType.EVEN_ODD), PaintStyle.Fill, SHAPE_COLOR))
        }
    }

    /** Adds traced outlines as one new shape (holes are cut out) and selects it. */
    fun addTraced(cs: List<Contour>) {
        if (cs.isEmpty()) return
        val path = contoursToPath(cs, APath.FillType.EVEN_ODD)
        val s = customShape(nextId++, path, PaintStyle.Fill, SHAPE_COLOR)
        remember()
        shapes = shapes + s
        selectedIds = listOf(s.id)
        message = str(R.string.ed_266, cs.sumOf { it.anchors.size })
    }

    /** Applies the effect to every selected shape as one undo step. */
    fun applyEffect(key: String, v: List<Float>, failed: String) {
        effectSpec(key) ?: return
        clearPreview()
        val n = replaceSelected { reshaped(it, key, v) }
        message = if (n == 0) failed else null
    }

    // ---- shadows and glows ----

    /** The effects of the first selected shape, to start the dialog from. */
    val selectedShadows: List<ShadowFx> get() = selectedShapes.firstOrNull()?.shadows ?: emptyList()

    /** Shows the effects on the selected shapes without touching them; null clears it. */
    fun previewShadows(list: List<ShadowFx>?) {
        if (list == null) {
            clearPreview()
            return
        }
        preview = selectedShapes.associate { it.id to it.copy(shadows = list) }
    }

    /** Sets the shadows and glows of every selected shape as one undo step; an empty list removes them. */
    fun applyShadows(list: List<ShadowFx>) {
        clearPreview()
        val ids = selectedIds.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id in ids) it.copy(shadows = list.take(SHADOWS_MAX)) else it }
        message = if (list.isEmpty()) str(R.string.ed_267) else null
    }

    // ---- mix modes ----

    /** Sets the mix mode of every selected shape as one undo step. */
    fun applyMix(mode: MixMode) {
        val ids = selectedIds.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { if (it.id in ids) it.copy(mix = mode) else it }
    }

    // ---- logo lockup ----

    /** Shows the lockup without touching the shapes; null clears it. */
    fun previewLockup(shifts: Map<Long, Offset>?) {
        if (shifts == null) {
            clearPreview()
            return
        }
        preview = selectedShapes.mapNotNull { s -> shifts[s.id]?.let { s.id to s.moved(it) } }.toMap()
    }

    /** Moves the shapes by [shifts] as one undo step. */
    fun applyLockup(shifts: Map<Long, Offset>) {
        clearPreview()
        if (shifts.isEmpty()) return
        remember()
        shapes = shapes.map { s -> shifts[s.id]?.let { s.moved(it) } ?: s }
    }

    // ---- blend ----

    /** The two selected shapes, the lower one first; null unless exactly two are selected. */
    private fun blendPair(): Pair<Shape, Shape>? {
        val sel = selectedShapes
        if (sel.size != 2) return null
        val sorted = sel.sortedBy { s -> shapes.indexOfFirst { it.id == s.id } }
        return sorted[0] to sorted[1]
    }

    val canBlend: Boolean get() = selectedIds.size == 2

    /** Shows the blend while its dialog is open; null (a field is not a number) shows nothing. */
    fun previewBlendSteps(v: List<Float>?) {
        if (v == null || v.size < 2) {
            clearBlendPreview()
            return
        }
        val pair = blendPair()
        var t = 0L
        var made: List<Shape>? = null
        try {
            if (pair != null) made = blendShapes(pair.first, pair.second, v[0].toInt(), v[1]) { t -= 1L; t }
        } catch (e: Exception) {
            made = null
        }
        previewBlend = made ?: emptyList()
    }

    fun clearBlendPreview() {
        if (previewBlend.isNotEmpty()) previewBlend = emptyList()
    }

    /** Adds the steps between the two selected shapes as one group, just above the lower shape. */
    fun blendSelected(v: List<Float>) {
        clearBlendPreview()
        val pair = blendPair()
        if (pair == null || v.size < 2) {
            message = str(R.string.ed_268)
            return
        }
        val steps = v[0].toInt()
        if (steps !in 1..BLEND_MAX) {
            message = str(R.string.ed_269, BLEND_MAX)
            return
        }
        val made = blendShapes(pair.first, pair.second, steps, v[1]) { nextId++ }
        if (made == null) {
            message = str(R.string.ed_270)
            return
        }
        val grouped = withNewGroup(made, "تمازج")
        remember()
        val at = shapes.indexOfFirst { it.id == pair.first.id } + 1
        shapes = shapes.take(at) + grouped + shapes.drop(at)
        selectedIds = grouped.map { it.id }
        multiSelect = false
        message = str(R.string.ed_271)
    }

    /** Closes the open path that holds the active point; the last point merges into the first if they coincide. */
    fun closeActivePath() {
        val s = single ?: return
        val ref = activeAnchor ?: return
        val cs = s.nodes.toMutableList()
        val c = cs[ref.c]
        if (c.closed) {
            message = str(R.string.ed_272)
            return
        }
        if (c.anchors.size < 3) {
            message = str(R.string.ed_040)
            return
        }
        val first = c.anchors.first()
        val last = c.anchors.last()
        val anchors = if ((first.p - last.p).getDistance() < 0.01f) {
            listOf(first.copy(hIn = last.hIn)) + c.anchors.subList(1, c.anchors.size - 1)
        } else {
            c.anchors
        }
        if (anchors.size < 3) {
            message = str(R.string.ed_040)
            return
        }
        remember()
        cs[ref.c] = Contour(anchors, true)
        applyContours(s, cs)
        pointSel = null
        message = str(R.string.ed_273)
    }

    /** Cuts the selected point open: the shape becomes a line as thick as a pen line. */
    fun cutAtPoint() {
        val s = single ?: return
        val ref = activeAnchor ?: return
        if (s.nodes.size != 1) {
            message = str(R.string.ed_274)
            return
        }
        val open = cutAt(s.nodes[0], ref.i)
        if (open == null) {
            message = str(R.string.ed_275)
            return
        }
        val outline = strokeOutline(contoursToPath(listOf(open), s.sharpPath.fillType))
        remember()
        val ns = customShape(s.id, outline, PaintStyle.Fill, s.color, s.gradient).keepFrom(s)
        shapes = shapes.map { if (it.id == s.id) ns else it }
        pointSel = null
        message = str(R.string.ed_276)
    }

    /** Eraser: keep what the stroke covers instead of removing it. */
    fun toggleEraserInvert() {
        brush.invert = !brush.invert
        message = if (brush.invert) str(R.string.ed_278) else str(R.string.ed_277)
    }

    /** Scissors: a tap on an outline cuts the shape there (vectorcraft path.split). */
    fun scissorsTap(p: Offset, tolPx: Float) {
        val tol = tolPx / scale
        var target: Shape? = null
        var bestD = Float.MAX_VALUE
        for (s in pickable()) {
            if (s.nodes.size != 1) continue
            val d = scissorsDistance(s.nodes[0], p)
            if (d <= tol && d < bestD) {
                target = s
                bestD = d
            }
        }
        val s = target
        if (s == null) {
            message = str(R.string.ed_279)
            return
        }
        val pieces = scissorsSplit(s.nodes[0], p, tol * 0.5f)
        if (pieces == null) {
            message = str(R.string.ed_280)
            return
        }
        val fill = s.sharpPath.fillType
        remember()
        val made = pieces.mapIndexed { i, c ->
            val outline = strokeOutline(contoursToPath(listOf(c), fill))
            val id = if (i == 0) s.id else nextId++
            customShape(id, outline, PaintStyle.Fill, s.color, s.gradient).keepFrom(s)
        }
        shapes = shapes.flatMap { if (it.id == s.id) made else listOf(it) }
        selectedIds = made.map { it.id }
        pointSel = null
        message = if (made.size == 1) str(R.string.ed_276) else str(R.string.ed_281)
    }

    // ---- transform each ----

    private fun eachTargets(): List<Shape> = selectedShapes.filter { it.touchable }

    /** Shows the result on the selected shapes (or the copies it would make) without touching them. */
    fun previewTransformEach(v: List<Float>?) {
        clearEachPreview()
        if (v == null || v.size < 7) return
        val ts = eachTargets()
        val ms = transformEachMatrices(ts.map { boundsOf(it.path) }, v) ?: return
        if (v[6] != 0f) {
            previewExtra = ts.mapIndexed { i, s -> transformInPlace(s.copy(id = -1L - i), ms[i], false) }
        } else {
            preview = ts.indices.associate { ts[it].id to transformInPlace(ts[it], ms[it], false) }
        }
    }

    fun clearEachPreview() {
        clearPreview()
        clearGridPreview()
    }

    /** Scales, turns and moves every selected shape about its own center; with copy it adds copies. */
    fun applyTransformEach(v: List<Float>) {
        clearEachPreview()
        val ts = eachTargets()
        if (ts.isEmpty() || v.size < 7) return
        val ms = transformEachMatrices(ts.map { boundsOf(it.path) }, v)
        if (ms == null) {
            message = str(R.string.ed_282)
            return
        }
        val copy = v[6] != 0f
        if (!copy && v[0] == 100f && v[1] == 100f && v[2] == 0f && v[3] == 0f && v[4] == 0f) return
        remember()
        if (copy) {
            val made = ts.mapIndexed { i, s -> transformInPlace(s.copy(id = nextId++), ms[i], false) }
            shapes = shapes + made
            selectedIds = made.map { it.id }
        } else {
            val byId = ts.indices.associate { ts[it].id to ms[it] }
            shapes = shapes.map { s -> byId[s.id]?.let { transformInPlace(s, it, false) } ?: s }
        }
    }

    /** Two chosen neighbouring points become one point between them. */
    fun joinChosenPoints() {
        val s = single ?: return
        val chosen = chosenPoints.toList()
        val ok = chosen.size == 2 && chosen[0].c == chosen[1].c
        val joined = if (ok) joinAdjacent(s.nodes[chosen[0].c], chosen[0].i, chosen[1].i) else null
        if (joined == null) {
            message = str(R.string.ed_283)
            return
        }
        remember()
        applyContours(s, s.nodes.toMutableList().also { it[chosen[0].c] = joined })
        pointSet = emptySet()
    }

    // ---- gradient tool ----

    /** The drag in progress, in world units: where the gradient starts and where it points. */
    var gradLine by mutableStateOf<Pair<Offset, Offset>?>(null)
        private set

    /** The kind the tool gives: false = linear, true = radial. */
    var gradRadial by mutableStateOf(false)
        private set

    private fun toolGradient(s: Shape, radial: Boolean, angle: Float?): Gradient {
        val old = s.gradient
        if (old != null) return old.copy(radial = radial, angle = angle ?: old.angle)
        val r = ((s.color shr 16) and 0xFFL).toDouble()
        val g = ((s.color shr 8) and 0xFFL).toDouble()
        val b = (s.color and 0xFFL).toDouble()
        val light = 0.299 * r + 0.587 * g + 0.114 * b > 170.0
        val alpha = (s.color shr 24) and 0xFFL
        val second = (if (light) 0x000000L else 0xFFFFFFL) or (alpha shl 24)
        return Gradient(radial, second, angle ?: 0f)
    }

    fun gradientTap(p: Offset, tolPx: Float) {
        val hit = hitTest(p, tolPx) ?: return
        selectedIds = listOf(hit.id)
        message = null
    }

    fun gradientMove(from: Offset, to: Offset) {
        gradLine = from to to
    }

    fun gradientCancel() {
        gradLine = null
    }

    /** The drag sets the direction of the selected shapes' gradient; a shape without one gets its color to white or black. */
    fun gradientEnd() {
        val line = gradLine
        gradLine = null
        endGesture()
        val targets = selectedShapes
        if (targets.isEmpty()) {
            message = str(R.string.ed_284)
            return
        }
        if (line == null) return
        val d = line.second - line.first
        if (d.getDistance() < 2f / scale) return
        val angle = Math.toDegrees(kotlin.math.atan2(d.y.toDouble(), d.x.toDouble())).toFloat()
        val ids = targets.map { it.id }.toSet()
        remember()
        shapes = shapes.map { s ->
            if (s.id !in ids) s else s.copy(gradient = toolGradient(s, gradRadial, angle), appearance = null)
        }
    }

    /** Linear or radial: kept for the next drag, and applied now to the selected shapes. */
    fun setGradientRadial(radial: Boolean) {
        gradRadial = radial
        val ids = selectedIds.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { s ->
            if (s.id !in ids) s else s.copy(gradient = toolGradient(s, radial, null), appearance = null)
        }
    }

    fun removeGradient() {
        val ids = selectedShapes.filter { it.gradient != null }.map { it.id }.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.map { s -> if (s.id in ids) s.copy(gradient = null) else s }
    }

    // ---- knife ----

    /** False cuts along a straight line, true along the finger's own path. */
    var knifeFree by mutableStateOf(false)
        private set

    fun toggleKnifeFree(free: Boolean) {
        knifeFree = free
        knifeStroke = emptyList()
    }

    /** The start snaps to shapes; a straight cut's end also snaps to 15-degree angles and guides. */
    fun knifeMove(from: Offset, to: Offset, snapPx: Float) {
        val start = knifeStroke.firstOrNull() ?: snapped(from, snapPx)
        knifeStroke = if (knifeFree) {
            snapMark = null
            guides = emptyList()
            (if (knifeStroke.isEmpty()) listOf(start) else knifeStroke) + to
        } else {
            listOf(start, snapped(to, snapPx, visibleShapes, start))
        }
    }

    fun knifeCancel() {
        knifeStroke = emptyList()
        endGesture()
    }

    /** A tap with the knife picks the shape to cut. */
    fun knifeTap(p: Offset, tolPx: Float) {
        val hit = hitTest(p, tolPx) ?: return
        selectedIds = listOf(hit.id)
        message = null
    }

    /** Cuts the selected shapes only where the knife passed right through them; pieces keep the look. */
    fun knifeEnd(snapPx: Float) {
        var stroke = knifeStroke
        if (knifeFree && stroke.size >= 2) stroke = stroke.dropLast(1) + snapped(stroke.last(), snapPx)
        knifeStroke = emptyList()
        endGesture()
        val targets = selectedShapes
        if (targets.isEmpty()) {
            message = str(R.string.ed_285)
            return
        }
        val made = HashMap<Long, List<Shape>>()
        var next = nextId
        for (t in targets) {
            val parts = cutAlongStroke(t.path, stroke) ?: continue
            made[t.id] = parts.map {
                customShape(next++, it, t.style, t.color, t.gradient, t.appearance).copy(layer = t.layer, groups = t.groups)
            }
        }
        if (made.isEmpty()) {
            message = str(R.string.ed_286)
            return
        }
        remember()
        nextId = next
        val ids = ArrayList<Long>()
        shapes = shapes.flatMap { s ->
            val parts = made[s.id]
            if (parts == null) {
                listOf(s)
            } else {
                ids.addAll(parts.map { it.id })
                parts
            }
        }
        selectedIds = ids
        message = str(R.string.ed_287)
    }

    /** One selected line cuts the other selected shapes in two along its direction. */
    fun cutByLine() {
        val sel = selectedShapes
        val cutter = sel.singleOrNull { it.kind == ShapeKind.Line }
        val targets = sel.filter { it.kind != ShapeKind.Line }
        if (cutter == null || targets.isEmpty()) {
            message = str(R.string.ed_288)
            return
        }
        val made = HashMap<Long, List<Shape>>()
        val newIds = ArrayList<Long>()
        var next = nextId
        for (t in targets) {
            val pieces = cutAlongLine(t.path, cutter.a, cutter.b) ?: continue
            made[t.id] = pieces.map { customShape(next++, it, t.style, t.color, t.gradient, t.appearance) }
        }
        if (made.isEmpty()) {
            message = str(R.string.ed_289)
            return
        }
        remember()
        nextId = next
        val out = ArrayList<Shape>()
        for (s in shapes) {
            when {
                s.id == cutter.id -> {}
                made.containsKey(s.id) -> {
                    made[s.id]?.let {
                        out.addAll(it)
                        newIds.addAll(it.map { p -> p.id })
                    }
                }
                else -> out.add(s)
            }
        }
        shapes = out
        selectedIds = newIds
        multiSelect = false
        message = str(R.string.ed_287)
    }

    private fun addGenerated(path: APath) {
        remember()
        val s = withNewLook(customShape(nextId++, path, PaintStyle.Fill, SHAPE_COLOR))
        shapes = shapes + s
        selectedIds = listOf(s.id)
        multiSelect = false
        tool = Tool.Select
    }

    /** «إطار فقط» (the default): a new shape is a border with no fill; it can be filled later. */
    private fun withNewLook(made: Shape): Shape =
        if (UiPrefs.newOutline && made.kind != ShapeKind.Line) {
            made.copy(
                style = PaintStyle.Center,
                appearance = Appearance(emptyList(), listOf(BorderLayer(made.color, UiPrefs.newBorderWidth, PaintStyle.Center))),
            )
        } else {
            made
        }

    fun addPolygon(n: Int, r: Float, cx: Float, cy: Float) {
        if (n < 3 || n > 60 || r < 1f) {
            message = str(R.string.ed_290)
            return
        }
        addGenerated(regularPolygon(n, r, cx, cy, null))
    }

    fun addStar(n: Int, r: Float, innerPercent: Float, cx: Float, cy: Float) {
        if (n < 3 || n > 60 || r < 1f || innerPercent < 5f || innerPercent > 95f) {
            message = str(R.string.ed_291)
            return
        }
        addGenerated(regularPolygon(n, r, cx, cy, innerPercent / 100f))
    }

    /** Rectangle with optional rounding; the radius is capped at what each corner allows. */
    fun addRectangle(w: Float, h: Float, radius: Float, cx: Float, cy: Float) {
        if (w < 1f || h < 1f || radius < 0f) {
            message = str(R.string.ed_292)
            return
        }
        val base = customShape(nextId, rectanglePath(w, h, cx, cy), PaintStyle.Fill, SHAPE_COLOR)
        val rounded = if (radius > 0f) {
            base.copy(corners = base.cornerList.mapIndexed { i, c -> i to minOf(radius, c.maxRadius) }.toMap())
        } else {
            base
        }
        addShape(withNewLook(rounded))
    }

    fun addEllipse(rx: Float, ry: Float, cx: Float, cy: Float) {
        if (rx < 1f || ry < 1f) {
            message = str(R.string.ed_293)
            return
        }
        addGenerated(ellipsePath(rx, ry, cx, cy))
    }

    fun addGear(n: Int, r: Float, depthPercent: Float, holePercent: Float, cx: Float, cy: Float) {
        if (n < 3 || n > 60 || r < 1f || depthPercent < 5f || depthPercent > 60f ||
            holePercent < 0f || holePercent > 100f - depthPercent - 5f
        ) {
            message = str(R.string.ed_294)
            return
        }
        addGenerated(gearPath(n, r, depthPercent, holePercent, cx, cy))
    }

    fun addCrescent(r: Float, cutPercent: Float, shiftPercent: Float, cx: Float, cy: Float) {
        if (r < 1f || cutPercent < 10f || cutPercent > 200f || shiftPercent < 0f || shiftPercent > 200f) {
            message = str(R.string.ed_295)
            return
        }
        val path = crescentPath(r, cutPercent, shiftPercent, cx, cy)
        if (path == null) {
            message = str(R.string.ed_296)
            return
        }
        addGenerated(path)
    }

    fun addSquircle(rx: Float, ry: Float, n: Float, cx: Float, cy: Float) {
        if (rx < 1f || ry < 1f || n < 1f || n > 20f) {
            message = str(R.string.ed_297)
            return
        }
        addGenerated(squirclePath(rx, ry, n, cx, cy))
    }

    fun addFlower(n: Int, r: Float, depthPercent: Float, cx: Float, cy: Float) {
        if (n < 2 || n > 40 || r < 1f || depthPercent < 1f || depthPercent > 95f) {
            message = str(R.string.ed_298)
            return
        }
        addGenerated(flowerPath(n, r, depthPercent, cx, cy))
    }

    fun addArrow(length: Float, headWidth: Float, shaft: Float, headPercent: Float, cx: Float, cy: Float) {
        if (length < 2f || shaft < 1f || headWidth < shaft || headPercent < 5f || headPercent > 95f) {
            message = str(R.string.ed_299)
            return
        }
        addGenerated(arrowPath(length, headWidth, shaft, headPercent, cx, cy))
    }

    fun addPlus(size: Float, arm: Float, cx: Float, cy: Float) {
        if (size < 2f || arm < 0.5f || arm >= size) {
            message = str(R.string.ed_300)
            return
        }
        addGenerated(plusPath(size, arm, cx, cy))
    }

    fun addSector(r: Float, innerPercent: Float, start: Float, sweep: Float, cx: Float, cy: Float) {
        if (r < 1f || innerPercent < 0f || innerPercent > 95f || sweep < 1f || sweep > 359f) {
            message = str(R.string.ed_301)
            return
        }
        addGenerated(sectorPath(r, innerPercent, start, sweep, cx, cy))
    }

    /** Spiral as a filled outline [width] thick (moved from vectorcraft `spiral_configured`). */
    fun addSpiral(
        r: Float, turns: Float, divergence: Float, innerPercent: Float,
        width: Float, direction: Float, cx: Float, cy: Float,
    ) {
        if (r < 1f || turns < 0.25f || turns > 50f || divergence < 0.05f || divergence > 20f ||
            innerPercent < 0f || innerPercent > 99f || width < 1f
        ) {
            message = str(R.string.ed_302)
            return
        }
        val line = spiralPath(cx, cy, r, turns, divergence, innerPercent, direction >= 0f)
        val outline = strokeOutline(line, width)
        if (outline.isEmpty) return
        addGenerated(outline)
        val s = shapes.lastOrNull() ?: return
        spiralEdit = SpiralEdit(s.id, r, turns, divergence, innerPercent, width, direction >= 0f, cx, cy, 0f, s)
        message = str(R.string.ed_303)
    }

    /** Logo grid: touching circles, each smaller by the ratio, with guide lines, in its own locked layer (hide it before export). */
    /** The circle or line «أرقام الشكل» edits: the single selection; null means a new one from the tool. */
    val exactTarget: Shape?
        get() = single?.takeIf { it.touchable && (it.kind == ShapeKind.Circle || it.kind == ShapeKind.Line) }

    /** What «أرقام الشكل» works on now, or null when it is off. */
    val exactKind: ShapeKind?
        get() = exactTarget?.kind ?: when (tool) {
            Tool.Circle -> ShapeKind.Circle
            Tool.Line -> ShapeKind.Line
            else -> null
        }

    /** Circle: center X, Y and radius. Line: start X, Y, length and angle in degrees. */
    fun exactInitial(): List<Float> {
        val t = exactTarget
        val base = t ?: exactNew() ?: return emptyList()
        val d = base.b - base.a
        return if (base.kind == ShapeKind.Circle) {
            listOf(base.a.x, base.a.y, d.getDistance())
        } else {
            listOf(base.a.x, base.a.y, d.getDistance(), Math.toDegrees(kotlin.math.atan2(d.y, d.x).toDouble()).toFloat())
        }
    }

    /** A new circle or line for the current tool, in the middle of the active board. */
    private fun exactNew(): Shape? {
        val kind = exactKind ?: return null
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val c = Offset(board.centerX(), board.centerY())
        val r = min(board.width(), board.height()) * 0.15f
        return if (kind == ShapeKind.Circle) {
            Shape(0L, kind, c, c + Offset(r, 0f))
        } else {
            Shape(0L, kind, c - Offset(r, 0f), c + Offset(r, 0f))
        }
    }

    private fun exactShape(base: Shape, v: List<Float>): Shape? {
        val start = Offset(v.getOrNull(0) ?: return null, v.getOrNull(1) ?: return null)
        val len = v.getOrNull(2) ?: return null
        if (len < 0.5f || len > 100_000f) return null
        if (base.kind == ShapeKind.Circle) {
            val d = base.b - base.a
            val n = d.getDistance()
            val dir = if (n > 0f) d / n else Offset(1f, 0f)
            return base.copy(a = start, b = start + dir * len)
        }
        val rad = Math.toRadians((v.getOrNull(3) ?: return null).toDouble())
        return base.copy(a = start, b = start + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * len)
    }

    fun previewExact(v: List<Float>?) {
        val t = exactTarget
        val made = v?.let { values -> (t ?: exactNew())?.let { exactShape(it, values) } }
        if (t != null) {
            if (made == null) clearPreview() else preview = mapOf(t.id to made)
        } else {
            previewExtra = listOfNotNull(made)
        }
    }

    /** Sets the selected circle or line from numbers, or draws a new one with the tool. */
    fun applyExact(v: List<Float>) {
        clearPreview()
        if (previewExtra.isNotEmpty()) previewExtra = emptyList()
        val t = exactTarget
        val made = (t ?: exactNew())?.let { exactShape(it, v) }
        if (made == null) {
            message = str(R.string.ed_304)
            return
        }
        if (t != null) {
            remember()
            shapes = shapes.map { if (it.id == t.id) made else it }
        } else {
            addShape(made.copy(id = nextId))
        }
    }

    fun cancelExact() {
        clearPreview()
        if (previewExtra.isNotEmpty()) previewExtra = emptyList()
    }

    fun logoGrid(v: List<Float>) {
        val n = v[0].toInt()
        val r0 = v[1]
        val ratio = v[2]
        if (n < 2 || n > 12 || ratio < 1.1f || ratio > 3f || r0 < 5f) {
            message = str(R.string.ed_305)
            return
        }
        val board = boards.getOrNull(activeBoard)?.rect ?: boards[0].rect
        val paths = logoGridPaths(n, r0, ratio, v[3], board)
        val back = currentLayer
        remember()
        addLayer()
        val gid = currentLayer
        renameLayer(gid, "شبكة الشعار")
        layers = layers.map { if (it.id == gid) it.copy(locked = true) else it }
        val made = paths.map { customShape(nextId++, it, PaintStyle.Fill, LOGO_GRID_COLOR).copy(locked = true) }
        shapes = shapes + made
        chooseLayer(back)
        message = str(R.string.ed_306)
    }

    private fun addShape(s: Shape) {
        remember()
        nextId++
        shapes = shapes + s
        selectedIds = listOf(s.id)
        multiSelect = false
        tool = Tool.Select
    }

    fun bringToFront() {
        val ids = selectedIds.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.filter { it.id !in ids } + shapes.filter { it.id in ids }
    }

    fun sendToBack() {
        val ids = selectedIds.toSet()
        if (ids.isEmpty()) return
        remember()
        shapes = shapes.filter { it.id in ids } + shapes.filter { it.id !in ids }
    }

    fun combine(type: BoolOp) {
        val source = selectedShapes
        if (source.size < 2) return
        if (type == BoolOp.Split && source.size > 4) {
            message = str(R.string.ed_307)
            return
        }
        // Minus Back: the front-most selected shape minus the ones behind it.
        val ordered = if (type == BoolOp.MinusBack) {
            source.sortedByDescending { s -> shapes.indexOfFirst { it.id == s.id } }
        } else {
            source
        }
        val effective = if (type == BoolOp.MinusBack) BoolOp.Difference else type
        val nudgedBefore = nudgeCount
        val results = combinePaths(ordered.map { it.path }, effective)
        if (results == null) {
            message = str(R.string.ed_239)
            return
        }
        if (results.isEmpty()) {
            message = str(R.string.ed_240)
            return
        }
        remember()
        val base = ordered.first()
        val style = if (base.kind == ShapeKind.Line) PaintStyle.Fill else base.style
        val created = results.mapIndexed { i, path ->
            val color = if (type == BoolOp.Split) PieceColors[i % PieceColors.size] else base.color
            customShape(
                nextId++, path, style, color,
                if (type == BoolOp.Split) null else base.gradient,
                if (type == BoolOp.Split) null else base.appearance,
            ).copy(
                layer = base.layer,
                // The result keeps the glow and blend of the shape its paint comes from; pieces of a split stay plain.
                shadows = if (type == BoolOp.Split) emptyList() else base.shadows,
                mix = if (type == BoolOp.Split) MixMode.Normal else base.mix,
            )
        }
        val at = shapes.indexOfFirst { it.id in selectedIds }
        val rest = shapes.filter { it.id !in selectedIds }
        boxAngles = boxAngles - selectedIds.toSet()
        shapes = rest.take(at) + created + rest.drop(at)
        selectedIds = if (type == BoolOp.Split) emptyList() else created.map { it.id }
        multiSelect = false
        val nudged = nudgeCount != nudgedBefore
        if (type == BoolOp.Split) {
            message = if (nudged) str(R.string.ed_309) else str(R.string.ed_308)
        } else if (nudged) {
            message = str(R.string.ed_310)
        }
    }

    /** The selected shapes in drawing order, back first, or null (with a message) when they cannot be used. */
    private fun fillsBackToFront(): List<Shape>? {
        val source = selectedShapes
        if (source.size < 2) return null
        if (source.any { !it.isFilled() }) {
            message = str(R.string.ed_311)
            return null
        }
        return source.sortedBy { s -> shapes.indexOfFirst { it.id == s.id } }
    }

    /** The selection's shapes are replaced by [made], which take the place of the first of them. */
    private fun replaceSelection(made: List<Shape>) {
        val at = shapes.indexOfFirst { it.id in selectedIds }
        val rest = shapes.filter { it.id !in selectedIds }
        boxAngles = boxAngles - selectedIds.toSet() - made.map { it.id }.toSet()
        shapes = rest.take(at) + made + rest.drop(at)
        selectedIds = made.map { it.id }
        multiSelect = false
    }

    /** Each shape loses what the shapes in front of it hide and keeps its own paint. */
    fun trimHidden() {
        val ordered = fillsBackToFront() ?: return
        val result = trimShapes(ordered)
        if (result == null) {
            message = str(R.string.ed_239)
            return
        }
        if (!result.changed) {
            message = str(R.string.ed_312)
            return
        }
        remember()
        replaceSelection(result.shapes)
        message = str(R.string.ed_313)
    }

    /** Trims, then joins the touching pieces that have the same paint into one shape. */
    fun mergeSameColor() {
        val ordered = fillsBackToFront() ?: return
        val made = mergeShapes(ordered) { nextId++ }
        if (made == null) {
            message = str(R.string.ed_239)
            return
        }
        remember()
        replaceSelection(made)
        message = str(R.string.ed_314)
    }

    // ---- drawing ----

    /** Priority: shape points and edges, then 15-degree line angles, then alignment guides. */
    private fun snapped(
        p: Offset,
        snapPx: Float,
        others: List<Shape> = visibleShapes,
        lineFrom: Offset? = null,
    ): Offset {
        val tol = snapPx / scale
        val snap = snapPoint(p, others, tol, lineFrom, smartSnapOn)
        snapMark = snap?.point
        snapKindMark = snap?.let { it.point to it.kind }
        if (snap != null) {
            guides = emptyList()
            return snap.point
        }
        if (golden.circles) {
            val on = goldenCirclePoint(p, tol)
            if (on != null) {
                guides = emptyList()
                snapMark = on
                return on
            }
        }
        if (lineFrom != null) {
            val ang = angleSnap(lineFrom, p)
            if (ang != null) {
                guides = emptyList()
                return ang
            }
        }
        val al = withGrid(
            if (guidesOn) alignPoint(p, others, tol) else null,
            floatArrayOf(p.x),
            floatArrayOf(p.y),
            tol,
        )
        guides = al?.guides ?: emptyList()
        return if (al != null) p + al.shift else p
    }

    fun beginDraw(t: Tool, p: Offset, snapPx: Float) {
        val kind = when (t) {
            Tool.Circle -> ShapeKind.Circle
            Tool.Square -> ShapeKind.Square
            Tool.Line -> ShapeKind.Line
            Tool.Select, Tool.Corner, Tool.Point, Tool.Pen, Tool.Board, Tool.Builder, Tool.Squares, Tool.Pencil, Tool.Knife, Tool.Measure, Tool.Gradient, Tool.LivePaint, Tool.Slice -> return
        }
        selectedIds = emptyList()
        multiSelect = false
        val start = snapped(p, snapPx)
        draft = Shape(0L, kind, start, start)
    }

    fun updateDraw(p: Offset, snapPx: Float) {
        val d = draft ?: return
        draft = d.withEnd(snapped(p, snapPx, visibleShapes, if (d.kind == ShapeKind.Line) d.a else null))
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
            val made = d.copy(id = nextId++)
            // «إطار فقط»: a new circle or square is a border with no fill, in the new-shape color.
            val s = withNewLook(made)
            shapes = shapes + s
            selectedIds = listOf(s.id)
            if (s.kind == ShapeKind.Line) closeLoop(s)
        }
        tool = Tool.Select
    }

    private fun closeLoop(last: Shape) {
        val lines = shapes.filter { it.kind == ShapeKind.Line && it.touchable }
        val (used, corners) = findLoop(lines, last) ?: return
        val outline = polygon(corners)
        if (isSliver(outline)) return
        val ids = used.map { it.id } + last.id
        val closed = customShape(nextId++, outline, PaintStyle.Fill, SHAPE_COLOR)
        shapes = shapes.filter { it.id !in ids } + closed
        selectedIds = listOf(closed.id)
        message = str(R.string.ed_315)
    }
}
