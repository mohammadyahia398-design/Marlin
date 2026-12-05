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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min

private enum class Gesture { Pan, Move, Resize, Draw }

private val ShapeColor = Color(0xFF1F2937)
private val SelectColor = Color(0xFF2563EB)
private val BoardBorder = Color(0xFF9CA3AF)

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
                    var mode = Gesture.Pan
                    val handleRadius = 28.dp.toPx()
                    val hitTolerance = 16.dp.toPx()
                    // Keeps the handle from jumping to the finger when grabbed off-center.
                    var grab = Offset.Zero

                    if (editor.tool == Tool.Select) {
                        if (editor.hitHandle(startWorld, handleRadius)) {
                            mode = Gesture.Resize
                            editor.selected?.let { grab = it.b - startWorld }
                        } else {
                            val hit = editor.hitTest(startWorld, hitTolerance)
                            if (hit != null) {
                                editor.select(hit.id)
                                mode = Gesture.Move
                            } else {
                                editor.select(null)
                                mode = Gesture.Pan
                            }
                        }
                    } else {
                        mode = Gesture.Draw
                        editor.beginDraw(editor.tool, startWorld)
                    }

                    var multi = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            if (!multi) {
                                multi = true
                                if (mode == Gesture.Draw) editor.cancelDraw()
                            }
                            editor.zoomPan(
                                event.calculateZoom(),
                                event.calculatePan(),
                                event.calculateCentroid(),
                            )
                            event.changes.forEach { it.consume() }
                        } else if (!multi) {
                            val ch = event.changes.first()
                            when (mode) {
                                Gesture.Pan -> editor.pan(ch.positionChange())
                                Gesture.Move -> editor.moveSelected(ch.positionChange() / editor.scale)
                                Gesture.Resize -> editor.resizeSelected(editor.toWorld(ch.position) + grab)
                                Gesture.Draw -> editor.updateDraw(editor.toWorld(ch.position))
                            }
                            ch.consume()
                        }
                    } while (event.changes.any { it.pressed })

                    if (mode == Gesture.Draw && !multi) editor.endDraw(8.dp.toPx(), hitTolerance)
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
                drawShape(shape, ShapeColor)
            }
            editor.draft?.let { drawShape(it, ShapeColor.copy(alpha = 0.6f)) }

            editor.selected?.let { sel ->
                drawOutline(sel, s)
                val r = 10.dp.toPx() / s
                drawCircle(Color.White, radius = r, center = sel.b)
                drawCircle(SelectColor, radius = r, center = sel.b, style = Stroke(width = 3.dp.toPx() / s))
            }
        }
    }
}

private fun DrawScope.drawShape(s: Shape, color: Color) {
    when (s.kind) {
        ShapeKind.Circle -> drawCircle(color, radius = s.radius, center = s.a)
        ShapeKind.Square -> drawRect(
            color,
            topLeft = Offset(min(s.a.x, s.b.x), min(s.a.y, s.b.y)),
            size = Size(abs(s.b.x - s.a.x), abs(s.b.y - s.a.y)),
        )
        ShapeKind.Line -> drawLine(color, s.a, s.b, strokeWidth = LINE_WIDTH, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawOutline(s: Shape, viewScale: Float) {
    val w = 2f / viewScale
    when (s.kind) {
        ShapeKind.Circle -> drawCircle(SelectColor, radius = s.radius, center = s.a, style = Stroke(width = w))
        ShapeKind.Square -> drawRect(
            SelectColor,
            topLeft = Offset(min(s.a.x, s.b.x), min(s.a.y, s.b.y)),
            size = Size(abs(s.b.x - s.a.x), abs(s.b.y - s.a.y)),
            style = Stroke(width = w),
        )
        ShapeKind.Line -> drawLine(
            SelectColor.copy(alpha = 0.35f),
            s.a,
            s.b,
            strokeWidth = LINE_WIDTH + 8f / viewScale,
            cap = StrokeCap.Round,
        )
    }
}
