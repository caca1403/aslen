package com.aslen.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import java.io.File
import java.io.FileOutputStream

/**
 * Offline 1080x1350 editorial PNG infographic poster generator.
 * Uses dynamic badge sizing, crop-accurate pin projection, vertical overflow guards,
 * and unique profile-scoped filenames so Coil never serves a stale poster.
 */
class PosterGenerator(private val context: Context) {

    private object PosterPalette {
        val paper = Color.parseColor("#F7F4EE")
        val paperWell = Color.parseColor("#EAE4D8")
        val sage = Color.parseColor("#CBD5CD")
        val ink = Color.parseColor("#101012")
        val muted = Color.parseColor("#52565E")
        val divider = Color.parseColor("#D8D2C5")
        val pinFill = Color.parseColor("#B94A3E")
        val track = Color.parseColor("#DCE3EE")
        val indigo = Color.parseColor("#4349C6")
        val verdictTrue = Color.parseColor("#166534")
        val verdictPartial = Color.parseColor("#9A5207")
        val verdictMyth = Color.parseColor("#A92B20")
        val verdictInfo = Color.parseColor("#1E3A8A")
    }

    fun generatePoster(result: AnalysisResult, bitmap: Bitmap?): File {
        val width = 1080
        val height = 1350
        val maxContentBottom = height - 118f
        val marginX = 64f
        val contentWidth = width - (marginX * 2f).toInt()

        val outBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        var drawBitmap: Bitmap? = null
        try {
            val canvas = Canvas(outBmp)
            canvas.drawColor(PosterPalette.paper)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Top accent band
            paint.color = PosterPalette.ink
            canvas.drawRect(0f, 0f, width.toFloat(), 14f, paint)

            // Brand header (measured tagline offset prevents overlap on OEM fonts)
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PosterPalette.ink
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            val brandText = "ASLEN"
            canvas.drawText(brandText, marginX, 82f, brandPaint)

            val tagX = marginX + brandPaint.measureText(brandText) + 24f
            val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PosterPalette.muted
                textSize = 23f
            }
            val maxTagWidth = (width - marginX - tagX).toInt().coerceAtLeast(120)
            val tagText = TextUtils.ellipsize(
                "Her şeyin aslı · ${result.profileUsed.title}",
                tagPaint,
                maxTagWidth.toFloat(),
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(tagText, tagX, 79f, tagPaint)

            // Photo card + crop-accurate pins
            val photoRect = RectF(marginX, 118f, width - marginX, 638f)
            val validBitmap = bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0
            if (validBitmap) {
                val srcBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap!!.config == Bitmap.Config.HARDWARE) {
                    bitmap.copy(Bitmap.Config.ARGB_8888, false).also { drawBitmap = it }
                } else {
                    bitmap!!
                }
                val srcRect = centerCropRect(srcBmp.width, srcBmp.height, photoRect.width(), photoRect.height())
                val saveCount = canvas.save()
                val clipPath = Path().apply { addRoundRect(photoRect, 28f, 28f, Path.Direction.CW) }
                canvas.clipPath(clipPath)
                canvas.drawBitmap(srcBmp, srcRect, photoRect, paint)

                // Project pins through centerCropRect so portrait/wide photos align accurately
                val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 21f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                val fontMetrics = numPaint.fontMetrics
                val textOffsetY = -(fontMetrics.ascent + fontMetrics.descent) / 2f

                result.vision.pins.take(4).forEach { pin ->
                    val nx = pin.normX.takeIf { it.isFinite() } ?: return@forEach
                    val ny = pin.normY.takeIf { it.isFinite() } ?: return@forEach
                    val srcX = nx * srcBmp.width
                    val srcY = ny * srcBmp.height
                    if (srcX < srcRect.left || srcX > srcRect.right || srcY < srcRect.top || srcY > srcRect.bottom) {
                        return@forEach
                    }
                    val px = photoRect.left + ((srcX - srcRect.left) / srcRect.width().coerceAtLeast(1)) * photoRect.width()
                    val py = photoRect.top + ((srcY - srcRect.top) / srcRect.height().coerceAtLeast(1)) * photoRect.height()
                    paint.color = Color.WHITE
                    canvas.drawCircle(px, py, 24f, paint)
                    paint.color = PosterPalette.pinFill
                    canvas.drawCircle(px, py, 19f, paint)
                    canvas.drawText("${pin.id}", px, py + textOffsetY, numPaint)
                }
                canvas.restoreToCount(saveCount)
            } else {
                paint.color = PosterPalette.sage
                canvas.drawRoundRect(photoRect, 28f, 28f, paint)
                val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PosterPalette.ink
                    textSize = 34f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("Metin & Veri Analizi", width / 2f, photoRect.centerY() + 12f, emptyPaint)
            }

            // Title (strict 2-3 lines budget)
            var cursorY = 684f
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PosterPalette.ink
                textSize = 44f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            cursorY += drawWrapped(canvas, result.title, titlePaint, marginX, cursorY, contentWidth, maxLines = 2) + 18f

            // Summary (strict 3 lines budget)
            val summaryText = result.profileAdaptiveSummary[result.profileUsed.name] ?: result.oneLineSummary
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PosterPalette.ink
                textSize = 29f
            }
            cursorY += drawWrapped(canvas, summaryText, bodyPaint, marginX, cursorY, contentWidth, maxLines = 3) + 28f

