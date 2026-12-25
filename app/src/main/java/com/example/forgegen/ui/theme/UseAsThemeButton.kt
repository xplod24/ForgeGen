package com.example.forgegen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Over an image in full screen, only with the AnimeHero theme: makes the image its picture (3.13.0). [picture] gives the
 * image as a file (a gallery image is downloaded first); null when there is none.
 */
@Composable
fun UseAsThemeButton(
    viewModel: ForgeViewModel,
    config: AppConfig,
    picture: suspend () -> File?,
) {
    if (ThemeStyle.of(config.themeStyle) != ThemeStyle.ANIME_HERO) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    IconButton(
        enabled = !busy,
        onClick = {
            busy = true
            scope.launch {
                val color = withContext(Dispatchers.IO) { picture() }?.let { ThemePicture.use(context, it) }
                if (color == null) {
                    viewModel.showToast("The image could not be used as the theme")
                } else {
                    viewModel.saveConfig(viewModel.config.value.copy(themeHero = ThemeHero.MY_PICTURE.name, themePictureColor = color))
                    viewModel.showToast("Set as the theme's picture")
                }
                busy = false
            }
        },
    ) {
        Icon(Icons.Default.Wallpaper, contentDescription = "Use as Theme Picture", tint = Color.White)
    }
}
