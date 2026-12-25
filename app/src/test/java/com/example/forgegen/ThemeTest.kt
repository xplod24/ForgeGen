package com.example.forgegen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The themes (3.13.0): what is saved, the picture's colour, and that every look can be read. */
class ThemeTest {
    private val looks =
        listOf(AppConfig(themeStyle = ThemeStyle.VICE.name)) +
            ThemeElement.entries.map { AppConfig(themeStyle = ThemeStyle.ELEMENTAL.name, themeElement = it.name) } +
            ThemeHero.entries.map { AppConfig(themeStyle = ThemeStyle.ANIME_HERO.name, themeHero = it.name) }

    // Pictures of every colour: red, orange, yellow, green, cyan, blue, purple and pink ones.
    private val pictures =
        listOf(0xFFF54545, 0xFFF59D45, 0xFFF5F045, 0xFF55F545, 0xFF45F5E8, 0xFF4562F5, 0xFFA045F5, 0xFFF545B8).map {
            AppConfig(
                themeStyle = ThemeStyle.ANIME_HERO.name,
                themeHero = ThemeHero.MY_PICTURE.name,
                themePictureColor = it.toInt(),
                themePictureDim = 0,
            )
        }

    private fun every(check: (name: String, style: ForgeStyle) -> Unit) {
        for (dark in listOf(true, false)) {
            (looks + pictures).forEach { config ->
                val name = "${config.themeStyle} ${config.themeElement} ${config.themeHero} ${Integer.toHexString(
                    config.themePictureColor,
                )} dark=$dark"
                check(name, forgeStyle(config, dark, hasPicture = true))
            }
        }
        assertTrue(problems.joinToString("\n", "Hard to read:\n"), problems.isEmpty())
    }

    private fun assertContrast(
        what: String,
        least: Float,
        text: Color,
        ground: Color,
    ) {
        if (contrast(text, ground) < least) problems += "$what: ${contrast(text, ground)} < $least"
    }

    private val problems = mutableListOf<String>()

    @Test
    fun `text on the cards can be read over any part of the art, black or white`() =
        every { name, style ->
            for (behind in listOf(Color.Black, Color.White, style.solid)) {
                val card = style.colors.surface.compositeOver(behind)
                assertContrast("$name text", 4.5f, style.colors.onSurface, card)
                assertContrast("$name accent", 3f, style.colors.primary, card)
            }
            val card = style.colors.surface.compositeOver(style.solid)
            assertContrast("$name quiet text", 4.5f, style.colors.onSurfaceVariant, card)
            assertContrast("$name accent on a card", 4.5f, style.colors.primary, card)
            assertContrast("$name secondary", 4.5f, style.colors.secondary, card)
        }

    @Test
    fun `text on the solid parts can be read`() =
        every { name, style ->
            with(style.colors) {
                assertContrast("$name button", 4.5f, onPrimary, primary)
                assertContrast("$name dialogs", 7f, onSurface, surfaceContainerHigh)
                assertContrast("$name tiles", 4.5f, onSurface, surfaceVariant)
                assertContrast("$name chosen", 4.5f, onSecondaryContainer, secondaryContainer)
                assertContrast("$name screen", 7f, onBackground, style.solid)
            }
        }

    @Test
    fun `the app's own look is as it was`() {
        for (dark in listOf(true, false)) {
            val style = forgeStyle(AppConfig(), dark)
            assertEquals(forgeColorScheme(dark).background, style.colors.background)
            assertEquals(forgeColorScheme(dark).surface, style.colors.surface)
            assertNull(style.art)
            assertNull(style.cardBorder)
            assertNull(style.brandFont)
            assertTrue(!style.hasBackdrop)
        }
    }

    @Test
    fun `a picture that is not on this phone shows a hero instead`() {
        val config = AppConfig(themeStyle = ThemeStyle.ANIME_HERO.name, themeHero = ThemeHero.MY_PICTURE.name)
        assertTrue(forgeStyle(config, dark = true, hasPicture = true).ownPicture)
        val without = forgeStyle(config, dark = true, hasPicture = false)
        assertTrue(!without.ownPicture)
        assertNotNull(without.art)
    }

    @Test
    fun `unknown names fall back`() {
        assertEquals(ThemeStyle.FORGE, ThemeStyle.of("NEXT_YEAR"))
        assertEquals(ThemeElement.FIRE, ThemeElement.of(null))
        assertEquals(ThemeHero.RONIN, ThemeHero.of(""))
        assertEquals(ThemePictureDim.MAX, ThemePictureDim.of(400))
        assertEquals(0, ThemePictureDim.of(-5))
        assertEquals(ThemePictureDim.DEFAULT, ThemePictureDim.of(null))
    }

    @Test
    fun `the picture's colour is its most colourful one, not its most common`() {
        val grey = 0xFF808080.toInt()
        val skin = 0xFFE8C8B4.toInt()
        val red = 0xFFD02030.toInt()
        val pixels =
            IntArray(1000) {
                if (it < 700) {
                    grey
                } else if (it < 880) {
                    skin
                } else {
                    red
                }
            }
        val color = PictureColor.of(pixels)!!
        assertTrue(
            "red leads: ${Integer.toHexString(color)}",
            (color shr 16 and 0xFF) > 200 && (color shr 8 and 0xFF) < 110 && (color and 0xFF) < 130,
        )
        // Reds on both sides of 0 degrees are one colour, not a cyan in their middle.
        val around = PictureColor.of(IntArray(100) { if (it % 2 == 0) 0xFFFF1020.toInt() else 0xFFFF2010.toInt() })!!
        assertTrue(Integer.toHexString(around), (around shr 16 and 0xFF) > 200 && (around shr 8 and 0xFF) < 110)
        assertNull("black and white", PictureColor.of(IntArray(100) { if (it % 2 == 0) grey else -1 }))
    }
}
