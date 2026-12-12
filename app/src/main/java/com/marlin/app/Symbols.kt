package com.marlin.app

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/** Most symbols one drawing can keep. */
const val SYMBOLS_MAX = 30

/**
 * A symbol: the master shapes, moved so their box starts at 0,0 and of size [w] x [h].
 * Its copies in the drawing are groups whose [GroupRef.symbol] is this id.
 */
data class SymbolDef(val id: Long, val name: String, val shapes: List<Shape>, val w: Float, val h: Float)

fun symbolsToJson(list: List<SymbolDef>): JSONArray {
    val out = JSONArray()
    for (d in list) {
        out.put(
            JSONObject()
                .put("id", d.id)
                .put("name", d.name)
                .put("w", d.w.toDouble())
                .put("h", d.h.toDouble())
                .put("shapes", shapesToJsonArray(d.shapes)),
        )
    }
    return out
}

/** The symbols stored in a project text; none when there are none or they are broken. */
fun symbolsFromProject(text: String): List<SymbolDef> {
    return try {
        val arr = JSONObject(text).optJSONArray("symbols") ?: return emptyList()
        val out = ArrayList<SymbolDef>()
        for (i in 0 until minOf(arr.length(), SYMBOLS_MAX)) {
            val o = arr.getJSONObject(i)
            val shapes = shapesFromJsonArray(o.getJSONArray("shapes")) ?: return emptyList()
            if (shapes.isEmpty()) continue
            out.add(
                SymbolDef(
                    o.getLong("id"),
                    o.optString("name", "رمز ${i + 1}"),
                    shapes,
                    o.getDouble("w").toFloat(),
                    o.getDouble("h").toFloat(),
                ),
            )
        }
        out
    } catch (e: Exception) {
        emptyList()
    }
}

/** The symbol list: insert a copy at the middle of the view, or delete a symbol. */
@Composable
fun SymbolsDialog(editor: Editor, onClose: () -> Unit) {
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.symbols_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (editor.symbols.isEmpty()) {
                    Text(stringResource(R.string.symbols_empty))
                }
                for (d in editor.symbols) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(d.name, Modifier.weight(1f))
                        SoftButton(
                            onClick = {
                                editor.insertSymbol(d.id)
                                onClose()
                            },
                        ) { Text(stringResource(R.string.symbols_insert)) }
                        SoftButton(onClick = { editor.deleteSymbol(d.id) }) { Text(stringResource(R.string.common_delete)) }
                    }
                }
            }
        },
        confirmButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_close)) } },
    )
}
