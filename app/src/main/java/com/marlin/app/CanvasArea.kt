package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

private enum class Gesture { Pan, Move, Resize, Draw, Corner }

private val BaseColor = Color(0xFFEA580C)
private val SnapColor = Color(0xFFDB2777)
private val SelectColor = Color(0xFF2563EB)
private val BoardBorder = Color(0xFF9CA3AF)
private val GuideColor = Color(0xFFDB2777)

@Composable
fun CanvasArea(editor: Editor, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFFE5E7EB))
            .onSizeChanged { editor.onViewSize(Size(it.width.toFloat(), it.height.toFloat())) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startWorld = editor.toWorld(down.position)
                    val handleRadius = 28.dp.toPx()
                    val hitTolerance = 16.dp.toPx()
                    val snapRadius = 12.dp.toPx()
                    val dragSlop = 6.dp.toPx()
                    // Keeps the handle from jumping to the finger when grabbed off-center.
                    var grab = Offset.Zero
                    var mode = Gesture.Pan
                    var hitId: Long? = null
                    var wasSelected = false
                    var corner = 0

                    if (editor.tool == Tool.Select) {
                        if (editor.hitHandle(startWorld, handleRadius)) {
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
                    } else {
                        mode = Gesture.Draw
                        editor.beginDraw(editor.tool, startWorld, snapRadius)
                    }

                    var multi = false
                    var dragged = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            if (!multi) {
                                multi = true
                                if (mode == Gesture.Draw) editor.cancelDraw()
                                editor.endGesture()
                            }
                            editor.zoomPan(
                                event.calculateZoom(),
                                event.calculatePan(),
                                event.calculateCentroid(),
                            )
                            event.changes.forEach { it.consume() }
                        } else if (!multi) {
                            val ch = event.changes.first()
                            val travel = ch.position - down.position
                            var started = false
                            if (!dragged && travel.getDistance() > dragSlop) {
                                dragged = true
                                started = true
                                if (mode == Gesture.Move) editor.beginMove()
                                if (mode == Gesture.Resize) editor.beginResize()
                                if (mode == Gesture.Corner) editor.beginCorner()
                            }
                            when (mode) {
                                // The first pan step includes the distance spent inside the slop.
                                Gesture.Pan -> if (dragged) {
                                    editor.pan(if (started) travel else ch.positionChange())
                                }
                                Gesture.Move -> if (dragged) {
                                    hitId?.let { editor.moveSelected(it, travel / editor.scale, snapRadius) }
                                }
                                Gesture.Resize -> if (dragged) {
                                    editor.resizeSelected(editor.toWorld(ch.position) + grab, snapRadius)
                                }
                                Gesture.Corner -> if (dragged) {
                                    editor.dragCorner(corner, travel / editor.scale)
                                }
                                Gesture.Draw -> editor.updateDraw(editor.toWorld(ch.position + Prediction.delta), snapRadius)
                            }
                            ch.consume()
                        }
                    } while (event.changes.any { it.pressed })

                    if (!multi) {
                        if (mode == Gesture.Draw) {
                            editor.endDraw(8.dp.toPx(), hitTolerance)
                        } else if (!dragged) {
                            val id = hitId
                            if (editor.tool == Tool.Corner) {
                                if (id != null) {
                                    editor.selectOnly(id)
                                } else if (mode == Gesture.Pan) {
                                    editor.clearSelection()
                                }
                            } else if (id != null) {
                                if (!editor.multiSelect) {
                                    editor.selectOnly(id)
                                } else if (wasSelected) {
                                    editor.deselect(id)
                                }
                            } else if (mode == Gesture.Pan) {
                                editor.clearSelection()
                            }
                        }
                    }
                    editor.endGesture()
                }
            },
    ) {
        val s = editor.scale
        val o = editor.offset
        withTransform({
            translate(o.x, o.y)
            scale(s, s, Offset.Zero)
        }) {
            drawRect(Color.White, topLeft = Offset.Zero, size = Size(ARTBOARD, ARTBOARD))
            drawRect(
                BoardBorder,
                topLeft = Offset.Zero,
                size = Size(ARTBOARD, ARTBOARD),
                style = Stroke(width = 1f / s),
            )

            for (shape in editor.shapes) {
                drawShape(shape, Color(shape.color))
            }
            editor.draft?.let { drawShape(it, Color(it.color).copy(alpha = 0.6f)) }

            for (g in editor.guides) {
                val p0 = if (g.vertical) Offset(g.at, 0f) else Offset(0f, g.at)
                val p1 = if (g.vertical) Offset(g.at, ARTBOARD) else Offset(ARTBOARD, g.at)
                drawLine(GuideColor, p0, p1, strokeWidth = 1.dp.toPx() / s)
            }

            editor.selectedShapes.forEachIndexed { i, sel ->
                // Orange marks the first selection (the base for subtraction).
                val mark = if (i == 0 && editor.selectedIds.size > 1) BaseColor else SelectColor
                drawPath(sel.path.asComposePath(), mark, style = Stroke(width = 2.dp.toPx() / s))
            }
            if (editor.tool == Tool.Corner) {
                editor.single?.cornerList?.forEach {
                    drawCircle(Color.White, radius = 8.dp.toPx() / s, center = it.at)
                    drawCircle(SnapColor, radius = 8.dp.toPx() / s, center = it.at, style = Stroke(width = 3.dp.toPx() / s))
                }
            } else editor.single?.let { sel ->
                val r = 10.dp.toPx() / s
                drawCircle(Color.White, radius = r, center = sel.b)
                drawCircle(SelectColor, radius = r, center = sel.b, style = Stroke(width = 3.dp.toPx() / s))
            }
            editor.snapMark?.let {
                drawCircle(SnapColor, radius = 7.dp.toPx() / s, center = it, style = Stroke(width = 2.dp.toPx() / s))
            }
        }
    }
}

private fun DrawScope.drawShape(s: Shape, color: Color) {
    val path = s.path.asComposePath()
    // Inside/outside borders draw a double-width stroke and clip away one half.
    val double = Stroke(width = STROKE_WIDTH * 2f, join = StrokeJoin.Round)
    when (s.style) {
        PaintStyle.Fill -> drawPath(path, color)
        PaintStyle.Center -> drawPath(path, color, style = Stroke(width = STROKE_WIDTH, join = StrokeJoin.Round))
        PaintStyle.Inside -> clipPath(path) { drawPath(path, color, style = double) }
        PaintStyle.Outside -> clipPath(path, ClipOp.Difference) { drawPath(path, color, style = double) }
    }
}
