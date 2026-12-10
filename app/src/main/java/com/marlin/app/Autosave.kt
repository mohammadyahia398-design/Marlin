package com.marlin.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File

private fun readAutosave(ctx: Context, id: String): Triple<List<Shape>, List<Artboard>, List<SymbolDef>>? {
    val file = ProjectStore.file(ctx, id)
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
        file.renameTo(File(file.parentFile, "$id.json.bad"))
        return null
    }
    return Triple(shapes, boardsFromProject(text), symbolsFromProject(text))
}

/** Written beside the real file first, so a crash in the middle never leaves half a drawing. */
private fun writeAutosave(
    ctx: Context,
    id: String,
    shapes: List<Shape>,
    boards: List<Artboard>,
    symbols: List<SymbolDef>,
    guides: List<RulerGuide>,
    layers: List<Layer>,
    boxAngles: Map<Long, Float>,
    viewAngle: Float = 0f,
    slices: List<SliceArea> = emptyList(),
) {
    try {
        val real = ProjectStore.file(ctx, id)
        val temp = File(real.parentFile, "$id.json.tmp")
        temp.writeText(projectToJson(shapes, boards, symbols, guides, layers, boxAngles, viewAngle, slices))
        temp.renameTo(real)
    } catch (e: Exception) {
        // The next change tries again.
    }
}

/** Brings back the project's drawing and reference picture, then saves the drawing after every change. */
@Composable
fun Autosave(editor: Editor, reference: Reference, projectId: String) {
    val ctx = LocalContext.current.applicationContext
    // Set once the saved drawing is back: leaving before that must not write the empty editor over it.
    val ready = remember { booleanArrayOf(false) }
    DisposableEffect(editor) {
        onDispose {
            // Leaving the project (back to the list) saves at once instead of waiting for the pause.
            if (ready[0]) writeAutosave(ctx, projectId, editor.shapes, editor.boards, editor.symbols, editor.rulerGuides, editor.layers, editor.boxAnglesSaved, editor.viewAngle, editor.slices)
        }
    }
    LaunchedEffect(editor) {
        val saved = withContext(Dispatchers.IO) { readAutosave(ctx, projectId) }
        if (saved != null) {
            editor.restoreBoards(saved.second)
            editor.restoreSymbols(saved.third)
            val (savedAngles, savedView, savedSlices) = withContext(Dispatchers.IO) {
                try {
                    val text = ProjectStore.file(ctx, projectId).readText()
                    Triple(boxAnglesFromProject(text), viewAngleFromProject(text), slicesFromProject(text))
                } catch (e: Exception) {
                    Triple(emptyMap<Long, Float>(), 0f, emptyList<SliceArea>())
                }
            }
            val (savedLayers, savedGuides) = withContext(Dispatchers.IO) {
                try {
                    val text = ProjectStore.file(ctx, projectId).readText()
                    layersFromProject(text) to guidesFromProject(text)
                } catch (e: Exception) {
                    emptyList<Layer>() to emptyList<RulerGuide>()
                }
            }
            editor.restoreLayers(savedLayers)
            editor.restore(saved.first)
            editor.loadGuides(savedGuides)
            editor.loadBoxAngles(savedAngles)
            editor.loadViewAngle(savedView)
            editor.loadSlices(savedSlices)
        }
        ready[0] = true
        snapshotFlow { Triple(editor.shapes, editor.boards, editor.symbols) to Triple(editor.rulerGuides, editor.layers, Triple(editor.boxAnglesSaved, editor.viewAngle, editor.slices)) }.collectLatest { (all, extra) ->
            val (shapes, boards, symbols) = all
            val (guides, layers, turns) = extra
            val (angles, view, slices) = turns
            // Waits for a drag to pause instead of writing on every movement.
            delay(500)
            withContext(Dispatchers.IO) { writeAutosave(ctx, projectId, shapes, boards, symbols, guides, layers, angles, view, slices) }
        }
    }
    LaunchedEffect(reference) {
        reference.restorePlacement(ctx)
        withContext(Dispatchers.IO) { storedReference(ctx, projectId) }?.let { reference.show(it) }
    }
}
