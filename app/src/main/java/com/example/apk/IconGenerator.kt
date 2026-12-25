package com.example.apk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.graphics.toColorInt
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Generates crisp square and circular mipmap launcher icons across all 5 Android densities
 * (mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi) from either a user-selected image or an auto-styled
 * gradient monogram badge.
 */
object IconGenerator {
    private val DENSITIES = listOf(
        "res/mipmap-mdpi-v4" to 48,
        "res/mipmap-hdpi-v4" to 72,
        "res/mipmap-xhdpi-v4" to 96,
        "res/mipmap-xxhdpi-v4" to 144,
        "res/mipmap-xxxhdpi-v4" to 192,
    )

    fun buildIconEntries(
        context: Context,
        iconUri: Uri?,
        appName: String,
        accentHex: String,
    ): Map<String, ByteArray> {
        val baseBitmap = loadUserBitmap(context, iconUri)
            ?: createMonogramBitmap(appName, accentHex, 512)
        val squareMaster = centerCropSquare(baseBitmap, 512)
        val result = LinkedHashMap<String, ByteArray>(DENSITIES.size * 2)

        for ((dir, size) in DENSITIES) {
            val scaledSquare = squareMaster.scale(size, size)
            result["$dir/ic_launcher.png"] = compressPng(scaledSquare)

            val roundBitmap = maskCircle(scaledSquare)
            result["$dir/ic_launcher_round.png"] = compressPng(roundBitmap)

            if (roundBitmap !== scaledSquare) roundBitmap.recycle()
            if (scaledSquare !== squareMaster) scaledSquare.recycle()
        }

        if (squareMaster !== baseBitmap) squareMaster.recycle()
        baseBitmap.recycle()
        return result
    }

    private fun loadUserBitmap(context: Context, uri: Uri?): Bitmap? {
        if (uri == null) return null
        return try {
            // Decode bounds first to prevent OOM on large gallery photos
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            var sample = 1
            while (opts.outWidth / sample > 1024 || opts.outHeight / sample > 1024) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun createMonogramBitmap(appName: String, accentHex: String, size: Int): Bitmap {
        val bmp = createBitmap(size, size)
        val canvas = Canvas(bmp)

        val primary = try {
            accentHex.toColorInt()
        } catch (_: Exception) {
            "#0D9488".toColorInt()
        }
        val darkEnd = blendColors(primary, "#0B1120".toColorInt(), 0.55f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                primary, darkEnd, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.22f, size * 0.22f, bgPaint)

        // Subtle geometric sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        }
        canvas.drawCircle(size * 0.2f, size * 0.16f, size * 0.42f, sheenPaint)

        // Extract 1-2 uppercase initials
        val words = appName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val initials = when {
            words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
            words.isNotEmpty() -> words[0].take(2).uppercase()
            else -> "AP"
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = size * if (initials.length == 1) 0.48f else 0.36f
            setShadowLayer(size * 0.03f, 0f, size * 0.015f, Color.argb(90, 0, 0, 0))
        }
        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val y = size / 2f - textBounds.exactCenterY()
        canvas.drawText(initials, size / 2f, y, textPaint)

        return bmp
    }

    private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
        val side = min(src.width, src.height)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val cropped = Bitmap.createBitmap(src, x, y, side, side)
        val result = cropped.scale(targetSize, targetSize)
        if (cropped !== src && cropped !== result) cropped.recycle()
        return result
    }

    private fun maskCircle(src: Bitmap): Bitmap {
        val size = min(src.width, src.height)
        val output = createBitmap(size, size)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path().apply {
            addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
        }
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return output
    }

    private fun compressPng(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).toInt()
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt()
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).toInt()
        return Color.rgb(r, g, b)
    }
}
