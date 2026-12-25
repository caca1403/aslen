package com.aslen.app.export

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import java.io.File
import java.io.FileOutputStream

/**
 * 1 Tık 1080x1350 PNG İnfografik Poster üreticisi (offline Android Canvas).
 * Sıcak editoryal kemik-kağıt (#F7F4EE), Aslen Zümrüt (#1F5E4B) ve Sıcak Kehribar (#C46D22).
 */
class PosterGenerator(private val context: Context) {

    fun generatePoster(result: AnalysisResult, bitmap: Bitmap?): File {
        val width = 1080
        val height = 1350
        val outBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBmp)

        // Kemik-kağıt arka plan
        canvas.drawColor(Color.parseColor("#F7F4EE"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val emerald = Color.parseColor("#1F5E4B")
        val amber = Color.parseColor("#C46D22")
        val ink = Color.parseColor("#17191C")
        val muted = Color.parseColor("#5C626B")

        // Üst şerit
        paint.color = emerald
        canvas.drawRect(0f, 0f, width.toFloat(), 16f, paint)

        // Marka başlığı
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("ASLEN", 64f, 84f, brandPaint)

        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 24f
        }
        canvas.drawText("Her şeyin aslı, tek karede · ${result.profileUsed.title}", 210f, 82f, tagPaint)

        // Fotoğraf alanı + nesne pinleri
        val photoRect = RectF(64f, 120f, width - 64f, 640f)
        if (bitmap != null) {
            val saveCount = canvas.save()
            val clipPath = Path().apply { addRoundRect(photoRect, 28f, 28f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            val srcRect = centerCropRect(bitmap.width, bitmap.height, photoRect.width(), photoRect.height())
            canvas.drawBitmap(bitmap, srcRect, photoRect, paint)
            canvas.restoreToCount(saveCount)

            // Nesne pinleri
            result.vision.pins.take(4).forEach { pin ->
                val px = photoRect.left + pin.normX * photoRect.width()
                val py = photoRect.top + pin.normY * photoRect.height()
                paint.color = Color.WHITE
                canvas.drawCircle(px, py, 24f, paint)
                paint.color = amber
                canvas.drawCircle(px, py, 19f, paint)
                val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("${pin.id}", px, py + 8f, numPaint)
            }
        } else {
            paint.color = Color.parseColor("#EAE4D8")
            canvas.drawRoundRect(photoRect, 28f, 28f, paint)
            val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = emerald
                textSize = 34f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Metin & Veri Bilimi Analizi", width / 2f, 390f, emptyPaint)
        }

        // Başlık
        var cursorY = 690f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 46f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY += drawWrapped(canvas, result.title, titlePaint, 64f, cursorY, width - 128) + 18f

        // Özet
        val summaryText = result.profileAdaptiveSummary[result.profileUsed.name] ?: result.oneLineSummary
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 30f
        }
        cursorY += drawWrapped(canvas, summaryText, bodyPaint, 64f, cursorY, width - 128) + 28f

        // Hurafe Damgası
        val verdictColor = when (result.mythCheck.verdict) {
            MythVerdict.TRUE -> Color.parseColor("#166534")
            MythVerdict.PARTIAL -> Color.parseColor("#9A5207")
            MythVerdict.MYTH -> Color.parseColor("#A92B20")
            MythVerdict.INFO -> Color.parseColor("#1E4079")
        }
        paint.color = verdictColor
        val badgeRect = RectF(64f, cursorY, 440f, cursorY + 56f)
        canvas.drawRoundRect(badgeRect, 14f, 14f, paint)
        val badgeText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Doğrulama: ${result.mythCheck.verdict.label}", 88f, cursorY + 37f, badgeText)
        cursorY += 80f

        // Kaggle Persentil Çubuğu
        result.kaggleInsight?.let { k ->
            val kTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E4079")
                textSize = 26f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("Kaggle Kanıtı · ${k.slug} (${k.recordCount} kayıt)", 64f, cursorY, kTitle)
            cursorY += 20f

            val barBg = RectF(64f, cursorY, width - 64f, cursorY + 28f)
            paint.color = Color.parseColor("#DCE3EE")
            canvas.drawRoundRect(barBg, 14f, 14f, paint)

            val fillRight = 64f + ((width - 128f) * (k.percentile / 100f))
            paint.color = Color.parseColor("#1E4079")
            canvas.drawRoundRect(RectF(64f, cursorY, fillRight, cursorY + 28f), 14f, 14f, paint)
            cursorY += 58f

            val kSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 24f
            }
            drawWrapped(canvas, "Persentil: %${k.percentile} · ${k.metricName}", kSub, 64f, cursorY, width - 128)
        }

        // Alt imza
        paint.color = Color.parseColor("#DDD6C8")
        canvas.drawLine(64f, height - 92f, width - 64f, height - 92f, paint)
        val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 24f
        }
        canvas.drawText("aslen.app · ML Kit + Gemini Flash + Kaggle Veri Köprüsü", 64f, height - 46f, footPaint)

        val file = File(context.cacheDir, "aslen-poster-${result.id}.png")
        FileOutputStream(file).use { outBmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        outBmp.recycle()
        return file
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Int
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1f)
            .setMaxLines(4)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        val dstRatio = dstW / dstH
        return if (srcRatio > dstRatio) {
            val newW = (srcH * dstRatio).toInt()
            val left = (srcW - newW) / 2
            Rect(left, 0, left + newW, srcH)
        } else {
            val newH = (srcW / dstRatio).toInt()
            val top = (srcH - newH) / 2
            Rect(0, top, srcW, top + newH)
        }
    }
}
