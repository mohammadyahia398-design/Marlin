package com.marlin.app

import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.magnifier
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

private enum class Gesture { Pan, Move, Resize, Draw, Corner, CornerHandle, PAnchor, PHandle, PSegment, Pen, FreeXform, Spin, Marquee }

private val BaseColor = Palette.orange
private val SnapColor = Palette.pink
private val SelectColor = Palette.blue
private val KeyColor = Palette.red
private val BoardBorder = Palette.gray400
private val GuideColor = Palette.pink

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CanvasArea(editor: Editor, reference: Reference, modifier: Modifier = Modifier) {
    // Room the floating tool columns take on the left; «fit» keeps the board beside them.
    val inset = with(LocalDensity.current) { Dimens.canvasInset.toPx() }
    // Bigger handles on a wide screen (tablet): drawn larger and easier to grab.
    val touch = if (LocalConfiguration.current.screenWidthDp >= 600) 1.4f else 1f
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    Canvas(
        modifier = modifier
            .magnifier(
                sourceCenter = { if (UiPrefs.loupeOn) editor.loupeAt ?: Offset.Unspecified else Offset.Unspecified },
                magnifierCenter = {
                    val at = editor.loupeAt
                    if (at == null) {
                        Offset.Unspecified
                    } else {
                        // Above the finger; below it when there is no room above.
                        val lift = Dimens.loupeLift.toPx()
                        Offset(at.x, if (at.y - lift < Dimens.loupeSize.toPx() / 2f) at.y + lift else at.y - lift)
                    }
                },
                zoom = Dimens.loupeZoom,
                size = DpSize(Dimens.loupeSize, Dimens.loupeSize),
                cornerRadius = Dimens.loupeSize / 2,
            )
            .clipToBounds()
            .background(Palette.canvasBack)
            .onGloballyPositioned { editor.canvasOrigin = it.positionInRoot(); editor.canvasSize = it.size.toSize() }
            .onSizeChanged { editor.leftInset = inset; editor.onViewSize(Size(it.width.toFloat(), it.height.toFloat())) }
            .pointerInput(Unit) {
                // Watches every touch without consuming it: the bars fade while a finger moves. A quick tap
                // with two fingers is undo, three redo, four full screen; three fingers swiping down open
                // copy and paste, and scrubbing sideways clears the layer.
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val slop = Dimens.dragSlop.toPx()
                    val starts = HashMap<PointerId, Offset>()
                    starts[first.id] = first.position
                    var lastDown = first.uptimeMillis
                    var lastUp = first.uptimeMillis
                    var most = 1
                    var moved = false
                    val three = ThreeFingerTrack(Dimens.scrubLeg.toPx(), Dimens.swipeDown.toPx())
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            for (c in event.changes) {
                                if (c.pressed && c.id !in starts) {
                                    starts[c.id] = c.position
                                    lastDown = c.uptimeMillis
                                }
                                val from = starts[c.id]
                                if (from != null && (c.position - from).getDistance() > slop) moved = true
                            }
                            val down = event.changes.filter { it.pressed }
                            most = maxOf(most, down.size)
                            // From the third finger on, the view stays where it is.
                            if (most >= 3) editor.holdView = true
                            if (down.size == 3 && most == 3) {
                                var sum = Offset.Zero
                                for (c in down) sum += c.position - (starts[c.id] ?: c.position)
                                three.add(sum.x / 3f, sum.y / 3f)
                            }
                            lastUp = event.changes.first().uptimeMillis
                            if (moved) editor.dragging = true
                        } while (event.changes.any { it.pressed })
                    } finally {
                        // Also on cancel, so the bars never stay dimmed.
                        editor.dragging = false
                        editor.holdView = false
                    }
                    val quick = !moved && lastUp - first.uptimeMillis <= Dimens.tapMs && lastDown - first.uptimeMillis <= Dimens.landMs
                    val fingers = most
                    val free = editor.perspCorners == null && editor.warpNodes == null
                    // Copy, paste and clear act on shapes, so they wait until the builder is closed.
                    val move = if (free && editor.build == null && fingers == 3 && lastDown - first.uptimeMillis <= Dimens.landMs) three.result else ThreeFingerMove.None
                    if (move != ThreeFingerMove.None || (quick && free && fingers in 2..4)) {
                        // One frame later, so the canvas gesture below has finished with this touch.
                        scope.launch {
                            withFrameNanos { }
                            when {
                                move == ThreeFingerMove.SwipeDown -> editor.clipMenu = true
                                move == ThreeFingerMove.Scrub -> editor.clearCurrentLayer()
                                fingers == 2 -> editor.undo()
                                fingers == 3 -> editor.redo()
                                else -> UiPrefs.toggleFull(context)
                            }
                        }
                    }
                }
            }
            .pointerInput(touch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startWorld = editor.toWorld(down.position)
                    val handleRadius = Dimens.hitHandle.toPx() * touch
                    val hitTolerance = Dimens.hitTolerance.toPx()
                    val snapRadius = Dimens.hitSnap.toPx()
                    val dragSlop = Dimens.dragSlop.toPx()
                    // First, so no handle takes the touch: the eyedropper reads any pixel of the canvas.
                    if (editor.eyedropperOn) {
                        eyedropperGesture(editor, down, dragSlop, hitTolerance)
                        return@awaitEachGesture
                    }
                    if (editor.perspCorners != null) {
                        perspectiveGesture(editor, down, handleRadius)
                        return@awaitEachGesture
                    }
                    if (editor.warpNodes != null) {
                        warpGesture(editor, down, handleRadius)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Pen) {
                        val ci = editor.curveEditHit(startWorld, handleRadius)
                        if (ci >= 0) {
                            editor.curveEditBegin(ci)
                            holdGesture(editor) { editor.curveEditDrag(it) }
                            editor.curveEditEnd()
                            return@awaitEachGesture
                        }
                    }
                    if (editor.tool == Tool.Select && editor.spiralHit(startWorld, handleRadius)) {
                        editor.spiralBegin()
                        holdGesture(editor) { editor.spiralDrag(it) }
                        editor.spiralEnd()
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Select && editor.pick.mode != PickMode.Off) {
                        pickGesture(editor, down, dragSlop, hitTolerance)
                        return@awaitEachGesture
                    }
                    if (editor.rulersOn) {
                        val ruler = RULER_DP.dp.toPx()
                        if (down.position.x < ruler || down.position.y < ruler) {
                            rulerGesture(editor, down, ruler)
                            return@awaitEachGesture
                        }
                        if (editor.tool == Tool.Select) {
                            val g = editor.guideAt(startWorld, Dimens.hitGuide.toPx())
                            if (g != null && editor.hitTest(startWorld, hitTolerance) == null) {
                                guideMoveGesture(editor, down, g, ruler)
                                return@awaitEachGesture
                            }
                        }
                    }
                    if (editor.tool == Tool.Board) {
                        boardGesture(editor, down, dragSlop, Dimens.hitBoard.toPx())
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Squares) {
                        squaresGesture(editor, down, dragSlop)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Builder) {
                        builderGesture(editor, down, dragSlop)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Pencil) {
                        pencilGesture(editor, down, hitTolerance)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Knife) {
                        knifeGesture(editor, down, dragSlop, hitTolerance, snapRadius)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Gradient) {
                        gradientGesture(editor, down, dragSlop, hitTolerance)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Measure) {
                        measureGesture(editor, down, dragSlop, snapRadius)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.Slice) {
                        sliceGesture(editor, down, dragSlop, snapRadius, handleRadius)
                        return@awaitEachGesture
                    }
                    if (editor.tool == Tool.LivePaint) {
                        livePaintGesture(editor, down, dragSlop, hitTolerance)
                        return@awaitEachGesture
                    }
                    // Keeps the handle from jumping to the finger when grabbed off-center.
                    var grab = Offset.Zero
                    var mode = Gesture.Pan
                    var hitId: Long? = null
                    var wasSelected = false
                    var corner = 0
                    val pointRadius = Dimens.hitPoint.toPx() * touch
                    var anchorRef: AnchorRef? = null
                    var handleOut = true
                    var segHit: SegHit? = null
                    var penClosed = false
                    var pointHad = false
                    var ftHit: FtHandle? = null
                    val rotatePx = Dimens.pad16.toPx()
                    val cornerHitPx = Dimens.hitCorner.toPx() * touch
                    val cornerInsetPx = CORNER_INSET_DP.dp.toPx()

                    if (editor.tool == Tool.Select && editor.spin != SpinMode.Off && editor.selectedIds.isNotEmpty()) {
                        mode = Gesture.Spin
                    } else if (editor.tool == Tool.Select) {
                        ftHit = editor.hitTransformHandle(startWorld, handleRadius, rotatePx)
                        val rival = ftHit?.let { editor.transformHandlePoint(it, rotatePx) }
                        val cornerHit = editor.hitCornerHandle(startWorld, cornerHitPx, cornerInsetPx, rival)
                        if (cornerHit != null) {
                            mode = Gesture.CornerHandle
                            corner = cornerHit
                        } else if (ftHit != null) {
                            mode = Gesture.FreeXform
                            editor.transformHandlePoint(ftHit, rotatePx)?.let { grab = it - startWorld }
                        } else if (editor.transformBox() == null && editor.hitHandle(startWorld, handleRadius)) {
                            mode = Gesture.Resize
                            editor.single?.let { grab = it.b - startWorld }
                        } else {
                            val hit = editor.hitTest(startWorld, hitTolerance)
                            if (hit != null) {
                                hitId = hit.id
                                wasSelected = hit.id in editor.selectedIds
                                if (!wasSelected) {
                                    if (editor.multiSelect) {
                                        editor.addToSelection(hit.id)
                                    } else {
                                        editor.selectOnly(hit.id)
                                    }
                                }
                                mode = Gesture.Move
                            } else {
                                // Empty canvas: a drag draws a selection box.
                                mode = Gesture.Marquee
                            }
                        }
                    } else if (editor.tool == Tool.Corner) {
                        val found = editor.cornerAt(startWorld, handleRadius)
                        if (found != null) {
                            corner = found
                            mode = Gesture.Corner
                        } else {
                            hitId = editor.hitTest(startWorld, hitTolerance)?.id
                        }
                    } else if (editor.tool == Tool.Point) {
                        val hh = if (editor.pointMulti) null else editor.pointHandleAt(startWorld, pointRadius)
                        val an0 = editor.pointAnchorAt(startWorld, pointRadius)
                        // The nearer of a handle and a point is grabbed.
                        if (hh != null && (an0 == null || editor.handleBeatsAnchor(hh, an0, startWorld))) {
                            mode = Gesture.PHandle
                            handleOut = hh.out
                            anchorRef = editor.activeAnchor
                            grab = hh.at - startWorld
                        } else {
                            val an = an0
                            if (an != null) {
                                mode = Gesture.PAnchor
                                anchorRef = an
                                if (editor.pointMulti) pointHad = editor.pressPoint(an) else editor.selectAnchor(an)
                            } else {
                                segHit = if (editor.pointMulti) null else editor.pointSegmentAt(startWorld, hitTolerance)
                                if (segHit != null) {
                                    mode = Gesture.PSegment
                                } else {
                                    hitId = editor.hitTest(startWorld, hitTolerance)?.id
                                }
                            }
                        }
                    } else if (editor.tool == Tool.Pen) {
                        mode = Gesture.Pen
                        penClosed = editor.penDown(startWorld, snapRadius, pointRadius)
                    } else {
                        mode = Gesture.Draw
                        editor.beginDraw(editor.tool, startWorld, snapRadius)
                    }

                    if (mode == Gesture.PAnchor || mode == Gesture.PHandle || mode == Gesture.Pen) editor.loupeAt = down.position
                    var multi = false
                    var dragged = false
                    var cornerLong = false
                    var held = false
                    var lastMs = down.uptimeMillis
                    do {
                        // A held corner handle changes the corner's cut; the wait counts from the touch.
                        val wait = viewConfiguration.longPressTimeoutMillis - (lastMs - down.uptimeMillis)
                        val holdable = editor.tool == Tool.Select && !held && !dragged && !multi &&
                            (mode == Gesture.Pan || mode == Gesture.Move || mode == Gesture.Marquee)
                        val first = if (mode == Gesture.CornerHandle && !dragged && !cornerLong) {
                            withTimeoutOrNull(wait.coerceAtLeast(1L)) { awaitPointerEvent() }
                        } else if (holdable) {
                            withTimeoutOrNull(wait.coerceAtLeast(1L)) { awaitPointerEvent() }
                        } else {
                            awaitPointerEvent()
                        }
                        val event = if (first != null) {
                            first
                        } else {
                            if (holdable) {
                                held = true
                                val id = hitId
                                if (mode == Gesture.Move && id != null && editor.selectedIds.size >= 2 && id in editor.selectedIds) {
                                    // Held on a shape of a multiple selection: it becomes the key of Align.
                                    editor.holdKey(id)
                                } else {
                                    // Held still on the canvas: the eyedropper, and the touch ends there.
                                    editor.holdEyedrop(startWorld, hitTolerance)
                                }
                            } else {
                                cornerLong = true
                                editor.cycleKindAt(corner)
                            }
                            awaitPointerEvent()
                        }
                        lastMs = event.changes.first().uptimeMillis
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            if (!multi) {
                                multi = true
                                editor.pick.marquee = null
                                if (mode == Gesture.Draw) editor.cancelDraw()
                                if (mode == Gesture.Pen) editor.penCancelPress()
                                editor.endGesture()
                            }
                            editor.zoomPan(
                                event.calculateZoom(),
                                event.calculatePan(),
                                event.calculateCentroid(),
                            )
                            if (editor.twoFingerRotate) editor.turnView(event.calculateRotation(), event.calculateCentroid())
                            event.changes.forEach { it.consume() }
                        } else if (held) {
                            event.changes.forEach { it.consume() }
                        } else if (!multi) {
                            val ch = event.changes.first()
                            val travel = ch.position - down.position
                            if (mode == Gesture.PAnchor || mode == Gesture.PHandle || mode == Gesture.Pen) editor.loupeAt = ch.position
                            var started = false
                            if (!dragged && travel.getDistance() > dragSlop) {
                                dragged = true
                                started = true
                                if (mode == Gesture.Move) editor.beginMove()
                                if (mode == Gesture.Resize) editor.beginResize()
                                if (mode == Gesture.FreeXform) ftHit?.let { editor.beginFreeTransform(it, rotatePx) }
                                if (mode == Gesture.Spin) editor.beginSpin(startWorld)
                                if (mode == Gesture.Corner || mode == Gesture.CornerHandle) editor.beginCorner()
                                if (mode == Gesture.PAnchor || mode == Gesture.PHandle) editor.beginPointEdit()
                            }
                            when (mode) {
                                // The first pan step includes the distance spent inside the slop.
                                Gesture.Pan, Gesture.PSegment -> if (dragged) {
                                    editor.pan(if (started) travel else ch.positionChange())
                                }
                                Gesture.Move -> if (dragged) {
                                    hitId?.let { editor.moveSelected(it, travel / editor.scale, snapRadius) }
                                }
                                Gesture.Resize -> if (dragged) {
                                    editor.resizeSelected(editor.toWorld(ch.position) + grab, snapRadius)
                                }
                                Gesture.FreeXform -> if (dragged) {
                                    editor.applyFreeTransform(editor.toWorld(ch.position) + grab, rotatePx)
                                }
                                Gesture.Spin -> if (dragged) {
                                    editor.applySpin(editor.toWorld(ch.position))
                                }
                                Gesture.Corner -> if (dragged) {
                                    editor.dragCorner(corner, travel / editor.scale)
                                }
                                Gesture.CornerHandle -> if (dragged) {
                                    editor.dragCornerHandle(corner, travel / editor.scale)
                                }
                                Gesture.PAnchor -> if (dragged) {
                                    anchorRef?.let { editor.dragAnchor(it, travel / editor.scale, snapRadius) }
                                }
                                Gesture.PHandle -> if (dragged) {
                                    anchorRef?.let { editor.dragHandle(it, handleOut, editor.toWorld(ch.position) + grab) }
                                }
                                Gesture.Pen -> if (dragged && !penClosed) {
                                    editor.penDrag(editor.toWorld(ch.position + Prediction.delta))
                                }
                                Gesture.Draw -> editor.updateDraw(editor.toWorld(ch.position + Prediction.delta), snapRadius)
                                Gesture.Marquee -> if (dragged) {
                                    editor.pick.marquee = startWorld to editor.toWorld(ch.position)
                                }
                            }
                            ch.consume()
                        }
                    } while (event.changes.any { it.pressed })

                    if (mode == Gesture.FreeXform) editor.endFreeTransform()
                    if (!multi && !held) {
                        if (mode == Gesture.Draw) {
                            editor.endDraw(Dimens.hitEnd.toPx(), hitTolerance)
                        } else if (mode == Gesture.Pen) {
                            editor.penUp()
                        } else if (mode == Gesture.Marquee && dragged) {
                            editor.pick.marquee?.let { (a, b) -> editor.marqueeSelect(a, b) }
                        } else if (!dragged) {
                            val id = hitId
                            if (mode == Gesture.FreeXform) {
                                // A tap on the top right corner of the transform box flips the uniform mode (ratio kept) on or off.
                                if (ftHit == FtHandle.TR) {
                                    editor.toggleTransformRatio()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            } else if (mode == Gesture.PSegment) {
                                segHit?.let { editor.addPointAt(it) }
                            } else if (mode == Gesture.PAnchor || mode == Gesture.PHandle) {
                                // The anchor was already selected on press.
                                if (editor.pointMulti && pointHad) anchorRef?.let { editor.unchoosePoint(it) }
                            } else if (mode == Gesture.Corner || mode == Gesture.CornerHandle) {
                                if (!cornerLong) editor.pickCorner(corner)
                            } else if (editor.tool == Tool.Corner || editor.tool == Tool.Point) {
                                if (id != null) {
                                    editor.selectOnly(id, true)
                                } else if (mode == Gesture.Pan && !(editor.tool == Tool.Point && editor.pointMulti)) {
                                    editor.clearSelection()
                                }
                            } else if (id != null) {
                                if (!editor.multiSelect) {
                                    editor.selectOnly(id)
                                } else if (wasSelected) {
                                    editor.deselect(id)
                                }
                            } else if (mode == Gesture.Pan || mode == Gesture.Marquee) {
                                editor.clearSelection()
                            }
                        }
                    }
                    editor.pick.marquee = null
                    editor.endGesture()
                }
            },
    ) {
        val s = editor.scale
        val o = editor.offset
        drawScreenGrid()
        withTransform({
            translate(o.x, o.y)
            rotate(editor.viewAngle, Offset.Zero)
            scale(s, s, Offset.Zero)
        }) {
            editor.boards.forEachIndexed { i, ab ->
                drawRect(Color(editor.canvasColor.toInt()), topLeft = Offset(ab.x, ab.y), size = Size(ab.w, ab.h))
                drawRect(
                    BoardBorder,
                    topLeft = Offset(ab.x, ab.y),
                    size = Size(ab.w, ab.h),
                    style = Stroke(width = (if (i == editor.activeBoard && editor.boards.size > 1) 3f else 1f) / s),
                )
            }

            drawReference(reference)
            if (editor.guideGridOn) drawConstructionGrid(editor.guideStep, s)

            if (editor.golden != GoldenMode.Off) drawGolden(editor.golden, s)

            // Zero keeps the paint; Outline view draws every shape as a hairline of this width.
            val hair = if (editor.outlineOn) Dimens.hairline.toPx() / s else 0f
            val build = editor.build
            val gridShown = editor.previewExtra.isNotEmpty()
            // Layer masks, taken from the shapes as drawn now so they follow a drag.
            val masks = if (hair > 0f) emptyMap() else editor.activeMasks(editor.shapes.map { editor.preview[it.id] ?: it })
            val maskIds = masks.values.map { it.id }.toHashSet()
            // Neighbours with one blur wait here and are drawn as a single picture.
            val run = ArrayList<Shape>()
            var runAlpha = 1f
            fun flushBlur() {
                if (run.isEmpty()) return
                val list = editor.asDrawn(run)
                clipped(editor.clipsFor(run[0].layer, masks)) {
                    drawIntoCanvas { c -> paintBlur(c.nativeCanvas, list, runAlpha) }
                }
                run.clear()
            }
            for (orig in editor.shapes) {
                if (gridShown && orig.id in editor.selectedIds) continue
                val shape = editor.preview[orig.id] ?: orig
                if (!shape.hidden && (build == null || (shape.id !in build.sources && shape.id !in build.walls))) {
                    val soft = hair == 0f && shape.blur != null && shape.id !in maskIds && shape.layer !in editor.outlineLayers
                    if (run.isNotEmpty() && (!soft || run[0].blur != shape.blur || run[0].layer != shape.layer)) flushBlur()
                    if (soft) {
                        runAlpha = if (editor.inScope(orig)) 1f else 0.3f
                        run.add(shape)
                    } else if (shape.id in maskIds) {
                        // A mask is not painted; a dashed line shows where it is.
                        val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(Dimens.dashLong.toPx() / s, Dimens.dashMid.toPx() / s))
                        drawPath(shape.path.asComposePath(), Palette.gray400, style = Stroke(width = Dimens.rim.toPx() / s, pathEffect = dash))
                    } else {
                        if (hair == 0f && shape.layer in editor.outlineLayers) {
                            drawShape(shape, brushOf(shape), if (editor.inScope(orig)) 1f else 0.3f, Dimens.hairline.toPx() / s)
                        } else {
                            clipped(editor.clipsFor(shape.layer, masks)) {
                                drawShape(shape, brushOf(shape), if (editor.inScope(orig)) 1f else 0.3f, hair, editor.layerAlpha(shape.layer))
                            }
                        }
                    }
                }
            }
            flushBlur()
            for (extra in editor.previewExtra) drawShape(extra, brushOf(extra), 0.85f, hair)
            for (extra in editor.previewBlend) drawShape(extra, brushOf(extra), 0.85f, hair)
            val trial = editor.buildTrial
            if (trial != null) {
                drawRegions(trial, emptyList(), editor.buildMode, null, null, s)
            } else if (build != null) {
                drawRegions(
                    build, editor.buildStroke, editor.buildActing, editor.buildPreview, editor.buildInk, s,
                    editor.buildHover, editor.buildAt,
                    edgeStroke = editor.buildEdgeStroke, hoverEdge = editor.buildHoverEdge, hoverBorder = editor.buildHoverBorder,
                    markStyle = editor.buildMark, markTint = editor.buildMarkColor,
                )
            }
            editor.lpPreview?.let { lp ->
                val path = lp.asComposePath()
                drawPath(path, SelectColor.copy(alpha = 0.3f))
                drawPath(path, SelectColor, style = Stroke(width = Dimens.strokeMid.toPx() / s))
            }
            if (editor.tool == Tool.Board) drawGrid(editor.gridKind, editor.gridStep, editor.gridAngle, s, editor.gridColor?.let { Color(it) } ?: BoardBorder)
            if (editor.tool == Tool.Squares) drawSquares(editor.squares, editor.filled, s)
            editor.draft?.let { drawShape(it, brushOf(it), 0.6f, hair) }
            val blade = editor.knifeStroke
            if (blade.size >= 2) {
                val line = Path()
                line.moveTo(blade[0].x, blade[0].y)
                for (i in 1 until blade.size) line.lineTo(blade[i].x, blade[i].y)
                drawPath(line, GuideColor, style = Stroke(width = Dimens.strokeMid.toPx() / s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            editor.gradLine?.let { (a, b) ->
                drawLine(GuideColor, a, b, strokeWidth = Dimens.strokeMid.toPx() / s, cap = StrokeCap.Round)
                drawCircle(GuideColor, Dimens.markDot.toPx() / s, a)
            }

            if (editor.tool == Tool.Slice) {
                val drawn = editor.slices + listOfNotNull(editor.sliceDraft)
                drawn.forEachIndexed { i, sl ->
                    val picked = i == editor.sliceSel
                    val topLeft = Offset(sl.left, sl.top)
                    val box = Size(sl.width, sl.height)
                    drawRect(GuideColor.copy(alpha = if (picked) 0.25f else 0.1f), topLeft, box)
                    drawRect(GuideColor, topLeft, box, style = Stroke(width = (if (picked) Dimens.strokeBold else Dimens.strokeMid).toPx() / s))
                    if (picked && i < editor.slices.size) {
                        for (c in listOf(topLeft, Offset(sl.right, sl.top), Offset(sl.right, sl.bottom), Offset(sl.left, sl.bottom))) {
                            drawCircle(Palette.white, radius = Dimens.markDotLarge.toPx() / s, center = c)
                            drawCircle(GuideColor, radius = Dimens.markDotLarge.toPx() / s, center = c, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                        }
                    }
                }
            }

            for (c in editor.curveEditPoints) {
                drawCircle(Palette.white, radius = Dimens.markDotLarge.toPx() / s, center = c)
                drawCircle(GuideColor, radius = Dimens.markDotLarge.toPx() / s, center = c, style = Stroke(width = Dimens.strokeMid.toPx() / s))
            }
            editor.spiralHandle?.let { h ->
                drawCircle(Palette.white, radius = Dimens.markDotLarge.toPx() / s, center = h)
                drawCircle(SnapColor, radius = Dimens.markDotLarge.toPx() / s, center = h, style = Stroke(width = Dimens.strokeBold.toPx() / s))
            }

            editor.perspCorners?.let { cs ->
                val quad = Path()
                quad.moveTo(cs[0].x, cs[0].y)
                for (k in 1 until cs.size) quad.lineTo(cs[k].x, cs[k].y)
                quad.close()
                drawPath(quad, GuideColor, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                for (c in cs + cs.indices.map { (cs[it] + cs[(it + 1) % cs.size]) / 2f }) {
                    drawCircle(Palette.white, radius = Dimens.markDotLarge.toPx() / s, center = c)
                    drawCircle(GuideColor, radius = Dimens.markDotLarge.toPx() / s, center = c, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                }
            }

            editor.warpNodes?.let { ns ->
                val steps = 24
                for (j in 0 until WARP_N) {
                    val row = Path()
                    val col = Path()
                    for (k in 0..steps) {
                        val a = meshPoint(ns, k / steps.toFloat(), j / (WARP_N - 1f))
                        val b = meshPoint(ns, j / (WARP_N - 1f), k / steps.toFloat())
                        if (k == 0) {
                            row.moveTo(a.x, a.y)
                            col.moveTo(b.x, b.y)
                        } else {
                            row.lineTo(a.x, a.y)
                            col.lineTo(b.x, b.y)
                        }
                    }
                    drawPath(row, GuideColor, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                    drawPath(col, GuideColor, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                }
                val handles = if (editor.warpAdvanced) ns else listOf(ns[0], ns[WARP_N - 1], ns[WARP_N * (WARP_N - 1)], ns[WARP_N * WARP_N - 1])
                for (c in handles) {
                    drawCircle(Palette.white, radius = Dimens.markDotLarge.toPx() / s, center = c)
                    drawCircle(GuideColor, radius = Dimens.markDotLarge.toPx() / s, center = c, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                }
            }

            if (editor.tool == Tool.Measure) {
                editor.measureLine?.let { (a, b) ->
                    drawLine(GuideColor, a, b, strokeWidth = Dimens.strokeMid.toPx() / s)
                    for (p in listOf(a, b)) {
                        drawCircle(Palette.white, radius = Dimens.markDotMid.toPx() / s, center = p)
                        drawCircle(GuideColor, radius = Dimens.markDotMid.toPx() / s, center = p, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                    }
                }
            }

            for (g in editor.guides) {
                val lo = if (g.from.isNaN()) 0f else g.from
                val hi = if (g.to.isNaN()) ARTBOARD else g.to
                val p0 = if (g.vertical) Offset(g.at, lo) else Offset(lo, g.at)
                val p1 = if (g.vertical) Offset(g.at, hi) else Offset(hi, g.at)
                drawLine(GuideColor, p0, p1, strokeWidth = Dimens.hairline.toPx() / s)
            }
            for (m in editor.gaps) {
                val tick = Dimens.markDotMid.toPx() / s
                val a = if (m.x) Offset(m.u0, m.c) else Offset(m.c, m.u0)
                val b = if (m.x) Offset(m.u1, m.c) else Offset(m.c, m.u1)
                val t = if (m.x) Offset(0f, tick) else Offset(tick, 0f)
                drawLine(GuideColor, a, b, strokeWidth = Dimens.hairline.toPx() / s)
                drawLine(GuideColor, a - t, a + t, strokeWidth = Dimens.hairline.toPx() / s)
                drawLine(GuideColor, b - t, b + t, strokeWidth = Dimens.hairline.toPx() / s)
            }

            editor.selectedShapes.forEachIndexed { i, sel ->
                // Orange marks the first selection (the base for subtraction).
                val mark = if (i == 0 && editor.selectedIds.size > 1) BaseColor else SelectColor
                drawPath(sel.path.asComposePath(), mark, style = Stroke(width = Dimens.strokeMid.toPx() / s))
            }
            editor.key?.let { drawPath(it.path.asComposePath(), KeyColor, style = Stroke(width = Dimens.strokeBold.toPx() / s)) }
            if (editor.tool == Tool.Point) {
                val sel = editor.activeAnchor
                val many = editor.chosenPoints
                editor.single?.nodes?.forEachIndexed { ci, c ->
                    c.anchors.forEachIndexed { ai, a ->
                        val chosen = sel != null && sel.c == ci && sel.i == ai
                        if (chosen) {
                            for ((has, h) in listOf(a.hasIn to a.hIn, a.hasOut to a.hOut)) {
                                if (!has) continue
                                drawLine(SelectColor, a.p, h, strokeWidth = Dimens.rim.toPx() / s)
                                drawCircle(Palette.white, radius = Dimens.markDotBig.toPx() * touch / s, center = h)
                                drawCircle(SnapColor, radius = Dimens.markDotBig.toPx() * touch / s, center = h, style = Stroke(width = Dimens.strokeMid.toPx() / s))
                            }
                        }
                        val r = Dimens.pad8.toPx() * touch / s
                        drawAnchorBox(if (chosen || AnchorRef(ci, ai) in many) SelectColor else Palette.white, r, a.p, s)
                    }
                }
            } else if (editor.tool == Tool.Pen) {
                drawPenDraft(editor.penAnchors, s, !editor.curvature)
            } else if (editor.tool == Tool.Board) {
                drawBoardDraft(editor, s)
            } else if (editor.tool == Tool.Corner) {
                val picked = editor.activeCorner
                editor.single?.cornerList?.forEachIndexed { i, it ->
                    drawCircle(if (i == picked) SnapColor else Palette.white, radius = Dimens.pad8.toPx() * touch / s, center = it.at)
                    drawCircle(SnapColor, radius = Dimens.pad8.toPx() * touch / s, center = it.at, style = Stroke(width = Dimens.pad4.toPx() * 1.5f / s))
                }
            } else if (editor.tool == Tool.Pencil) {
                // The stroke itself is drawn below.
            } else if (editor.transformBox() != null) {
                drawFreeTransform(editor, s, Dimens.pad16.toPx(), touch)
            } else {
                editor.single?.let { sel ->
                    val r = Dimens.pad8.toPx() * touch / s
                    drawCircle(Palette.white, radius = r, center = sel.b)
                    drawCircle(SelectColor, radius = r, center = sel.b, style = Stroke(width = Dimens.pad4.toPx() * 1.5f / s))
                }
            }
            if (editor.tool == Tool.Select) {
                val active = editor.activeCorner
                val off = editor.single?.cornersOff ?: emptySet()
                val group = editor.cornerGroup()
                // Soft wedge handles in the box's Canva style: white triangle, colored rim, soft shadow.
                // The tip points at the shape's corner and the opening is the corner's own angle.
                val shade = Palette.shade
                val lift = Dimens.pad4.toPx() / s
                val rim = Dimens.pad4.toPx() * 1.125f / s
                val round = Stroke(width = rim, join = StrokeJoin.Round)
                for (h in editor.cornerHandlesFor(CORNER_INSET_DP.dp.toPx())) {
                    val on = h.index == active || h.index in group
                    val r = (if (on) Dimens.pad8 else Dimens.pad8).toPx() * touch / s
                    val wedge = cornerWedgePath(h, r * 2.6f)
                    drawPath(cornerWedgePath(h, r * 2.6f, Offset(0f, lift)), shade)
                    if (h.index in off) {
                        drawPath(wedge, Palette.white)
                        drawPath(wedge, SelectColor.copy(alpha = 0.45f), style = round)
                    } else if (on) {
                        drawPath(wedge, SelectColor)
                        drawPath(wedge, Palette.white, style = round)
                    } else {
                        drawPath(wedge, Palette.white)
                        drawPath(wedge, SelectColor, style = round)
                    }
                }
            }
            val ink = editor.pencilPoints
            if (editor.tool == Tool.Pencil && editor.brush.mode != BrushMode.Scissors && ink.size >= 2) {
                val shaped = if (editor.brush.mode == BrushMode.Pencil && editor.pencilPressureOn) inkOutline(ink, editor.pencilForce, editor.pencilWidth) else null
                if (shaped != null) {
                    drawPath(shaped, SelectColor.copy(alpha = 0.7f))
                } else {
                val line = Path()
                line.moveTo(ink[0].x, ink[0].y)
                for (i in 1 until ink.size) line.lineTo(ink[i].x, ink[i].y)
                drawPath(
                    line,
                    if (editor.brush.mode == BrushMode.Eraser || editor.brush.mode == BrushMode.PathEraser) {
                        Palette.red.copy(alpha = 0.5f)
                    } else {
                        SelectColor.copy(alpha = 0.7f)
                    },
                    style = Stroke(width = if (editor.brush.mode == BrushMode.Pencil) editor.pencilWidth else editor.brush.size, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                }
            }
            val loopPts = editor.pick.lasso
            if ((editor.pick.mode == PickMode.Lasso || editor.pick.mode == PickMode.Path) && loopPts.size >= 2) {
                val loop = Path()
                loop.moveTo(loopPts[0].x, loopPts[0].y)
                for (i in 1 until loopPts.size) loop.lineTo(loopPts[i].x, loopPts[i].y)
                if (editor.pick.mode == PickMode.Lasso) drawPath(loop, SelectColor.copy(alpha = 0.12f))
                drawPath(
                    loop,
                    SelectColor,
                    style = Stroke(width = Dimens.strokeMid.toPx() / s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            editor.pick.marquee?.let { (a, b) ->
                val tl = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
                val sz = Size(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y))
                if (editor.pick.mode == PickMode.Ellipse) {
                    drawOval(SelectColor.copy(alpha = 0.12f), topLeft = tl, size = sz)
                    drawOval(SelectColor, topLeft = tl, size = sz, style = Stroke(width = Dimens.rim.toPx() / s))
                } else {
                    drawRect(SelectColor.copy(alpha = 0.12f), topLeft = tl, size = sz)
                    drawRect(SelectColor, topLeft = tl, size = sz, style = Stroke(width = Dimens.rim.toPx() / s))
                }
            }
            editor.snapMark?.let {
                val kind = editor.snapKindMark?.takeIf { k -> k.first == it }?.second ?: SnapKind.Point
                val mr = Dimens.markDotLarge.toPx() / s
                val mw = Dimens.strokeMid.toPx() / s
                when (kind) {
                    SnapKind.Cross -> {
                        drawLine(SnapColor, it - Offset(mr, mr), it + Offset(mr, mr), strokeWidth = mw)
                        drawLine(SnapColor, it - Offset(mr, -mr), it + Offset(mr, -mr), strokeWidth = mw)
                    }
                    SnapKind.Middle -> {
                        drawLine(SnapColor, it + Offset(0f, -mr), it + Offset(mr, 0f), strokeWidth = mw)
                        drawLine(SnapColor, it + Offset(mr, 0f), it + Offset(0f, mr), strokeWidth = mw)
                        drawLine(SnapColor, it + Offset(0f, mr), it + Offset(-mr, 0f), strokeWidth = mw)
                        drawLine(SnapColor, it + Offset(-mr, 0f), it + Offset(0f, -mr), strokeWidth = mw)
                    }
                    SnapKind.Tangent -> {
                        drawCircle(SnapColor, radius = mr, center = it, style = Stroke(width = mw))
                        drawLine(SnapColor, it - Offset(mr * 1.8f, 0f), it + Offset(mr * 1.8f, 0f), strokeWidth = mw)
                    }
                    else -> drawCircle(SnapColor, radius = mr, center = it, style = Stroke(width = mw))
                }
            }
        }
        if (editor.rulersOn) drawRulers(editor)
    }
}

private fun DrawScope.drawReference(r: Reference) {
    val image = r.image ?: return
    if (r.opacity <= 0f) return
    val k = ARTBOARD / maxOf(image.width, image.height) * r.size / 100f
    withTransform({
        translate(r.x - image.width * k / 2f, r.y - image.height * k / 2f)
        scale(k, k, Offset.Zero)
    }) {
        drawImage(image, alpha = r.opacity / 100f)
    }
}

private fun DrawScope.drawConstructionGrid(step: Float, s: Float) {
    val color = Palette.skyFill
    val last = (ARTBOARD / step).toInt()
    for (i in 0..last) {
        val v = i * step
        drawLine(color, Offset(v, 0f), Offset(v, ARTBOARD), strokeWidth = Dimens.hairline.toPx() / s)
        drawLine(color, Offset(0f, v), Offset(ARTBOARD, v), strokeWidth = Dimens.hairline.toPx() / s)
    }
}

private fun DrawScope.drawGolden(mode: GoldenMode, s: Float) {
    val color = Palette.amberFill
    val width = Dimens.hairline.toPx() / s
    if (mode.lines) {
        for (v in GoldenLines) {
            drawLine(color, Offset(v, 0f), Offset(v, ARTBOARD), strokeWidth = width)
            drawLine(color, Offset(0f, v), Offset(ARTBOARD, v), strokeWidth = width)
        }
    }
    if (mode.circles) {
        for (r in GoldenRadii) {
            drawCircle(color, radius = r, center = Offset(ARTBOARD / 2f, ARTBOARD / 2f), style = Stroke(width = width))
        }
    }
}

private fun DrawScope.drawRegions(
    state: BuildState,
    stroke: List<Int>,
    mode: BuildMode,
    union: android.graphics.Path?,
    color: Long?,
    s: Float,
    hover: Int? = null,
    finger: Offset? = null,
    edgeStroke: List<Int> = emptyList(),
    hoverEdge: Int? = null,
    hoverBorder: List<Int> = emptyList(),
    markStyle: BuildMark = BuildMark.Shade,
    markTint: Long? = null,
) {
    val mark = markTint?.let { Color(it) } ?: if (mode == BuildMode.Delete) Palette.red else SelectColor
    for (r in state.regions) {
        val path = r.shape.path.asComposePath()
        if (r.isGap) drawPath(path, Palette.skyFaint) else drawShape(r.shape, brushOf(r.shape), 1f)
        drawPath(path, BoardBorder, style = Stroke(width = Dimens.rim.toPx() / s))
    }
    // The lines, cut at their crossings: a dot shows where one edge ends and the next begins.
    for (e in state.edges) {
        drawShape(e.shape, brushOf(e.shape), 1f)
        for (end in listOf(e.pts.first(), e.pts.last())) {
            drawCircle(BoardBorder, radius = Dimens.markDot.toPx() / s, center = end)
        }
    }
    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(Dimens.dashMid.toPx() / s, Dimens.dashShort.toPx() / s))
    val hit = state.regions.filter { it.id in stroke }
    // Live preview of the result: merge shows the union, paint the new color, delete a faded dashed piece.
    if (mode == BuildMode.Merge && union != null && hit.size >= 2) {
        val base = (hit.firstOrNull { it.cover.isNotEmpty() || it.independent } ?: hit[0]).shape
        val fill = Color(color ?: base.color)
        val path = union.asComposePath()
        drawPath(path, fill)
        markPath(path, markStyle, mark, s, null)
        edgeMarks(state, edgeStroke, mode, color, s, mark, markStyle, hoverEdge)
        builderMarks(state, mode, color, s, hover, finger, mark, markStyle, hoverBorder)
        return
    }
    for (r in hit) {
        val path = r.shape.path.asComposePath()
        when {
            mode == BuildMode.Paint && color != null -> drawPath(path, Color(color))
            mode == BuildMode.Delete -> drawPath(path, Palette.white.copy(alpha = 0.6f))
            else -> {}
        }
        markPath(path, markStyle, mark, s, if (mode == BuildMode.Delete) dash else null)
    }
    edgeMarks(state, edgeStroke, mode, color, s, mark, markStyle, hoverEdge)
    builderMarks(state, mode, color, s, hover, finger, mark, markStyle, hoverBorder)
}

/** A piece marked: shaded (a veil of the mark color) or bordered (its outline), as the builder options say. */
private fun DrawScope.markPath(
    path: androidx.compose.ui.graphics.Path,
    style: BuildMark,
    mark: Color,
    s: Float,
    dash: androidx.compose.ui.graphics.PathEffect?,
) {
    if (style == BuildMark.Shade) {
        drawPath(path, mark.copy(alpha = 0.4f))
    } else {
        drawPath(path, mark, style = Stroke(width = Dimens.strokeMid.toPx() / s, pathEffect = dash))
    }
}

/** The line edges of the stroke and the one under the finger, marked; a painted edge shows its new color. */
private fun DrawScope.edgeMarks(
    state: BuildState,
    stroke: List<Int>,
    mode: BuildMode,
    color: Long?,
    s: Float,
    mark: Color,
    style: BuildMark,
    hover: Int?,
) {
    val ids = if (hover != null && hover !in stroke) stroke + hover else stroke
    for (e in state.edges.filter { it.id in ids }) {
        val path = e.path.asComposePath()
        if (mode == BuildMode.Paint && color != null && e.id in stroke) {
            drawPath(path, Color(color), style = Stroke(width = Dimens.strokeMid.toPx() * 2f / s))
        }
        if (style == BuildMark.Shade) {
            drawPath(path, mark.copy(alpha = 0.4f), style = Stroke(width = Dimens.strokeMid.toPx() * 4f / s))
        } else {
            drawPath(path, Palette.white, style = Stroke(width = Dimens.strokeMid.toPx() * 2f / s))
            drawPath(path, mark, style = Stroke(width = Dimens.strokeMid.toPx() / s))
        }
    }
}

/** The piece under the finger marked (and the border a tap would remove), and the stroke's color in a circle above the finger. */
private fun DrawScope.builderMarks(
    state: BuildState,
    mode: BuildMode,
    color: Long?,
    s: Float,
    hover: Int?,
    finger: Offset?,
    mark: Color,
    style: BuildMark,
    border: List<Int>,
) {
    val under = hover?.let { id -> state.regions.firstOrNull { it.id == id } }
    if (under != null && border.isEmpty()) {
        val path = under.shape.path.asComposePath()
        if (style == BuildMark.Shade) {
            drawPath(path, mark.copy(alpha = 0.25f))
        } else {
            drawPath(path, Palette.white, style = Stroke(width = Dimens.strokeMid.toPx() * 2f / s))
            drawPath(path, mark, style = Stroke(width = Dimens.strokeMid.toPx() / s))
        }
    }
    // A tap here removes the border shared by these two pieces.
    for (r in state.regions.filter { it.id in border }) {
        val path = r.shape.path.asComposePath()
        if (style == BuildMark.Shade) {
            drawPath(path, mark.copy(alpha = 0.25f))
        } else {
            drawPath(path, Palette.white, style = Stroke(width = Dimens.strokeMid.toPx() * 2f / s))
            drawPath(path, mark, style = Stroke(width = Dimens.strokeMid.toPx() / s))
        }
    }
    if (finger == null || color == null || mode == BuildMode.Delete) return
    val at = finger + Offset(0f, -Dimens.thumbBig.toPx() / s)
    val r = Dimens.thumbSmall.toPx() / 2f / s
    drawCircle(Color(color), radius = r, center = at)
    drawCircle(Palette.white, radius = r, center = at, style = Stroke(width = Dimens.rim.toPx() * 2f / s))
    drawCircle(BoardBorder, radius = r + Dimens.rim.toPx() / s, center = at, style = Stroke(width = Dimens.hairline.toPx() / s))
}

/**
 * Builder: a finger that starts on a piece strokes over pieces, elsewhere it draws a rectangle; two
 * fingers zoom. A press held still first turns the stroke into a delete until the finger lifts.
 */
private suspend fun AwaitPointerEventScope.builderGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
) {
    val start = editor.toWorld(down.position)
    var last = start
    val edgeTol = Dimens.hitGuide.toPx()
    val borderTol = Dimens.hitEnd.toPx()
    // 2 = on a line edge, 1 = on a piece, 0 = on nothing (a rectangle follows).
    val grab = editor.buildBegin(start, edgeTol, borderTol)
    val onPiece = grab != 0
    var multi = false
    var dragged = false
    var lifted = false
    fun step(pos: Offset) {
        val now = editor.toWorld(pos)
        editor.buildPoint(now)
        if (onPiece) {
            if (grab == 2) {
                if (editor.buildStraight) editor.buildEdgeLine(start, now, edgeTol) else editor.buildEdgeDrag(last, now, edgeTol)
            } else if (editor.buildStraight) {
                editor.buildLine(start, now)
            } else {
                editor.buildDrag(last, now)
            }
            last = now
        } else {
            editor.pick.marquee = start to now
        }
    }
    val early: Press? = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var result: Press? = null
        while (result == null) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            val travel = event.changes.first().position - down.position
            event.changes.forEach { it.consume() }
            result = when {
                pressed >= 2 -> Press.Multi
                pressed == 0 -> Press.Tap
                travel.getDistance() > slop -> Press.Drag
                else -> null
            }
        }
        result
    }
    when (early) {
        null -> editor.buildHold(true)
        Press.Tap -> lifted = true
        Press.Multi -> {
            multi = true
            editor.buildCancelStroke()
        }
        Press.Drag -> {
            dragged = true
            step(currentEvent.changes.first().position)
        }
    }
    while (!lifted) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.buildCancelStroke()
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!dragged && (ch.position - down.position).getDistance() > slop) dragged = true
            if (dragged) step(ch.position) else editor.buildPoint(editor.toWorld(ch.position))
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    val box = editor.pick.marquee
    editor.pick.marquee = null
    val border = editor.buildHoverBorder
    editor.buildPoint(null)
    if (multi) return
    // A plain tap in delete mode on the border shared by two pieces removes that border.
    val tapOnBorder = grab == 1 && !dragged && early != null && border.size >= 2 && editor.buildMode == BuildMode.Delete
    if (tapOnBorder) {
        editor.buildBorderDelete(border)
    } else if (!onPiece && box != null) {
        editor.buildRect(box.first, box.second)
    } else {
        editor.buildRelease()
    }
}

/** Measure: a drag lays the distance line, two fingers zoom and keep the previous one. */
private suspend fun AwaitPointerEventScope.measureGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    snapRadius: Float,
) {
    val start = editor.toWorld(down.position)
    val before = editor.measureLine
    var multi = false
    var dragged = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.restoreMeasure(before)
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!dragged && (ch.position - down.position).getDistance() > slop) dragged = true
            if (dragged) editor.measureDrag(start, editor.toWorld(ch.position), snapRadius)
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.endGesture()
}

/** Slice: a drag draws an export area, a tap picks one, the picked one moves by its body and sizes by its corners, two fingers zoom. */
private suspend fun AwaitPointerEventScope.sliceGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    snapRadius: Float,
    handleRadius: Float,
) {
    val start = editor.toWorld(down.position)
    val grab = editor.sliceGrab(start, handleRadius)
    var multi = false
    var dragged = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) {
                editor.sliceCancel()
                if (grab >= 0) editor.sliceRestore()
            }
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!dragged && (ch.position - down.position).getDistance() > slop) dragged = true
            if (dragged) {
                val at = editor.toWorld(ch.position)
                when {
                    grab == 0 -> editor.sliceMoveBy(at - start)
                    grab > 0 -> editor.sliceResize(at, snapRadius)
                    else -> editor.sliceDrag(start, at, snapRadius)
                }
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (grab >= 0) {
        editor.sliceRelease()
        if (!multi && !dragged) editor.sliceTap(start)
    } else if (!multi) {
        if (dragged) editor.sliceEnd() else editor.sliceTap(start)
    }
    editor.endGesture()
}

/** One finger moves what was grabbed (each position goes to [onMove] in world units); a second finger zooms instead. */
private suspend fun AwaitPointerEventScope.holdGesture(editor: Editor, onMove: (Offset) -> Unit) {
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            onMove(editor.toWorld(event.changes.first().position))
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.endGesture()
}

/** Free perspective: a drag on a corner moves it, on the middle of an edge slides that edge, elsewhere it pans; two fingers zoom. */
private suspend fun AwaitPointerEventScope.perspectiveGesture(
    editor: Editor,
    down: PointerInputChange,
    handleRadius: Float,
) {
    val corner = editor.perspectiveHit(editor.toWorld(down.position), handleRadius)
    if (corner >= 0) editor.perspectiveBegin(corner, editor.toWorld(down.position))
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (corner >= 0) {
                editor.perspectiveDrag(editor.toWorld(ch.position))
            } else {
                editor.zoomPan(1f, event.calculatePan(), event.calculateCentroid())
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.perspectiveEnd()
    editor.endGesture()
}

/** Warp mesh: a drag on a handle moves it, in the mesh it moves what is around (simple mode), elsewhere it pans; two fingers zoom. */
private suspend fun AwaitPointerEventScope.warpGesture(
    editor: Editor,
    down: PointerInputChange,
    handleRadius: Float,
) {
    val node = editor.warpHit(editor.toWorld(down.position), handleRadius)
    if (node >= 0) editor.warpBegin(node, editor.toWorld(down.position))
    val grabbed = node >= 0 || editor.warpGrab(editor.toWorld(down.position))
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (grabbed) {
                editor.warpDrag(editor.toWorld(ch.position))
            } else {
                editor.zoomPan(1f, event.calculatePan(), event.calculateCentroid())
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.warpEnd()
    editor.endGesture()
}

/** Pencil: one finger draws a free stroke (a tap selects a shape); a second finger cancels it and zooms. */
/** Knife: a drag cuts along its line, a tap picks the shape, two fingers zoom. */
private suspend fun AwaitPointerEventScope.knifeGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
    snapRadius: Float,
) {
    val start = editor.toWorld(down.position)
    var multi = false
    var dragged = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.knifeCancel()
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!dragged && (ch.position - down.position).getDistance() > slop) dragged = true
            if (dragged) editor.knifeMove(start, editor.toWorld(ch.position), snapRadius)
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (multi) return
    if (dragged) editor.knifeEnd(snapRadius) else editor.knifeTap(start, tolerance)
}

/** Live Paint bucket: a tap paints the face or edge under it, a drag pans, two fingers zoom. */
private suspend fun AwaitPointerEventScope.livePaintGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    val start = editor.toWorld(down.position)
    var multi = false
    var dragged = false
    editor.livePaintHover(start, tolerance)
    try {
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed >= 2) {
                multi = true
                editor.livePaintHoverEnd()
                editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
            } else if (!multi && pressed == 1) {
                val ch = event.changes.first()
                val total = ch.position - down.position
                var started = false
                if (!dragged && total.getDistance() > slop) {
                    dragged = true
                    started = true
                    editor.livePaintHoverEnd()
                }
                if (dragged) editor.pan(if (started) total else ch.positionChange())
            }
            event.changes.forEach { it.consume() }
            if (pressed == 0) break
        }
        if (!multi && !dragged) editor.livePaintTap(start, tolerance)
    } finally {
        editor.livePaintHoverEnd()
    }
}

