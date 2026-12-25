@file:Suppress("ktlint:standard:max-line-length") // the characters' outlines are long strings

package com.example.forgegen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/* ============================================================================
 * THEME ART (3.13.0): the backdrops of Vice, Elemental and AnimeHero, drawn by code.
 * Everything here was drawn for ForgeGen: no logos, no characters and no pictures of anybody else's.
 * Each scene is drawn on a sheet of 412 x 915 (a phone in dp); [scene] scales it to cover the real screen, holding on
 * to the bottom edge, where the scenes stand.
 * ============================================================================ */

internal const val SHEET_W = 412f
internal const val SHEET_H = 915f

/** Draws [art] on the 412 x 915 sheet, scaled to cover the whole area (cut at the top or the sides). */
internal fun DrawScope.scene(art: DrawScope.() -> Unit) {
    val scale = maxOf(size.width / SHEET_W, size.height / SHEET_H)
    withTransform({
        translate((size.width - SHEET_W * scale) / 2, size.height - SHEET_H * scale)
        scale(scale, scale, Offset.Zero)
    }) { art() }
}

internal fun rgb(value: Int): Color = Color(0xFF000000L or value.toLong())

/** The same numbers in the same order every time: the art must not change between two frames. */
internal class Dice(
    seed: Int,
) {
    private var state = seed.toLong()

    operator fun invoke(): Float {
        state = (state * 1103515245L + 12345L) and 0x7fffffffL
        return state / 0x7fffffff.toFloat()
    }
}

private fun vertical(
    from: Float,
    to: Float,
    vararg stops: Pair<Float, Int>,
) = Brush.verticalGradient(*stops.map { it.first to rgb(it.second) }.toTypedArray(), startY = from, endY = to)

private fun DrawScope.sheet(brush: Brush) = drawRect(brush, Offset(-SHEET_W, -SHEET_H), Size(SHEET_W * 3, SHEET_H * 2))

// Parsed once: the characters are drawn again whenever the theme is.
private val parsedPaths = HashMap<String, Path>()

private fun shape(data: String): Path = parsedPaths.getOrPut(data) { PathParser().parsePathString(data).toPath() }

private fun DrawScope.fill(
    data: String,
    color: Color,
) = drawPath(shape(data), color)

