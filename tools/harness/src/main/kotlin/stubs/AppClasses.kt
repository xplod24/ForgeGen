package com.example.forgegen

// Intent target only; the real MainActivity is a Compose activity that is not compiled in this harness.
class MainActivity

// AnimeHero's picture is made with Android's image classes; here only its file goes with the wiped settings.
object ThemePicture {
    fun forget(context: android.content.Context) {
        java.io.File(context.filesDir, "theme").deleteRecursively()
    }
}