/** Gradient: a drag sets the direction of the gradient of the selected shapes, a tap picks a shape, two fingers zoom. */
private suspend fun AwaitPointerEventScope.gradientGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    val start = editor.toWorld(down.position)
    var multi = false
    var dragged = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.gradientCancel()
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!dragged && (ch.position - down.position).getDistance() > slop) dragged = true
            if (dragged) editor.gradientMove(start, editor.toWorld(ch.position))
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (multi) return
    if (dragged) editor.gradientEnd() else editor.gradientTap(start, tolerance)
}

private suspend fun AwaitPointerEventScope.pencilGesture(editor: Editor, down: PointerInputChange, tolerance: Float) {
    editor.pencilBegin(editor.toWorld(down.position))
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.pencilCancel()
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            editor.pencilMove(editor.toWorld(ch.position))
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (!multi) editor.pencilEnd(tolerance)
}

private fun DrawScope.drawSquares(grid: SquareGrid, filled: Set<Int>, s: Float) {
    val side = Size(grid.cell, grid.cell)
    for (i in filled) {
        drawRect(SelectColor.copy(alpha = 0.65f), topLeft = grid.corner(i % grid.cols, i / grid.cols), size = side)
    }
    val width = Dimens.hairline.toPx() / s
    for (x in 0..grid.cols) drawLine(BoardBorder, grid.corner(x, 0), grid.corner(x, grid.rows), strokeWidth = width)
    for (y in 0..grid.rows) drawLine(BoardBorder, grid.corner(0, y), grid.corner(grid.cols, y), strokeWidth = width)
}