private fun DrawScope.line(
    data: String,
    color: Color,
    width: Float,
) = drawPath(shape(data), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

private fun DrawScope.placed(
    x: Float,
    y: Float,
    scale: Float,
    draw: DrawScope.() -> Unit,
) = withTransform({
    translate(x, y)
    scale(scale, scale, Offset.Zero)
}) { draw() }

/* ---------------------------------------------------------------------------
 * Vice: a sunset over a city by the sea (by day a pastel beach)
 * --------------------------------------------------------------------------- */

internal const val VICE_HORIZON = 585f
internal val VICE_SUN = Offset(230f, 470f)

internal fun DrawScope.viceArt(dark: Boolean) {
    val horizon = VICE_HORIZON
    val sun = VICE_SUN
    val radius = 118f
    sheet(
        if (dark) {
            vertical(0f, horizon, 0f to 0x0D0630, .35f to 0x32106A, .62f to 0x8A1E8E, .84f to 0xF0407F, 1f to 0xFF9A5E)
        } else {
            vertical(0f, horizon, 0f to 0x8FD9F2, .4f to 0xC7E6F7, .68f to 0xFFD0E4, 1f to 0xFFC59E)
        },
    )
    if (dark) {
        val dice = Dice(7)
        repeat(70) {
            val y = dice() * 300
            val alpha = (.7f - .6f * y / 300) * dice()
            drawCircle(Color.White.copy(alpha = alpha.coerceIn(0f, 1f)), dice() * 1.1f + .3f, Offset(dice() * SHEET_W, y))
        }
    }

    // The sun, cut by slits that grow towards the water.
    val disc =
        Path().apply {
            addOval(
                androidx.compose.ui.geometry
                    .Rect(sun, radius),
            )
        }
    val glow =
        if (dark) {
            vertical(sun.y - radius, sun.y + radius, 0f to 0xFFE37A, .5f to 0xFF8F6B, 1f to 0xFF3D87)
        } else {
            vertical(
                sun.y - radius,
                sun.y + radius,
                0f to 0xFFF3C4,
                1f to 0xFF9FB8,
            )
        }
    clipPath(disc) {
        var top = sun.y - radius
        listOf(14f to 4f, 34f to 6f, 55f to 8f, 77f to 10f, 99f to 13f).forEach { (offset, height) ->
            drawRect(glow, Offset(sun.x - radius, top), Size(radius * 2, sun.y + offset - top))
            top = sun.y + offset + height
        }
        drawRect(glow, Offset(sun.x - radius, top), Size(radius * 2, sun.y + radius - top))
    }
    drawRect(
        Brush.radialGradient(
            .35f to (if (dark) Color(0x59FF7878) else Color(0x80FFDCBE)),
            1f to Color(0x00FF7878),
            center = sun,
            radius = radius * 2.3f,
        ),
        Offset(-SHEET_W, 0f),
        Size(SHEET_W * 3, horizon),
        blendMode = if (dark) BlendMode.Screen else BlendMode.SrcOver,
    )

    // The skyline with a few lit windows.
    val dice = Dice(21)
    var x = -90f
    while (x < SHEET_W + 90) {
        val width = 16 + dice() * 26
        val height = 26 + dice() * dice() * 120
        val house = if (dark) rgb(0x3A0F5E) else rgb(0xE79CC0)
        drawRect(house, Offset(x, horizon - height), Size(width, height))
        if (dice() > .7f) drawRect(house, Offset(x + width / 2 - 1, horizon - height - 16), Size(2f, 16f))
        var windowY = horizon - height + 6
        while (windowY < horizon - 6) {
            var windowX = x + 4
            while (windowX < x + width - 4) {
                if (dice() > .62f) {
                    val light =
                        when {
                            !dark -> Color(0xA6FFFFFF)
                            dice() > .5f -> Color(0xBF4FE7FF)
                            else -> Color(0xBFFFAAD7)
                        }
                    drawRect(light, Offset(windowX, windowY), Size(2.6f, 3.4f))
                }
                windowX += 7
            }
            windowY += 8
        }
        x += width + dice() * 3
    }

    // The sea.
    drawRect(
        if (dark) {
            vertical(horizon, SHEET_H, 0f to 0x7A1B78, .25f to 0x3A0F63, 1f to 0x0B0428)
        } else {
            vertical(
                horizon,
                SHEET_H,
                0f to 0xFFC9D8,
                .3f to 0x9FE3E6,
                1f to 0x5CC7D6,
            )
        },
        Offset(-SHEET_W, horizon),
        Size(SHEET_W * 3, SHEET_H - horizon),
    )

    palm(38f, 960f, 470f, 34f, if (dark) rgb(0x0E0326) else rgb(0x2C7F8C), 1.35f)
    palm(392f, 950f, 330f, -26f, if (dark) rgb(0x160536) else rgb(0x3E97A2), 1f)
    palm(356f, 940f, 235f, 14f, if (dark) rgb(0x1D0843) else rgb(0x58ABB3), .72f)
}

/** The sun's path on the water; [phase] (0..1, still: 0) lets it glitter. */
internal fun DrawScope.viceReflection(
    dark: Boolean,
    phase: Float,
) {
    val dice = Dice(5)
    repeat(46) { i ->
        val t = i / 46f
        val y = VICE_HORIZON + 3 + t * t * 250
        val sway = sin((phase + i * .137f) * 2 * PI).toFloat()
        val width = (150 - 90 * t) * (.35f + dice() * .8f) * (1 + .18f * sway)
        val offset = (dice() - .5f) * 60 * (.4f + t)
        val color =
            if (dark) {
                Color(1f, (130 - 60 * t) / 255, (130 + 20 * t) / 255, (.75f * (1 - t) + .05f) * (1 + .15f * sway).coerceAtMost(1f))
            } else {
                Color.White.copy(alpha = .7f * (1 - t) + .08f)
            }
        drawRect(color, Offset(VICE_SUN.x + offset - width / 2, y), Size(width, 1.4f + t * 2.6f))
    }
}

private val FRONDS =
    listOf(
        -172 to 1f,
        -150 to 1.08f,
        -126 to 1f,
        -98 to .8f,
        -66 to .85f,
        -40 to 1.05f,
        -16 to 1.08f,
        8 to .92f,
        165 to .86f,
    )

private fun DrawScope.palm(
    x: Float,
    y: Float,
    height: Float,
    lean: Float,
    color: Color,
    scale: Float,
) {
    val top = Offset(x + lean, y - height)
    drawPath(
        Path().apply {
            moveTo(x - 7 * scale, y)
            quadraticTo(x + lean * .15f - 4 * scale, y - height * .55f, top.x - 2.5f * scale, top.y)
            lineTo(top.x + 2.5f * scale, top.y)
            quadraticTo(x + lean * .25f + 5 * scale, y - height * .5f, x + 8 * scale, y)
            close()
        },
        color,
    )
    // One path for all leaves of a width: far fewer draw calls than a line for each leaf.
    val leaves = Array(4) { Path() }
    val ribs = Path()
    for ((angle, length) in FRONDS) {
        val l = 92 * scale * length
        val a = angle * PI.toFloat() / 180
        val end = Offset(top.x + cos(a) * l, top.y + sin(a) * l * .62f + l * .42f)
        val bend = Offset(top.x + cos(a) * l * .62f, top.y + sin(a) * l * .85f - l * .1f)
        ribs.moveTo(top.x, top.y)
        ribs.quadraticTo(bend.x, bend.y, end.x, end.y)
        val count = 26
        for (i in 1..count) {
            val t = i / count.toFloat()
            val px = (1 - t) * (1 - t) * top.x + 2 * (1 - t) * t * bend.x + t * t * end.x
            val py = (1 - t) * (1 - t) * top.y + 2 * (1 - t) * t * bend.y + t * t * end.y
            val dx = 2 * (1 - t) * (bend.x - top.x) + 2 * t * (end.x - bend.x)
            val dy = 2 * (1 - t) * (bend.y - top.y) + 2 * t * (end.y - bend.y)
            val n = hypot(dx, dy)
            val ux = dx / n
            val uy = dy / n
            val leaf = 26 * scale * sin(PI.toFloat() * min(1f, t * .9f + .12f))
            val path = leaves[(t * 3.99f).toInt()]
            for (side in intArrayOf(1, -1)) {
                path.moveTo(px, py)
                path.quadraticTo(
                    px + ux * leaf * .5f - uy * side * leaf * .45f,
                    py + uy * leaf * .5f + ux * side * leaf * .45f + 2,
                    px + ux * leaf * .62f - uy * side * leaf * .62f,
                    py + uy * leaf * .62f + ux * side * leaf * .62f + leaf * .42f,
                )
            }
        }
    }
    leaves.forEachIndexed { i, path -> drawPath(path, color, style = Stroke(2.4f * scale * (1 - (i + .5f) / 4 * .5f))) }
    drawPath(ribs, color, style = Stroke(2.6f * scale))
}

/* ---------------------------------------------------------------------------
 * Elemental: one quiet motif at the bottom for each element
 * --------------------------------------------------------------------------- */

internal fun DrawScope.elementArt(
    element: ThemeElement,
    dark: Boolean,
) = when (element) {
    ThemeElement.FIRE -> fireArt(dark)
    ThemeElement.WATER -> waterArt(dark)
    ThemeElement.EARTH -> earthArt(dark)
    ThemeElement.AIR -> airArt(dark)
}

private fun DrawScope.fireArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x120605, .6f to 0x2A0B07, 1f to 0x5A1508)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xFFF4EC,
                .6f to 0xFFE1CF,
                1f to 0xFFC19E,
            )
        },
    )
    val colors =
        if (dark) {
            listOf(
                0x4A1108,
                0x7A1E0A,
                0xB8330C,
                0xF0641A,
                0xFFB03A,
            )
        } else {
            listOf(0xFFD3B5, 0xFFB98F, 0xFF9A66, 0xFF7A3D, 0xFFC24D)
        }
    val dice = Dice(3)
    colors.forEachIndexed { i, color ->
        val count = 6 + i
        val width = SHEET_W / count
        // Two tongues more on each side, for screens wider than the sheet.
        for (k in -2 until count + 2) {
            val x = (k + .5f) * width + (dice() - .5f) * 30
            flame(x, SHEET_H + 10, width * 1.75f, (330 - i * 58) * (.62f + dice() * .5f), rgb(color), (dice() - .5f) * 46)
        }
    }
}

