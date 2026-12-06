package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.geometry.Offset

enum class Edge(val label: String) {
    Left("يسار"),
    CenterX("وسط ↔"),
    Right("يمين"),
    Top("أعلى"),
    CenterY("وسط ↕"),
    Bottom("أسفل"),
}

/** How far [box] must move to line up with that edge of [frame]. */
fun alignShift(edge: Edge, box: RectF, frame: RectF): Offset = when (edge) {
    Edge.Left -> Offset(frame.left - box.left, 0f)
    Edge.CenterX -> Offset(frame.centerX() - box.centerX(), 0f)
    Edge.Right -> Offset(frame.right - box.right, 0f)
    Edge.Top -> Offset(0f, frame.top - box.top)
    Edge.CenterY -> Offset(0f, frame.centerY() - box.centerY())
    Edge.Bottom -> Offset(0f, frame.bottom - box.bottom)
}
