package com.example.island.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import kotlin.math.max

object BitmapUtils {

    fun drawableToBitmap(drawable: Drawable?, maxSizePx: Int = 96): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width > maxSizePx || bmp.height > maxSizePx) {
                Bitmap.createScaledBitmap(bmp, maxSizePx, maxSizePx, true)
            } else {
                bmp
            }
        }
        val width = max(1, drawable.intrinsicWidth).coerceAtMost(maxSizePx)
        val height = max(1, drawable.intrinsicHeight).coerceAtMost(maxSizePx)
        return try {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    private val threadLocalHsv = ThreadLocal.withInitial { FloatArray(3) }

    fun extractVibrantAccent(bitmap: Bitmap?, fallbackArgb: Long = 0xFF0A84FF): Long {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return fallbackArgb
        }
        return try {
            val stepX = max(1, bitmap.width / 8)
            val stepY = max(1, bitmap.height / 8)
            var bestColor = fallbackArgb
            var bestScore = -1f
            val hsv = threadLocalHsv.get() ?: FloatArray(3)
            var x = 0
            while (x < bitmap.width) {
                var y = 0
                while (y < bitmap.height) {
                    val pixel = bitmap.getPixel(x, y)
                    if (Color.alpha(pixel) > 160) {
                        Color.colorToHSV(pixel, hsv)
                        val sat = hsv[1]
                        val value = hsv[2]
                        val score = sat * 1.6f + value * 0.6f
                        if (sat > 0.28f && value > 0.35f && score > bestScore) {
                            bestScore = score
                            hsv[2] = value.coerceIn(0.65f, 0.95f)
                            bestColor = Color.HSVToColor(255, hsv).toLong() and 0xFFFFFFFFL
                        }
                    }
                    y += stepY
                }
                x += stepX
            }
            bestColor
        } catch (_: Throwable) {
            fallbackArgb
        }
    }
}