private fun DrawScope.flame(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    color: Color,
    lean: Float,
) = drawPath(
    Path().apply {
        moveTo(x - width / 2, y)
        cubicTo(x - width * .62f, y - height * .38f, x - width * .12f + lean * .3f, y - height * .45f, x + lean, y - height)
        cubicTo(x + width * .1f + lean * .5f, y - height * .62f, x + width * .66f, y - height * .42f, x + width / 2, y)
        close()
    },
    color,
)

private fun DrawScope.waterArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x03101C, .6f to 0x052338, 1f to 0x07395A)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xF1FAFF,
                .6f to 0xD8F0FB,
                1f to 0xB5E2F5,
            )
        },
    )
    val colors =
        if (dark) {
            listOf(
                0x06304B,
                0x08466B,
                0x0B628F,
                0x1286B5,
                0x2BB3DB,
            )
        } else {
            listOf(0xBDE6F7, 0x97D7F1, 0x6BC4E8, 0x3EADDC, 0x1C93C8)
        }
    colors.forEachIndexed { i, color ->
        val y = SHEET_H - 300 + i * 56
        val height = 20 - i * 1.5f
        val length = 300f - i * 22
        val phase = i * 1.4f + .4f
        drawPath(
            Path().apply {
                moveTo(-SHEET_W, SHEET_H)
                var x = -SHEET_W
                while (x <= SHEET_W * 2) {
                    lineTo(
                        x,
                        y + sin(x / length * 2 * PI.toFloat() + phase) * height + sin(x / length * 4.4f + phase * 1.7f) * height * .35f,
                    )
                    x += 6
                }
                lineTo(SHEET_W * 2, SHEET_H)
                close()
            },
            rgb(color),
        )
    }
}

