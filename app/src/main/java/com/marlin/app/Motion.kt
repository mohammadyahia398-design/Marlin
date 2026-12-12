package com.marlin.app

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/** The three motions of the interface, so every sheet, panel, press and toggle moves the same way. */
fun <T> enterSpring(): FiniteAnimationSpec<T> = spring<T>(Dimens.springDamp, Dimens.springSlow)

fun <T> exitSpring(): FiniteAnimationSpec<T> = spring<T>(stiffness = Dimens.springFast)

fun <T> pressSpring(): FiniteAnimationSpec<T> = spring<T>(Dimens.springPop, Dimens.springFast)
