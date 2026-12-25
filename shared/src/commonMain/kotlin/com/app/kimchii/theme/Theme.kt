/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.bricolage_600
import kimchii.shared.generated.resources.bricolage_800
import kimchii.shared.generated.resources.figtree_400
import kimchii.shared.generated.resources.figtree_500
import kimchii.shared.generated.resources.figtree_700
import org.jetbrains.compose.resources.Font

// ---- The palette. Screens use these names and never a colour code of their own. ----

/** Deep indigo: text and borders. */
val Ink = Color(0xFF26215C)

/** Lighter indigo: secondary text. */
val InkSoft = Color(0xFF534AB7)

/** Warm cream: the background of every screen. */
val Paper = Color(0xFFF1EFE8)

/** The accent for food and highlights. */
val Rose = Color(0xFFD4537E)

/** A rose tint: the background of a food tag. */
val RosePale = Color(0xFFF4C0D1)

/** A rose dark enough to read as small text. */
val RoseText = Color(0xFF993556)

/** Text on top of rose. */
val RoseInk = Color(0xFF4B1528)

/** The accent for travel and for the main actions. */
val Lime = Color(0xFFC0DD97)

/** Text on top of lime. */
val LimeDeep = Color(0xFF27500A)

/** Errors, leaving, deleting. */
val Danger = Color(0xFFA32D2D)

/** Thin dividers inside cards. */
val Hairline = Color(0xFFD3D1C7)

/** The inside of cards and fields. */
val CardWhite = Color(0xFFFFFFFF)

/** The hard shadow and outline of the rating stars. */
val InkBlack = Color(0xFF000000)

private val KimchiiColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = Rose,
    background = Paper,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
)

/** Bricolage Grotesque, for titles. Everything else is Figtree, which is the app's default font. */
val LocalTitleFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

/** Wraps the whole app: sets the colours and the two fonts that every screen inherits. */
@Composable
fun KimchiiTheme(content: @Composable () -> Unit) {
    val titles = FontFamily(
        Font(Res.font.bricolage_600, FontWeight.SemiBold),
        Font(Res.font.bricolage_800, FontWeight.ExtraBold)
    )
    val body = FontFamily(
        Font(Res.font.figtree_400, FontWeight.Normal),
        Font(Res.font.figtree_500, FontWeight.Medium),
        Font(Res.font.figtree_700, FontWeight.Bold)
    )
    val typography = remember(body) { Typography().withFont(body) }

    CompositionLocalProvider(LocalTitleFont provides titles) {
        MaterialTheme(colorScheme = KimchiiColors, typography = typography, content = content)
    }
}

/** A copy of Material's text styles with [font] in place of the default one. */
private fun Typography.withFont(font: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = font),
    displayMedium = displayMedium.copy(fontFamily = font),
    displaySmall = displaySmall.copy(fontFamily = font),
    headlineLarge = headlineLarge.copy(fontFamily = font),
    headlineMedium = headlineMedium.copy(fontFamily = font),
    headlineSmall = headlineSmall.copy(fontFamily = font),
    titleLarge = titleLarge.copy(fontFamily = font),
    titleMedium = titleMedium.copy(fontFamily = font),
    titleSmall = titleSmall.copy(fontFamily = font),
    // Figtree reads better without the extra letter spacing Material adds for Roboto
    bodyLarge = bodyLarge.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
    bodyMedium = bodyMedium.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
    bodySmall = bodySmall.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
    labelLarge = labelLarge.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
    labelMedium = labelMedium.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
    labelSmall = labelSmall.copy(fontFamily = font, letterSpacing = TextSizes.TrackingNone),
)
