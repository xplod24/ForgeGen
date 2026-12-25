package com.example.forgegen

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/* ============================================================================
 * THEMES (3.13.0): what a style is made of. The colours go through Material's roles like the app's own (ForgeTheme.kt),
 * so every screen follows by itself; what Material has no role for (the art behind the screens, the gradient of the
 * main button, the cards' outline, the lettering of the name) is here and comes through LocalForgeStyle.
 *
 * A styled scheme differs from the app's own in two roles:
 * - background is transparent: the screens' Scaffolds let the art behind the navigation through (ThemeBackdrop);
 * - surface, the cards' colour, is a little see-through. Dialogs, sheets and menus use the solid surfaceContainer*.
 * ============================================================================ */

@Immutable
class ForgeStyle(
    val colors: ColorScheme,
    /** What the background is where something must be hidden behind it, and under the art while it is drawn. */
    val solid: Color,
    /** The main button and its progress; the text on it is colors.onPrimary. */
    val accent: Brush,
    /** The colours of the section labels, left to right; null: the primary colour. */
    val label: Brush? = null,
    val cardBorder: BorderStroke? = null,
    /** The lettering of "ForgeGen" on the main screen; null: the app's own. */
    val brandFont: FontFamily? = null,
    /** The scene behind the screens on the 412 x 915 sheet; null: no art. */
    val art: (DrawScope.() -> Unit)? = null,
    /** What moves over it at a time in seconds (0: the still picture). */
    val motion: (DrawScope.(time: Float) -> Unit)? = null,
    /** The user's own picture instead of [art], covered by [pictureDim] (0..1) of [solid]. */
    val ownPicture: Boolean = false,
    val pictureDim: Float = 0f,
) {
    /** There is something behind the screens, so text outside the cards needs a ground of its own (ThemedLabel). */
    val hasBackdrop: Boolean get() = art != null || ownPicture
}

val LocalForgeStyle = staticCompositionLocalOf { plainStyle(dark = true) }

/** Material's theme and what it has no place for, for the whole app (and the tests of its screens). */
@Composable
fun ForgeTheme(
    style: ForgeStyle,
    typography: Typography = forgeTypography(),
    shapes: Shapes = forgeShapes(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = style.colors, typography = typography, shapes = shapes) {
        CompositionLocalProvider(LocalForgeStyle provides style, content = content)
    }
}

private fun plainStyle(dark: Boolean): ForgeStyle {
    val colors = forgeColorScheme(dark)
    return ForgeStyle(colors = colors, solid = colors.background, accent = SolidColor(colors.primary))
}

/** The style [config] asks for, light or [dark]. [hasPicture]: the user's picture is on this phone. */
fun forgeStyle(
    config: AppConfig,
    dark: Boolean,
    hasPicture: Boolean = false,
): ForgeStyle =
    when (ThemeStyle.of(config.themeStyle)) {
        ThemeStyle.FORGE -> plainStyle(dark)
        ThemeStyle.VICE -> viceStyle(dark)
        ThemeStyle.ELEMENTAL -> elementStyle(ThemeElement.of(config.themeElement), dark)
        ThemeStyle.ANIME_HERO -> {
            val hero = ThemeHero.of(config.themeHero)
            if (hero == ThemeHero.MY_PICTURE && hasPicture) {
                pictureStyle(config.themePictureColor.takeIf { config.themeColorsFromPicture && it != 0 }, config.themePictureDim, dark)
            } else {
                heroStyle(hero, dark) // also for a picture that is not on this phone (a backup from another one)
            }
        }
    }

private val brandVice = FontFamily(Font(R.font.yellowtail))
private val brandHero = FontFamily(Font(R.font.bangers))

private fun viceStyle(dark: Boolean): ForgeStyle {
    val pink = if (dark) rgb(0xFF5FA8) else rgb(0xC2186B)
    val cyan = if (dark) rgb(0x5CE7FF) else rgb(0x00748A)
    val orange = if (dark) rgb(0xFFA860) else rgb(0xC24A0E)
    return ForgeStyle(
        colors =
            styledScheme(
                dark,
                primary = pink,
                onPrimary = if (dark) rgb(0x2E0620) else Color.White,
                secondary = cyan,
                tertiary = orange,
                tint = rgb(0x7A2FB8),
                glass = if (dark) .78f else .82f,
            ),
        solid = if (dark) rgb(0x1A0838) else rgb(0xFBE6F1),
        accent = Brush.horizontalGradient(listOf(pink, orange)),
        label = Brush.horizontalGradient(listOf(pink, cyan)),
        cardBorder = BorderStroke(1.dp, Brush.linearGradient(listOf(pink.copy(alpha = .55f), cyan.copy(alpha = .45f)))),
        brandFont = brandVice,
        art = { viceArt(dark) },
        motion = { time -> viceReflection(dark, time * .12f) },
    )
}

