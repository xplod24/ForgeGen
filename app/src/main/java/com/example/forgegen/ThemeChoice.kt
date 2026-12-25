package com.example.forgegen

/* ============================================================================
 * THEMES (3.13.0): what can be chosen in Settings > Appearance > Theme.
 * Only names and rules here (no Compose, so the JVM harness runs it); the colours and the art are in ui/theme/.
 * Light or dark is AppConfig.themeMode, for every style.
 * ============================================================================ */

/** The look of the whole app. */
enum class ThemeStyle(
    val label: String,
    val about: String,
) {
    FORGE("Forge", "Plain and quiet"),
    VICE("Vice", "Neon sunset over the coast"),
    ELEMENTAL("Elemental", "Fire, water, earth or air"),
    ANIME_HERO("AnimeHero", "A hero or your own picture"),
    ;

    companion object {
        /** The saved style; an unknown name (e.g. from a newer version) is the app's own look. */
        fun of(name: String?): ThemeStyle = entries.firstOrNull { it.name == name } ?: FORGE
    }
}

/** Elemental's four looks. */
enum class ThemeElement(
    val label: String,
) {
    FIRE("Fire"),
    WATER("Water"),
    EARTH("Earth"),
    AIR("Air"),
    ;

    companion object {
        fun of(name: String?): ThemeElement = entries.firstOrNull { it.name == name } ?: FIRE
    }
}

/** AnimeHero's wallpapers: three original characters drawn for ForgeGen, or a picture of the user's. */
enum class ThemeHero(
    val label: String,
) {
    RONIN("Ronin"),
    STAR_MAGE("Star Mage"),
    KITSUNE("Kitsune"),
    MY_PICTURE("My Picture"),
    ;

    companion object {
        fun of(name: String?): ThemeHero = entries.firstOrNull { it.name == name } ?: RONIN
    }
}

/** AnimeHero with the user's own picture behind the screens (it may still be missing on this phone). */
val AppConfig.wantsOwnPicture: Boolean
    get() = ThemeStyle.of(themeStyle) == ThemeStyle.ANIME_HERO && ThemeHero.of(themeHero) == ThemeHero.MY_PICTURE

/** How much of the user's picture the theme covers, in percent (AppConfig.themePictureDim). */
object ThemePictureDim {
    const val DEFAULT = 35
    const val MAX = 80

    fun of(saved: Int?): Int = (saved ?: DEFAULT).coerceIn(0, MAX)
}

/** The colour that stands for a picture, for a theme in its colours: found from its pixels, without Android. */
object PictureColor {
    // Hues are gathered in buckets of 15 degrees; a skin tone and a grey wall should not win over a hero's red cloak.
    private const val BUCKETS = 24

    /**
     * The strongest hue of [pixels] (ARGB) as an ARGB colour of a full, readable tone; null for a picture without
     * colours (black and white). Each pixel counts by how colourful it is, not only by how often its hue comes.
     */
    fun of(pixels: IntArray): Int? {
        val weight = DoubleArray(BUCKETS)
        val x = DoubleArray(BUCKETS)
        val y = DoubleArray(BUCKETS)
        for (p in pixels) {
            val r = (p shr 16 and 0xFF) / 255.0
            val g = (p shr 8 and 0xFF) / 255.0
            val b = (p and 0xFF) / 255.0
            val max = maxOf(r, g, b)
            val delta = max - minOf(r, g, b)
            if (max < 0.12 || delta < 0.08) continue // nearly black or grey
            val hue = hue(r, g, b, max, delta)
            val saturation = delta / max
            val w = saturation * saturation * max
            val bucket = (hue / 360.0 * BUCKETS).toInt().coerceIn(0, BUCKETS - 1)
            weight[bucket] += w
            x[bucket] += Math.cos(Math.toRadians(hue)) * w
            y[bucket] += Math.sin(Math.toRadians(hue)) * w
        }
        // A hue on the border of two buckets counts with its neighbours.
        val best = (0 until BUCKETS).maxByOrNull { weight[it] + (weight[(it + 1) % BUCKETS] + weight[(it + BUCKETS - 1) % BUCKETS]) / 2 }!!
        if (weight[best] <= pixels.size * 0.0005) return null
        val hue = (Math.toDegrees(Math.atan2(y[best], x[best])) + 360.0) % 360.0
        return hsv(hue, 0.72, 0.96)
    }

    private fun hue(
        r: Double,
        g: Double,
        b: Double,
        max: Double,
        delta: Double,
    ): Double {
        val h =
            when (max) {
                r -> (g - b) / delta
                g -> (b - r) / delta + 2
                else -> (r - g) / delta + 4
            }
        return (h * 60 + 360) % 360
    }

    private fun hsv(
        hue: Double,
        saturation: Double,
        value: Double,
    ): Int {
        fun channel(n: Int): Int {
            val k = (n + hue / 60) % 6
            return ((value - value * saturation * maxOf(0.0, minOf(k, 4 - k, 1.0))) * 255 + 0.5).toInt()
        }
        return (0xFF shl 24) or (channel(5) shl 16) or (channel(3) shl 8) or channel(1)
    }
}
