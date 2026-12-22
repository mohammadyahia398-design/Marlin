package com.marlin.app

import androidx.compose.ui.graphics.Color

/** Every fixed interface colour outside [Soft] in one place. Change a colour here, not in the files. ([Colors] is gradient logic, not a palette.) */
object Palette {
    /** Greys: field and swatch borders, ruler and checker backgrounds, dark text, the dark preview back. */
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)
    /** The 3D floor shadow: near-black with a blue cast. */
    val sceneShadow = Color(0xFF05070A)
    val gray100 = Color(0xFFF3F4F6)
    val gray300 = Color(0xFFD1D5DB)
    val gray400 = Color(0xFF9CA3AF)
    val gray800 = Color(0xFF1F2937)
    val gray900 = Color(0xFF111827)

    /** The canvas area around the board: dark grey. */
    val canvasBack = Color(0xFF000000)

    /** Canvas marks: base point, snap and guides, key object and deletion, free transform, ruler guides. */
    val orange = Color(0xFFEA580C)
    // The two top bar capsules and the disc of the chosen button in each; recoloring the app changes these.
    val barLight = Color(0xF2EDEDF0)
    val barLightOn = Color(0xFFFFFFFF)
    val barDark = Color(0xF23B2A22)
    val barDarkOn = Color(0xFFEA580C)
    val pink = Color(0xFFDB2777)
    val red = Color(0xFFDC2626)
    val blue = Color(0xFF2563EB)
    val cyan = Color(0xFF06B6D4)
    val cyanHalf = Color(0x8006B6D4)

    /** Canvas fills: the dim outside a crop, live paint and builder previews, the gap regions. */
    val shade = Color(0x33000000)
    val skyFill = Color(0x5538BDF8)
    val skyFaint = Color(0x2238BDF8)
    val amberFill = Color(0x88D97706)

    /** The "none" slash of the colour dock. */
    val coral = Color(0xFFD9534F)

    /** Glass bars: dark and light fills, translucent whites for rims and tracks, the ink track on light glass. */
    val glassDark = Color(0x991C1826)
    /** The layers panel's own fill: as see-through as Procreate's panel (40%), the same blur. */
    val glassPanel = Color(0x661C1826)
    val glassLight = Color(0x66FFFFFF)
    /** [glassSurface]: half see-through (white icons stay readable over a white board), and a darker one for small buttons. */
    val glassSurface = Color(0x801C1826)
    val glassSurfaceDeep = Color(0x991C1826)
    /** Dialogs, sheets and the corner panel: 70%, dense enough for body text over a white board. */
    val glassDialog = Color(0xB31C1826)
    /** A text field on dark glass: a darker well (80%) than the sheet around it, same blur and glass. */
    val glassWell = Color(0xCC15111D)
    /** Menus: denser, so their small text reads over a white board. */
    val glassMenu = Color(0xB31C1826)
    /** The frosted white behind the chosen tool on a glass surface. */
    val frost = Color(0xE6FFFFFF)
    val white12 = Color(0x1FFFFFFF)
    val white20 = Color(0x33FFFFFF)
    val white40 = Color(0x66FFFFFF)
    val white60 = Color(0x99FFFFFF)
    val white80 = Color(0xCCFFFFFF)
    val inkTrack = Color(0x241B1730)

    /** The one disc behind a chosen button: translucent white on dark glass, faint ink on light. */
    fun activeDisc(onDark: Boolean): Color = if (onDark) white20 else Soft.ink.copy(alpha = Dimens.activeInk)

    /** The layers panel's accent (the chosen row, the lit icons) and the soft tint of the current layer; the same cyan as a chosen tool. */
    val layerAccent = cyan
    val layerTint = Color(0x3306B6D4)
}
