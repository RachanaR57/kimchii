package org.app.project.theme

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

// Editorial palette
val Ink = Color(0xFF26215C)        // deep indigo — text, borders
val InkSoft = Color(0xFF534AB7)    // lighter indigo — secondary text
val Paper = Color(0xFFF1EFE8)      // warm cream — background
val Rose = Color(0xFFD4537E)       // accent — food, highlights
val RosePale = Color(0xFFF4C0D1)   // rose tint — food tag bg
val RoseText = Color(0xFF993556)   // rose dark enough to read as small text
val RoseInk = Color(0xFF4B1528)    // text on rose
val Lime = Color(0xFFC0DD97)       // accent — travel, actions
val LimeDeep = Color(0xFF27500A)   // dark lime — text on lime
val Danger = Color(0xFFA32D2D)     // errors, leaving, deleting
val Hairline = Color(0xFFD3D1C7)   // thin dividers inside cards

private val KimchiiColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = Rose,
    background = Paper,
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
)

/** Bricolage Grotesque, for titles. Everything else is Figtree, which is the app's default font. */
val LocalTitleFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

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
    bodyLarge = bodyLarge.copy(fontFamily = font, letterSpacing = bodyLarge.letterSpacing * 0),
    bodyMedium = bodyMedium.copy(fontFamily = font, letterSpacing = bodyMedium.letterSpacing * 0),
    bodySmall = bodySmall.copy(fontFamily = font, letterSpacing = bodySmall.letterSpacing * 0),
    labelLarge = labelLarge.copy(fontFamily = font, letterSpacing = labelLarge.letterSpacing * 0),
    labelMedium = labelMedium.copy(fontFamily = font, letterSpacing = labelMedium.letterSpacing * 0),
    labelSmall = labelSmall.copy(fontFamily = font, letterSpacing = labelSmall.letterSpacing * 0),
)