private fun DrawScope.earthArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x0B0F08, .6f to 0x161D0F, 1f to 0x26301A)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xFBF8EF,
                .6f to 0xF0EAD6,
                1f to 0xDDD5B4,
            )
        },
    )
    val colors =
        (
            if (dark) {
                listOf(
                    0x1E2816,
                    0x2A381D,
                    0x394C24,
                    0x4E662C,
                    0x2B2416,
                )
            } else {
                listOf(0xDCDDB8, 0xC3CD97, 0xA3B774, 0x7F9C55, 0xA98A5B)
            }
        ).map(::rgb)
    val dice = Dice(9)
    hill(colors[0], 0f to 640f, 90f to 585f, 190f to 650f, 300f to 560f, 412f to 630f)
    hill(colors[1], 0f to 700f, 120f to 660f, 230f to 710f, 330f to 650f, 412f to 700f)
    repeat(16) { pine(dice() * SHEET_W, 725 + dice() * 14, 34 + dice() * 34, colors[1]) }
    hill(colors[2], 0f to 745f, 110f to 770f, 240f to 725f, 412f to 775f)
    repeat(9) { pine(dice() * SHEET_W, 785 + dice() * 16, 52 + dice() * 46, colors[2]) }
    hill(colors[3], 0f to 820f, 160f to 790f, 290f to 830f, 412f to 800f)
    hill(colors[4], 0f to 872f, 140f to 858f, 290f to 880f, 412f to 862f)
}

private fun DrawScope.hill(
    color: Color,
    vararg points: Pair<Float, Float>,
) = drawPath(
    Path().apply {
        moveTo(-SHEET_W, SHEET_H)
        lineTo(-SHEET_W, points.first().second)
        lineTo(points.first().first, points.first().second)
        points.toList().zipWithNext { (x0, y0), (x1, y1) ->
            val middle = (x0 + x1) / 2
            cubicTo(middle, y0, middle, y1, x1, y1)
        }
        lineTo(SHEET_W * 2, points.last().second)
        lineTo(SHEET_W * 2, SHEET_H)
        close()
    },
    color,
)

private fun DrawScope.pine(
    x: Float,
    y: Float,
    height: Float,
    color: Color,
) = drawPath(
    Path().apply {
        repeat(4) { i ->
            val width = height * (.16f + .1f * i)
            val top = y - height + height * .2f * i
            moveTo(x, top)
            lineTo(x - width, top + height * .36f)
            lineTo(x + width, top + height * .36f)
            close()
        }
        addRect(
            androidx.compose.ui.geometry
                .Rect(x - height * .03f, y - height * .06f, x + height * .03f, y + height * .04f),
        )
    },
    color,
)

private fun DrawScope.airArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x0B0D16, .6f to 0x171B2C, 1f to 0x2A3150)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xFFFFFF,
                .6f to 0xF0F4FD,
                1f to 0xD9E3F8,
            )
        },
    )
    val color = if (dark) rgb(0xBECDFF) else rgb(0x5A73BE)
    swirl(-20f, 520f, 250f, 30f, 1, color.copy(alpha = .30f), 2.4f)
    swirl(430f, 585f, 230f, 24f, -1, color.copy(alpha = .24f), 2f)
    swirl(-20f, 655f, 300f, 36f, 1, color.copy(alpha = .40f), 2.8f)
    swirl(430f, 730f, 300f, 34f, -1, color.copy(alpha = .36f), 2.6f)
    swirl(-20f, 800f, 210f, 26f, 1, color.copy(alpha = .46f), 3f)
    swirl(430f, 858f, 170f, 22f, -1, color.copy(alpha = .42f), 2.6f)
}

private fun DrawScope.swirl(
    x: Float,
    y: Float,
    length: Float,
    radius: Float,
    direction: Int,
    color: Color,
    width: Float,
) = drawPath(
    Path().apply {
        moveTo(x - direction * SHEET_W, y)
        lineTo(x, y)
        cubicTo(x + length * .35f * direction, y - 22, x + length * .7f * direction, y + 20, x + length * direction, y)
        for (i in 0..30) {
            val q = i / 30f
            val angle = PI.toFloat() / 2 - direction * q * PI.toFloat() * 1.75f
            val r = radius * (1 - q * .62f)
            lineTo(x + length * direction + cos(angle) * r, y - radius + (radius - r) * .35f + sin(angle) * r)
        }
    },
    color,
    style = Stroke(width, cap = StrokeCap.Round),
)

/* ---------------------------------------------------------------------------
 * AnimeHero: three characters of ForgeGen's own
 * --------------------------------------------------------------------------- */

internal fun DrawScope.heroArt(
    hero: ThemeHero,
    dark: Boolean,
) = when (hero) {
    ThemeHero.STAR_MAGE -> mageArt(dark)
    ThemeHero.KITSUNE -> kitsuneArt(dark)
    else -> roninArt(dark)
}

