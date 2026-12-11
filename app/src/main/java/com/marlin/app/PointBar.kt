package com.marlin.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

/** The floating bar under the canvas for the point tool: add, convert, cut and delete. */
@Composable
fun PointBar(editor: Editor, open: (String) -> Unit, modifier: Modifier = Modifier) {
    val visible = editor.tool == Tool.Point && editor.single != null
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
        exit = slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { it } + fadeOut(),
    ) {
        val a = editor.activeAnchorData
        var more by remember { mutableStateOf(false) }
        val can = editor.canConvert
        val entries = listOf(
            MenuEntry("أرقام العقد", a != null) { open("nodes") },
            MenuEntry("مساواة المقابض", can) { editor.equalizeHandles() },
            MenuEntry("حذف مع حفظ الشكل", can) { editor.deleteKeepingShape() },
            MenuEntry("إضافة نقاط", can) { editor.addPointsBetween() },
        )
        Searchable("نقاط", entries)
        val shape = RoundedCornerShape(Dimens.radiusPanel)
        Row(
            Modifier.padding(bottom = Dimens.pad8).glass(shape, dark = true, elevation = Dimens.elevationBar).padding(horizontal = Dimens.pad4, vertical = Dimens.pad2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(iconOf("إضافة نقطة"), "إضافة نقطة", onClick = { editor.addPointAfterActive() }, enabled = a != null, dark = true)
            val smooth = a?.smooth == true
            val convert = if (smooth) "نقطة حادة" else "نقطة ناعمة"
            IconTap(iconOf(convert), convert, onClick = { editor.toggleSmooth() }, enabled = a != null, dark = true)
            IconTap(iconOf("مقابض مستقلة"), "مقابض مستقلة", onClick = { editor.breakHandles() }, enabled = smooth, dark = true)
            GlassDivider(true)
            IconTap(iconOf("إغلاق المسار"), "إغلاق المسار", onClick = { editor.closeActivePath() }, enabled = a != null, dark = true)
            IconTap(iconOf("مقص"), "مقص", onClick = { editor.cutAtPoint() }, enabled = a != null, dark = true)
            IconTap(iconOf("حذف نقطة"), "حذف نقطة", onClick = { editor.deleteSelectedPoint() }, enabled = a != null, dark = true)
            IconTap(LucideR.drawable.lucide_ic_eraser, "ممحاة المسار", onClick = { editor.useBrush(BrushMode.PathEraser) }, dark = true)
            Box {
                IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { more = true }, dark = true)
                MenuItems(more, entries) { more = false }
            }
            GlassDivider(true)
            IconTap(iconOf("حذف الشكل"), "حذف الشكل", onClick = { editor.deleteSelected() }, enabled = editor.selectedIds.isNotEmpty(), dark = true)
        }
    }
}
