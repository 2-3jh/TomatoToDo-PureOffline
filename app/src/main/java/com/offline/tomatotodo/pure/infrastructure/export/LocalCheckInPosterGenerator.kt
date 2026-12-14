package com.offline.tomatotodo.pure.infrastructure.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure offline Check-In poster renderer & local MediaStore saver.
 */
object LocalCheckInPosterGenerator {

    fun renderPosterBitmap(
        todayMinutes: Int,
        streakDays: Int,
        totalDays: Int,
        quote: String,
        customBgPath: String? = null
    ): Bitmap {
        val width = 1080
        val height = 1480
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val customBg = customBgPath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
        if (customBg != null) {
            canvas.drawBitmap(customBg, null, Rect(0, 0, width, height), null)
            val dim = Paint().apply { color = Color.argb(90, 0, 0, 0) }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(
                        Color.parseColor("#1A2980"),
                        Color.parseColor("#26D0CE")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        // Card container
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(238, 255, 255, 255)
        }
        val cardRect = RectF(80f, 160f, width - 80f, height - 160f)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val dateStr = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA).format(Date())

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("番茄专注 · 本地打卡", 140f, 280f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 34f
        }
        canvas.drawText(dateStr, 140f, 340f, subPaint)

        // Pill badges (matching original check-in poster vibe)
        drawStatBadge(canvas, 140f, 420f, 380f, 170f, "#FFF3E0", "#E65100", "连续专注", "${streakDays} 天")
        drawStatBadge(canvas, 560f, 420f, 380f, 170f, "#E8F5E9", "#2E7D32", "累计专注", "${totalDays} 天")
        drawStatBadge(canvas, 140f, 620f, 800f, 190f, "#E3F2FD", "#1565C0", "今日专注总时长", "${todayMinutes} 分钟")

        // Quote section
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#374151")
            textSize = 40f
        }
        val lines = wrapText("“ $quote ”", quotePaint, 780f)
        var y = 920f
        lines.forEach { line ->
            canvas.drawText(line, 140f, y, quotePaint)
            y += 58f
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF")
            textSize = 30f
        }
        canvas.drawText("纯本地离线版 · 番茄ToDo Pure", 140f, height - 220f, footerPaint)

        return bmp
    }

    private fun drawStatBadge(
        canvas: Canvas,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        bgHex: String,
        fgHex: String,
        label: String,
        value: String
    ) {
        val rect = RectF(left, top, left + w, top + h)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(bgHex) }
        canvas.drawRoundRect(rect, 28f, 28f, bg)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 32f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(fgHex)
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, left + 32f, top + 60f, labelPaint)
        canvas.drawText(value, left + 32f, top + 128f, valuePaint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        for (ch in text) {
            val candidate = current.toString() + ch
            if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                result.add(current.toString())
                current = StringBuilder(ch.toString())
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Result<String> = runCatching {
        val filename = "TomatoCheckIn_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TomatoToDo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("无法创建相册文件")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("无法写入相册")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "相册 Pictures/TomatoToDo/$filename"
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                "TomatoToDo"
            ).apply { mkdirs() }
            val file = File(dir, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        }
    }
}
