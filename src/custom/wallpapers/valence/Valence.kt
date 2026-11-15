// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.valence

import android.content.res.Resources
import custom.wallpapers.R
import custom.wallpapers.live.SeededRandom
import custom.wallpapers.live.ShaderDeclaration
import custom.wallpapers.live.ShaderDeclaration.FloatConstant
import custom.wallpapers.live.ShaderDeclaration.IntConstant
import custom.wallpapers.live.ShaderDeclaration.Vec2Constant
import custom.wallpapers.live.ShaderParams
import custom.wallpapers.live.ShaderWallpaperService
import custom.wallpapers.live.WallpaperDefinition
import custom.wallpapers.logo.LOGO_COLORS
import custom.wallpapers.logo.LogoSlabs
import custom.wallpapers.logo.MovingSlab
import custom.wallpapers.logo.Point
import custom.wallpapers.logo.setSlab
import kotlin.math.ceil
import kotlin.math.max
import kotlin.time.Duration.Companion.seconds

/**
 * The elements of group 17 stand as glass tiles beside the logo, which floats in an orbit of
 * seven electrons with a free place for the eighth. A soft periodic table twinkles in the top left
 * corner.
 */
internal object Valence : WallpaperDefinition {
    override val shaderSources = listOf(R.raw.logo_tones, R.raw.logo, R.raw.valence)
    override val takesThemeColors = true
    override val stepLength = 1.0.seconds
    override val colors = LOGO_COLORS

    override fun params(seed: Int) = valenceParams(seed).toShaderParams()

    override fun declarations(resources: Resources): List<ShaderDeclaration> {
        val longestSide = resources.displayMetrics.run { max(widthPixels, heightPixels) }
        return constantsFor(longestSide) + texturesFor(longestSide).childShaders
    }

    /** The constants of valence.agsl on a display whose longest side is [longestSide] pixels. */
    fun constantsFor(longestSide: Int) =
        Layout.constants + texturesFor(longestSide).run {
            listOf(
                FloatConstant("TILE_CELL_PX", tileCellPx.toDouble()),
                FloatConstant("STAR_CELL_PX", starCellPx.toDouble()),
            )
        }

    /**
     * The textures for a surface as tall as the longest side of the display. frag() spans 2 units
     * over the height of the surface, so each cell comes out as large as a tile or a star cell.
     */
    private fun texturesFor(longestSide: Int): TableTextures {
        val pxPerUnit = longestSide / 2.0
        return TableTextures.of(
            tileCellPx = ceil(2 * Layout.TILE_HALF * pxPerUnit).toInt(),
            starCellPx = ceil(Layout.STAR_TABLE_CELL * pxPerUnit).toInt(),
        )
    }
}

class ValenceWallpaper : ShaderWallpaperService(Valence)

/**
 * Where the parts of the picture sit, in the units of frag() in common.agsl. They are the same on
 * every boot, so the logo, the tiles and the star table never cover the clock or each other.
 */
private object Layout {
    val logoCentre = Point(x = -0.17, y = -0.34)
    const val LOGO_SIZE = 0.14
    const val LOGO_ROTATION = -0.12

    val orbitSemiAxes = Point(x = 0.275, y = 0.095)
    const val ORBIT_TILT = 0.28

    /** The centre of the top tile; each tile further down sits [TILE_STEP] lower. */
    val columnTop = Point(x = 0.265, y = 0.10)
    const val TILE_STEP = 0.148
    const val TILE_HALF = 0.066
    const val TILE_CORNER = 0.022

    /** The top left corner of the star table, which [STAR_TABLE_TILT] turns around it. */
    val starTableOrigin = Point(x = -0.44, y = 0.93)
    const val STAR_TABLE_CELL = 0.040
    const val STAR_TABLE_TILT = -0.28

    /** The star table fades out with the distance from [starsBrightest] over [STARS_REACH]. */
    val starsBrightest = Point(x = -0.30, y = 0.76)
    const val STARS_REACH = 0.36

    val constants =
        listOf(
            Vec2Constant("ORBIT_AXES", orbitSemiAxes.x, orbitSemiAxes.y),
            FloatConstant("ORBIT_TILT", ORBIT_TILT),
            Vec2Constant("COLUMN_TOP", columnTop.x, columnTop.y),
            FloatConstant("TILE_STEP", TILE_STEP),
            FloatConstant("TILE_HALF", TILE_HALF),
            FloatConstant("TILE_CORNER", TILE_CORNER),
            IntConstant("GROUP_17_COUNT", PeriodicTable.group17.size),
            FloatConstant("TABLE_COLUMNS", PeriodicTable.COLUMNS.toDouble()),
            FloatConstant("TABLE_ROWS", PeriodicTable.ROWS.toDouble()),
            Vec2Constant("STAR_TABLE_ORIGIN", starTableOrigin.x, starTableOrigin.y),
            FloatConstant("STAR_TABLE_CELL", STAR_TABLE_CELL),
            FloatConstant("STAR_TABLE_TILT", STAR_TABLE_TILT),
            Vec2Constant("STARS_BRIGHTEST", starsBrightest.x, starsBrightest.y),
            FloatConstant("STARS_REACH", STARS_REACH),
        ) + CellKind.entries.map { FloatConstant(it.shaderName, it.alpha / 255.0) }
}

private data class ValencePicture(
    val logoPhase: Double,
    val firstElectron: Double,
    val lightOffset: Point,
    val swayPhase: Double,
    val twinkleOffset: Double,
) {
    /** The rows of uP as valence.agsl reads them. */
    fun toShaderParams() =
        ShaderParams().apply {
            val logo = LogoSlabs.around(Layout.logoCentre, Layout.LOGO_SIZE, Layout.LOGO_ROTATION)
            setSlab(shapeRow = 0, glassRow = 2, MovingSlab(logo.accent, logoPhase))
            setSlab(shapeRow = 1, glassRow = 3, MovingSlab(logo.pale, logoPhase))
            setRow(4, lightOffset.x, lightOffset.y, Layout.logoCentre.x, Layout.logoCentre.y)
            setRow(5, firstElectron, swayPhase, twinkleOffset, 0.0)
        }
}

// Each boot moves only the light and the phases of the motion. The random numbers are drawn in the
// order the arguments are written. Another order changes the picture for every seed.
private fun valenceParams(seed: Int): ValencePicture {
    val r = SeededRandom(seed, salt = 0x17)
    return ValencePicture(
        logoPhase = r.nextAngle(),
        firstElectron = r.nextAngle(),
        lightOffset = Point(x = 20 * r(), y = 20 * r()),
        swayPhase = r.nextAngle(),
        twinkleOffset = r.nextAngle(),
    )
}
