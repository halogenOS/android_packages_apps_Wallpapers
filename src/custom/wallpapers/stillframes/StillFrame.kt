// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.stillframes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Picture
import android.util.Size
import custom.wallpapers.live.PictureState
import custom.wallpapers.live.ShaderRenderer
import custom.wallpapers.live.ThemePalette
import java.io.ByteArrayOutputStream

/** One still frame of [wallpaper], [size] pixels large, in [palette]. */
internal data class StillFrame(
    val wallpaper: StillFrameWallpaper,
    val size: Size,
    val palette: ThemePalette,
) {
    /** Draws this frame, the picture of this boot as it starts, and returns it encoded as PNG. */
    fun drawPng(context: Context): ByteArray {
        val start = PictureState.atStart(context)
        val renderer = ShaderRenderer(context.resources, wallpaper.definition, start.seed, palette)
        val picture = Picture()
        renderer.draw(picture.beginRecording(size.width, size.height), size, start.t)
        picture.endRecording()
        // A RuntimeShader draws only on the hardware renderer, so createBitmap draws the picture
        // there and reads the pixels back.
        val frame = Bitmap.createBitmap(picture, size.width, size.height, Bitmap.Config.ARGB_8888)
        try {
            val png = ByteArrayOutputStream()
            // PNG is lossless, so the quality is ignored.
            check(frame.compress(Bitmap.CompressFormat.PNG, /* quality= */ 100, png)) {
                "The still frame could not be encoded"
            }
            return png.toByteArray()
        } finally {
            frame.recycle()
        }
    }
}