/** Squares: a finger that starts inside the grid paints, outside it pans; two fingers zoom. */
private suspend fun AwaitPointerEventScope.squaresGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
) {
    var last = editor.toWorld(down.position)
    val inside = editor.squares.cellAt(last) != null
    editor.squareDown()
    var multi = false
    var dragged = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) editor.squareCancelStroke()
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            val total = ch.position - down.position
            var started = false
            if (!dragged && total.getDistance() > slop) {
                dragged = true
                started = true
            }
            if (dragged) {
                if (inside) {
                    val now = editor.toWorld(ch.position)
                    editor.squareDrag(last, now)
                    last = now
                } else {
                    editor.pan(if (started) total else ch.positionChange())
                }
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (multi) return
    if (!dragged) editor.squareTap(last)
    editor.squareUp()
}

private enum class Press { Tap, Drag, Multi }

/** Dot grid: tap adds a dot, long press on a segment makes an arc, drag pans, two fingers zoom. */
private suspend fun AwaitPointerEventScope.boardGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    var travel = Offset.Zero
    val early: Press? = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var result: Press? = null
        while (result == null) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            travel = event.changes.first().position - down.position
            result = when {
                pressed >= 2 -> Press.Multi
                travel.getDistance() > slop -> Press.Drag
                pressed == 0 -> Press.Tap
                else -> null
            }
        }
        result
    }
    if (early == Press.Tap) {
        editor.boardTap(editor.toWorld(down.position))
        return
    }
    val segment = if (early == null) editor.boardSegmentAt(editor.toWorld(down.position), tolerance) else null
    if (segment != null) {
        editor.boardLongPress(segment)
        var bending = false
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } != 1) break
            val ch = event.changes.first()
            if ((ch.position - down.position).getDistance() > slop) bending = true
            if (bending) editor.boardBend(segment, editor.toWorld(ch.position))
            ch.consume()
        }
        return
    }
    var multi = early == Press.Multi
    var dragged = early == Press.Drag
    if (dragged) editor.pan(travel)
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            val total = ch.position - down.position
            if (dragged) {
                editor.pan(ch.positionChange())
            } else if (total.getDistance() > slop) {
                dragged = true
                editor.pan(total)
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    // A slow tap that missed every segment still adds its dot.
    if (!multi && !dragged) editor.boardTap(editor.toWorld(down.position))
}

