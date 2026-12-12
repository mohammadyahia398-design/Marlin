package com.marlin.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/** «إنشاء حد»: an outline shape behind the selection, shown live while the numbers change. */
@Composable
fun CreateOutlineDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearGridPreview() } }
    NumberDialog(
        title = "إنشاء حد",
        labels = listOf(
            "السماكة (1 – 100)",
            "سدّ الفجوات (0 – 50)",
            "الزوايا (0 مستديرة، 1 حادة)",
        ),
        initial = listOf("16", "0", "0"),
        onOk = { v ->
            onClose()
            editor.addCreatedOutline(v)
        },
        onCancel = onClose,
        onChange = { editor.previewCreatedOutline(it) },
    )
}
