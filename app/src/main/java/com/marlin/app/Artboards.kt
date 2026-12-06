package com.marlin.app

import android.graphics.RectF
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToLong

/** One artboard: a named rectangle on the canvas. Shapes are not tied to a board. */
data class Artboard(val x: Float, val y: Float, val w: Float, val h: Float, val name: String) {
    val rect: RectF get() = RectF(x, y, x + w, y + h)
}

/** The board every drawing starts with. */
val DEFAULT_BOARDS = listOf(Artboard(0f, 0f, ARTBOARD, ARTBOARD, "لوحة 1"))

const val BOARD_GAP = 100f
const val MAX_BOARDS = 12
const val BOARD_MIN = 50f
const val BOARD_MAX = 5000f

/** A new board of [w] by [h] placed to the right of the last one. */
fun boardAfter(boards: List<Artboard>, w: Float, h: Float): Artboard {
    val right = boards.maxOfOrNull { it.x + it.w } ?: 0f
    val top = boards.lastOrNull()?.y ?: 0f
    return Artboard(right + BOARD_GAP, top, w, h, "لوحة ${boards.size + 1}")
}

private fun r3(v: Float): Double = (v * 1000.0).roundToLong() / 1000.0

fun boardsToJson(boards: List<Artboard>): JSONArray {
    val out = JSONArray()
    for (b in boards) {
        out.put(
            JSONObject().put("x", r3(b.x)).put("y", r3(b.y)).put("w", r3(b.w)).put("h", r3(b.h))
                .put("name", b.name),
        )
    }
    return out
}

/** The boards stored in a project text; the single default board when there are none or they are broken. */
fun boardsFromProject(text: String): List<Artboard> {
    return try {
        val arr = JSONObject(text).optJSONArray("boards") ?: return DEFAULT_BOARDS
        val out = ArrayList<Artboard>()
        for (i in 0 until minOf(arr.length(), MAX_BOARDS)) {
            val o = arr.getJSONObject(i)
            val w = o.getDouble("w").toFloat()
            val h = o.getDouble("h").toFloat()
            if (w < BOARD_MIN || h < BOARD_MIN || w > BOARD_MAX || h > BOARD_MAX) return DEFAULT_BOARDS
            out.add(
                Artboard(
                    o.getDouble("x").toFloat(), o.getDouble("y").toFloat(), w, h,
                    o.optString("name", "لوحة ${i + 1}"),
                ),
            )
        }
        if (out.isEmpty()) DEFAULT_BOARDS else out
    } catch (e: Exception) {
        DEFAULT_BOARDS
    }
}