private fun DrawScope.roninArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x14080C, .55f to 0x3A0F16, 1f to 0x7A1B1F)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xFFF7EE,
                .6f to 0xFDE3D2,
                1f to 0xF6BFA8,
            )
        },
    )
    drawCircle(
        if (dark) vertical(300f, 640f, 0f to 0xFF5A4A, 1f to 0xC81E2E) else vertical(300f, 640f, 0f to 0xF4604F, 1f to 0xE03A3E),
        164f,
        Offset(214f, 470f),
    )
    fill(
        "M-412,700 L0,700 L70,610 L120,660 L200,580 L290,680 L350,620 L412,690 L824,690 L824,915 L-412,915 Z",
        if (dark) rgb(0x4A1219) else rgb(0xF2A892),
    )
    val ink = if (dark) rgb(0x0C0407) else rgb(0x3A1418)
    val red = if (dark) rgb(0xE8483F) else rgb(0xC4202B)
    fill("M-412,800 L0,800 C90,742 170,752 250,756 C330,762 380,740 412,752 L824,752 L824,915 L-412,915 Z", ink)
    placed(122f, 408f, .92f) {
        fill("M66,196 L-24,250 L-20,258 L74,212 Z", ink) // the scabbard
        fill("M92,40 C74,22 50,30 26,14 C36,34 28,44 6,44 C28,56 30,64 18,80 C44,74 66,72 90,62 Z", ink)
        fill(
            "M72,202 L150,202 C164,250 176,310 190,366 C172,374 150,374 134,368 C130,330 124,296 112,262 C104,298 96,334 90,370 C70,376 46,374 28,366 C44,310 60,252 72,202 Z",
            ink,
        )
        fill("M52,370 L88,372 L86,384 L46,384 Z M136,370 L172,370 L180,384 L136,384 Z", ink)
        fill("M102,78 L120,78 L122,96 L100,96 Z", ink)
        fill("M78,98 C94,88 128,88 142,98 C150,122 150,150 146,178 L150,206 L72,206 L76,176 C70,150 72,122 78,98 Z", ink)
        fill(
            "M80,98 C62,112 46,146 34,184 L70,200 C80,176 88,146 92,120 Z M140,98 C160,110 176,136 192,162 L164,186 C150,166 140,146 132,122 Z",
            ink,
        )
        fill("M88,52 C88,34 132,34 132,54 C132,70 124,84 112,86 C98,86 88,70 88,52 Z", ink)
        fill(
            "M82,64 C76,40 92,22 110,26 L106,14 L118,26 L128,16 L128,32 L142,30 L134,44 L144,54 L134,58 L136,74 L126,62 L118,72 L112,60 L102,74 L98,62 L90,78 Z",
            ink,
        )
        fill(
            "M88,86 C58,74 30,100 -16,82 C8,104 -8,118 -52,116 C-8,134 46,124 94,106 Z M86,94 C60,96 42,122 2,130 C34,136 66,124 92,108 Z",
            if (dark) rgb(0xFFD9C7) else rgb(0xFFF1E6),
        )
        fill("M72,196 L150,196 L152,212 L70,212 Z", red)
        fill("M176,170 C184,164 194,168 194,176 C194,184 184,188 178,184 Z", ink)
        fill("M186,168 C232,160 288,136 330,104 C296,146 240,176 190,180 Z", if (dark) rgb(0xFFE9DC) else rgb(0xFFF8F2))
        fill("M184,162 L194,160 L198,184 L188,186 Z", red)
        line("M112,262 C108,236 108,222 110,212", if (dark) rgb(0x3A1016) else rgb(0x6A2A2E), 2f)
    }
    placed(0f, 58f, 1f) { cherryBranch(dark) } // under the top bar
}

private fun DrawScope.cherryBranch(dark: Boolean) {
    line(
        "M620,30 L430,40 C360,70 330,60 290,96 M350,66 C330,40 306,40 296,22 M330,72 C322,100 300,120 296,140",
        if (dark) rgb(0x2A0D13) else rgb(0x4A2024),
        5f,
    )
    val flowers = (if (dark) listOf(0xFF9FB0, 0xFF7F98, 0xFFC4CE) else listOf(0xFF9DB2, 0xFF7C98, 0xFFD2DC)).map(::rgb)
    val dice = Dice(12)
    for ((x, y) in listOf(
        290 to 96,
        296 to 22,
        296 to 140,
        318 to 82,
        342 to 64,
        372 to 60,
        312 to 40,
        308 to 118,
        330 to 46,
        398 to 50,
        300 to 70,
    )) {
        repeat(5) { k ->
            val angle = dice() * 6.3f
            val away = dice() * 11
            drawCircle(flowers[k % 3], 4 + dice() * 5, Offset(x + cos(angle) * away, y + sin(angle) * away))
        }
    }
}