            // Verdict badge with dynamic measured width
            if (cursorY + 60f <= maxContentBottom) {
                val verdictColor = when (result.mythCheck.verdict) {
                    MythVerdict.TRUE -> PosterPalette.verdictTrue
                    MythVerdict.PARTIAL -> PosterPalette.verdictPartial
                    MythVerdict.MYTH -> PosterPalette.verdictMyth
                    MythVerdict.INFO -> PosterPalette.verdictInfo
                }
                val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 25f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val badgeLabel = "Doğrulama: ${result.mythCheck.verdict.label}"
                val maxBadgeWidth = (width - marginX * 2f)
                val ellipsizedBadge = TextUtils.ellipsize(
                    badgeLabel,
                    badgePaint,
                    maxBadgeWidth - 48f,
                    TextUtils.TruncateAt.END
                ).toString()
                val badgeWidth = (badgePaint.measureText(ellipsizedBadge) + 48f).coerceAtMost(maxBadgeWidth)
                paint.color = verdictColor
                val badgeRect = RectF(marginX, cursorY, marginX + badgeWidth, cursorY + 56f)
                canvas.drawRoundRect(badgeRect, 14f, 14f, paint)
                val fm = badgePaint.fontMetrics
                val baseline = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f
                canvas.drawText(ellipsizedBadge, marginX + 24f, baseline, badgePaint)
                cursorY += 86f
            }

            // Kaggle live metadata block (only drawn if vertical budget allows)
            result.kaggleInsight?.let { k ->
                if (cursorY + 112f <= maxContentBottom) {
                    val kTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = PosterPalette.indigo
                        textSize = 25f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val headerText = if (k.isLiveVerified) {
                        "Canlı Kaggle · ${k.slug}"
                    } else {
                        "Kaggle · ${k.slug}"
                    }
                    val kHeaderHeight = drawWrapped(
                        canvas,
                        headerText,
                        kTitlePaint,
                        marginX,
                        cursorY,
                        contentWidth,
                        maxLines = 1
                    )
                    cursorY += kHeaderHeight + 16f

                    val barBg = RectF(marginX, cursorY, width - marginX, cursorY + 26f)
                    paint.color = PosterPalette.track
                    canvas.drawRoundRect(barBg, 13f, 13f, paint)

                    val fillRatio = when {
                        k.isLiveVerified && k.usabilityRating > 0f -> k.usabilityRating.coerceIn(0f, 1f)
                        k.percentile > 0 -> (k.percentile / 100f).coerceIn(0f, 1f)
                        else -> 0.5f
                    }
                    val fillW = ((width - marginX * 2f) * fillRatio).coerceAtLeast(26f)
                    paint.color = PosterPalette.indigo
                    canvas.drawRoundRect(RectF(marginX, cursorY, (marginX + fillW).coerceAtMost(width - marginX), cursorY + 26f), 13f, 13f, paint)
                    cursorY += 42f

                    val kSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = PosterPalette.muted
                        textSize = 23f
                    }
                    val summaryLine = if (k.isLiveVerified) {
                        val score10 = String.format(java.util.Locale.US, "%.1f/10", k.usabilityRating * 10f)
                        "${k.downloadCount} indirme · ${k.voteCount} oy · ${k.kernelCount} notebook · Skor $score10"
                    } else {
                        k.metricName.ifBlank { "Canlı Kaggle araması" }
                    }
                    if (cursorY + 34f <= maxContentBottom) {
                        drawWrapped(
                            canvas,
                            summaryLine,
                            kSubPaint,
                            marginX,
                            cursorY,
                            contentWidth,
                            maxLines = 1
                        )
                    }
                }
            }

            // Footer
            paint.color = PosterPalette.divider
            canvas.drawLine(marginX, height - 92f, width - marginX, height - 92f, paint)
            val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PosterPalette.muted
                textSize = 22f
            }
            val footerText = TextUtils.ellipsize(
                "aslen.app · ${result.aiEngineLabel}",
                footPaint,
                contentWidth.toFloat(),
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(footerText, marginX, height - 46f, footPaint)

            if (!context.cacheDir.exists()) context.cacheDir.mkdirs()
            val file = File(context.cacheDir, "aslen-poster-${result.id}-${result.profileUsed.name}.png")
            FileOutputStream(file).use { outBmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            return file
        } finally {
            drawBitmap?.let { if (!it.isRecycled) it.recycle() }
            if (!outBmp.isRecycled) outBmp.recycle()
        }
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Int,
        maxLines: Int
    ): Float {
        if (text.isBlank()) return 0f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1f)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
        val safeSrcW = srcW.coerceAtLeast(1)
        val safeSrcH = srcH.coerceAtLeast(1)
        val srcRatio = safeSrcW.toFloat() / safeSrcH.toFloat()
        val dstRatio = dstW.coerceAtLeast(1f) / dstH.coerceAtLeast(1f)
        return if (srcRatio > dstRatio) {
            val newW = (safeSrcH * dstRatio).toInt().coerceIn(1, safeSrcW)
            val left = (safeSrcW - newW) / 2
            Rect(left, 0, left + newW, safeSrcH)
        } else {
            val newH = (safeSrcW / dstRatio).toInt().coerceIn(1, safeSrcH)
            val top = (safeSrcH - newH) / 2
            Rect(0, top, safeSrcW, top + newH)
        }
    }
}
