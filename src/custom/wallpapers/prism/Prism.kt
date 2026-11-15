// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.prism

import custom.wallpapers.R
import custom.wallpapers.live.SeededRandom
import custom.wallpapers.live.ShaderParams
import custom.wallpapers.live.ShaderWallpaperService
import custom.wallpapers.live.WallpaperDefinition
import custom.wallpapers.logo.Glass
import custom.wallpapers.logo.LOGO_COLORS
import custom.wallpapers.logo.LogoSlabs
import custom.wallpapers.logo.MovingSlab
import custom.wallpapers.logo.Point
import custom.wallpapers.logo.Slab
import custom.wallpapers.logo.setSlab
import kotlin.math.hypot
import kotlin.time.Duration.Companion.seconds

/** The two triangles of the boot logo float as glass slabs over soft fields of light. */
internal object Prism : WallpaperDefinition {
    override val shaderSources = listOf(R.raw.logo_blues, R.raw.logo, R.raw.prism)
    override val takesThemeColors = false
    override val stepLength = 0.8.seconds
    override val colors = LOGO_COLORS

    override fun params(seed: Int) = prismParams(seed).toShaderParams()
}

class PrismWallpaper : ShaderWallpaperService(Prism)

// Places tried for the small slab far back before the last one is used, even when it overlaps
// the hero slabs.
private const val MAX_PLACEMENT_TRIES = 30

private data class PrismPicture(
    val slabs: List<MovingSlab>,
    val lightOffset: Point,
    val backLight: Point,
) {
    /** The rows of uP as prism.agsl reads them. */
    fun toShaderParams() =
        ShaderParams().apply {
            slabs.forEachIndexed { i, slab -> setSlab(shapeRow = i, glassRow = 6 + i, slab) }
            setRow(12, lightOffset.x, lightOffset.y, 0.0, 0.0)
            setRow(13, 0.0, 0.0, backLight.x, backLight.y)
        }
}

private fun SeededRandom.nextGlass() = if (this() < 0.5) Glass.ACCENT else Glass.PALE

// The random numbers are drawn in the order the arguments are written. Another order changes the
// picture of every seed.
private fun prismParams(seed: Int): PrismPicture {
    val r = SeededRandom(seed, salt = 0x9E)
    val size = 0.27 + 0.08 * r()
    val rotation = (r() - 0.5) * 0.5
    val hero = Point(x = (r() - 0.5) * 0.16, y = -0.08 - 0.30 * r())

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
        ) +
            LogoSlabs.around(hero, size, rotation).toList() +
            // A large slab near the viewer, blurred, at the top or bottom.
            Slab(
                x = r.nextSign() * (0.30 + 0.10 * r()),
                y = r.nextSign() * (0.55 + 0.30 * r()),
                size = 0.20 + 0.08 * r(),
                rotation = r.nextAngle(),
                glass = r.nextGlass(),
                blur = 0.03 + 0.015 * r(),
                opacity = 0.30 + 0.15 * r(),
            )
    val moving = slabs.map { MovingSlab(it, phase = r.nextAngle()) }
    r.skip()
    return PrismPicture(
        slabs = moving,
        lightOffset = Point(x = 20 * r(), y = 20 * r()),
        backLight = hero,
    )
}