private class Accents(
    val primary: Int,
    val onPrimary: Int,
    val secondary: Int,
    val tertiary: Int,
    val end: Int,
    val tint: Int,
)

private fun elementStyle(
    element: ThemeElement,
    dark: Boolean,
): ForgeStyle {
    val a =
        when (element) {
            ThemeElement.FIRE ->
                if (dark) {
                    Accents(
                        0xFF7A2E,
                        0x2B0D00,
                        0xFFC04D,
                        0xFF8A80,
                        0xFFB03A,
                        0xB4431A,
                    )
                } else {
                    Accents(0xB93A0A, 0xFFFFFF, 0x8A5200, 0xB3261E, 0xB3261E, 0xC2551F)
                }
            ThemeElement.WATER ->
                if (dark) {
                    Accents(
                        0x38BDF8,
                        0x00263A,
                        0x7DE3E1,
                        0x9CC2FF,
                        0x2DD4BF,
                        0x1D74A8,
                    )
                } else {
                    Accents(0x0369A1, 0xFFFFFF, 0x0F6E68, 0x3F5FA8, 0x0F6E68, 0x2A86B8)
                }
            ThemeElement.EARTH ->
                if (dark) {
                    Accents(
                        0x9CC65B,
                        0x1A2600,
                        0xD9B778,
                        0xE0A070,
                        0xD0B45A,
                        0x5E7A36,
                    )
                } else {
                    Accents(0x456F0D, 0xFFFFFF, 0x755619, 0x8A4B20, 0x6B6414, 0x7F8F3E)
                }
            ThemeElement.AIR ->
                if (dark) {
                    Accents(
                        0xB4C6FF,
                        0x101B40,
                        0xD7E1FF,
                        0xE3D5FF,
                        0xE3D5FF,
                        0x5A6BB0,
                    )
                } else {
                    Accents(0x4059AD, 0xFFFFFF, 0x55648C, 0x74559E, 0x74559E, 0x7F92CE)
                }
        }
    val drift =
        when (element) {
            ThemeElement.FIRE -> Drift.EMBERS
            ThemeElement.WATER -> Drift.BUBBLES
            ThemeElement.EARTH -> Drift.GLOW_WORMS
            ThemeElement.AIR -> Drift.WIND
        }
    return ForgeStyle(
        colors = a.scheme(dark, glass = .86f),
        solid = if (dark) lerp(Color.Black, rgb(a.tint), .16f) else lerp(Color.White, rgb(a.tint), .10f),
        accent = Brush.horizontalGradient(listOf(rgb(a.primary), rgb(a.end))),
        art = { elementArt(element, dark) },
        motion = { time -> drift(drift, dark, time) },
    )
}

private fun heroStyle(
    hero: ThemeHero,
    dark: Boolean,
): ForgeStyle {
    val a =
        when (hero) {
            ThemeHero.STAR_MAGE ->
                if (dark) {
                    Accents(
                        0xFF8ACB,
                        0x3A0A2A,
                        0xFFE08A,
                        0xB79CFF,
                        0xB79CFF,
                        0x6A35A8,
                    )
                } else {
                    Accents(0xB5267E, 0xFFFFFF, 0x7A3E9A, 0x5E4BB0, 0x7A3E9A, 0xC05AB0)
                }
            ThemeHero.KITSUNE ->
                if (dark) {
                    Accents(
                        0xFF9D4D,
                        0x2E1200,
                        0x8FF0DC,
                        0xFFD08A,
                        0xFFC46B,
                        0x1C6B6E,
                    )
                } else {
                    Accents(0xB8430C, 0xFFFFFF, 0x0F6E68, 0x8A5200, 0x9A5B00, 0x3E9C8E)
                }
            else ->
                if (dark) {
                    Accents(
                        0xFF6B5E,
                        0x330300,
                        0xFFB9A8,
                        0xFF9FB0,
                        0xFF9A6B,
                        0x8E2A2E,
                    )
                } else {
                    Accents(0xC4202B, 0xFFFFFF, 0x8A3B2A, 0xA8325A, 0xB8430C, 0xC45A4A)
                }
        }
    val drift =
        when (hero) {
            ThemeHero.STAR_MAGE -> Drift.TWINKLE
            ThemeHero.KITSUNE -> Drift.FIREFLIES
            else -> Drift.PETALS
        }
    val primary = rgb(a.primary)
    return ForgeStyle(
        colors = a.scheme(dark, glass = if (dark) .78f else .82f),
        solid = if (dark) lerp(Color.Black, rgb(a.tint), .20f) else lerp(Color.White, rgb(a.tint), .10f),
        accent = Brush.horizontalGradient(listOf(primary, rgb(a.end))),
        cardBorder = BorderStroke(1.dp, primary.copy(alpha = .28f)),
        brandFont = brandHero,
        art = { heroArt(hero, dark) },
        motion = { time -> drift(drift, dark, time) },
    )
}

