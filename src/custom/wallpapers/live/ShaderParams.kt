// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

/** The uP uniform of a shader: [ROWS] rows of four floats. */
internal class ShaderParams {
    val floats = FloatArray(ROWS * 4)

    fun setRow(row: Int, x: Double, y: Double, z: Double, w: Double) {
        listOf(x, y, z, w).forEachIndexed { i, value -> floats[row * 4 + i] = value.toFloat() }
    }

    companion object {
        /** Length of the uP array, which [ShaderRenderer] declares with this size. */
        const val ROWS = 20
    }
}
