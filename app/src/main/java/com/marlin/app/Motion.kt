package com.marlin.app

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring

/** Whether every motion jumps to its end: the person's choice in Settings, or (when automatic) the system's "remove animations". */
object MotionPrefs {
    const val AUTO = 0
    const val ON = 1
    const val OFF = 2
    private const val FILE = "marlin_ui"
    private const val KEY = "motion_mode"

    @Volatile
    var mode: Int = AUTO

    @Volatile
    var reduced: Boolean = false

    fun refresh(ctx: Context) {
        mode = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY, AUTO)
        reduced = when (mode) {
            ON -> true
            OFF -> false
            else -> Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
    }

    fun setMode(ctx: Context, value: Int) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY, value).apply()
        refresh(ctx)
    }
}

/** The three motions of the interface, so every sheet, panel, press and toggle moves the same way. */
fun <T> enterSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(Dimens.springDamp, Dimens.springSlow)

fun <T> exitSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(stiffness = Dimens.springFast)

fun <T> pressSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(Dimens.springPop, Dimens.springFast)
