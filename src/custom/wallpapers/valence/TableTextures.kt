// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.valence

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import custom.wallpapers.live.ShaderDeclaration.ChildShader
import java.util.concurrent.ConcurrentHashMap

/**
 * The textures valence.agsl samples, drawn from the periodic table: the labels of the group 17
 * tiles, the soft symbols of the star table, and the kind of element at each place. Each is an
 * alpha-only bitmap, read as transparent outside its bounds. The labels are drawn at the size they
 * show on screen.
 */
internal data class TableTextures(val tileCellPx: Int, val starCellPx: Int) {
    val childShaders: List<ChildShader> by lazy {
        listOf(
            ChildShader("uTileLabels", drawTileLabels().toSmoothShader()),
            ChildShader("uStarLabels", drawStarLabels().toSmoothShader()),
            ChildShader("uCells", drawCells().toExactShader()),
        )
    }

    /** One cell for each element of group 17, from the top down: number, symbol, atomic weight. */
    private fun drawTileLabels(): Bitmap {
        val side = tileCellPx.toFloat()
        val group17 = PeriodicTable.group17
        val number = labelPaint(side * 0.15f, weight = 500, Paint.Align.LEFT)
        val symbol = labelPaint(side * 0.42f, weight = 600)
        val weight = labelPaint(side * 0.13f, weight = 400)
        return alphaBitmap(tileCellPx, tileCellPx * group17.size) {
            group17.forEachIndexed { i, (element, atomicWeight) ->
                val top = i * side
                drawText(element.z.toString(), side * 0.12f, top + side * 0.24f, number)
                drawText(element.symbol, side / 2, top + side * 0.70f, symbol)
                drawText(atomicWeight.label, side / 2, top + side * 0.88f, weight)
            }
        }
    }

    /** The symbol of every element, drawn soft in the cell of the place it sits at. */
    private fun drawStarLabels(): Bitmap {
        val side = starCellPx.toFloat()
        val paint =
            labelPaint(side * 0.42f, weight = 600).apply {
                maskFilter = BlurMaskFilter(side * 0.12f, BlurMaskFilter.Blur.NORMAL)
            }
        val width = starCellPx * PeriodicTable.COLUMNS
        return alphaBitmap(width, starCellPx * PeriodicTable.ROWS) {
            PeriodicTable.elements.forEach { (_, symbol, cell) ->
                drawText(symbol, (cell.column + 0.5f) * side, (cell.row + 0.66f) * side, paint)
            }
        }
    }

    companion object {
        private val drawn = ConcurrentHashMap<TableTextures, TableTextures>()

        /** The textures for cells of these sizes, drawn once for each pair of sizes. */
        fun of(tileCellPx: Int, starCellPx: Int): TableTextures =
            TableTextures(tileCellPx, starCellPx).let { drawn.putIfAbsent(it, it) ?: it }
    }
}

/** One pixel for each place in the table, with the alpha of the kind of element at it. */
private fun drawCells() =
    Bitmap.createBitmap(PeriodicTable.COLUMNS, PeriodicTable.ROWS, Bitmap.Config.ALPHA_8).apply {
        PeriodicTable.elements.forEach { element ->
            setPixel(element.cell.column, element.cell.row, element.kind.alpha shl 24)
        }
    }

private val AtomicWeight.label
    get() =
        when (this) {
            is AtomicWeight.Standard -> value
            is AtomicWeight.LongestLivedIsotope -> "($massNumber)"
        }

private fun alphaBitmap(width: Int, height: Int, draw: Canvas.() -> Unit) =
    Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8).apply { Canvas(this).draw() }

private fun labelPaint(size: Float, weight: Int, align: Paint.Align = Paint.Align.CENTER) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        textAlign = align
        typeface = Typeface.create(Typeface.DEFAULT, weight, /* italic= */ false)
    }

// The labels show a little smaller than drawn and turn with their tiles, so they are read from
// mipmaps with anisotropic filtering.
private const val MAX_ANISOTROPY = 4

private fun Bitmap.toSmoothShader(): BitmapShader {
    setHasMipMap(true)
    return decalShader().apply { maxAnisotropy = MAX_ANISOTROPY }
}

/** A shader that reads each pixel as it is, for a bitmap of values rather than of an image. */
private fun Bitmap.toExactShader() =
    decalShader().apply { filterMode = BitmapShader.FILTER_MODE_NEAREST }

private fun Bitmap.decalShader() = BitmapShader(this, Shader.TileMode.DECAL, Shader.TileMode.DECAL)
