package com.example.mobilepazzle


import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap

class ImageSplitter {

    fun splitImageIntoPieces(
        resourceId: Int,
        context: Context,
        rows: Int = 3,
        cols: Int = 3,
    ): List<ImageBitmap> {
        val originalBitmap = BitmapFactory.decodeResource(context.resources, resourceId)

        // Создаем квадратное изображение, обрезая или расширяя оригинал
        val squareBitmap = makeSquareBitmap(originalBitmap)

        val pieceWidth = squareBitmap.width / cols
        val pieceHeight = squareBitmap.height / rows

        val pieces = mutableListOf<ImageBitmap>()

        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val piece = Bitmap.createBitmap(
                    squareBitmap,
                    col * pieceWidth,
                    row * pieceHeight,
                    pieceWidth,
                    pieceHeight
                )
                pieces.add(piece.asImageBitmap())
            }
        }


        originalBitmap.recycle()

        return pieces
    }

    private fun makeSquareBitmap(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        return if (width == height) {
            bitmap
        } else {
            val size = minOf(width, height)
            val x = (width - size) / 2
            val y = (height - size) / 2

            Bitmap.createBitmap(bitmap, x, y, size, size)
        }
    }
}