/** A dot never grows past this share of the spacing, so a zoomed-out grid stays light. */
private const val GRID_DOT_SHARE = 0.2f

/** The fixed backdrop: small squares in a faint light gray, every fifth line clearer; it stays put while the view moves. */
private fun DrawScope.drawScreenGrid() {
    val step = Dimens.backSquare.toPx()
    val minor = Color(0xFFD1D5DB).copy(alpha = 0.16f)
    val major = Color(0xFFD1D5DB).copy(alpha = 0.40f)
    val hair = Dimens.hairline.toPx()
    var i = 0
    var x = 0f
    while (x <= size.width) {
        drawLine(if (i % 5 == 0) major else minor, Offset(x, 0f), Offset(x, size.height), strokeWidth = hair)
        x += step
        i++
    }
    i = 0
    var y = 0f
    while (y <= size.height) {
        drawLine(if (i % 5 == 0) major else minor, Offset(0f, y), Offset(size.width, y), strokeWidth = hair)
        y += step
        i++
    }
}

private fun DrawScope.drawGrid(kind: GridKind, step: Float, angle: Float, s: Float, color: Color) {
    val dot = (Dimens.markDot.toPx() / s).coerceAtMost(step * GRID_DOT_SHARE).coerceAtLeast(Dimens.hairline.toPx() / s)
    drawPoints(gridDots(kind, step, angle), PointMode.Points, color, strokeWidth = dot, cap = StrokeCap.Round)
}

