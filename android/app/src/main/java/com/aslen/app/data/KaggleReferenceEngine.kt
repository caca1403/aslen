package com.aslen.app.data

import android.content.Context
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.MlProblemCard
import com.aslen.app.model.VisionSummary
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

@Serializable
private data class KaggleCatalogFile(
    val version: String,
    val datasets: List<KaggleDatasetEntry>
)

@Serializable
private data class KaggleDatasetEntry(
    val id: String,
    val domain: String,
    val slug: String,
    val url: String,
    val recordCount: Int,
    val metricName: String,
    val unit: String,
    val keywords: List<String>,
    val histogramBins: List<Int>,
    val binLabels: List<String>,
    val medianValue: Double,
    val defaultMlProblem: DefaultMlProblem
)

@Serializable
private data class DefaultMlProblem(
    val taskType: String,
    val target: String,
    val features: List<String>,
    val suggestedModel: String,
    val evaluationMetric: String
)

class KaggleReferenceEngine(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val catalog: KaggleCatalogFile by lazy {
        val raw = context.assets.open("kaggle_reference.json").bufferedReader().use { it.readText() }
        json.decodeFromString<KaggleCatalogFile>(raw)
    }

    fun matchInsight(
        query: String,
        vision: VisionSummary,
        questions: List<String> = emptyList()
    ): KaggleInsight {
        val haystack = buildString {
            append(query.lowercase())
            append(' ')
            append(vision.ocrText.lowercase())
            append(' ')
            append(vision.labels.joinToString(" ").lowercase())
        }

        val chosen = catalog.datasets.maxByOrNull { ds ->
            ds.keywords.count { kw -> haystack.contains(kw.lowercase()) }
        } ?: catalog.datasets.first()

        val observedValue = computeObservedValue(chosen.id, vision, haystack)
        val binCount = chosen.histogramBins.size.coerceAtLeast(1)
        val normalizedPos = when (chosen.id) {
            "plant" -> (observedValue / 70.0).coerceIn(0.0, 0.99)
            else -> (observedValue / 100.0).coerceIn(0.0, 0.99)
        }
        val highlightIndex = (normalizedPos * binCount).toInt().coerceIn(0, binCount - 1)
        val total = chosen.histogramBins.sum().coerceAtLeast(1)
        val cumulativeBefore = chosen.histogramBins.take(highlightIndex + 1).sum()
        val percentile = ((cumulativeBefore.toDouble() / total.toDouble()) * 100.0)
            .roundToInt().coerceIn(5, 99)

        val interpretation =
            "Ölçülen değer (${formatNum(observedValue)} ${chosen.unit}), ${chosen.recordCount} kayıtlı " +
                "'${chosen.slug}' Kaggle dağılımında %$percentile. persentilde yer alıyor " +
                "(veri seti medyanı: ${formatNum(chosen.medianValue)} ${chosen.unit})."

        val baseProblem = chosen.defaultMlProblem
        val mlCards = (questions.ifEmpty {
            listOf(
                "${chosen.domain} alanında gözlenen bu değişimin ana nedeni nedir?",
                "Bu örneğin risk/kalite sınıfı otomatik tahmin edilebilir mi?",
                "Benzer gözlemler zaman serisinde nasıl bir trend izler?"
            )
        }).take(3).mapIndexed { idx, q ->
            when (idx) {
                0 -> MlProblemCard(
                    question = q,
                    taskType = baseProblem.taskType,
                    target = baseProblem.target,
                    features = baseProblem.features,
                    suggestedModel = baseProblem.suggestedModel,
                    evaluationMetric = baseProblem.evaluationMetric
                )
                1 -> MlProblemCard(
                    question = q,
                    taskType = "Anomali & Eşik Tespiti",
                    target = "is_outlier_above_p85",
                    features = baseProblem.features.take(3) + "brightness_score",
                    suggestedModel = "Isolation Forest / One-Class SVM",
                    evaluationMetric = "Precision-Recall AUC"
                )
                else -> MlProblemCard(
                    question = q,
                    taskType = "Kişiselleştirilmiş Karar & Öneri",
                    target = "action_effectiveness_score",
                    features = baseProblem.features.take(2) + listOf("user_profile", "historical_trend"),
                    suggestedModel = "LightGBM Ranker + SHAP",
                    evaluationMetric = "NDCG@3 & MAE"
                )
            }
        }

        val roadmap = buildDefaultRoadmap(chosen, observedValue)
        val queries = buildDefaultQueries(chosen, query)

        return KaggleInsight(
            datasetId = chosen.id,
            domain = chosen.domain,
            slug = chosen.slug,
            url = chosen.url,
            recordCount = chosen.recordCount,
            metricName = chosen.metricName,
            unit = chosen.unit,
            observedValue = observedValue,
            percentile = percentile,
            histogramBins = chosen.histogramBins,
            binLabels = chosen.binLabels,
            highlightBinIndex = highlightIndex,
            interpretation = interpretation,
            mlCards = mlCards,
            projectTitle = "${chosen.domain} — Uçtan Uca Veri Bilimi Projesi",
            projectRoadmap = roadmap,
            kaggleQueries = queries
        )
    }

    private fun buildDefaultRoadmap(
        chosen: KaggleDatasetEntry,
        observedValue: Double
    ): List<com.aslen.app.model.DataScienceStep> = listOf(
        com.aslen.app.model.DataScienceStep(
            phase = "Aşama 1 · Keşif (EDA)",
            title = "Veri Setini İndir & Dağılımı İncele",
            action = "'${chosen.slug}' (${chosen.recordCount} kayıt) içindeki eksik değerleri, aykırı gözlemleri ve ${chosen.metricName} (gözlenen: ${formatNum(observedValue)} ${chosen.unit}) dağılımını çıkar.",
            toolOrMethod = "Pandas · Sweetviz / Seaborn"
        ),
        com.aslen.app.model.DataScienceStep(
            phase = "Aşama 2 · Özellikler",
            title = "Özellik Mühendisliği (Feature Engineering)",
            action = "${chosen.defaultMlProblem.features.joinToString(", ")} sütunlarından oran, etkileşim ve eşik bayrakları üret; görsellerde renk/doku vektörü çıkar.",
            toolOrMethod = "Scikit-Learn Pipeline · OpenCV/ML Kit"
        ),
        com.aslen.app.model.DataScienceStep(
            phase = "Aşama 3 · Modelleme",
            title = "Baseline + Güçlü Model Kıyaslaması",
            action = "Önce basit baseline kur, ardından ${chosen.defaultMlProblem.suggestedModel} ile 5-katlı çapraz doğrulama (Cross-Validation) yaparak hata farkını ölç.",
            toolOrMethod = chosen.defaultMlProblem.suggestedModel
        ),
        com.aslen.app.model.DataScienceStep(
            phase = "Aşama 4 · Yorum & Ürün",
            title = "Açıklanabilirlik & Benchmark Raporu",
            action = "${chosen.defaultMlProblem.evaluationMetric} metriğini raporla, SHAP ile en etkili değişkenleri görselleştir ve modeli hafif formatta (ONNX/TFLite) yayınla.",
            toolOrMethod = "SHAP · Kaggle Notebook · ONNX"
        )
    )

    private fun buildDefaultQueries(
        chosen: KaggleDatasetEntry,
        query: String
    ): List<com.aslen.app.model.KaggleQueryExample> {
        val encodedSearch = java.net.URLEncoder.encode(
            query.ifBlank { chosen.domain }.take(40),
            "UTF-8"
        )
        val searchUrl = "https://www.kaggle.com/search?q=$encodedSearch+in%3Adatasets"
        return when (chosen.id) {
            "food" -> listOf(
                com.aslen.app.model.KaggleQueryExample(
                    title = "Yüksek Şekerli & Katkılı Ürün Filtreleme",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Kaggle Notebook'larında ürünler Nutri-Score (A–E) ve 100g şeker/katkı sayısına göre gruplanıp persentil sırası çıkarılır.",
                    codeSnippet = "df.groupby('nutrition_grade_fr')[['sugars_100g','additives_n']].agg(['median','count'])\ndf[df['sugars_100g'] > df['sugars_100g'].quantile(0.75)]",
                    kaggleSearchUrl = chosen.url
                ),
                com.aslen.app.model.KaggleQueryExample(
                    title = "Benzer Gıda & Etiket Veri Setlerini Keşfet",
                    datasetSlug = "Kaggle Datasets Arama",
                    howItIsQueried = "İçindekiler metni (TF-IDF) ile ürün risk sınıfı tahmin eden topluluk notebook'ları incelenir.",
                    codeSnippet = "SELECT categories, AVG(sugars_100g), COUNT(*) FROM food_facts\nWHERE additives_n >= 3 GROUP BY categories ORDER BY 2 DESC;",
                    kaggleSearchUrl = searchUrl
                )
            )
            "plant" -> listOf(
                com.aslen.app.model.KaggleQueryExample(
                    title = "Sağlıklı vs. Stresli Yaprak Sınıf Dağılımı",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "PlantVillage üzerinde 38 bitki hastalığı sınıfı, HSV renk oranları ve EfficientNet embedding'leriyle ayrıştırılır.",
                    codeSnippet = "df['is_healthy'] = df['label'].str.contains('healthy')\ndf.groupby('is_healthy')['yellow_ratio'].describe()",
                    kaggleSearchUrl = chosen.url
                ),
                com.aslen.app.model.KaggleQueryExample(
                    title = "Benzer Bitki Hastalığı Notebook'ları",
                    datasetSlug = "Kaggle Datasets Arama",
                    howItIsQueried = "Transfer learning (EfficientNet/ConvNeXt) ile yaprak stres sınıflandırması benchmark'lanır.",
                    codeSnippet = "from sklearn.metrics import classification_report\nprint(classification_report(y_val, preds, digits=3))",
                    kaggleSearchUrl = searchUrl
                )
            )
            "coffee_sleep" -> listOf(
                com.aslen.app.model.KaggleQueryExample(
                    title = "Kafein Saati & Uyku Kalitesi Korelasyonu",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Kaggle'da uyku kalitesi puanı, stres düzeyi ve kafein/yaşam tarzı değişkenleriyle korelasyon ve SHAP analiziyle sorgulanır.",
                    codeSnippet = "df.groupby('Stress Level')['Quality of Sleep'].mean()\ndf[['Sleep Duration','Stress Level','Quality of Sleep']].corr()",
                    kaggleSearchUrl = chosen.url
                ),
                com.aslen.app.model.KaggleQueryExample(
                    title = "Benzer Uyku & Kafein Veri Setleri",
                    datasetSlug = "Kaggle Datasets Arama",
                    howItIsQueried = "Zaman dilimine göre uyku bozulma olasılığı XGBoost regresyonuyla modellenir.",
                    codeSnippet = "SELECT stress_level, AVG(sleep_quality) FROM sleep_health\nGROUP BY stress_level ORDER BY stress_level;",
                    kaggleSearchUrl = searchUrl
                )
            )
            else -> listOf(
                com.aslen.app.model.KaggleQueryExample(
                    title = "${chosen.domain} Dağılım & Aykırı Değer Sorgusu",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Kaggle'da benzer sorular önce hedef metriğin çeyrekler arası dağılımı (IQR) ve grup ortalamalarıyla test edilir.",
                    codeSnippet = "q1, q3 = df['metric'].quantile([0.25, 0.75])\noutliers = df[df['metric'] > q3 + 1.5 * (q3 - q1)]",
                    kaggleSearchUrl = chosen.url
                ),
                com.aslen.app.model.KaggleQueryExample(
                    title = "Konuya Özel Kaggle Veri Seti Araması",
                    datasetSlug = "Kaggle Datasets Arama",
                    howItIsQueried = "Sorduğun soruya doğrudan uyan açık veri setleri ve yüksek oylu Kaggle Notebook'ları listelenir.",
                    codeSnippet = "df.pivot_table(index='category', values='target', aggfunc=['mean','std','count'])",
                    kaggleSearchUrl = searchUrl
                )
            )
        }
    }

    private fun computeObservedValue(datasetId: String, vision: VisionSummary, haystack: String): Double {
        return when (datasetId) {
            "plant" -> {
                if (vision.hasImage && vision.yellowBrownRatioPercent > 0) {
                    vision.yellowBrownRatioPercent.toDouble()
                } else if (haystack.contains("sarı") || haystack.contains("kur")) {
                    27.0
                } else {
                    14.0
                }
            }
            "food" -> {
                val sugarPenalty = if (haystack.contains("şeker") || haystack.contains("sugar") || haystack.contains("glikoz")) 24.0 else 0.0
                val additivePenalty = if (haystack.contains("e3") || haystack.contains("e4") || haystack.contains("aroma") || haystack.contains("aspartam")) 18.0 else 0.0
                (38.0 + sugarPenalty + additivePenalty + (vision.ocrText.length / 40.0).coerceAtMost(16.0)).coerceIn(12.0, 94.0)
            }
            "coffee_sleep" -> {
                val nightBonus = if (haystack.contains("gece") || haystack.contains("akşam") || haystack.contains("uyku")) 22.0 else 0.0
                (48.0 + nightBonus + (vision.brightnessScore * 0.12)).coerceIn(18.0, 92.0)
            }
            "cosmetics" -> {
                val harshFlag = if (haystack.contains("paraben") || haystack.contains("parfum") || haystack.contains("sulfate") || haystack.contains("alcohol")) 26.0 else 0.0
                (34.0 + harshFlag + (vision.ocrText.length / 50.0).coerceAtMost(20.0)).coerceIn(15.0, 90.0)
            }
            else -> {
                if (vision.hasImage) vision.brightnessScore.toDouble() else 56.0
            }
        }
    }

    /**
     * 1 Tık Kaggle'a yüklenebilir standart ZIP paketi üretir:
     * - dataset-metadata.json
     * - labels.csv
     * - images/ (varsa kaydedilmiş görseller)
     */
    fun exportKaggleZip(history: List<AnalysisResult>): File {
        val outFile = File(context.cacheDir, "aslen-kaggle-dataset-${System.currentTimeMillis()}.zip")
        val metadataJson = """
            {
              "title": "Aslen Personal Observation & CV Dataset",
              "id": "aslen-user/aslen-observations",
              "licenses": [{"name": "CC0-1.0"}],
              "description": "Aslen Android uygulaması ile toplanmış cihaz-içi ML Kit etiketli görsel ve veri bilimi gözlem seti."
            }
        """.trimIndent()

        val csvBuilder = StringBuilder()
        csvBuilder.appendLine("id,timestamp_ms,title,domain,kaggle_ref_slug,observed_value,percentile,brightness,green_pct,yellow_brown_pct,myth_verdict,image_file")

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dataset-metadata.json"))
            zos.write(metadataJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            history.forEachIndexed { idx, item ->
                val imgEntryName = item.imagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) {
                        val entry = "images/obs_${idx + 1}.jpg"
                        zos.putNextEntry(ZipEntry(entry))
                        f.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        entry
                    } else ""
                } ?: ""

                val cleanTitle = item.title.replace("\"", "'").replace(",", " ")
                val insight = item.kaggleInsight
                csvBuilder.appendLine(
                    listOf(
                        item.id,
                        item.timestampMillis,
                        "\"$cleanTitle\"",
                        "\"${insight?.domain ?: "Genel"}\"",
                        "\"${insight?.slug ?: ""}\"",
                        insight?.observedValue ?: 0.0,
                        insight?.percentile ?: 50,
                        item.vision.brightnessScore,
                        item.vision.greenRatioPercent,
                        item.vision.yellowBrownRatioPercent,
                        item.mythCheck.verdict.name,
                        imgEntryName
                    ).joinToString(",")
                )
            }

            zos.putNextEntry(ZipEntry("labels.csv"))
            zos.write(csvBuilder.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return outFile
    }

    private fun formatNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.1f", v)
}
