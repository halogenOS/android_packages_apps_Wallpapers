// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.content.res.Configuration
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import custom.wallpapers.triggers.AllTriggers
import kotlin.properties.Delegates

/** A live wallpaper that draws the shader of [definition] on the frames its triggers ask for. */
abstract class ShaderWallpaperService
internal constructor(private val definition: WallpaperDefinition) : WallpaperService() {
    private val engines = mutableSetOf<ShaderEngine>()

    override fun onCreateEngine(): Engine = ShaderEngine()

    // A new theme color and a switch between light and dark theme arrive as configuration changes.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        engines.forEach(ShaderEngine::refreshTheme)
    }

    private inner class ShaderEngine : Engine() {
        private val screenPicture = PictureState.onScreens(this@ShaderWallpaperService)

        // Written on the main thread, read by onComputeColors on a binder thread too.
        @Volatile private var palette = readPalette()

        private val renderer = ShaderRenderer(resources, definition, screenPicture.seed, palette)

        // Chosen on first use, once the engine knows whether it runs in a preview. A preview moves
        // a picture of its own, so the screens do not jump ahead after it.
        private val picture by lazy { if (isPreview) screenPicture.copy() else screenPicture }

        private val scheduler by lazy {
            FrameScheduler(
                triggers =
                    if (isPreview) AllTriggers.forPreview()
                    else AllTriggers.forScreen(this@ShaderWallpaperService),
                picture = picture,
                stepLength = definition.stepLength,
                draw = ::draw,
            )
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            engines += this
        }

        override fun onDestroy() {
            engines -= this
            super.onDestroy()
        }

        // A preview can be visible without a surface. Frames need both.
        private var visible by Delegates.observable(false) { _, _, _ -> updateInView() }
        private var hasSurface by Delegates.observable(false) { _, _, _ -> updateInView() }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            hasSurface = true
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            hasSurface = false
            super.onSurfaceDestroyed(holder)
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) = draw()

        override fun onComputeColors() = definition.colors.toWallpaperColors(palette.brightness)

        fun refreshTheme() {
            val current = readPalette()
            if (current == palette) return
            val brightnessChanged = current.brightness != palette.brightness
            palette = current
            renderer.use(current)
            draw()
            if (brightnessChanged) notifyColorsChanged()
        }

        private fun readPalette() =
            ThemePalette.of(this@ShaderWallpaperService, withTones = definition.takesThemeColors)

        private fun updateInView() {
            scheduler.inView = visible && hasSurface
        }

        // Without a surface, the next onSurfaceRedrawNeeded draws the picture.
        private fun draw() {
            if (hasSurface) renderer.draw(surfaceHolder, picture)
        }
    }
}
