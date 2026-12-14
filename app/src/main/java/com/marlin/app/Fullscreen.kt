package com.marlin.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Hides the system bars (a swipe from the edge shows them for a moment) or brings them back. */
fun setFullscreen(context: Context, on: Boolean) {
    val window = context.findActivity()?.window ?: return
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (on) {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

/** The canvas runs under the status and navigation bars; what floats over it keeps clear of them with this. */
@Composable
fun Modifier.clearOfBars(): Modifier = this.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical))

/** The sides of the screen (a side navigation bar, a notch) stay clear in a wide screen. */
@Composable
fun Modifier.clearOfSides(): Modifier = this.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
