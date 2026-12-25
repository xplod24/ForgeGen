package com.example.forgegen

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/* ============================================================================
 * THE ART BEHIND THE SCREENS (3.13.0)
 * One backdrop under the whole navigation, so it stays still while the screens slide over it, and one place draws it.
 * The scene is kept in its own layer (a texture): scrolling, typing and the moving parts never draw it again. What
 * moves is a second, light layer, about 30 times a second, and only while somebody can see it.
 * ============================================================================ */

@Composable
internal fun ThemeBackdrop(
    style: ForgeStyle,
    moving: Boolean,
    modifier: Modifier = Modifier,
    /** How much of the art is covered (0..1): a lot on the screens with text outside their cards. */
    veil: Float = 0f,
) {
    val covered by animateFloatAsState(veil, tween(300), label = "veil")
    Box(modifier.fillMaxSize().background(style.solid)) {
        if (style.ownPicture) OwnPicture(style)
        style.art?.let { art ->
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) { scene(art) }
        }
        style.motion?.let { motion ->
            val time = motionTime(moving)
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) { scene { motion(time.floatValue) } }
        }
        Canvas(Modifier.fillMaxSize()) { if (covered > 0f) drawRect(style.solid, alpha = covered) }
    }
}

@Composable
private fun OwnPicture(style: ForgeStyle) {
    val context = LocalContext.current
    val version by ThemePicture.version(context).collectAsStateWithLifecycle()
    val picture by produceState<ImageBitmap?>(null, version) { value = withContext(Dispatchers.IO) { ThemePicture.load(context) } }
    picture?.let {
        // Faces are in the upper part of a picture more often than in its middle.
        Image(
            it,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(style.solid.copy(alpha = style.pictureDim)))
    }
}

private const val FRAME_MS = 33L

/** The veil over the art on the screen [route]: the main screen shows it all, the settings and lists keep it quiet. */
internal fun veilOf(route: String?): Float =
    when (route) {
        null, "main" -> 0f
        "setup" -> .35f
        else -> .60f
    }

/**
 * Seconds of motion so far: they pass only while the app is on screen, and not in Android's battery saver or with its
 * animations switched off. Read it while drawing only: a new frame then costs a redraw of one layer, nothing more.
 */
@Composable
private fun motionTime(moving: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                if (!motionAllowed(context)) {
                    delay(5_000)
                    continue
                }
                var last = 0L
                repeat(300) {
                    // then asks again whether it may move
                    withInfiniteAnimationFrameMillis { now ->
                        if (last != 0L) time.floatValue += (now - last).coerceAtMost(100) / 1000f
                        last = now
                    }
                    delay(FRAME_MS - 8)
                }
            }
        }
    }
    return time
}

private fun motionAllowed(context: Context): Boolean {
    val saver = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    val animations = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    return !saver && animations
}
