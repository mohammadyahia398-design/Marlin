package com.marlin.app

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A floating bar for multi-select: shows while something is selected, or while the mode is on. */
@Composable
fun MultiSelectBar(editor: Editor, modifier: Modifier = Modifier) {
    if (editor.tool != Tool.Select || editor.pick.mode != PickMode.Off || editor.eyedropperOn) return
    val n = editor.selectedIds.size
    if (!editor.multiSelect && n == 0) return
    val shape = RoundedCornerShape(Dimens.radiusPanel)
    Row(
        modifier.padding(bottom = Dimens.pad8).glass(shape, dark = true, elevation = Dimens.elevationBar).padding(horizontal = Dimens.pad4, vertical = Dimens.pad2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTap(iconOf("تحديد متعدد"), "تحديد متعدد", onClick = { editor.toggleMultiSelect() }, active = editor.multiSelect, dark = true)
        Text(
            if (n == 0) "المس الأشكال" else "$n محدد",
            color = Color.White,
            fontSize = Dimens.textBody,
            modifier = Modifier.padding(horizontal = Dimens.pad8),
        )
        GlassDivider(true)
        IconTap(iconOf("تحديد الكل"), "تحديد الكل", onClick = { editor.selectAll() }, enabled = editor.shapes.isNotEmpty(), dark = true)
        IconTap(iconOf("إلغاء التحديد"), "إلغاء التحديد", onClick = { editor.clearSelection() }, enabled = n > 0, dark = true)
    }
}