private fun DrawScope.drawBoardDraft(editor: Editor, s: Float) {
    val pts = editor.boardPoints
    if (pts.isEmpty()) return
    val round = roundBoardCorners(pts, editor.boardBulges, false, 0f, editor.boardCorner, editor.boardCut)
    val open = boardContour(round.first, round.second, false, 0f)
    val path = contoursToPath(listOf(open), android.graphics.Path.FillType.WINDING)
    drawPath(path.asComposePath(), SelectColor, style = Stroke(width = Dimens.strokeBold.toPx() / s))
    if (pts.size >= 3) {
        // Faint preview of the closing segment; it can be bent too.
        val closing = boardContour(listOf(pts.last(), pts.first()), listOf(editor.boardClosing), false, 0f)
        val c = contoursToPath(listOf(closing), android.graphics.Path.FillType.WINDING)
        drawPath(c.asComposePath(), SelectColor.copy(alpha = 0.35f), style = Stroke(width = Dimens.strokeMid.toPx() / s))
    }
    pts.forEachIndexed { i, p ->
        val first = i == 0
        val r = (if (first) 8 else 5).dp.toPx() / s
        drawAnchorBox(if (first && pts.size >= 3) SnapColor else Palette.white, r, p, s)
    }
}

/** Draws [block] inside every one of the mask shapes. */
private fun DrawScope.clipped(masks: List<Shape>, block: DrawScope.() -> Unit) {
    if (masks.isEmpty()) {
        block()
        return
    }
    clipPath(masks[0].path.asComposePath()) { clipped(masks.drop(1), block) }
}

