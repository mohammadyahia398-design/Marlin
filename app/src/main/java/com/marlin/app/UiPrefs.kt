package com.marlin.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val UI_PREFS = "marlin_ui"

/** The quick buttons at the top of the tool column, in their order. */
val QUICK_TOOLS = listOf("نقاط", "قلم", "قلم حر", "دائرة", "مربع", "نص")

/** Which parts of the screen show. Kept on the device, not in the project. */
object UiPrefs {
    var railOn by mutableStateOf(true)
        private set
    var slidersOn by mutableStateOf(true)
        private set
    var hiddenQuick by mutableStateOf<Set<String>>(emptySet())
        private set
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        railOn = p.getBoolean("rail", true)
        slidersOn = p.getBoolean("sliders", true)
        hiddenQuick = (p.getString("hidden", "") ?: "").split("|").filter { it in QUICK_TOOLS }.toSet()
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("rail", railOn)
            .putBoolean("sliders", slidersOn)
            .putString("hidden", hiddenQuick.joinToString("|"))
            .apply()
    }

    fun toggleRail(ctx: Context) {
        railOn = !railOn
        save(ctx)
    }

    fun toggleSliders(ctx: Context) {
        slidersOn = !slidersOn
        save(ctx)
    }

    fun toggleQuick(ctx: Context, label: String) {
        hiddenQuick = if (label in hiddenQuick) hiddenQuick - label else hiddenQuick + label
        save(ctx)
    }

    fun reset(ctx: Context) {
        railOn = true
        slidersOn = true
        hiddenQuick = emptySet()
        save(ctx)
    }
}
