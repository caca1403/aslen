package com.aslen.app.vision

import android.graphics.Bitmap
import android.graphics.Color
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Gerçek cihaz-içi görüntü işleme motoru (offline, 0 ms sunucu maliyeti):
 * 1) ML Kit Object Detection -> gerçek nesneler üstünde dokunulabilir (x, y) pinler
 * 2) ML Kit Image Labeling -> güven skorlu sahne & nesne etiketleri
 * 3) ML Kit OCR -> ürün etiketi, içindekiler ve ekran görüntüsü metni okuma
 * 4) Palette + anlamlı renk/durum ölçümü (ör. bitki sararma oranı, baskın tonlar)
 */
class OnDeviceVisionEngine {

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
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)

        // 1) ML Kit Image Labeling
        val labels = runCatching {
            imageLabeler.process(inputImage).await()
                .sortedByDescending { it.confidence }
                .take(6)
                .map { "${it.text} (%${(it.confidence * 100).roundToInt()})" }
        }.getOrDefault(emptyList())

        // 2) ML Kit Object Detection -> gerçek nesne pinleri
        val detectedObjects = runCatching {
            objectDetector.process(inputImage).await()
        }.getOrDefault(emptyList())

        val pins = detectedObjects.take(5).mapIndexed { index, obj ->
            val box = obj.boundingBox
            val cx = ((box.left + box.right) / 2f / width.toFloat()).coerceIn(0.08f, 0.92f)
            val cy = ((box.top + box.bottom) / 2f / height.toFloat()).coerceIn(0.08f, 0.92f)
            val bestLabel = obj.labels.maxByOrNull { it.confidence }
            val labelName = translateCategory(bestLabel?.text ?: "Nesne ${index + 1}")
            val conf = bestLabel?.confidence ?: 0.72f
            val areaPct = ((box.width().toFloat() * box.height().toFloat()) / (width * height) * 100f)
                .roundToInt().coerceIn(1, 100)
            DetectedPin(
                id = index + 1,
                label = labelName,
                confidence = conf,
                normX = cx,
                normY = cy,
                detail = "Cihaz içi ML Kit tespiti · Kare alanının %$areaPct'i · Güven %${(conf * 100).roundToInt()}"
            )
        }.toMutableList()

        // 3) ML Kit OCR (etiket / içindekiler / ekran metni)
        val ocrText = runCatching {
            textRecognizer.process(inputImage).await().text.trim()
        }.getOrDefault("")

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
                        "Etiket/metin bölgesi cihaz içinde okundu (${ocrText.length} karakter)."
                    } else {
                        "Ana görsel odak noktası cihaz içinde sınıflandırıldı."
                    }
                )
            )
        }

        // 4) Baskın renkler + anlamlı renk/durum analizi (sadece gerektiğinde gösterilir)
        val palette = runCatching { Palette.from(bitmap).generate() }.getOrNull()
        val domColor = palette?.dominantSwatch?.rgb ?: Color.parseColor("#1F5E4B")
        val secColor = palette?.vibrantSwatch?.rgb ?: palette?.mutedSwatch?.rgb ?: Color.parseColor("#C46D22")

        val colorStats = measureMeaningfulColors(bitmap)
        val isPlantLike = labels.any {
            val l = it.lowercase()
            l.contains("plant") || l.contains("leaf") || l.contains("flower") || l.contains("tree") || l.contains("fruit")
        }
        val colorNote = when {
            isPlantLike && colorStats.yellowBrownRatio >= 15 ->
                "Bitki/yaprak bölgesinde %${colorStats.yellowBrownRatio} sarı-kahverengi stres tonu ve %${colorStats.greenRatio} sağlıklı yeşil ölçüldü."
            isPlantLike ->
                "Bitki dokusunda %${colorStats.greenRatio} sağlıklı yeşil ton ağırlıklı; belirgin sararma saptanmadı."
            colorStats.brightness < 30 ->
                "Fotoğraf düşük ışıkta çekilmiş (parlaklık ${colorStats.brightness}/100); daha net ölçüm için aydınlık açı önerilir."
            colorStats.brightness > 85 ->
                "Yüzeyde yüksek parlaklık/yansıma var (${colorStats.brightness}/100)."
            else ->
                "Aydınlatma dengeli (${colorStats.brightness}/100); cihaz içi nesne ve metin okumaya uygun."
        }

        VisionSummary(
            hasImage = true,
            imageWidth = width,
            imageHeight = height,
            labels = labels,
            ocrText = ocrText.take(1200),
            pins = pins,
            dominantHex = String.format("#%06X", 0xFFFFFF and domColor),
            secondaryHex = String.format("#%06X", 0xFFFFFF and secColor),
            brightnessScore = colorStats.brightness,
            greenRatioPercent = colorStats.greenRatio,
            yellowBrownRatioPercent = colorStats.yellowBrownRatio,
            colorNote = colorNote
        )
    }

    private data class ColorStats(
        val brightness: Int,
        val greenRatio: Int,
        val yellowBrownRatio: Int
    )

    private fun measureMeaningfulColors(bitmap: Bitmap): ColorStats {
        val scaled = Bitmap.createScaledBitmap(bitmap, 96, 96, true)
        val pixels = IntArray(96 * 96)
        scaled.getPixels(pixels, 0, 96, 0, 0, 96, 96)
        val hsv = FloatArray(3)
        var sumV = 0f
        var greenCount = 0
        var yellowBrownCount = 0
        for (px in pixels) {
            Color.colorToHSV(px, hsv)
            val h = hsv[0]
            val s = hsv[1]
            val v = hsv[2]
            sumV += v
            if (s > 0.18f && v > 0.15f) {
                if (h in 70f..165f) greenCount++
                else if (h in 18f..69f) yellowBrownCount++
            }
        }
        val total = pixels.size.toFloat()
        if (scaled != bitmap) scaled.recycle()
        return ColorStats(
            brightness = ((sumV / total) * 100f).roundToInt().coerceIn(0, 100),
            greenRatio = ((greenCount / total) * 100f).roundToInt().coerceIn(0, 100),
            yellowBrownRatio = ((yellowBrownCount / total) * 100f).roundToInt().coerceIn(0, 100)
        )
    }

    private fun translateCategory(raw: String): String = when (raw.lowercase()) {
        "food", "food good" -> "Gıda / İçecek"
        "plant" -> "Bitki / Yaprak"
        "home good" -> "Ev Eşyası"
        "fashion good" -> "Giyim / Aksesuar"
        "place" -> "Mekân / Ortam"
        else -> raw
    }
}
