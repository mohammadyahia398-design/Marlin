package com.marlin.app

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Every size of the interface in one place: touch, icons, rows, gaps and text. Change a number here, not in the files. */
object Dimens {
    /** Smallest touch side of a button or a field. */
    val touch: Dp = 40.dp

    /** A big touch side: a bar button that must be easy to hit. */
    val touchBig: Dp = 48.dp

    /** Icon sizes: small (chevrons), inline, standard, and panel header. */
    val iconSmall: Dp = 16.dp
    val iconInline: Dp = 17.dp
    val icon: Dp = 20.dp
    val iconLarge: Dp = 22.dp

    /** Height of a layer row. */
    val layerRow: Dp = 48.dp

    /** Gaps: tight (between icon buttons), normal (between rows), wide (between groups). */
    val gapTight: Dp = 2.dp
    val gap: Dp = 4.dp
    val gapWide: Dp = 8.dp

    /** Smallest text: numbers and values, and text that is read. */
    val textValue: TextUnit = 10.sp
    val textRead: TextUnit = 12.sp
}