private fun DrawScope.drawShape(s: Shape, brush: Brush, alpha: Float, hair: Float = 0f, fade: Float = 1f) {
    if (hair > 0f) {
        drawPath(s.path.asComposePath(), Palette.black, alpha, style = Stroke(width = hair))
        return
    }
    if (s.mix != MixMode.Normal || fade < 1f) {
        val layer = androidx.compose.ui.graphics.Paint().also {
            if (s.mix != MixMode.Normal) it.blendMode = s.mix.compose
            it.alpha = fade
        }
        drawIntoCanvas { c ->
            c.saveLayer(androidx.compose.ui.geometry.Rect(-1e6f, -1e6f, 1e6f, 1e6f), layer)
            drawShapeMasked(s, brush, alpha)
            c.restore()
        }
        return
    }
    drawShapeMasked(s, brush, alpha)
}

/** The shape through its opacity mask: the mask art as luminance is laid over it with DstIn. */
private fun DrawScope.drawShapeMasked(s: Shape, brush: Brush, alpha: Float) {
    val m = s.mask
    if (m == null) {
        drawShapeFx(s, brush, alpha)
        return
    }
    val big = androidx.compose.ui.geometry.Rect(-1e6f, -1e6f, 1e6f, 1e6f)
    val over = androidx.compose.ui.graphics.Paint().also {
        it.blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
        it.colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(maskMatrix(m.invert)),
        )
    }
    drawIntoCanvas { c ->
        c.saveLayer(big, androidx.compose.ui.graphics.Paint())
        drawShapeFx(s, brush, alpha)
        c.saveLayer(big, over)
        drawRect(if (m.clip) Palette.black else Palette.white, Offset(-1e6f, -1e6f), Size(2e6f, 2e6f))
        drawShapeBody(m.art, brushOf(m.art), 1f)
        c.restore()
        c.restore()
    }
}

