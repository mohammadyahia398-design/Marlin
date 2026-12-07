package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.geometry.Offset

/**
 * Align to the key object, ported from vectorcraft (`align` and `key_root` in
 * `cmd/object/align.rs`): the others line up with the key's bounds and the key stays still.
 * [boxes] holds the bounds of the shapes that move.
 */
fun keyShifts(edge: Edge, keyBox: RectF, boxes: Map<Long, RectF>): Map<Long, Offset> =
    boxes.mapValues { (_, box) -> alignShift(edge, box, keyBox) }
