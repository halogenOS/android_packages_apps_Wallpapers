// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Looper
import android.util.Size
import android.view.SurfaceHolder
import custom.wallpapers.R
import kotlin.time.Duration
import kotlin.time.DurationUnit

/** Draws the shader of a wallpaper over a whole surface or canvas. */
internal class ShaderRenderer(
    resources: Resources,
    definition: WallpaperDefinition,
    seed: Int,
    palette: ThemePalette,
) {
    private val declarations =
        buildList {
            add(ShaderDeclaration.UniformArray("vec4", "uP", ShaderParams.ROWS))
            if (definition.takesThemeColors) addAll(themeDeclarations())
            addAll(definition.declarations(resources))
        }

    private val shader =
        RuntimeShader(
                buildList {
                        addAll(declarations.map { it.text })
                        add(resources.readText(R.raw.common))
                        if (definition.takesThemeColors) add(resources.readText(R.raw.theme))
                        addAll(definition.shaderSources.map(resources::readText))
                    }
                    .joinToString(separator = "\n")
            )
            .apply {
                setFloatUniform("uP", definition.params(seed).floats)
                declarations.forEach { it.applyTo(this) }
            }

    private val paint = Paint().apply { shader = this@ShaderRenderer.shader }

    init {
        use(palette)
    }

    /** Draws in [palette] from the next frame on. */
    fun use(palette: ThemePalette) {
        shader.setFloatUniform("uLight", palette.brightness.uniform)
        palette.tones?.let { shader.setFloatUniform("uTone", it.toRgbUniform()) }
    }

    fun draw(holder: SurfaceHolder, picture: PictureState) {
        check(Looper.getMainLooper().isCurrentThread) { "Wallpapers draw on the main thread" }
        val canvas = holder.lockHardwareCanvas() ?: return
        try {
            draw(canvas, Size(canvas.width, canvas.height), picture.t)
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    /** Draws the picture at time [t] over [canvas], which is [size] large. */
    fun draw(canvas: Canvas, size: Size, t: Duration) {
        shader.setFloatUniform("uRes", size.width.toFloat(), size.height.toFloat())
        shader.setFloatUniform("uT", t.toDouble(DurationUnit.SECONDS).toFloat())
        canvas.drawPaint(paint)
    }
}

/**
 * The declarations theme.agsl relies on, whose sizes come from Kotlin: the uniform uTone, and the
 * indices of the palettes and shades in uTone.
 */
private fun themeDeclarations() =
    listOf(ShaderDeclaration.UniformArray("vec3", "uTone", ThemePalette.TONE_COUNT)) +
        Palette.entries.map { ShaderDeclaration.IntConstant(it.shaderName, it.offset) } +
        Shade.entries.map { ShaderDeclaration.IntConstant(it.shaderName, it.offset) }

/** Red, green and blue of each color, as a vec3 array uniform reads them. */
private fun List<Int>.toRgbUniform() =
    flatMap { Color.valueOf(it).run { listOf(red(), green(), blue()) } }.toFloatArray()

private fun Resources.readText(id: Int) = openRawResource(id).bufferedReader().use { it.readText() }
