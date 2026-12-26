package com.aslen.app.vision

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.palette.graphics.Palette
import com.aslen.app.model.DetectedPin
import com.aslen.app.model.VisionSummary
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.util.Locale
import kotlin.math.roundToInt

/**
 * On-device ML Kit + color analysis engine (offline, parallel execution, safe cancellation & cleanup).
 */
class OnDeviceVisionEngine : Closeable {

    private val objectDetector by lazy {
        val options = ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
        ObjectDetection.getClient(options)
    }

    private val imageLabeler by lazy {
        val options = ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.55f)
            .build()
        ImageLabeling.getClient(options)
    }

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun analyze(bitmap: Bitmap): VisionSummary = withContext(Dispatchers.Default) {
        val safeBitmap = ensureSoftwareBitmap(bitmap)
        var cancelled = false
        try {
            val inputImage = InputImage.fromBitmap(safeBitmap, 0)
            val width = safeBitmap.width.coerceAtLeast(1)
            val height = safeBitmap.height.coerceAtLeast(1)

            val (labels, detectedObjects, ocrText) = coroutineScope {
                val labelsDeferred = async {
                    try {
                        imageLabeler.process(inputImage).await()
                            .sortedByDescending { it.confidence }
                            .take(6)
                            .map { "${it.text} (%${(it.confidence * 100).roundToInt()})" }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
                val objectsDeferred = async {
                    try {
                        objectDetector.process(inputImage).await()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
                val ocrDeferred = async {
                    try {
                        textRecognizer.process(inputImage).await().text.trim()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        ""
                    }
                }
                Triple(labelsDeferred.await(), objectsDeferred.await(), ocrDeferred.await())
            }

            val pins = detectedObjects.take(5).mapIndexed { index, obj ->
                val box = obj.boundingBox
                val cx = ((box.left + box.right) / 2f / width.toFloat()).coerceIn(0.08f, 0.92f)
                val cy = ((box.top + box.bottom) / 2f / height.toFloat()).coerceIn(0.08f, 0.92f)
                val bestLabel = obj.labels.maxByOrNull { it.confidence }
                val labelName = translateCategory(bestLabel?.text ?: "Nesne ${index + 1}")
                val conf = (bestLabel?.confidence ?: 0.72f).takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.72f
                val areaPct = ((box.width().toFloat() * box.height().toFloat()) / (width.toFloat() * height.toFloat()) * 100f)
                    .roundToInt().coerceIn(1, 100)
                DetectedPin(
                    id = index + 1,
                    label = labelName,
                    confidence = conf,
                    normX = cx,
                    normY = cy,
                    detail = "Cihaz içi tespit · Alan %$areaPct · Güven %${(conf * 100).roundToInt()}"
                )
            }.toMutableList()

            if (pins.isEmpty()) {
                val fallbackLabel = labels.firstOrNull()?.substringBefore(" (") ?: "Ana Odak"
                pins.add(
                    DetectedPin(
                        id = 1,
                        label = translateCategory(fallbackLabel),
                        confidence = 0.80f,
                        normX = 0.50f,
                        normY = 0.48f,
                        detail = if (ocrText.isNotBlank()) {
                            "Metin bölgesi cihaz içinde okundu (${ocrText.length} karakter)."
                        } else {
                            "Ana görsel odak noktası sınıflandırıldı."
                        }
                    )
                )
            }

            val thumb = Bitmap.createScaledBitmap(safeBitmap, 96, 96, true)
            val palette = runCatching { Palette.from(thumb).generate() }.getOrNull()
            val domColor = palette?.dominantSwatch?.rgb ?: Color.parseColor("#1F5E4B")
            val secColor = palette?.vibrantSwatch?.rgb ?: palette?.mutedSwatch?.rgb ?: Color.parseColor("#C46D22")
            val colorStats = measureMeaningfulColors(thumb)
            if (thumb !== safeBitmap && !thumb.isRecycled) thumb.recycle()

            val isPlantLike = labels.any {
                val l = it.lowercase(Locale.ROOT)
                l.contains("plant") || l.contains("leaf") || l.contains("flower") || l.contains("tree") || l.contains("fruit")
            }
            val colorNote = when {
                isPlantLike && colorStats.yellowBrownRatio >= 15 ->
                    "Bitki dokusunda %${colorStats.yellowBrownRatio} sarı-kahverengi stres tonu ve %${colorStats.greenRatio} yeşil ölçüldü."
                isPlantLike ->
                    "Bitki dokusunda %${colorStats.greenRatio} yeşil ton ağırlıklı; belirgin sararma saptanmadı."
                colorStats.brightness < 30 ->
                    "Düşük ışıkta çekilmiş (${colorStats.brightness}/100); daha aydınlık açı daha net sonuç verir."
                colorStats.brightness > 85 ->
                    "Yüzeyde yüksek parlaklık/yansıma var (${colorStats.brightness}/100)."
                else ->
                    "Aydınlatma dengeli (${colorStats.brightness}/100); nesne ve metin okumaya uygun."
            }

            VisionSummary(
                hasImage = true,
                imageWidth = width,
                imageHeight = height,
                labels = labels,
                ocrText = ocrText.take(1200),
                pins = pins,
                dominantHex = String.format(Locale.US, "#%06X", 0xFFFFFF and domColor),
                secondaryHex = String.format(Locale.US, "#%06X", 0xFFFFFF and secColor),
                brightnessScore = colorStats.brightness,
                greenRatioPercent = colorStats.greenRatio,
                yellowBrownRatioPercent = colorStats.yellowBrownRatio,
                colorNote = colorNote
            )
        } catch (ce: CancellationException) {
            cancelled = true
            throw ce
        } finally {
            // Do not recycle while an in-flight ML Kit task may still read safeBitmap after cancellation.
            if (!cancelled && safeBitmap !== bitmap && !safeBitmap.isRecycled) {
                safeBitmap.recycle()
            }
        }
    }

    override fun close() {
        runCatching { objectDetector.close() }
        runCatching { imageLabeler.close() }
        runCatching { textRecognizer.close() }
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
    }

    private data class ColorStats(
        val brightness: Int,
        val greenRatio: Int,
        val yellowBrownRatio: Int
    )

    private fun measureMeaningfulColors(scaled: Bitmap): ColorStats {
        val w = scaled.width.coerceAtLeast(1)
        val h = scaled.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        val hsv = FloatArray(3)
        var sumV = 0f
        var greenCount = 0
        var yellowBrownCount = 0
        for (px in pixels) {
            Color.colorToHSV(px, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val valC = hsv[2]
            sumV += valC
            if (sat > 0.18f && valC > 0.15f) {
                if (hue in 70f..165f) greenCount++
                else if (hue in 18f..69f) yellowBrownCount++
            }
        }
        val total = pixels.size.toFloat().coerceAtLeast(1f)
        return ColorStats(
            brightness = ((sumV / total) * 100f).roundToInt().coerceIn(0, 100),
            greenRatio = ((greenCount / total) * 100f).roundToInt().coerceIn(0, 100),
            yellowBrownRatio = ((yellowBrownCount / total) * 100f).roundToInt().coerceIn(0, 100)
        )
    }

    private fun translateCategory(raw: String): String = when (raw.lowercase(Locale.ROOT)) {
        "food", "food good" -> "Gıda / İçecek"
        "plant" -> "Bitki / Yaprak"
        "home good" -> "Ev Eşyası"
        "fashion good" -> "Giyim / Aksesuar"
        "place" -> "Mekân / Ortam"
        else -> raw
    }
}
