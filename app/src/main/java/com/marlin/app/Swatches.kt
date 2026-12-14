package com.marlin.app

import android.content.Context

private const val SW_PREFS = "swatches"
private const val SW_KEY = "list"
private const val SW_MAX = 40
private const val RC_KEY = "recent"
private const val RC_MAX = 10

/** Colors the user saved. They are shared by all projects and kept in the app's preferences. */
object Swatches {
    fun load(ctx: Context): List<Long> {
        val text = ctx.getSharedPreferences(SW_PREFS, Context.MODE_PRIVATE).getString(SW_KEY, "") ?: ""
        return text.split(',').mapNotNull { parseHex(it) }
    }

    fun save(ctx: Context, list: List<Long>) {
        val text = list.takeLast(SW_MAX).joinToString(",") { hexOf(it) }
        ctx.getSharedPreferences(SW_PREFS, Context.MODE_PRIVATE).edit().putString(SW_KEY, text).apply()
    }

    /** The colors last confirmed in the color dialog, newest first. */
    fun loadRecent(ctx: Context): List<Long> {
        val text = ctx.getSharedPreferences(SW_PREFS, Context.MODE_PRIVATE).getString(RC_KEY, "") ?: ""
        return text.split(',').mapNotNull { parseHex(it) }
    }

    fun saveRecent(ctx: Context, list: List<Long>) {
        val text = list.take(RC_MAX).joinToString(",") { hexOf(it) }
        ctx.getSharedPreferences(SW_PREFS, Context.MODE_PRIVATE).edit().putString(RC_KEY, text).apply()
    }

    /** Puts [colors] at the front of the recent list, without repeats, and keeps the last [RC_MAX]. */
    fun recordRecent(ctx: Context, colors: List<Long>) {
        saveRecent(ctx, (colors + loadRecent(ctx)).distinct())
    }
}