/** The user's picture: in its own colour ([seed], ARGB) or, without one, in the app's blue. */
private fun pictureStyle(
    seed: Int?,
    dimPercent: Int,
    dark: Boolean,
): ForgeStyle {
    val base = Color(seed ?: 0xFF3E80FF.toInt())
    val glass = .80f
    val solid = if (dark) lerp(Color.Black, base, .10f) else lerp(Color.White, base, .08f)
    // The picture can be of any colour, white behind a dark card included: the accents must be seen there too.
    val card = styledScheme(dark, base, base, base, base, base, glass).surface
    val worst = card.compositeOver(if (dark) Color.White else Color.Black)
    val primary = readable(base, on = card.compositeOver(solid), atWorst = worst, dark = dark)
    val secondary =
        readable(lerp(base, if (dark) Color.White else Color.Black, .35f), on = card.compositeOver(solid), atWorst = worst, dark = dark)
    return ForgeStyle(
        colors =
            styledScheme(
                dark,
                primary = primary,
                onPrimary = if (dark) lerp(Color.Black, base, .15f) else Color.White,
                secondary = secondary,
                tertiary = secondary,
                tint = base,
                glass = glass,
            ),
        solid = solid,
        accent = Brush.horizontalGradient(listOf(primary, secondary)),
        cardBorder = BorderStroke(1.dp, primary.copy(alpha = .28f)),
        brandFont = brandHero,
        ownPicture = true,
        pictureDim = dimPercent / 100f,
    )
}

private fun Accents.scheme(
    dark: Boolean,
    glass: Float,
) = styledScheme(dark, rgb(primary), rgb(onPrimary), rgb(secondary), rgb(tertiary), rgb(tint), glass)

/** Every Material role from a few accents and a [tint] that colours the greys; [glass] is how solid the cards are. */
private fun styledScheme(
    dark: Boolean,
    primary: Color,
    onPrimary: Color,
    secondary: Color,
    tertiary: Color,
    tint: Color,
    glass: Float,
): ColorScheme {
    val far = if (dark) Color.Black else Color.White
    val near = if (dark) Color.White else Color.Black

    fun grey(share: Float) = lerp(far, tint, share)
    val text = lerp(near, tint, if (dark) .06f else .14f)
    val quiet = lerp(near, tint, if (dark) .30f else .42f)
    val container = grey(if (dark) .56f else .22f)
    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = grey(.50f),
            onPrimaryContainer = text,
            secondary = secondary,
            onSecondary = grey(.20f),
            secondaryContainer = container,
            onSecondaryContainer = text,
            tertiary = tertiary,
            onTertiary = grey(.18f),
            tertiaryContainer = container,
            onTertiaryContainer = text,
            background = Color.Transparent,
            onBackground = text,
            surface = grey(.27f).copy(alpha = glass),
            onSurface = text,
            surfaceVariant = grey(.44f),
            onSurfaceVariant = quiet,
            surfaceContainerLowest = grey(.16f),
            surfaceContainerLow = grey(.27f),
            surfaceContainer = grey(.30f),
            surfaceContainerHigh = grey(.34f),
            surfaceContainerHighest = grey(.42f),
            surfaceBright = grey(.50f),
            surfaceDim = grey(.18f),
            outline = lerp(quiet, tint, .35f),
            outlineVariant = grey(.54f),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = grey(.18f),
            onPrimaryContainer = text,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = container,
            onSecondaryContainer = text,
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = container,
            onTertiaryContainer = text,
            background = Color.Transparent,
            onBackground = text,
            surface = grey(.03f).copy(alpha = glass),
            onSurface = text,
            surfaceVariant = grey(.18f),
            onSurfaceVariant = quiet,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = grey(.05f),
            surfaceContainer = grey(.08f),
            surfaceContainerHigh = grey(.11f),
            surfaceContainerHighest = grey(.17f),
            surfaceBright = Color.White,
            surfaceDim = grey(.24f),
            outline = lerp(quiet, Color.White, .25f),
            outlineVariant = grey(.30f),
        )
    }
}

/** WCAG contrast of two solid colours, 1 (the same) to 21 (black on white). */
internal fun contrast(
    a: Color,
    b: Color,
): Float {
    val light = maxOf(a.luminance(), b.luminance())
    val dark = minOf(a.luminance(), b.luminance())
    return (light + .05f) / (dark + .05f)
}

/** [color], made lighter ([dark] theme) or darker until it reads well [on] a card, and can be seen on one [atWorst]. */
internal fun readable(
    color: Color,
    on: Color,
    atWorst: Color,
    dark: Boolean,
): Color {
    var result = color
    var step = 0
    while ((contrast(result, on) < 5f || contrast(result, atWorst) < 3.1f) && step < 20) {
        result = lerp(result, if (dark) Color.White else Color.Black, .08f)
        step++
    }
    return result
}
