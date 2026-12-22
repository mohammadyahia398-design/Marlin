package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/** Procreate's ColorDrop: drag the color circle and let go on a shape to fill it. A tap still opens the colors. */
internal fun Modifier.colorDrop(editor: Editor, color: Long?): Modifier = composed {
    val now by rememberUpdatedState(color)
    var origin by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { origin = it.positionInRoot() }
        .pointerInput(editor) {
            var start = Offset.Zero
            detectDragGestures(
                onDragStart = { at ->
                    val c = now
                    if (c != null) {
                        start = origin + at
                        editor.colorDragColor = c
                        editor.colorDragAt = start
                    }
                },
                onDrag = { change, by ->
                    change.consume()
                    editor.colorDragAt = editor.colorDragAt?.plus(by)
                },
                // Letting go back on the circle cancels.
                onDragEnd = {
                    val back = editor.colorDragAt?.let { (it - start).getDistance() < Dimens.touch.toPx() } ?: true
                    editor.endDrop(back, Dimens.hitTolerance.toPx())
                },
                onDragCancel = { editor.endDrop(cancel = true, tolerancePx = 0f) },
            )
        }
}

/** The disc of the dragged color, under the finger. It takes no touches. */
@Composable
internal fun ColorDropOverlay(editor: Editor) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        val at = editor.colorDragAt ?: return@Canvas
        val r = Dimens.dropDisc.toPx()
        drawCircle(Color(editor.colorDragColor), r, at - origin)
        drawCircle(Palette.white, r, at - origin, style = Stroke(Dimens.rim.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.4f), r + Dimens.rim.toPx(), at - origin, style = Stroke(Dimens.hairline.toPx()))
    }
}
