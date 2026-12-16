package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.R as LucideR

/** The shape the Shaper just made, which the «تحرير الشكل» bar is about. */
class ShapeEdit(val id: Long, val kind: ShaperKind)

private fun kindIcon(k: ShaperKind): Int = when (k) {
    ShaperKind.Circle -> LucideR.drawable.lucide_ic_circle
    ShaperKind.Triangle -> LucideR.drawable.lucide_ic_triangle
    ShaperKind.Square -> LucideR.drawable.lucide_ic_square
    ShaperKind.Rectangle -> LucideR.drawable.lucide_ic_rectangle_horizontal
    ShaperKind.Polygon -> LucideR.drawable.lucide_ic_hexagon
    ShaperKind.Star -> LucideR.drawable.lucide_ic_star
}

private fun kindName(k: ShaperKind): Int = when (k) {
    ShaperKind.Circle -> R.string.qs_circle
    ShaperKind.Triangle -> R.string.qs_triangle
    ShaperKind.Square -> R.string.qs_square
    ShaperKind.Rectangle -> R.string.qs_rect
    ShaperKind.Polygon -> R.string.qs_polygon
    ShaperKind.Star -> R.string.qs_star
}

/**
 * Procreate's «Edit Shape» bar, shown after the Shaper turns a stroke into a shape: the kind it made,
 * then «تراجع» (takes the shape back) and «تم» (keeps it).
 * It takes the pen options bar's place, so there is never a second bar above the dock.
 */
@Composable
fun ShapeEditBar(editor: Editor) {
    val edit = editor.shapeEdit ?: return
    OnDark {
        Box(Modifier.fillMaxWidth().padding(Dimens.pad4), contentAlignment = Alignment.Center) {
            ScrollRow(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(Dimens.radius), tint = Palette.glassSurfaceDeep).padding(horizontal = Dimens.pad4),
                gap = Dimens.pad8, align = Alignment.Center,
            ) {
                // The kind made, then the two ways out.
                IconTap(kindIcon(edit.kind), stringResource(kindName(edit.kind)), onClick = {}, active = true, outlined = true)
                Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
                IconTap(LucideR.drawable.lucide_ic_undo_2, stringResource(R.string.topbar_undo), onClick = { editor.undoShapeEdit() }, outlined = true)
                IconTap(LucideR.drawable.lucide_ic_check, stringResource(R.string.common_done), onClick = { editor.dismissShapeEdit() }, outlined = true)
            }
        }
    }
}