private fun DrawScope.drawShapeFx(s: Shape, brush: Brush, alpha: Float) {
    if (s.shadows.isEmpty()) {
        drawShapeBody(s, brush, alpha)
        return
    }
    drawFx(s.path, s.shadows, false, alpha)
    drawShapeBody(s, brush, alpha)
    drawFx(s.path, s.shadows, true, alpha)
}

private fun DrawScope.drawShapeBody(s: Shape, brush: Brush, alpha: Float) {
    val appearance = s.appearance
    if (appearance != null) {
        drawAppearance(s, appearance, alpha)
        return
    }
    val path = s.path.asComposePath()
    // Inside/outside borders draw a double-width stroke and clip away one half.
    val double = Stroke(width = STROKE_WIDTH * 2f, join = StrokeJoin.Round)
    when (s.style) {
        PaintStyle.Fill -> drawPath(path, brush, alpha)
        PaintStyle.Center -> drawPath(path, brush, alpha, style = Stroke(width = STROKE_WIDTH, join = StrokeJoin.Round))
        PaintStyle.Inside -> clipPath(path) { drawPath(path, brush, alpha, style = double) }
        PaintStyle.Outside -> clipPath(path, ClipOp.Difference) { drawPath(path, brush, alpha, style = double) }
    }
}

