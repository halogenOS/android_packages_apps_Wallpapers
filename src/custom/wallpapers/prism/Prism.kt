// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.prism

import custom.wallpapers.R
import custom.wallpapers.live.Argb
import custom.wallpapers.live.BOOT_ANIMATION_BLUE
import custom.wallpapers.live.BOOT_ANIMATION_PALE_BLUE
import custom.wallpapers.live.FixedColors
import custom.wallpapers.live.SeededRandom
import custom.wallpapers.live.ShaderParams
import custom.wallpapers.live.ShaderWallpaperService
import custom.wallpapers.live.WallpaperDefinition
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

/** The two triangles of the boot logo float as glass slabs over soft fields of light. */
internal object Prism : WallpaperDefinition {
    override val shaderSources = listOf(R.raw.prism)
    override val takesThemeColors = false
    override val stepLength = 0.8.seconds
    override val colors =
        FixedColors(
            primary = BOOT_ANIMATION_BLUE,
            secondary = Argb(0xFF005496),
            tertiary = BOOT_ANIMATION_PALE_BLUE,
        )

    override fun params(seed: Int) = prismParams(seed).toShaderParams()
}

class PrismWallpaper : ShaderWallpaperService(Prism)

// Places tried for the small slab far back before the last one is used, even when it overlaps
// the hero slabs.
private const val MAX_PLACEMENT_TRIES = 30

/** The glass of a slab, as the shader reads it: the accent or the pale triangle of the logo. */
private enum class Glass(val uniform: Double) {
    ACCENT(0.0),
    PALE(1.0),
}

private data class Point(val x: Double, val y: Double)

private data class Slab(
    val x: Double,
    val y: Double,
    val size: Double,
    val rotation: Double,
    val glass: Glass,
    val blur: Double,
    val opacity: Double,
)

/** A slab with the phase of its slow drift and turn. */
private data class MovingSlab(val slab: Slab, val phase: Double)

private data class PrismPicture(
    val slabs: List<MovingSlab>,
    val lightOffset: Point,
    val backLight: Point,
) {
    /** The rows of uP as prism.agsl reads them. */
    fun toShaderParams() =
        ShaderParams().apply {
            slabs.forEachIndexed { i, (slab, phase) ->
                slab.run {
                    setRow(i, x, y, size, rotation)
                    setRow(6 + i, glass.uniform, blur, opacity, phase)
                }
            }
            setRow(12, lightOffset.x, lightOffset.y, 0.0, 0.0)
            setRow(13, 0.0, 0.0, backLight.x, backLight.y)
        }
}

/** One of the two logo triangles: sharp and opaque. */
private fun heroSlab(x: Double, y: Double, size: Double, rotation: Double, glass: Glass) =
    Slab(x = x, y = y, size = size, rotation = rotation, glass = glass, blur = 0.0, opacity = 1.0)

private fun SeededRandom.nextGlass() = if (this() < 0.5) Glass.ACCENT else Glass.PALE

// The random numbers are drawn in the order the arguments are written. Another order changes the
// picture of every seed.
private fun prismParams(seed: Int): PrismPicture {
    val r = SeededRandom(seed, salt = 0x9E)
    val size = 0.27 + 0.08 * r()
    val rotation = (r() - 0.5) * 0.5
    val hero = Point(x = (r() - 0.5) * 0.16, y = -0.08 - 0.30 * r())
    // The two hero slabs overlap like the boot logo: each sits 5 % of the size off centre.
    val offsetX = cos(rotation) * 0.05 * size
    val offsetY = sin(rotation) * 0.05 * size

    // A small slab far back, at the first place drawn that lies clear of the hero slabs.
    var far: Point
    var tries = 0
    do {
        far = Point(x = (r() - 0.5) * 0.9, y = (r() * 2 - 1) * 0.9)
        tries++
    } while (hypot(far.x - hero.x, far.y - hero.y) < size * 1.7 && tries < MAX_PLACEMENT_TRIES)

    val slabs =
        listOf(
            Slab(
                x = far.x,
                y = far.y,
                size = 0.06 + 0.08 * r(),
                rotation = r.nextAngle(),
                glass = r.nextGlass(),
                blur = 0.012 + 0.018 * r(),
                opacity = 0.55 + 0.25 * r(),
            ),
            heroSlab(x = hero.x + offsetX, y = hero.y + offsetY, size, rotation, Glass.ACCENT),
            heroSlab(x = hero.x - offsetX, y = hero.y - offsetY, size, rotation, Glass.PALE),
            // A large slab near the viewer, blurred, at the top or bottom.
            Slab(
                x = r.nextSign() * (0.30 + 0.10 * r()),
                y = r.nextSign() * (0.55 + 0.30 * r()),
                size = 0.20 + 0.08 * r(),
                rotation = r.nextAngle(),
                glass = r.nextGlass(),
                blur = 0.03 + 0.015 * r(),
                opacity = 0.30 + 0.15 * r(),
            ),
        )
    val moving = slabs.map { MovingSlab(it, phase = r.nextAngle()) }
    r.skip()
    return PrismPicture(
        slabs = moving,
        lightOffset = Point(x = 20 * r(), y = 20 * r()),
        backLight = hero,
    )
}
