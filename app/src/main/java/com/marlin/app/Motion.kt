package com.marlin.app

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring

/** True when the system's "remove animations" setting is on (animator scale 0): every motion then jumps to its end. */
object MotionPrefs {
    @Volatile
    var reduced: Boolean = false

    fun refresh(ctx: Context) {
        reduced = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** The three motions of the interface, so every sheet, panel, press and toggle moves the same way. */
fun <T> enterSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(Dimens.springDamp, Dimens.springSlow)

fun <T> exitSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(stiffness = Dimens.springFast)

fun <T> pressSpring(): FiniteAnimationSpec<T> =
    if (MotionPrefs.reduced) snap() else spring<T>(Dimens.springPop, Dimens.springFast)