private fun DrawScope.mageArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x120A2E, .5f to 0x3B1C6E, 1f to 0x8E3E9C)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xF7F2FF,
                .5f to 0xFBE0F3,
                1f to 0xFFC2DF,
            )
        },
    )
    val moon = if (dark) rgb(0xFFF0B8) else rgb(0xFFD877)
    drawPath(
        Path.combine(
            PathOperation.Difference,
            Path().apply {
                addOval(
                    androidx.compose.ui.geometry
                        .Rect(Offset(196f, 440f), 156f),
                )
            },
            Path().apply {
                addOval(
                    androidx.compose.ui.geometry
                        .Rect(Offset(250f, 396f), 140f),
                )
            },
        ),
        moon,
    )
    val far = if (dark) rgb(0x5B2A86) else rgb(0xFFD9EC)
    val near = if (dark) rgb(0x7A3A9E) else rgb(0xFFFFFF)
    listOf(-190f, 20f, 250f, 460f).forEach { cloud(it, 806f, 1.4f, far) }
    listOf(-150f, 100f, 330f, 560f).forEach { cloud(it, 868f, 1.6f, near) }
    val ink = if (dark) rgb(0x1B0D3A) else rgb(0x7A3E9A)
    val hair = if (dark) rgb(0x2B1558) else rgb(0x9A5BC0)
    val pink = if (dark) rgb(0xFF86C8) else rgb(0xFF6DB6)
    val pale = if (dark) rgb(0xFFD0EA) else rgb(0xFFF4FA)
    placed(96f, 452f, 1.12f) {
        fill(
            "M84,50 C46,22 14,50 16,104 C18,150 2,186 -20,206 C6,204 30,192 42,168 C42,186 34,200 26,212 C56,198 72,152 66,112 C64,88 74,74 92,66 Z M126,50 C164,22 196,50 194,104 C192,150 208,186 230,206 C204,204 180,192 168,168 C168,186 176,200 184,212 C154,198 138,152 144,112 C146,88 136,74 118,66 Z",
            hair,
        )
        fill(
            "M84,196 L100,196 C100,226 98,248 98,272 L84,272 C82,248 82,226 84,196 Z M110,196 L126,196 C130,220 138,240 146,262 L133,268 C122,244 114,224 110,196 Z",
            ink,
        )
        fill(
            "M81,262 L101,262 L101,304 L76,304 C76,296 82,292 82,284 Z M129,262 L149,254 C156,268 160,282 170,292 L148,304 C142,290 134,276 129,262 Z",
            pink,
        )
        fill(
            "M42,188 C52,196 60,186 68,196 C78,188 84,200 94,192 C100,200 110,200 116,192 C126,200 132,188 142,196 C150,186 158,196 168,188 L172,200 C160,208 152,198 142,207 C132,199 126,211 116,203 C110,211 100,211 94,203 C84,211 78,199 68,207 C60,198 50,208 38,200 Z",
            pale,
        )
        fill(
            "M94,130 L116,130 C136,142 158,164 168,188 C158,196 150,186 142,196 C132,188 126,200 116,192 C110,200 100,200 94,192 C84,200 78,188 68,196 C60,186 52,196 42,188 C52,164 74,142 94,130 Z",
            ink,
        )
        fill(
            "M78,112 C64,128 56,142 58,160 L68,162 C70,146 78,134 90,120 Z M132,110 C146,100 156,84 160,62 L171,66 C168,92 156,112 138,124 Z",
            ink,
        )
        fill("M94,90 L116,90 L120,104 L114,134 L96,134 L90,104 Z", ink)
        fill("M92,98 C76,90 66,104 74,116 C82,122 92,116 94,108 Z M118,98 C134,90 144,104 136,116 C128,122 118,116 116,108 Z", pale)
        fill("M80,56 C80,32 130,32 130,56 C130,76 120,90 105,92 C90,90 80,76 80,56 Z", ink)
        fill(
            "M78,60 C72,34 92,22 105,22 C118,22 138,34 132,60 C126,50 122,48 118,44 C116,54 108,56 104,46 C100,58 92,58 92,46 C88,50 82,54 78,60 Z",
            hair,
        )
        fill("M76,44 C62,30 56,34 58,48 C60,58 70,56 78,50 Z M134,44 C148,30 154,34 152,48 C150,58 140,56 132,50 Z", pink)
        fill(
            "M105,104 C92,92 80,98 84,110 C90,116 100,112 105,106 C110,112 120,116 126,110 C130,98 118,92 105,104 Z M103,108 L94,134 L102,128 L105,112 L108,128 L116,134 L107,108 Z",
            pink,
        )
        fill("M143,146 L176,-26 L181,-25 L148,147 Z", pale)
        line("M158,-40 A22,22 0 1 1 200,-34", pink, 5f)
        star(Offset(180f, -46f), 17f, moon)
    }
}

private fun DrawScope.cloud(
    x: Float,
    y: Float,
    scale: Float,
    color: Color,
) {
    listOf(Triple(0, 0, 38), Triple(36, -12, 46), Triple(82, 2, 40), Triple(116, 10, 28), Triple(-30, 12, 26)).forEach { (dx, dy, r) ->
        drawCircle(color, r * scale, Offset(x + dx * scale, y + dy * scale))
    }
    drawRect(color, Offset(x - 30 * scale, y + 10 * scale), Size(146 * scale, 90 * scale))
}

