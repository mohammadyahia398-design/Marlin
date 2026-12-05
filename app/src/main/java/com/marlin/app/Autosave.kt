package com.marlin.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File

private const val AUTO_FILE = "autosave.json"

private fun readAutosave(ctx: Context): List<Shape>? {
    val file = File(ctx.filesDir, AUTO_FILE)
    if (!file.exists()) return null
    val shapes = try {
        projectFromJson(file.readText())
    } catch (e: Exception) {
        null
    }
    // Keep an unreadable file aside instead of writing over it.
    if (shapes == null) file.renameTo(File(ctx.filesDir, "$AUTO_FILE.bad"))
    return shapes
}

/** Written beside the real file first, so a crash in the middle never leaves half a drawing. */
private fun writeAutosave(ctx: Context, shapes: List<Shape>) {
    try {
        val temp = File(ctx.filesDir, "$AUTO_FILE.tmp")
        temp.writeText(projectToJson(shapes))
        temp.renameTo(File(ctx.filesDir, AUTO_FILE))
    } catch (e: Exception) {
        // The next change tries again.
    }
}

/** Brings back the last drawing and reference picture, then saves the drawing after every change. */
@Composable
fun Autosave(editor: Editor, reference: Reference) {
    val ctx = LocalContext.current.applicationContext
    LaunchedEffect(editor) {
        val saved = withContext(Dispatchers.IO) { readAutosave(ctx) }
        if (saved != null) editor.restore(saved)
        snapshotFlow { editor.shapes }.collectLatest { shapes ->
            // Waits for a drag to pause instead of writing on every movement.
            delay(500)
            withContext(Dispatchers.IO) { writeAutosave(ctx, shapes) }
        }
    }
    LaunchedEffect(reference) {
        reference.restorePlacement(ctx)
        withContext(Dispatchers.IO) { storedReference(ctx) }?.let { reference.show(it) }
    }
}
