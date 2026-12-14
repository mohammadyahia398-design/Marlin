package com.marlin.app

import androidx.compose.ui.res.stringResource
import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlin.random.Random

/*
 * Transform Each, ported from vectorcraft (cmd/menucmds.rs: transform_each_as). Every shape scales,
 * turns and moves about the reference point of its own bounds (here the center). With Random each
 * value takes a random share of itself per shape: the scale from 100% toward the value, the move
 * and the rotation between minus and plus the value; the same scale on both sides shares one draw.
 */

/** The seed vectorcraft starts its draws from, so a preview and the result agree. */
private const val EACH_SEED = 0x9E3779B9L

/** Values: scaleH %, scaleV %, moveH, moveV, rotate (degrees), random (0/1), copy (0/1). */
internal fun transformEachMatrices(boxes: List<RectF>, v: List<Float>): List<Matrix>? {
    val sh = v[0]
    val sv = v[1]
    if (sh == 0f || sv == 0f) return null
    val random = v[5] != 0f
    val rng = Random(EACH_SEED)
    return boxes.map { b ->
        var kSh = sh / 100f
        var kSv = sv / 100f
        var kMh = v[2]
        var kMv = v[3]
        var kRot = v[4]
        if (random) {
            // Five draws whatever the values are, as vectorcraft does.
            val rSh = rng.nextFloat()
            val rSv0 = rng.nextFloat()
            val rMh = rng.nextFloat()
            val rMv = rng.nextFloat()
            val rRot = rng.nextFloat()
            val rSv = if (sh == sv) rSh else rSv0
            kSh = 1f + (kSh - 1f) * rSh
            kSv = 1f + (kSv - 1f) * rSv
            kMh = v[2] * (rMh * 2f - 1f)
            kMv = v[3] * (rMv * 2f - 1f)
            kRot = v[4] * (rRot * 2f - 1f)
        }
        val ox = b.centerX()
        val oy = b.centerY()
        val m = Matrix()
        m.setScale(kSh, kSv, ox, oy)
        m.postRotate(kRot, ox, oy)
        m.postTranslate(kMh, kMv)
        m
    }
}

/** Transform Each: the result shows live behind the dialog; OK applies it (or makes copies). */
@Composable
fun TransformEachDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearEachPreview() } }
    NumberDialog(
        title = stringResource(R.string.dlg_transform_each),
        labels = listOf(
            stringResource(R.string.field_107),
            stringResource(R.string.field_108),
            stringResource(R.string.field_109),
            stringResource(R.string.field_110),
            stringResource(R.string.field_111),
            stringResource(R.string.field_112),
            stringResource(R.string.field_113),
        ),
        initial = listOf("100", "100", "0", "0", "0", "0", "0"),
        choices = mapOf(
            5 to CHOICE_YES_NO,
            6 to listOf(NumberChoice(1f, R.string.choice_copy), NumberChoice(0f, R.string.choice_edit_original)),
        ),
        onOk = { v ->
            onClose()
            editor.applyTransformEach(v)
        },
        onCancel = onClose,
        onChange = { editor.previewTransformEach(it) },
    )
}
