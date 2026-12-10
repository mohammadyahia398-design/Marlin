package com.marlin.app

import androidx.compose.runtime.mutableLongStateOf

/** The color a new shape gets. «اللون» changes it when nothing is selected; it starts as [SHAPE_COLOR_INITIAL]. */
object NewShapeColor {
    private val state = mutableLongStateOf(SHAPE_COLOR_INITIAL)

    var value: Long
        get() = state.longValue
        set(v) {
            state.longValue = v
        }
}
