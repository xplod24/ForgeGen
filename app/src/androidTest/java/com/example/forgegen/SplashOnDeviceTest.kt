package com.example.forgegen

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AnimatedVectorDrawable
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.compose.ui.graphics.toArgb
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The themes' splashes (3.14.0) as Android itself reads them: a mistake in one would show only at the next start. */
class SplashOnDeviceTest {
    @Test fun androidReadsMovesAndDrawsEverySplash() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        for (dark in listOf(false, true)) {
            val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val context = app.createConfigurationContext(Configuration(app.resources.configuration).apply { uiMode = night })
            for (entrance in ThemeEntrance.entries - ThemeEntrance.FORGE) {
                val themed = ContextThemeWrapper(context, splashTheme(entrance)!!)

                // What the system asks the theme of the start for.
                fun value(attribute: Int) =
                    TypedValue().also { assertTrue("$entrance", themed.theme.resolveAttribute(attribute, it, true)) }
                assertEquals(
                    "$entrance dark=$dark",
                    entranceGround(entrance, dark).toArgb(),
                    value(android.R.attr.windowSplashScreenBackground).data,
                )
                val icon = themed.getDrawable(value(android.R.attr.windowSplashScreenAnimatedIcon).resourceId) as AnimatedVectorDrawable
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    icon.setBounds(0, 0, 288, 288)
                    icon.start()
                    val bitmap = Bitmap.createBitmap(288, 288, Bitmap.Config.ARGB_8888)
                    icon.draw(Canvas(bitmap))
                    icon.stop()
                }
            }
        }
    }
}
