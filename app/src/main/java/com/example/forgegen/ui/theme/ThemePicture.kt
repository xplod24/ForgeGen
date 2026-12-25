package com.example.forgegen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

/* ============================================================================
 * AnimeHero's "My Picture" (3.13.0): a copy of the picture the user chose, in the app's own folder. It is made no bigger
 * than a phone's screen needs and as a JPEG, so the prompt in the original's metadata does not come along. The picture
 * never leaves the phone.
 * ============================================================================ */
object ThemePicture {
    private const val TAG = "ThemePicture"
    private const val LONGEST_PX = 2400
    private val versions = MutableStateFlow(0L)

    private fun file(context: Context) = File(File(context.filesDir, "theme"), "picture.jpg")

    /** Changes with every new picture; 0: there is none. */
    fun version(context: Context): StateFlow<Long> {
        if (versions.value == 0L) versions.value = file(context).lastModified()
        return versions
    }

    /** Takes the picture at [uri] (the phone's picker) as the theme's; its colour, 0 without one, or null on a failure. */
    suspend fun use(
        context: Context,
        uri: Uri,
    ): Int? = use(context, ImageDecoder.createSource(context.contentResolver, uri))

    /** Takes [picture] (an image made or shown in the app) as the theme's. */
    suspend fun use(
        context: Context,
        picture: File,
    ): Int? = use(context, ImageDecoder.createSource(picture))

    private suspend fun use(
        context: Context,
        source: ImageDecoder.Source,
    ): Int? =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = decode(source, LONGEST_PX, ImageDecoder.ALLOCATOR_SOFTWARE)
                val target = file(context).apply { parentFile?.mkdirs() }
                val atomic = AtomicFile(target)
                val out = atomic.startWrite()
                try {
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out))
                    atomic.finishWrite(out)
                } catch (e: Exception) {
                    atomic.failWrite(out)
                    throw e
                }
                val color = colorOf(bitmap)
                versions.value = maxOf(target.lastModified(), versions.value + 1)
                color
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.w(TAG, "The picture could not be used", e)
                null
            }
        }

    /** Deletes the picture ("Wipe" in the settings): the theme asks for one again. */
    fun forget(context: Context) {
        file(context).parentFile?.deleteRecursively()
        versions.value = 0L
    }

    /** The picture for the screen, kept in the graphics memory; null without one. */
    fun load(context: Context): ImageBitmap? =
        try {
            val file = file(context)
            if (file.exists()) decode(ImageDecoder.createSource(file), LONGEST_PX, ImageDecoder.ALLOCATOR_DEFAULT).asImageBitmap() else null
        } catch (e: Exception) {
            Log.w(TAG, "The theme's picture could not be read", e)
            null
        }

    private fun decode(
        source: ImageDecoder.Source,
        longest: Int,
        allocator: Int,
    ): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = allocator
            val scale = longest.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1) {
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }

    private fun colorOf(bitmap: Bitmap): Int {
        val small = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
        val pixels = IntArray(64 * 64)
        small.getPixels(pixels, 0, 64, 0, 0, 64, 64)
        return PictureColor.of(pixels) ?: 0
    }
}
