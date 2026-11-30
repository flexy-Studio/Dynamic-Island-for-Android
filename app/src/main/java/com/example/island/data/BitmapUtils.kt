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

    /**
     * Converts dark monochrome icons (such as light-theme turn arrows) to white while preserving alpha,
     * so they stay clearly visible against the pure black Dynamic Island background.
     */
    fun ensureVisibleOnDark(bitmap: Bitmap): Bitmap {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return bitmap
        return try {
            val stepX = max(1, bitmap.width / 10)
            val stepY = max(1, bitmap.height / 10)
            var opaqueCount = 0
            var colorfulCount = 0
            var lumaSum = 0.0
            val hsv = threadLocalHsv.get() ?: FloatArray(3)
            var x = 0
            while (x < bitmap.width) {
                var y = 0
                while (y < bitmap.height) {
                    val p = bitmap.getPixel(x, y)
                    if (Color.alpha(p) > 80) {
                        opaqueCount++
                        Color.colorToHSV(p, hsv)
                        if (hsv[1] > 0.25f) colorfulCount++
                        val r = Color.red(p) / 255.0
                        val g = Color.green(p) / 255.0
                        val b = Color.blue(p) / 255.0
                        lumaSum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                    }
                    y += stepY
                }
                x += stepX
            }
            if (opaqueCount == 0) return bitmap
            val avgLuma = lumaSum / opaqueCount
            val isMonochrome = colorfulCount <= opaqueCount * 0.15
            if (!isMonochrome || avgLuma >= 0.42) return bitmap

            val out = bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: return bitmap
            val pixels = IntArray(out.width * out.height)
            out.getPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
            for (i in pixels.indices) {
                val a = Color.alpha(pixels[i])
                if (a > 0) {
                    pixels[i] = Color.argb(a, 255, 255, 255)
                }
            }
            out.setPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
            out
        } catch (_: Throwable) {
            bitmap
        }
    }
}