internal fun DrawScope.star(
    center: Offset,
    radius: Float,
    color: Color,
    points: Int = 5,
    inner: Float = .45f,
) = drawPath(
    Path().apply {
        for (i in 0 until points * 2) {
            val angle = -PI.toFloat() / 2 + i * PI.toFloat() / points
            val r = if (i % 2 == 0) radius else radius * inner
            val x = center.x + cos(angle) * r
            val y = center.y + sin(angle) * r
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    },
    color,
)

private fun DrawScope.kitsuneArt(dark: Boolean) {
    sheet(
        if (dark) {
            vertical(0f, SHEET_H, 0f to 0x061417, .55f to 0x0C2F33, 1f to 0x17555A)
        } else {
            vertical(
                0f,
                SHEET_H,
                0f to 0xF4FBF8,
                .6f to 0xD6F0E8,
                1f to 0xA9DDD3,
            )
        },
    )
    drawCircle(if (dark) rgb(0xF6F1D5) else Color.White, 120f, Offset(206f, 350f))
    if (dark) {
        listOf(Triple(170f, 320f, 20f), Triple(230f, 380f, 28f), Triple(240f, 300f, 13f)).forEach { (x, y, r) ->
            drawCircle(Color(0x1A061417), r, Offset(x, y))
        }
    }
    val gate = if (dark) rgb(0xC5402F) else rgb(0xE1553F)
    val gateDark = if (dark) rgb(0x7E241B) else rgb(0xB63A2B)
    fill("M36,392 C140,416 272,416 376,392 L380,416 C272,440 140,440 32,416 Z", gateDark)
    fill("M50,424 C150,440 262,440 362,424 L362,442 C262,456 150,456 50,442 Z", gate)
    fill("M84,430 L108,430 L100,800 L68,800 Z M304,430 L328,430 L344,800 L312,800 Z M66,486 L346,486 L346,506 L66,506 Z", gate)
    fill("M192,440 L220,440 L220,486 L192,486 Z", gateDark)
    fill(
        "M-412,800 L0,800 C100,772 180,790 240,786 C320,780 370,792 412,778 L824,778 L824,915 L-412,915 Z",
        if (dark) rgb(0x04100F) else rgb(0x2E6A62),
    )
    val hair = if (dark) rgb(0x0A1F22) else rgb(0x1F4B48)
    val white = if (dark) rgb(0xFFF6E6) else Color.White
    val fur = if (dark) rgb(0xFF9D4D) else rgb(0xFF8A3D)
    placed(120f, 478f, .92f) {
        fill(
            "M92,250 C40,240 -30,190 -52,96 C-62,60 -40,52 -30,82 C-10,140 40,190 100,214 Z M94,244 C60,214 10,140 14,48 C14,14 38,14 38,46 C40,110 70,170 108,206 Z",
            fur,
        )
        fill(
            "M100,236 C84,190 66,110 96,22 C106,-10 128,-2 120,30 C106,90 112,150 124,202 Z M112,236 C128,190 160,120 196,46 C212,18 232,32 218,60 C190,120 164,170 130,212 Z M116,248 C160,230 226,180 262,100 C276,72 296,88 284,116 C252,190 184,244 122,256 Z",
            fur,
        )
        fill(
            "M-52,96 C-62,60 -40,52 -30,82 L-24,98 C-34,106 -44,106 -50,102 Z M14,48 C14,14 38,14 38,46 L39,62 C30,70 20,70 14,64 Z M96,22 C106,-10 128,-2 120,30 L116,46 C106,50 98,46 91,40 Z M196,46 C212,18 232,32 218,60 L210,76 C200,76 192,70 189,62 Z M262,100 C276,72 296,88 284,116 L276,132 C266,130 258,124 255,116 Z",
            white,
        )
        fill("M78,70 C70,40 92,24 110,24 C128,24 150,40 142,70 C146,110 156,150 152,196 L68,196 C64,150 74,110 78,70 Z", hair)
        fill("M80,50 L70,2 L104,28 Z M140,50 L150,2 L116,28 Z", fur)
        fill("M83,38 L78,14 L96,28 Z M137,38 L142,14 L124,28 Z", white)
        fill("M84,110 C96,98 124,98 136,110 L168,330 C140,346 80,346 52,330 Z", white)
        fill("M56,308 L164,308 L168,330 C140,346 80,346 52,330 Z", gate)
        fill(
            "M86,110 C60,130 40,180 22,234 L72,250 C84,210 94,170 98,140 Z M134,110 C160,130 180,180 198,234 L148,250 C136,210 126,170 122,140 Z",
            if (dark) rgb(0xEFE3CF) else rgb(0xE4EEE8),
        )
        fill("M80,170 L140,170 L144,204 L76,204 Z M96,100 L110,134 L124,100 L118,98 L110,116 L102,98 Z", gate)
        fill("M86,60 C86,44 134,44 134,60 C134,80 122,94 110,95 C98,94 86,80 86,60 Z", if (dark) rgb(0xFFE4CF) else rgb(0xFFE9DA))
        fill(
            "M80,68 C76,40 94,28 110,28 C126,28 144,40 140,68 C134,58 130,54 126,48 C122,60 114,60 110,48 C106,60 98,60 94,48 C90,54 86,58 80,68 Z",
            hair,
        )
        line("M95,69 C98,73 103,73 105,69 M115,69 C117,73 122,73 125,69", hair, 2.2f)
        line("M107,82 C109,84 111,84 113,82", gate, 1.8f)
    }
}

/* ---------------------------------------------------------------------------
 * What moves over a scene (Settings: "Moving Background"): sparks, bubbles, petals, stars. Each place is worked out
 * from the time alone, so nothing is kept between two frames; at [time] 0 it is the still picture.
 * --------------------------------------------------------------------------- */

internal enum class Drift { EMBERS, BUBBLES, FIREFLIES, GLOW_WORMS, WIND, PETALS, TWINKLE }

internal fun DrawScope.drift(
    kind: Drift,
    dark: Boolean,
    time: Float,
) {
    val dice = Dice(kind.ordinal * 7 + 3)
    val count = if (kind == Drift.TWINKLE) 26 else 24
    repeat(count) {
        val x = dice() * SHEET_W
        val y = dice()
        val size = dice()
        val speed = .5f + dice()
        val phase = dice() * 6.28f
        when (kind) {
            Drift.EMBERS -> {
                val up = ((y + time * .055f * speed) % 1f)
                val fade = (1 - up).coerceIn(0f, 1f) * .85f
                val color = if (dark) lerp(rgb(0xFF8A2A), rgb(0xFFD05A), size) else rgb(0xE65014)
                drawCircle(
                    color.copy(alpha = if (dark) fade else fade * .6f),
                    .8f + size * 1.9f,
                    Offset(
                        x + sin(time * speed + phase) * 9,
                        SHEET_H - 110 - up * 640,
                    ),
                )
            }
            Drift.BUBBLES -> {
                val up = ((y + time * .04f * speed) % 1f)
                val color = if (dark) rgb(0x96E1FF) else rgb(0x1478AF)
                drawCircle(
                    color.copy(alpha = .42f * (1 - up)),
                    1.5f + size * 6,
                    Offset(
                        x + sin(time * .8f * speed + phase) * 7,
                        SHEET_H - 60 - up * 620,
                    ),
                    style = Stroke(1.1f),
                )
            }
            Drift.FIREFLIES, Drift.GLOW_WORMS -> {
                val glow = .45f + .55f * sin(time * speed + phase)
                val color = if (kind == Drift.GLOW_WORMS) rgb(if (dark) 0xF2E27A else 0xF0C64A) else rgb(if (dark) 0x96FFE6 else 0xFFA046)
                val at = Offset(x + sin(time * .35f * speed + phase) * 22, 420 + y * 440 + sin(time * .5f * speed + phase * 2) * 14)
                val radius = (1.5f + size * 3.4f) * 4
                drawCircle(
                    Brush.radialGradient(listOf(color.copy(alpha = .85f * glow.coerceIn(0f, 1f)), color.copy(alpha = 0f)), at, radius),
                    radius,
                    at,
                )
            }
            Drift.WIND -> {
                val along = ((x / SHEET_W + time * .05f * speed) % 1.3f) - .15f
                val length = 22 + size * 70
                val color = if (dark) rgb(0xBECDFF) else rgb(0x5A73BE)
                val at = Offset(along * SHEET_W, 430 + y * 460)
                drawLine(color.copy(alpha = .08f + .16f * size), at, at + Offset(length, 0f), 1.4f, StrokeCap.Round)
            }
            Drift.PETALS -> {
                val down = ((y + time * .035f * speed) % 1f)
                val at = Offset((x - time * 9 * speed + sin(time * speed + phase) * 16).mod(SHEET_W + 40) - 20, 90 + down * 790)
                val scale = .5f + size * .9f
                withTransform({
                    translate(at.x, at.y)
                    rotate(phase * 57 + time * 34 * speed, Offset.Zero)
                    scale(scale, scale, Offset.Zero)
                }) {
                    fill(
                        "M0,-6 C5,-6 6,0 0,7 C-6,0 -5,-6 0,-6 Z",
                        (if (dark) rgb(0xFF9FB0) else rgb(0xFF7C98)).copy(
                            alpha =
                                .35f + .6f * size,
                        ),
                    )
                }
            }
            Drift.TWINKLE -> {
                val glow = (.6f + .4f * sin(time * 1.4f * speed + phase))
                val color =
                    if (dark) {
                        lerp(rgb(0xFFDCC8), Color.White, size)
                    } else if (size > .5f) {
                        rgb(0xD65CAA)
                    } else {
                        rgb(0x8C6EE6)
                    }
                star(
                    Offset(x, 60 + y * 700),
                    1.8f + size * 5.5f * glow,
                    color.copy(alpha = (.35f + .6f * size) * glow),
                    points = 4,
                    inner = .32f,
                )
            }
        }
    }
}
