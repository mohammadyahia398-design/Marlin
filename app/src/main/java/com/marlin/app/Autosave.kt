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

private fun readAutosave(ctx: Context): Triple<List<Shape>, List<Artboard>, List<SymbolDef>>? {
    val file = File(ctx.filesDir, AUTO_FILE)
    if (!file.exists()) return null
    val text = try {
        file.readText()
    } catch (e: Exception) {
        null
    }
    val shapes = if (text == null) null else try {
        projectFromJson(text)
    } catch (e: Exception) {
        null
    }
    // Keep an unreadable file aside instead of writing over it.
    if (shapes == null || text == null) {
        file.renameTo(File(ctx.filesDir, "$AUTO_FILE.bad"))
        return null
    }
    return Triple(shapes, boardsFromProject(text), symbolsFromProject(text))
}

/** Written beside the real file first, so a crash in the middle never leaves half a drawing. */
private fun writeAutosave(
    ctx: Context,
    shapes: List<Shape>,
    boards: List<Artboard>,
    symbols: List<SymbolDef>,
    guides: List<RulerGuide>,
    layers: List<Layer>,
) {
    try {
        val temp = File(ctx.filesDir, "$AUTO_FILE.tmp")
        temp.writeText(projectToJson(shapes, boards, symbols, guides, layers))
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
        if (saved != null) {
            editor.restoreBoards(saved.second)
            editor.restoreSymbols(saved.third)
            val savedLayers = withContext(Dispatchers.IO) {
                try {
                    layersFromProject(File(ctx.filesDir, AUTO_FILE).readText())
                } catch (e: Exception) {
                    emptyList()
                }
            }
            editor.restoreLayers(savedLayers)
            editor.restore(saved.first)
            val savedGuides = withContext(Dispatchers.IO) {
                try {
                    guidesFromProject(File(ctx.filesDir, AUTO_FILE).readText())
                } catch (e: Exception) {
                    emptyList()
                }
            }
            editor.loadGuides(savedGuides)
        }
        snapshotFlow { Triple(editor.shapes, editor.boards, editor.symbols) to (editor.rulerGuides to editor.layers) }.collectLatest { (all, extra) ->
            val (shapes, boards, symbols) = all
            val (guides, layers) = extra
            // Waits for a drag to pause instead of writing on every movement.
            delay(500)
            withContext(Dispatchers.IO) { writeAutosave(ctx, shapes, boards, symbols, guides, layers) }
        }
    }
    LaunchedEffect(reference) {
        reference.restorePlacement(ctx)
        withContext(Dispatchers.IO) { storedReference(ctx) }?.let { reference.show(it) }
    }
}