/** A square anchor point; [r] is the radius the old round point had. */
private fun DrawScope.drawAnchorBox(fill: Color, r: Float, center: Offset, s: Float) {
    val half = r * 0.82f
    val corner = Offset(center.x - half, center.y - half)
    val box = Size(half * 2f, half * 2f)
    drawRect(fill, topLeft = corner, size = box)
    drawRect(SelectColor, topLeft = corner, size = box, style = Stroke(width = Dimens.strokeSelect.toPx() / s))
}

private fun DrawScope.drawPenDraft(list: List<Anchor>, s: Float, handles: Boolean = true) {
    if (list.isEmpty()) return
    val path = contoursToPath(listOf(Contour(list, false)), android.graphics.Path.FillType.WINDING)
    drawPath(path.asComposePath(), SelectColor, style = Stroke(width = Dimens.strokeMid.toPx() / s))
    val last = list.last()
    for ((has, h) in listOf(last.hasIn to last.hIn, last.hasOut to last.hOut)) {
        if (!has || !handles) continue
        drawLine(SelectColor, last.p, h, strokeWidth = Dimens.rim.toPx() / s)
        drawCircle(SnapColor, radius = Dimens.markDotMid.toPx() / s, center = h)
    }
    list.forEachIndexed { i, a ->
        val first = i == 0
        val r = (if (first) 8 else 6).dp.toPx() / s
        drawAnchorBox(if (first && list.size >= 3) SnapColor else Palette.white, r, a.p, s)
    }
}
