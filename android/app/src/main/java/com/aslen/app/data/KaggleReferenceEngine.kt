package com.aslen.app.data

import android.content.Context
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.DataScienceStep
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.KaggleQueryExample
import com.aslen.app.model.MlProblemCard
import com.aslen.app.model.QuestionKaggleLink
import com.aslen.app.model.VisionSummary
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val datasetOverview: String = "",
    val keyColumns: List<String> = emptyList(),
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
    private val trLocale = Locale("tr", "TR")
    private val tokenSplitRegex = Regex("[^\\p{L}\\p{N}]+")

    private val catalog: KaggleCatalogFile by lazy {
        val raw = context.assets.open("kaggle_reference.json").bufferedReader().use { it.readText() }
        json.decodeFromString<KaggleCatalogFile>(raw)
    }

    fun matchInsight(
        query: String,
        vision: VisionSummary,
        questions: List<String> = emptyList()
    ): KaggleInsight {
        val rawText = buildString {
            append(query)
            append(' ')
            append(vision.ocrText)
            append(' ')
            append(vision.labels.joinToString(" "))
        }
        val haystackTr = rawText.lowercase(trLocale)
        val haystackRoot = rawText.lowercase(Locale.ROOT)
        val tokens = (haystackTr.split(tokenSplitRegex) + haystackRoot.split(tokenSplitRegex))
            .filter { it.isNotBlank() }
            .toSet()

        val scored = catalog.datasets.map { ds ->
            ds to scoreDataset(ds, haystackTr, haystackRoot, tokens)
        }
        val bestMatch = scored.maxByOrNull { it.second }
        val chosen = if (bestMatch != null && bestMatch.second > 0) {
            bestMatch.first
        } else {
            buildDynamicTopicEntry(query, vision)
        }

        val observedValue = computeObservedValue(chosen.id, vision, haystackTr)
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

        val interpretation = if (chosen.id == "dynamic_topic") {
            "'${chosen.domain}' konusu için cihaz içi ölçüm (${formatNum(observedValue)} ${chosen.unit}) " +
                "genel referans dağılımında %$percentile. persentilde konumlanıyor; ilgili Kaggle açık veri setleri doğrudan taranabilir."
        } else {
            "Ölçülen değer (${formatNum(observedValue)} ${chosen.unit}), ${chosen.recordCount} kayıtlı " +
                "'${chosen.slug}' Kaggle dağılımında %$percentile. persentilde yer alıyor " +
                "(veri seti medyanı: ${formatNum(chosen.medianValue)} ${chosen.unit})."
        }

        val baseProblem = chosen.defaultMlProblem
        val effectiveQuestions = questions.ifEmpty {
            listOf(
                "${chosen.domain} alanında gözlenen bu durumun fiziksel veya kimyasal ana mekanizması nedir?",
                "Bu gözlemin günlük yaşam, kullanım alışkanlıkları ve pratik kararlar üzerindeki etkisi nedir?",
                "Benzer örnekler büyük veri, çevre koşulları ve makine öğrenimi modellerinde nasıl bir dağılım gösterir?"
            )
        }.take(3)
        val mlCards = effectiveQuestions.mapIndexed { idx, q ->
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
        val queries = buildDefaultQueries(chosen, query, observedValue)
        val questionDatasets = buildQuestionDatasets(chosen, query, vision, effectiveQuestions, observedValue)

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
            kaggleQueries = queries,
            datasetOverview = chosen.datasetOverview,
            keyColumns = chosen.keyColumns,
            questionDatasets = questionDatasets
        )
    }

    private fun scoreDataset(
        ds: KaggleDatasetEntry,
        haystackTr: String,
        haystackRoot: String,
        tokens: Set<String>
    ): Int {
        var score = 0
        for (rawKw in ds.keywords) {
            val kwTr = rawKw.trim().lowercase(trLocale)
            val kwRoot = rawKw.trim().lowercase(Locale.ROOT)
            if (kwTr.isBlank()) continue
            if (kwTr.contains(' ')) {
                if (haystackTr.contains(kwTr) || haystackRoot.contains(kwRoot)) {
                    score += 3
                }
            } else if (kwTr.length <= 3) {
                if (tokens.contains(kwTr) || tokens.contains(kwRoot)) {
                    score += 2
                }
            } else {
                if (tokens.contains(kwTr) || tokens.contains(kwRoot)) {
                    score += 2
                } else if (tokens.any { it.startsWith(kwTr) || it.startsWith(kwRoot) }) {
                    score += 1
                }
            }
        }
        return score
    }

    private fun buildDynamicTopicEntry(
        query: String,
        vision: VisionSummary
    ): KaggleDatasetEntry {
        val topMlLabel = vision.labels.firstOrNull()
            ?.substringBefore(" (")
            ?.trim()
            .orEmpty()
        val cleanQuery = query.trim().take(36)
        val topicLabel = when {
            topMlLabel.isNotBlank() -> topMlLabel
            cleanQuery.isNotBlank() -> cleanQuery
            else -> "Genel Gözlem"
        }
        val searchTerm = cleanQuery.ifBlank { topMlLabel.ifBlank { "everyday objects" } }
        val encoded = URLEncoder.encode(searchTerm.take(48), "UTF-8")
        return KaggleDatasetEntry(
            id = "dynamic_topic",
            domain = topicLabel,
            slug = "kaggle/search",
            url = "https://www.kaggle.com/search?q=$encoded+in%3Adatasets",
            recordCount = 1000,
            metricName = "$topicLabel Gözlem & Görsel Kalite Endeksi",
            unit = "puan",
            keywords = emptyList(),
            histogramBins = listOf(10, 18, 29, 44, 58, 60, 46, 31, 19, 10),
            binLabels = listOf("0-10", "10-20", "20-30", "30-40", "40-50", "50-60", "60-70", "70-80", "80-90", "90+"),
            medianValue = 50.0,
            datasetOverview = "Bu konu ($topicLabel) için Kaggle'daki güncel açık veri setleri dinamik olarak taranır. Cihaz içi görsel/metin ölçümleri ile ilgili açık veri tabloları birleştirilerek keşifsel analiz ve sınıflandırma modeli kurulabilir.",
            keyColumns = listOf("topic_label", "brightness_score", "ocr_text_length", "color_profile", "observed_metric"),
            defaultMlProblem = DefaultMlProblem(
                taskType = "Keşifsel Analiz & Sınıflandırma",
                target = "observation_category",
                features = listOf("topic_label", "brightness_score", "ocr_text_length", "color_profile"),
                suggestedModel = "LightGBM / Random Forest",
                evaluationMetric = "Macro F1 & MAE"
            )
        )
    }

    private fun buildDefaultRoadmap(
        chosen: KaggleDatasetEntry,
        observedValue: Double
    ): List<DataScienceStep> = listOf(
        DataScienceStep(
            phase = "Aşama 1 · Keşif (EDA)",
            title = "Veri Setini İndir & Dağılımı İncele",
            action = "'${chosen.slug}' (${chosen.recordCount} kayıt) içindeki eksik değerleri, aykırı gözlemleri ve ${chosen.metricName} (gözlenen: ${formatNum(observedValue)} ${chosen.unit}) dağılımını çıkar.",
            toolOrMethod = "kagglehub · Pandas · IQR"
        ),
        DataScienceStep(
            phase = "Aşama 2 · Özellikler",
            title = "Özellik Mühendisliği (Feature Engineering)",
            action = "${chosen.defaultMlProblem.features.joinToString(", ")} sütunlarından oran, etkileşim ve eşik bayrakları üret; görsellerde renk/doku vektörü çıkar.",
            toolOrMethod = "Scikit-Learn Pipeline · OpenCV/ML Kit"
        ),
        DataScienceStep(
            phase = "Aşama 3 · Modelleme",
            title = "Baseline + Güçlü Model Kıyaslaması",
            action = "Önce basit baseline kur, ardından ${chosen.defaultMlProblem.suggestedModel} ile 5-katlı çapraz doğrulama (Cross-Validation) yaparak hata farkını ölç.",
            toolOrMethod = chosen.defaultMlProblem.suggestedModel
        ),
        DataScienceStep(
            phase = "Aşama 4 · Yorum & Ürün",
            title = "Açıklanabilirlik & Benchmark Raporu",
            action = "${chosen.defaultMlProblem.evaluationMetric} metriğini raporla, SHAP ile en etkili değişkenleri görselleştir ve modeli hafif formatta (ONNX/TFLite) yayınla.",
            toolOrMethod = "SHAP · Kaggle Notebook · ONNX"
        )
    )

    private fun buildDefaultQueries(
        chosen: KaggleDatasetEntry,
        query: String,
        observedValue: Double
    ): List<KaggleQueryExample> {
        val encodedSearch = URLEncoder.encode(
            query.ifBlank { chosen.domain }.take(40),
            "UTF-8"
        )
        val searchUrl = "https://www.kaggle.com/search?q=$encodedSearch+in%3Adatasets"
        val obsPy = formatPyNum(observedValue)
        val medPy = formatPyNum(chosen.medianValue)
        val evalMetric = chosen.defaultMlProblem.evaluationMetric
        return when (chosen.id) {
            "food" -> listOf(
                KaggleQueryExample(
                    title = "1. Kaggle Veri Yükleme & Şeker/Katkı EDA (IQR)",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Open Food Facts TSV verisi kagglehub ile indirilir; şeker ve katkı sayısının eksik oranı, medyan/Q1/Q3/IQR dağılımı ve bu gözlemin persentil konumu hesaplanır.",
                    codeSnippet = """
                        import glob, kagglehub, numpy as np, pandas as pd

                        path = kagglehub.dataset_download("${chosen.slug}")
                        tsv_files = glob.glob(f"{path}/**/*.tsv", recursive=True) + glob.glob(f"{path}/**/*.csv", recursive=True)
                        sep = "\t" if tsv_files[0].endswith(".tsv") else ","
                        use_cols = ["product_name", "categories_en", "nutrition_grade_fr", "sugars_100g", "additives_n", "fiber_100g", "saturated-fat_100g"]
                        df = pd.read_csv(tsv_files[0], sep=sep, usecols=lambda c: c in use_cols, nrows=50000, low_memory=False)

                        print(f"Boyut: {df.shape}")
                        print("Eksik oran (%):\n", (df.isna().mean() * 100).round(1).sort_values(ascending=False))

                        num = df["sugars_100g"].dropna().clip(0, 100)
                        q1, med, q3 = num.quantile([0.25, 0.50, 0.75])
                        iqr = q3 - q1
                        upper = q3 + 1.5 * iqr
                        observed_score = $obsPy  # Aslen etiket/şeker endeksi (referans medyan: $medPy)
                        approx_pct = (num <= observed_score).mean() * 100
                        print(f"Şeker Medyan={med:.1f}g | Q1={q1:.1f} | Q3={q3:.1f} | IQR={iqr:.1f} | Üst Eşik={upper:.1f}")
                        print(f"Gözlenen skor ({observed_score:.1f}) yaklaşık persentil: %{approx_pct:.1f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. Nutri-Score ML Pipeline · 5-Katlı CV & SHAP",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "LightGBM ile 5-katlı StratifiedKFold doğrulama kurulur; $evalMetric metriği ve SHAP özellik önemleri raporlanır.",
                    codeSnippet = """
                        import numpy as np, pandas as pd
                        from sklearn.model_selection import StratifiedKFold, train_test_split, cross_val_score
                        from sklearn.pipeline import Pipeline
                        from sklearn.impute import SimpleImputer
                        from sklearn.preprocessing import RobustScaler
                        from sklearn.metrics import classification_report, roc_auc_score
                        from lightgbm import LGBMClassifier

                        features = ["sugars_100g", "additives_n", "fiber_100g", "saturated-fat_100g"]
                        sub = df.dropna(subset=["nutrition_grade_fr"]).copy()
                        X = sub[[c for c in features if c in sub.columns]].apply(pd.to_numeric, errors="coerce")
                        y = sub["nutrition_grade_fr"].str.lower().where(lambda s: s.isin(list("abcde"))).dropna()
                        X = X.loc[y.index]

                        pipe = Pipeline([
                            ("imp", SimpleImputer(strategy="median")),
                            ("scl", RobustScaler()),
                            ("clf", LGBMClassifier(n_estimators=250, learning_rate=0.05, random_state=42, verbose=-1))
                        ])
                        cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
                        f1_scores = cross_val_score(pipe, X, y, cv=cv, scoring="f1_macro", n_jobs=-1)
                        print(f"5-Fold Macro F1: {f1_scores.mean():.3f} ± {f1_scores.std():.3f}")

                        X_tr, X_te, y_tr, y_te = train_test_split(X, y, test_size=0.2, stratify=y, random_state=42)
                        pipe.fit(X_tr, y_tr)
                        print(classification_report(y_te, pipe.predict(X_te), digits=3))
                        print("ROC-AUC (ovr):", round(roc_auc_score(y_te, pipe.predict_proba(X_te), multi_class="ovr"), 3))
                        print("Özellik Önemi:", dict(zip(X.columns, pipe.named_steps["clf"].feature_importances_)))
                        # SHAP: import shap; sv = shap.TreeExplainer(pipe.named_steps["clf"]).shap_values(X_te.fillna(X_te.median()))
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "3. DuckDB SQL · Kategori Risk & Katkı Profili",
                    datasetSlug = "DuckDB SQL Analizi",
                    howItIsQueried = "Büyük gıda tablolarında DuckDB SQL ile kategorilere göre ortalama/p90 şeker ve yüksek katkı içeren aşırı işlenmiş ürünler filtrelenir.",
                    codeSnippet = """
                        import duckdb

                        con = duckdb.connect()
                        con.register("food_facts", df)
                        sql = '''
                        WITH cleaned AS (
                            SELECT COALESCE(categories_en, 'Unknown') AS category,
                                   LOWER(nutrition_grade_fr) AS grade,
                                   TRY_CAST(sugars_100g AS DOUBLE) AS sugar,
                                   TRY_CAST(additives_n AS DOUBLE) AS additives
                            FROM food_facts
                            WHERE sugars_100g BETWEEN 0 AND 100
                        )
                        SELECT category,
                               COUNT(*) AS n_products,
                               ROUND(MEDIAN(sugar), 1) AS med_sugar_g,
                               ROUND(QUANTILE_CONT(sugar, 0.90), 1) AS p90_sugar_g,
                               ROUND(AVG(additives), 2) AS avg_additives,
                               ROUND(100.0 * AVG(CASE WHEN grade IN ('d','e') THEN 1 ELSE 0 END), 1) AS high_risk_pct
                        FROM cleaned
                        GROUP BY category
                        HAVING COUNT(*) >= 100
                        ORDER BY high_risk_pct DESC, med_sugar_g DESC
                        LIMIT 12;
                        '''
                        print(con.execute(sql).df().to_string(index=False))
                    """.trimIndent(),
                    kaggleSearchUrl = searchUrl
                )
            )
            "plant" -> listOf(
                KaggleQueryExample(
                    title = "1. PlantVillage Yükleme & HSV Stres EDA (IQR)",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "PlantVillage görüntüleri kagglehub ile indirilir; HSV yeşil/sarı-kahve piksel oranları ölçülüp IQR dağılımıyla Aslen gözlemi (%${formatNum(observedValue)}) kıyaslanır.",
                    codeSnippet = """
                        import glob, os, cv2, kagglehub, numpy as np, pandas as pd

                        path = kagglehub.dataset_download("${chosen.slug}")
                        imgs = glob.glob(f"{path}/**/*.jpg", recursive=True) + glob.glob(f"{path}/**/*.JPG", recursive=True)
                        rows = []
                        for p in imgs[:1200]:
                            bgr = cv2.imread(p)
                            if bgr is None:
                                continue
                            hsv = cv2.cvtColor(cv2.resize(bgr, (160, 160)), cv2.COLOR_BGR2HSV)
                            green = ((hsv[...,0] >= 35) & (hsv[...,0] <= 85) & (hsv[...,1] >= 40)).mean() * 100
                            yellow = ((hsv[...,0] >= 12) & (hsv[...,0] < 35) & (hsv[...,1] >= 45)).mean() * 100
                            label = os.path.basename(os.path.dirname(p))
                            rows.append({"path": p, "label": label, "is_healthy": int("healthy" in label.lower()),
                                         "green_pct": green, "yellow_brown_pct": yellow, "color_var": float(hsv[...,0].std())})

                        df = pd.DataFrame(rows)
                        q1, med, q3 = df["yellow_brown_pct"].quantile([0.25, 0.50, 0.75])
                        observed_yellow = $obsPy  # Aslen ölçülen sararma oranı (%)
                        print(f"Örnek: {len(df)} | Eksik: {df.isna().sum().sum()} | Sınıf sayısı: {df['label'].nunique()}")
                        print(f"Sararma Medyan={med:.1f}% | Q1={q1:.1f}% | Q3={q3:.1f}% | IQR={q3-q1:.1f}%")
                        print(f"Gözlenen ({observed_yellow:.1f}%) persentili: %{(df['yellow_brown_pct'] <= observed_yellow).mean()*100:.1f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. HSV + LightGBM 5-Katlı CV & SHAP",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Görsel renk/doku öznitelikleri üzerinde 5-katlı StratifiedKFold ile $evalMetric hesaplanır ve en güçlü stres göstergeleri çıkarılır.",
                    codeSnippet = """
                        from sklearn.model_selection import StratifiedKFold, train_test_split, cross_val_score
                        from sklearn.pipeline import Pipeline
                        from sklearn.impute import SimpleImputer
                        from sklearn.preprocessing import StandardScaler
                        from sklearn.metrics import classification_report, f1_score
                        from lightgbm import LGBMClassifier

                        features = ["green_pct", "yellow_brown_pct", "color_var"]
                        X, y = df[features], df["is_healthy"]

                        pipe = Pipeline([
                            ("imp", SimpleImputer(strategy="median")),
                            ("scl", StandardScaler()),
                            ("clf", LGBMClassifier(n_estimators=200, learning_rate=0.05, class_weight="balanced", random_state=42, verbose=-1))
                        ])
                        cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
                        wf1 = cross_val_score(pipe, X, y, cv=cv, scoring="f1_weighted", n_jobs=-1)
                        acc = cross_val_score(pipe, X, y, cv=cv, scoring="accuracy", n_jobs=-1)
                        print(f"5-Fold Weighted F1: {wf1.mean():.3f} ± {wf1.std():.3f} | Top-1 Acc: {acc.mean():.3f}")

                        X_tr, X_te, y_tr, y_te = train_test_split(X, y, test_size=0.2, stratify=y, random_state=42)
                        pipe.fit(X_tr, y_tr)
                        print(classification_report(y_te, pipe.predict(X_te), target_names=["Stresli", "Sağlıklı"], digits=3))
                        print("Önem:", dict(zip(features, pipe.named_steps["clf"].feature_importances_)))
                        # SHAP: import shap; shap.TreeExplainer(pipe.named_steps["clf"]).shap_values(X_te)
                        # Derin model için: timm.create_model("efficientnet_b0", pretrained=True, num_classes=38)
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "3. OpenCV Kloroz Maskesi & Doku Özelliği Çıkarımı",
                    datasetSlug = "OpenCV Görsel Özellikler",
                    howItIsQueried = "Yaprak yüzeyinde kloroz (sararma), sağlıklı klorofil alanı, kenar yoğunluğu ve odak netliği (Laplacian) tek fonksiyonda hesaplanır.",
                    codeSnippet = """
                        import cv2, numpy as np

                        def extract_leaf_features(img_path: str) -> dict:
                            bgr = cv2.imread(img_path)
                            if bgr is None:
                                raise FileNotFoundError(img_path)
                            bgr = cv2.resize(bgr, (256, 256))
                            hsv = cv2.cvtColor(bgr, cv2.COLOR_BGR2HSV)
                            gray = cv2.cvtColor(bgr, cv2.COLOR_BGR2GRAY)

                            leaf_mask = ((hsv[..., 1] > 35) & (hsv[..., 2] > 30)).astype(np.uint8)
                            area = max(int(leaf_mask.sum()), 1)
                            green_mask = ((hsv[..., 0] >= 35) & (hsv[..., 0] <= 85)) & (leaf_mask == 1)
                            chlorosis_mask = ((hsv[..., 0] >= 12) & (hsv[..., 0] < 35)) & (leaf_mask == 1)
                            edges = cv2.Canny(gray, 80, 160) & (leaf_mask * 255)

                            return {
                                "leaf_coverage_pct": round(100.0 * area / leaf_mask.size, 2),
                                "healthy_green_pct": round(100.0 * green_mask.sum() / area, 2),
                                "chlorosis_yellow_pct": round(100.0 * chlorosis_mask.sum() / area, 2),
                                "texture_edge_density": round(100.0 * (edges > 0).sum() / area, 2),
                                "blur_laplacian_var": round(float(cv2.Laplacian(gray, cv2.CV_64F).var()), 1),
                            }

                        # Örnek: print(extract_leaf_features(df["path"].iloc[0]))
                    """.trimIndent(),
                    kaggleSearchUrl = searchUrl
                )
            )
            "coffee_sleep" -> listOf(
                KaggleQueryExample(
                    title = "1. Uyku & Yaşam Tarzı EDA (kagglehub + IQR)",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Uyku kalitesi veri seti kagglehub ile çekilir; şekil, eksik oran, medyan/Q1/Q3/IQR dağılımı ve stres-uyku korelasyonu çıkarılır.",
                    codeSnippet = """
                        import glob, kagglehub, numpy as np, pandas as pd

                        path = kagglehub.dataset_download("${chosen.slug}")
                        csv_files = glob.glob(f"{path}/**/*.csv", recursive=True)
                        df = pd.read_csv(csv_files[0])
                        df.columns = [c.strip().lower().replace(" ", "_") for c in df.columns]

                        print(f"Boyut: {df.shape}")
                        print("Eksik oran (%):\n", (df.isna().mean() * 100).round(1))

                        target = "quality_of_sleep" if "quality_of_sleep" in df.columns else df.select_dtypes("number").columns[0]
                        q1, med, q3 = df[target].quantile([0.25, 0.50, 0.75])
                        iqr = q3 - q1
                        print(f"{target} -> Medyan={med:.2f} | Q1={q1:.2f} | Q3={q3:.2f} | IQR={iqr:.2f}")

                        risk_score = $obsPy  # Aslen kafein-uyku risk skoru (referans medyan: $medPy)
                        print(f"Gözlenen risk skoru ({risk_score:.1f}) medyan farkı: {risk_score - $medPy:+.1f} puan")
                        num_cols = df.select_dtypes("number").columns
                        print("\nSpearman Korelasyon:\n", df[num_cols].corr(method="spearman")[target].sort_values())
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. Uyku Kalitesi Regresyon Pipeline · 5-Fold CV & SHAP",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Kategorik ve sayısal değişkenler ColumnTransformer ile işlenir; LightGBM Regressor 5-katlı KFold üzerinde $evalMetric ile ölçülür.",
                    codeSnippet = """
                        import numpy as np
                        from sklearn.compose import ColumnTransformer
                        from sklearn.preprocessing import OneHotEncoder, StandardScaler
                        from sklearn.impute import SimpleImputer
                        from sklearn.pipeline import Pipeline
                        from sklearn.model_selection import KFold, train_test_split, cross_validate
                        from sklearn.metrics import root_mean_squared_error, r2_score
                        from lightgbm import LGBMRegressor

                        drop_cols = [c for c in ["person_id", target] if c in df.columns]
                        X, y = df.drop(columns=drop_cols), df[target]
                        num_f = X.select_dtypes("number").columns.tolist()
                        cat_f = X.select_dtypes(exclude="number").columns.tolist()

                        prep = ColumnTransformer([
                            ("num", Pipeline([("imp", SimpleImputer(strategy="median")), ("scl", StandardScaler())]), num_f),
                            ("cat", Pipeline([("imp", SimpleImputer(strategy="most_frequent")), ("ohe", OneHotEncoder(handle_unknown="ignore"))]), cat_f),
                        ])
                        pipe = Pipeline([("prep", prep), ("reg", LGBMRegressor(n_estimators=220, learning_rate=0.05, random_state=42, verbose=-1))])
                        cv = KFold(n_splits=5, shuffle=True, random_state=42)
                        res = cross_validate(pipe, X, y, cv=cv, scoring=("neg_root_mean_squared_error", "r2"))
                        print(f"5-Fold RMSE: {-res['test_neg_root_mean_squared_error'].mean():.3f} | R²: {res['test_r2'].mean():.3f}")

                        X_tr, X_te, y_tr, y_te = train_test_split(X, y, test_size=0.2, random_state=42)
                        pipe.fit(X_tr, y_tr)
                        preds = pipe.predict(X_te)
                        print(f"Hold-out RMSE={root_mean_squared_error(y_te, preds):.3f} | R²={r2_score(y_te, preds):.3f}")
                        # SHAP: import shap; shap.TreeExplainer(pipe.named_steps["reg"]).shap_values(pipe.named_steps["prep"].transform(X_te))
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "3. DuckDB SQL · Stres & Uyku Bozukluğu Segmentasyonu",
                    datasetSlug = "DuckDB SQL Analizi",
                    howItIsQueried = "Stres seviyesi ve uyku bozukluğu gruplarına göre ortalama uyku süresi, p25/p75 kalite bandı ve risk yüzdesi sorgulanır.",
                    codeSnippet = """
                        import duckdb

                        con = duckdb.connect()
                        con.register("sleep_tbl", df)
                        cols = set(df.columns)
                        disorder_col = "sleep_disorder" if "sleep_disorder" in cols else "'Genel'"
                        duration_col = "sleep_duration" if "sleep_duration" in cols else target
                        stress_col = "stress_level" if "stress_level" in cols else "0"

                        sql = f'''
                        SELECT {stress_col} AS stress_level,
                               COALESCE(CAST({disorder_col} AS VARCHAR), 'None') AS sleep_disorder,
                               COUNT(*) AS n_people,
                               ROUND(AVG({duration_col}), 2) AS avg_duration_h,
                               ROUND(QUANTILE_CONT({target}, 0.25), 2) AS q1_quality,
                               ROUND(MEDIAN({target}), 2) AS med_quality,
                               ROUND(QUANTILE_CONT({target}, 0.75), 2) AS q3_quality
                        FROM sleep_tbl
                        GROUP BY 1, 2
                        ORDER BY stress_level DESC, med_quality ASC;
                        '''
                        print(con.execute(sql).df().to_string(index=False))
                    """.trimIndent(),
                    kaggleSearchUrl = searchUrl
                )
            )
            "cosmetics" -> listOf(
                KaggleQueryExample(
                    title = "1. Kozmetik İçerik Karmaşıklığı EDA (IQR)",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Ürün içerik listesi parçalanıp bileşen sayısı, parfüm/sülfat/paraben bayrakları ve IQR dağılımı Aslen skoruyla kıyaslanır.",
                    codeSnippet = """
                        import glob, kagglehub, numpy as np, pandas as pd

                        path = kagglehub.dataset_download("${chosen.slug}")
                        csv_files = glob.glob(f"{path}/**/*.csv", recursive=True)
                        df = pd.read_csv(csv_files[0])
                        ing_col = next((c for c in df.columns if "ingredient" in c.lower()), df.columns[-1])
                        txt = df[ing_col].fillna("").astype(str)

                        df["ingredient_count"] = txt.apply(lambda s: len([t for t in s.split(",") if t.strip()]))
                        df["fragrance_flag"] = txt.str.contains(r"fragrance|parfum|limonene|linalool", case=False, regex=True).astype(int)
                        df["harsh_flag"] = txt.str.contains(r"paraben|sulfate|sodium lauryl|alcohol denat", case=False, regex=True).astype(int)
                        df["active_acids"] = txt.str.contains(r"salicylic|glycolic|lactic|niacinamide|retinol", case=False, regex=True).astype(int)

                        print(f"Boyut: {df.shape} | Eksik içerik: {(txt == '').mean()*100:.1f}%")
                        q1, med, q3 = df["ingredient_count"].quantile([0.25, 0.50, 0.75])
                        obs = $obsPy  # Aslen içerik karmaşıklık skoru (medyan referans: $medPy)
                        print(f"Bileşen Medyan={med:.0f} | Q1={q1:.0f} | Q3={q3:.0f} | IQR={q3-q1:.0f}")
                        print(f"Parfümlü oran: %{df['fragrance_flag'].mean()*100:.1f} | Aslen skor farkı: {obs - $medPy:+.1f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. TF-IDF + Logistic Regression · 5-Katlı CV",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "İçindekiler metni TF-IDF n-gramları ve sayısal bayraklarla birleştirilir; $evalMetric ile hassas cilt uyumu tahminlenir.",
                    codeSnippet = """
                        import numpy as np
                        from sklearn.compose import ColumnTransformer
                        from sklearn.feature_extraction.text import TfidfVectorizer
                        from sklearn.preprocessing import StandardScaler
                        from sklearn.linear_model import LogisticRegression
                        from sklearn.pipeline import Pipeline
                        from sklearn.model_selection import StratifiedKFold, cross_validate

                        target = "Sensitive" if "Sensitive" in df.columns else "fragrance_flag"
                        y = df[target].fillna(0).astype(int)
                        X = df[[ing_col, "ingredient_count", "active_acids"]].fillna({ing_col: ""})

                        prep = ColumnTransformer([
                            ("tfidf", TfidfVectorizer(ngram_range=(1, 2), max_features=2500, min_df=3), ing_col),
                            ("num", StandardScaler(), ["ingredient_count", "active_acids"]),
                        ])
                        pipe = Pipeline([("prep", prep), ("clf", LogisticRegression(max_iter=1000, class_weight="balanced"))])
                        cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
                        res = cross_validate(pipe, X, y, cv=cv, scoring=("roc_auc", "precision", "f1"))
                        print(f"5-Fold ROC-AUC: {res['test_roc_auc'].mean():.3f} | Precision: {res['test_precision'].mean():.3f} | F1: {res['test_f1'].mean():.3f}")

                        pipe.fit(X, y)
                        vocab = np.array(list(pipe.named_steps["prep"].named_transformers_["tfidf"].get_feature_names_out()) + ["ingredient_count", "active_acids"])
                        top_idx = np.argsort(pipe.named_steps["clf"].coef_[0])[-8:][::-1]
                        print("En etkili bileşenler:", list(zip(vocab[top_idx], np.round(pipe.named_steps["clf"].coef_[0][top_idx], 2))))
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "3. DuckDB SQL · Kategori Bazlı İçerik & Fiyat Riski",
                    datasetSlug = "DuckDB SQL Analizi",
                    howItIsQueried = "Kozmetik kategorileri medyan bileşen sayısı, parfüm oranı ve tahriş edici bayrak sıklığına göre sıralanır.",
                    codeSnippet = """
                        import duckdb

                        con = duckdb.connect()
                        con.register("cosmetics", df)
                        cat_col = next((c for c in df.columns if c.lower() in ("label", "category", "product_type")), None)
                        group_expr = f'"{cat_col}"' if cat_col else "'Tümü'"

                        sql = f'''
                        SELECT {group_expr} AS category,
                               COUNT(*) AS products,
                               ROUND(MEDIAN(ingredient_count), 1) AS med_ingredients,
                               ROUND(QUANTILE_CONT(ingredient_count, 0.90), 1) AS p90_ingredients,
                               ROUND(100.0 * AVG(fragrance_flag), 1) AS fragrance_pct,
                               ROUND(100.0 * AVG(harsh_flag), 1) AS harsh_pct
                        FROM cosmetics
                        GROUP BY 1
                        ORDER BY harsh_pct DESC, med_ingredients DESC
                        LIMIT 12;
                        '''
                        print(con.execute(sql).df().to_string(index=False))
                    """.trimIndent(),
                    kaggleSearchUrl = searchUrl
                )
            )
            "dynamic_topic" -> listOf(
                KaggleQueryExample(
                    title = "1. ${chosen.domain} · Kaggle Veri Seti Keşfi & EDA",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "'${chosen.domain}' konusu için Kaggle API ile en popüler açık veri setleri aranır, indirilen ilk CSV üzerinde eksik oran ve IQR dağılımı çıkarılır.",
                    codeSnippet = """
                        import glob, subprocess, numpy as np, pandas as pd

                        query = "${chosen.domain.replace("\"", "'")}"
                        # Kaggle CLI ile konu bazlı en güncel veri setlerini listele:
                        out = subprocess.check_output(["kaggle", "datasets", "list", "-s", query, "--sort-by", "votes"], text=True)
                        print(out[:1200])

                        # Seçilen veri setini indirip (veya Aslen labels.csv ile) temel EDA çalıştır:
                        csv_files = glob.glob("*.csv") + glob.glob("data/**/*.csv", recursive=True)
                        if csv_files:
                            df = pd.read_csv(csv_files[0], nrows=25000, low_memory=False)
                            print(f"Yüklendi: {csv_files[0]} -> Boyut: {df.shape}")
                            print("Eksik oran (%):\n", (df.isna().mean() * 100).round(1).head(8))
                            num_cols = df.select_dtypes("number").columns.tolist()
                            if num_cols:
                                s = df[num_cols[0]].dropna()
                                q1, med, q3 = s.quantile([0.25, 0.50, 0.75])
                                print(f"{num_cols[0]} -> Medyan={med:.2f} | Q1={q1:.2f} | Q3={q3:.2f} | IQR={q3-q1:.2f}")
                                print(f"Aslen gözlem ($obsPy ${chosen.unit}) farkı: {$obsPy - med:+.2f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. ${chosen.domain} · Baseline ML & 5-Katlı CV",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Toplanan tablo verisi üzerinde otomatik sayısal/kategorik ön işleme ve 5-katlı çapraz doğrulama ile $evalMetric hesaplanır.",
                    codeSnippet = """
                        import pandas as pd
                        from sklearn.compose import ColumnTransformer
                        from sklearn.preprocessing import OneHotEncoder, StandardScaler
                        from sklearn.impute import SimpleImputer
                        from sklearn.pipeline import Pipeline
                        from sklearn.model_selection import KFold, cross_validate
                        from sklearn.ensemble import RandomForestRegressor

                        num_cols = df.select_dtypes("number").columns.tolist()
                        target = num_cols[0]
                        sub = df.dropna(subset=[target]).sample(min(len(df), 8000), random_state=42)
                        X, y = sub.drop(columns=[target]), sub[target]
                        num_f = X.select_dtypes("number").columns.tolist()
                        cat_f = [c for c in X.select_dtypes(exclude="number").columns if X[c].nunique() <= 25]

                        prep = ColumnTransformer([
                            ("num", Pipeline([("imp", SimpleImputer(strategy="median")), ("scl", StandardScaler())]), num_f),
                            ("cat", Pipeline([("imp", SimpleImputer(strategy="most_frequent")), ("ohe", OneHotEncoder(handle_unknown="ignore"))]), cat_f),
                        ])
                        pipe = Pipeline([("prep", prep), ("model", RandomForestRegressor(n_estimators=200, random_state=42, n_jobs=-1))])
                        scores = cross_validate(pipe, X, y, cv=KFold(n_splits=5, shuffle=True, random_state=42), scoring=("neg_mean_absolute_error", "r2"))
                        print(f"5-Fold MAE: {-scores['test_neg_mean_absolute_error'].mean():.3f} | R²: {scores['test_r2'].mean():.3f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                )
            )
            else -> listOf(
                KaggleQueryExample(
                    title = "1. ${chosen.domain} Veri Yükleme & EDA (kagglehub + IQR)",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Veri seti kagglehub ile indirilir; şekil, eksik değer oranı, medyan/Q1/Q3/IQR dağılımı ve Aslen gözleminin (${formatNum(observedValue)} ${chosen.unit}) persentili hesaplanır.",
                    codeSnippet = """
                        import glob, kagglehub, numpy as np, pandas as pd

                        path = kagglehub.dataset_download("${chosen.slug}")
                        data_files = glob.glob(f"{path}/**/*.csv", recursive=True) + glob.glob(f"{path}/**/*.tsv", recursive=True)
                        sep = "\t" if data_files[0].endswith(".tsv") else ","
                        df = pd.read_csv(data_files[0], sep=sep, nrows=50000, low_memory=False)

                        print(f"Boyut: {df.shape}")
                        print("En çok eksik sütunlar (%):\n", (df.isna().mean() * 100).round(1).sort_values(ascending=False).head(8))

                        num_cols = df.select_dtypes("number").columns.tolist()
                        metric = num_cols[0]
                        series = df[metric].dropna()
                        q1, med, q3 = series.quantile([0.25, 0.50, 0.75])
                        iqr = q3 - q1
                        outliers = ((series < q1 - 1.5 * iqr) | (series > q3 + 1.5 * iqr)).sum()
                        observed = $obsPy  # Aslen gözlenen değer (${chosen.unit})
                        print(f"{metric} -> Medyan={med:.2f} | Q1={q1:.2f} | Q3={q3:.2f} | IQR={iqr:.2f} | Aykırı={outliers}")
                        print(f"Aslen gözlem ({observed:.2f}) referans medyan ($medPy) farkı: {observed - $medPy:+.2f}")
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "2. Baseline ML Pipeline · 5-Katlı CV & SHAP",
                    datasetSlug = chosen.slug,
                    howItIsQueried = "Sayısal ve kategorik sütunlar otomatik ayrıştırılıp 5-katlı çapraz doğrulama ile $evalMetric hesaplanır ve özellik önemleri çıkarılır.",
                    codeSnippet = """
                        from sklearn.compose import ColumnTransformer
                        from sklearn.preprocessing import OneHotEncoder, StandardScaler
                        from sklearn.impute import SimpleImputer
                        from sklearn.pipeline import Pipeline
                        from sklearn.model_selection import KFold, train_test_split, cross_validate
                        from sklearn.ensemble import RandomForestRegressor
                        from sklearn.metrics import mean_absolute_error, r2_score

                        target = num_cols[0]
                        sub = df.dropna(subset=[target]).sample(min(len(df), 10000), random_state=42)
                        X, y = sub.drop(columns=[target]), sub[target]
                        num_f = X.select_dtypes("number").columns.tolist()
                        cat_f = [c for c in X.select_dtypes(exclude="number").columns if X[c].nunique() <= 30]

                        prep = ColumnTransformer([
                            ("num", Pipeline([("imp", SimpleImputer(strategy="median")), ("scl", StandardScaler())]), num_f),
                            ("cat", Pipeline([("imp", SimpleImputer(strategy="most_frequent")), ("ohe", OneHotEncoder(handle_unknown="ignore"))]), cat_f),
                        ])
                        pipe = Pipeline([("prep", prep), ("model", RandomForestRegressor(n_estimators=200, random_state=42, n_jobs=-1))])
                        cv = KFold(n_splits=5, shuffle=True, random_state=42)
                        scores = cross_validate(pipe, X, y, cv=cv, scoring=("neg_mean_absolute_error", "r2"))
                        print(f"5-Fold MAE: {-scores['test_neg_mean_absolute_error'].mean():.3f} | R²: {scores['test_r2'].mean():.3f}")

                        X_tr, X_te, y_tr, y_te = train_test_split(X, y, test_size=0.2, random_state=42)
                        pipe.fit(X_tr, y_tr)
                        preds = pipe.predict(X_te)
                        print(f"Test MAE={mean_absolute_error(y_te, preds):.3f} | R²={r2_score(y_te, preds):.3f}")
                        # SHAP: import shap; shap.TreeExplainer(pipe.named_steps["model"]).shap_values(pipe.named_steps["prep"].transform(X_te[:200]))
                    """.trimIndent(),
                    kaggleSearchUrl = chosen.url
                ),
                KaggleQueryExample(
                    title = "3. DuckDB SQL · Grup Bazlı Anomali & Mann-Whitney Testi",
                    datasetSlug = "DuckDB + SciPy",
                    howItIsQueried = "Kategorik gruplarda çeyrekler arası dağılım ve üst uç anomaliler DuckDB SQL ile çekilip istatistiksel fark p-değeriyle test edilir.",
                    codeSnippet = """
                        import duckdb
                        from scipy.stats import mannwhitneyu

                        con = duckdb.connect()
                        con.register("tbl", df)
                        cat_cols = [c for c in df.select_dtypes(exclude="number").columns if 2 <= df[c].nunique() <= 20]
                        gcol = cat_cols[0] if cat_cols else None

                        if gcol:
                            sql = f'''
                            SELECT "{gcol}" AS grp, COUNT(*) AS n,
                                   ROUND(QUANTILE_CONT("{metric}", 0.25), 2) AS q1,
                                   ROUND(MEDIAN("{metric}"), 2) AS median,
                                   ROUND(QUANTILE_CONT("{metric}", 0.75), 2) AS q3
                            FROM tbl WHERE "{metric}" IS NOT NULL
                            GROUP BY 1 ORDER BY median DESC LIMIT 10;
                            '''
                            print(con.execute(sql).df().to_string(index=False))
                            top2 = df[gcol].value_counts().index[:2]
                            a = df.loc[df[gcol] == top2[0], metric].dropna()
                            b = df.loc[df[gcol] == top2[1], metric].dropna()
                            stat, pval = mannwhitneyu(a, b, alternative="two-sided")
                            print(f"Mann-Whitney U ({top2[0]} vs {top2[1]}): U={stat:.0f}, p={pval:.4g}")
                    """.trimIndent(),
                    kaggleSearchUrl = searchUrl
                )
            )
        }
    }

    private fun buildQuestionDatasets(
        chosen: KaggleDatasetEntry,
        query: String,
        vision: VisionSummary,
        questions: List<String>,
        observedValue: Double
    ): List<QuestionKaggleLink> {
        val obsPy = formatPyNum(observedValue)
        val subject = query.trim().take(36).ifBlank {
            vision.labels.firstOrNull()?.substringBefore(" (")?.trim().orEmpty().ifBlank { chosen.domain }
        }
        val encodedSubject = URLEncoder.encode(subject, "UTF-8")
        val q1 = questions.getOrElse(0) { "$subject için fiziksel/kimyasal mekanizma" }
        val q2 = questions.getOrElse(1) { "$subject için günlük davranış ve pratik etki" }
        val q3 = questions.getOrElse(2) { "$subject için veri, çevre ve modelleme" }

        return when (chosen.id) {
            "food" -> listOf(
                QuestionKaggleLink(
                    angleLabel = "01 · BESİN KİMYASI & MEKANİZMA",
                    datasetTitle = "Open Food Facts — Küresel Gıda İçerik & Etiket Veri Seti",
                    datasetSlug = "openfoodfacts/world-food-facts",
                    datasetUrl = "https://www.kaggle.com/datasets/openfoodfacts/world-food-facts",
                    datasetOverview = "Fotoğraftaki ürün etiketinin şeker, doymuş yağ ve katkı maddesi dengesini yüz binlerce gerçek ürünle kıyaslayarak '$q1' sorusunun kimyasal temelini ölçer.",
                    keyColumns = listOf("product_name", "sugars_100g", "additives_n", "fiber_100g", "nutrition_grade_fr"),
                    suggestedModel = "LightGBM Classifier + SHAP",
                    evaluationMetric = "Macro F1 & ROC-AUC",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("openfoodfacts/world-food-facts")
                        f = (glob.glob(f"{path}/**/*.tsv", recursive=True) + glob.glob(f"{path}/**/*.csv", recursive=True))[0]
                        df = pd.read_csv(f, sep="\t" if f.endswith(".tsv") else ",", usecols=lambda c: c in ["sugars_100g","additives_n","nutrition_grade_fr"], nrows=30000, low_memory=False)
                        s = df["sugars_100g"].dropna().clip(0, 100)
                        print(f"Medyan şeker={s.median():.1f}g | Gözlem ($obsPy) persentili=%{(s <= $obsPy).mean()*100:.1f}")
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "02 · TÜKETİM & SAĞLIK ETKİSİ",
                    datasetTitle = "USDA Nutritional Facts & Diet Impact",
                    datasetSlug = "utsavdey1410/food-nutrition-dataset",
                    datasetUrl = "https://www.kaggle.com/datasets/utsavdey1410/food-nutrition-dataset",
                    datasetOverview = "Günlük makro/mikro besin alımı ve kalori yoğunluğu üzerinden '$q2' sorusunu somutlaştırır; fotoğraftaki ürünün günlük bütçedeki yerini değerlendirir.",
                    keyColumns = listOf("food", "Caloric Value", "Sugars", "Protein", "Dietary Fiber", "Sodium"),
                    suggestedModel = "Random Forest Regressor",
                    evaluationMetric = "MAE & R²",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("utsavdey1410/food-nutrition-dataset")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        num = df.select_dtypes("number")
                        print(num.describe().T[["50%", "75%", "max"]].head(6))
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "03 · VERİ, ETİKET & ÇEVRE MODELİ",
                    datasetTitle = "Food Carbon Footprint & Environmental Impact",
                    datasetSlug = "selfvivek/environment-impact-of-food-production",
                    datasetUrl = "https://www.kaggle.com/datasets/selfvivek/environment-impact-of-food-production",
                    datasetOverview = "Gıda üretiminin karbon ayak izi, su tüketimi ve ambalaj etkisini inceleyerek '$q3' sorusu için çevresel ve istatistiksel kıyaslama modeli sunar.",
                    keyColumns = listOf("Food product", "Total_emissions", "Freshwater withdrawals per kilogram", "Packaging"),
                    suggestedModel = "Gradient Boosting Regressor",
                    evaluationMetric = "RMSE & Spearman r",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("selfvivek/environment-impact-of-food-production")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        print(df.sort_values(df.select_dtypes("number").columns[0], ascending=False).head(8))
                    """.trimIndent()
                )
            )
            "plant" -> listOf(
                QuestionKaggleLink(
                    angleLabel = "01 · BİTKİ FİZYOLOJİSİ & KLOROZ",
                    datasetTitle = "PlantVillage — Yaprak Hastalık & Kloroz Görüntü Seti",
                    datasetSlug = "emmarex/plantdisease",
                    datasetUrl = "https://www.kaggle.com/datasets/emmarex/plantdisease",
                    datasetOverview = "Fotoğraftaki yaprak renk ve doku oranlarını (sarı-kahve %${vision.yellowBrownRatioPercent}) binlerce sağlıklı/stresli yaprakla eşleştirip '$q1' sorusunun biyolojik nedenini sınar.",
                    keyColumns = listOf("image_path", "plant_species", "disease_label", "chlorosis_ratio", "green_index"),
                    suggestedModel = "EfficientNet-B0 / LightGBM (HSV)",
                    evaluationMetric = "Weighted F1 & Top-1 Accuracy",
                    pythonSnippet = """
                        import glob, kagglehub, cv2, numpy as np
                        path = kagglehub.dataset_download("emmarex/plantdisease")
                        imgs = glob.glob(f"{path}/**/*.jpg", recursive=True)[:200]
                        ratios = []
                        for p in imgs:
                            hsv = cv2.cvtColor(cv2.resize(cv2.imread(p), (128,128)), cv2.COLOR_BGR2HSV)
                            ratios.append(((hsv[...,0]>=12)&(hsv[...,0]<35)&(hsv[...,1]>=45)).mean()*100)
                        print(f"Örnek={len(ratios)} | Medyan sararma={np.median(ratios):.1f}% | Aslen gözlem=$obsPy%")
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "02 · BAKIM, SULAMA & PRATİK ETKİ",
                    datasetTitle = "Crop & Soil Moisture Recommendation Dataset",
                    datasetSlug = "atharvaingle/crop-recommendation-dataset",
                    datasetUrl = "https://www.kaggle.com/datasets/atharvaingle/crop-recommendation-dataset",
                    datasetOverview = "Toprak nemi, azot-fosfor-potasyum (NPK), pH ve sıcaklık eşiklerini ilişkilendirerek '$q2' sorusu için pratik sulama ve bakım kararlarını veriyle destekler.",
                    keyColumns = listOf("N", "P", "K", "temperature", "humidity", "ph", "rainfall", "label"),
                    suggestedModel = "Random Forest Classifier",
                    evaluationMetric = "Macro F1 & Balanced Accuracy",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        from sklearn.ensemble import RandomForestClassifier
                        from sklearn.model_selection import cross_val_score
                        path = kagglehub.dataset_download("atharvaingle/crop-recommendation-dataset")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        X, y = df.drop(columns=["label"]), df["label"]
                        print("5-Fold F1:", cross_val_score(RandomForestClassifier(random_state=42), X, y, cv=5, scoring="f1_macro").mean().round(3))
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "03 · VERİ, ÇEVRE & IŞIK MODELİ",
                    datasetTitle = "Plant Growth & Environmental Stress Telemetry",
                    datasetSlug = "gorororororo23/plant-growth-data-classification",
                    datasetUrl = "https://www.kaggle.com/datasets/gorororororo23/plant-growth-data-classification",
                    datasetOverview = "Güneş ışığı süresi, sulama sıklığı ve ortam sıcaklığının bitki gelişim skoruna etkisini modelleyerek '$q3' sorusunu çevresel açıdan test eder.",
                    keyColumns = listOf("Soil_Type", "Sunlight_Hours", "Water_Frequency", "Temperature", "Humidity", "Growth_Milestone"),
                    suggestedModel = "XGBoost / Logistic Regression",
                    evaluationMetric = "ROC-AUC & Precision-Recall",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("gorororororo23/plant-growth-data-classification")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        print(df.groupby(df.columns[-1]).mean(numeric_only=True).round(2))
                    """.trimIndent()
                )
            )
            "coffee_sleep" -> listOf(
                QuestionKaggleLink(
                    angleLabel = "01 · NÖROBİYOLOJİ & KAFEİN MEKANİZMASI",
                    datasetTitle = "Caffeine Content & Beverage Pharmacokinetics",
                    datasetSlug = "heitornunes/caffeine-content-of-drinks",
                    datasetUrl = "https://www.kaggle.com/datasets/heitornunes/caffeine-content-of-drinks",
                    datasetOverview = "İçecek hacmi ve kafein yoğunluğunu (mg/100ml) kıyaslayarak '$q1' sorusundaki adenozin reseptörü blokajı ve yarı ömür mekanizmasını sayısallaştırır.",
                    keyColumns = listOf("drink", "Volume (ml)", "Calories", "Caffeine (mg)", "type"),
                    suggestedModel = "Gradient Boosting Regressor",
                    evaluationMetric = "MAE & R²",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("heitornunes/caffeine-content-of-drinks")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        c_col = [c for c in df.columns if "caffeine" in c.lower()][0]
                        print(df.sort_values(c_col, ascending=False)[df.columns[:4]].head(10))
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "02 · UYKU DAVRANIŞI & PRATİK ETKİ",
                    datasetTitle = "Sleep Health and Lifestyle Dataset",
                    datasetSlug = "uom190346a/sleep-health-and-lifestyle-dataset",
                    datasetUrl = "https://www.kaggle.com/datasets/uom190346a/sleep-health-and-lifestyle-dataset",
                    datasetOverview = "Uyku süresi, stres düzeyi, kalp hızı ve günlük aktivite verileriyle '$q2' sorusunun pratik uyku kalitesi üzerindeki etkisini ölçer.",
                    keyColumns = listOf("Sleep Duration", "Quality of Sleep", "Stress Level", "Heart Rate", "Sleep Disorder"),
                    suggestedModel = "LightGBM Regressor + SHAP",
                    evaluationMetric = "RMSE & R²",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("uom190346a/sleep-health-and-lifestyle-dataset")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        print(df.select_dtypes("number").corr(method="spearman")["Quality of Sleep"].sort_values())
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "03 · VERİ, RİTİM & POLİSOMNOGRAFİ MODELİ",
                    datasetTitle = "Sleep Efficiency & Late-Evening Habit Dataset",
                    datasetSlug = "equilibriumm/sleep-efficiency",
                    datasetUrl = "https://www.kaggle.com/datasets/equilibriumm/sleep-efficiency",
                    datasetOverview = "Kafein, derin uyku (REM/Deep) yüzdesi ve gece uyanma sayısını birleştirerek '$q3' sorusu için zaman ve alışkanlık tabanlı tahmin modeli kurar.",
                    keyColumns = listOf("Caffeine consumption", "Sleep efficiency", "REM sleep percentage", "Deep sleep percentage", "Awakenings"),
                    suggestedModel = "CatBoost / Random Forest Regressor",
                    evaluationMetric = "MAE & 5-Fold R²",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("equilibriumm/sleep-efficiency")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        print(df[["Caffeine consumption", "Sleep efficiency", "Deep sleep percentage"]].corr().round(3))
                    """.trimIndent()
                )
            )
            "cosmetics" -> listOf(
                QuestionKaggleLink(
                    angleLabel = "01 · FORMÜLASYON KİMYASI & BİLEŞEN",
                    datasetTitle = "Cosmetics Ingredients & Skin Type Compatibility",
                    datasetSlug = "kingabzpro/cosmetics-datasets",
                    datasetUrl = "https://www.kaggle.com/datasets/kingabzpro/cosmetics-datasets",
                    datasetOverview = "Fotoğraftaki INCI içerik listesini binlerce kozmetik formülüyle kıyaslayarak '$q1' sorusundaki aktif madde ve bariyer mekanizmasını analiz eder.",
                    keyColumns = listOf("Label", "Brand", "Ingredients", "Price", "Rank", "Sensitive"),
                    suggestedModel = "TF-IDF + Logistic Regression",
                    evaluationMetric = "ROC-AUC & Precision",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("kingabzpro/cosmetics-datasets")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0])
                        df["n_ing"] = df["Ingredients"].fillna("").apply(lambda s: len([x for x in s.split(",") if x.strip()]))
                        print(df.groupby("Label")["n_ing"].median().sort_values(ascending=False))
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "02 · CİLT TİPİ & PRATİK KULLANIM ETKİSİ",
                    datasetTitle = "Sephora Skincare Reviews & Sentiment",
                    datasetSlug = "nadyinky/sephora-products-and-skincare-reviews",
                    datasetUrl = "https://www.kaggle.com/datasets/nadyinky/sephora-products-and-skincare-reviews",
                    datasetOverview = "Farklı cilt tiplerinin gerçek kullanıcı puanları ve hassasiyet geri bildirimleriyle '$q2' sorusunun günlük pratik etkisini ölçer.",
                    keyColumns = listOf("product_name", "primary_category", "rating", "reviews", "price_usd", "ingredients"),
                    suggestedModel = "LightGBM Ranker + NLP",
                    evaluationMetric = "NDCG@5 & RMSE",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("nadyinky/sephora-products-and-skincare-reviews")
                        files = [f for f in glob.glob(f"{path}/**/*.csv", recursive=True) if "product" in f.lower()]
                        df = pd.read_csv(files[0], nrows=10000)
                        print(df.groupby("primary_category")["rating"].agg(["count", "mean"]).head(8))
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "03 · VERİ, RİSK & FİYAT-PERFORMANS MODELİ",
                    datasetTitle = "Chemicals in Cosmetics — Regulatory Safety Registry",
                    datasetSlug = "jpmiller/chemicals-in-cosmetics",
                    datasetUrl = "https://www.kaggle.com/datasets/jpmiller/chemicals-in-cosmetics",
                    datasetOverview = "Resmî kozmetik kimyasal bildirim kayıtlarını inceleyerek '$q3' sorusu için kategori bazlı risk ve düzenleyici takip modeli sunar.",
                    keyColumns = listOf("ProductName", "PrimaryCategory", "ChemicalName", "ChemicalCount", "DiscontinuedDate"),
                    suggestedModel = "Isolation Forest + CatBoost",
                    evaluationMetric = "PR-AUC & Macro F1",
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("jpmiller/chemicals-in-cosmetics")
                        df = pd.read_csv(glob.glob(f"{path}/**/*.csv", recursive=True)[0], nrows=30000)
                        print(df["ChemicalName"].value_counts().head(10))
                    """.trimIndent()
                )
            )
            else -> listOf(
                QuestionKaggleLink(
                    angleLabel = "01 · FİZİK & MEKANİZMA",
                    datasetTitle = "${chosen.domain} — Birincil Referans Veri Seti",
                    datasetSlug = chosen.slug,
                    datasetUrl = chosen.url,
                    datasetOverview = "Fotoğraf ve '$subject' gözleminin temel ölçüm dağılımını (gözlenen: ${formatNum(observedValue)} ${chosen.unit}) inceleyerek '$q1' sorusunun mekanizmasını veriyle test eder.",
                    keyColumns = chosen.keyColumns.ifEmpty { chosen.defaultMlProblem.features },
                    suggestedModel = chosen.defaultMlProblem.suggestedModel,
                    evaluationMetric = chosen.defaultMlProblem.evaluationMetric,
                    pythonSnippet = """
                        import glob, kagglehub, pandas as pd
                        path = kagglehub.dataset_download("${chosen.slug}")
                        f = (glob.glob(f"{path}/**/*.csv", recursive=True) + glob.glob(f"{path}/**/*.tsv", recursive=True))[0]
                        df = pd.read_csv(f, sep="\t" if f.endswith(".tsv") else ",", nrows=20000, low_memory=False)
                        col = df.select_dtypes("number").columns[0]
                        print(f"{col} medyan={df[col].median():.2f} | Aslen gözlem=$obsPy")
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "02 · DAVRANIŞ & PRATİK ETKİ",
                    datasetTitle = "$subject — Pratik Kullanım & Anomali Kıyaslama Araması",
                    datasetSlug = "kaggle/search?q=$encodedSubject+behavior",
                    datasetUrl = "https://www.kaggle.com/search?q=$encodedSubject+in%3Adatasets",
                    datasetOverview = "'$q2' sorusunun günlük pratik etkisini ve eşik üstü sapmalarını incelemek için konu odaklı açık Kaggle tablolarını ve cihaz içi görsel metrikleri eşleştirir.",
                    keyColumns = (chosen.defaultMlProblem.features.take(3) + listOf("brightness_score", "observed_percentile")).distinct(),
                    suggestedModel = "Isolation Forest / Random Forest",
                    evaluationMetric = "Precision-Recall AUC & MAE",
                    pythonSnippet = """
                        import subprocess
                        out = subprocess.check_output(["kaggle", "datasets", "list", "-s", "${subject.replace("\"", "'")}", "--sort-by", "votes"], text=True)
                        print(out[:900])
                    """.trimIndent()
                ),
                QuestionKaggleLink(
                    angleLabel = "03 · VERİ, ÇEVRE & MODEL",
                    datasetTitle = "$subject — Çok Değişkenli Model & Çevresel Etkenler",
                    datasetSlug = "kaggle/search?q=$encodedSubject+environment",
                    datasetUrl = "https://www.kaggle.com/search?q=$encodedSubject+environment+in%3Adatasets",
                    datasetOverview = "'$q3' sorusu kapsamında zaman serisi, çevresel faktörler ve SHAP açıklanabilirlik analiziyle uçtan uca tahmin modeli kurmayı sağlar.",
                    keyColumns = listOf("domain_metric", "environmental_factor", "color_profile", "historical_trend", "target_score"),
                    suggestedModel = "LightGBM + SHAP Explainer",
                    evaluationMetric = "5-Fold CV R² & NDCG@3",
                    pythonSnippet = """
                        import numpy as np, pandas as pd
                        from sklearn.ensemble import GradientBoostingRegressor
                        from sklearn.model_selection import KFold, cross_val_score
                        # labels.csv (Aslen export) + Kaggle tablosu birleştirilerek 5-katlı CV:
                        df = pd.read_csv("labels.csv")
                        X = df[["brightness", "green_pct", "yellow_brown_pct"]].fillna(0)
                        y = df["observed_value"].fillna(df["observed_value"].median())
                        print("Örnek sayısı:", len(df), "| Ortalama gözlem:", round(float(y.mean()), 2))
                    """.trimIndent()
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
     * - images/obs_*.jpg (varsa kaydedilmiş görseller)
     * - aslen_starter_notebook.ipynb (Jupyter Notebook v4)
     * - README.md (Türkçe + İngilizce veri seti kartı)
     */
    fun exportKaggleZip(history: List<AnalysisResult>): File {
        val outFile = File(context.cacheDir, "aslen-kaggle-dataset-${System.currentTimeMillis()}.zip")
        val metadataJson = JSONObject()
            .put("title", "Aslen Personal Observation & CV Dataset")
            .put("id", "aslen-user/aslen-observations")
            .put(
                "licenses",
                JSONArray().put(JSONObject().put("name", "CC0-1.0"))
            )
            .put(
                "description",
                "Aslen Android uygulaması ile toplanmış cihaz-içi ML Kit etiketli görsel ve veri bilimi gözlem seti. " +
                    "İçerik: labels.csv, images/, çalıştırılabilir aslen_starter_notebook.ipynb ve Türkçe/İngilizce README.md."
            )
            .toString(2)

        val csvBuilder = StringBuilder()
        csvBuilder.appendLine("id,timestamp_ms,title,domain,kaggle_ref_slug,observed_value,percentile,brightness,green_pct,yellow_brown_pct,myth_verdict,image_file")

        val referencedSlugs = history
            .mapNotNull { it.kaggleInsight?.slug?.takeIf(String::isNotBlank) }
            .distinct()
        val domains = history
            .map { it.kaggleInsight?.domain?.takeIf(String::isNotBlank) ?: "Genel" }
            .distinct()

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dataset-metadata.json"))
            zos.write(metadataJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            var imageCount = 0
            history.forEachIndexed { idx, item ->
                val imgEntryName = item.imagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) {
                        val entry = "images/obs_${idx + 1}.jpg"
                        zos.putNextEntry(ZipEntry(entry))
                        f.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        imageCount += 1
                        entry
                    } else ""
                } ?: ""

                val cleanTitle = item.title
                    .replace("\r", " ")
                    .replace("\n", " ")
                    .replace("\"", "'")
                    .replace(",", " ")
                val insight = item.kaggleInsight
                val cleanDomain = (insight?.domain ?: "Genel")
                    .replace("\r", " ")
                    .replace("\n", " ")
                    .replace("\"", "'")
                val cleanSlug = (insight?.slug ?: "")
                    .replace("\r", " ")
                    .replace("\n", " ")
                    .replace("\"", "'")

                csvBuilder.appendLine(
                    listOf(
                        item.id,
                        item.timestampMillis,
                        "\"$cleanTitle\"",
                        "\"$cleanDomain\"",
                        "\"$cleanSlug\"",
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

            val notebookJson = buildStarterNotebookJson(history, referencedSlugs, domains, imageCount)
            zos.putNextEntry(ZipEntry("aslen_starter_notebook.ipynb"))
            zos.write(notebookJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val readmeMd = buildReadmeMarkdown(history, referencedSlugs, domains, imageCount)
            zos.putNextEntry(ZipEntry("README.md"))
            zos.write(readmeMd.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return outFile
    }

    private fun buildStarterNotebookJson(
        history: List<AnalysisResult>,
        referencedSlugs: List<String>,
        domains: List<String>,
        imageCount: Int
    ): String {
        val realSlugs = referencedSlugs.filter { it.contains('/') && it != "kaggle/search" }
        val primarySlug = realSlugs.firstOrNull() ?: "openfoodfacts/world-food-facts"
        val slugListMarkdown = if (realSlugs.isEmpty()) {
            "- `openfoodfacts/world-food-facts` (varsayılan referans / default reference)"
        } else {
            realSlugs.joinToString("\n") { "- `$it` (https://www.kaggle.com/datasets/$it)" }
        }
        val domainSummary = if (domains.isEmpty()) "Henüz kayıt yok / Empty" else domains.joinToString(", ")

        val mdCell = makeMarkdownCell(
            id = "aslen-overview",
            text = """
                # Aslen — Personal Observation & CV Starter Notebook

                Bu notebook **Aslen** Android uygulaması tarafından dışa aktarılan gözlemleri keşfetmek, görselleştirmek ve referans Kaggle veri setleriyle kıyaslamak için otomatik üretilmiştir.
                *This notebook was auto-generated by the Aslen Android app to explore observations, visualize on-device computer-vision metrics, and benchmark against reference Kaggle datasets.*

                - **Toplam Gözlem / Observations:** `${history.size}`
                - **Dahil Edilen Görsel / Images:** `$imageCount` (`images/obs_*.jpg`)
                - **Alanlar / Domains:** $domainSummary

                ## Referans Kaggle Veri Setleri / Referenced Kaggle Datasets
                $slugListMarkdown
            """.trimIndent()
        )

        val edaCell = makeCodeCell(
            id = "aslen-eda",
            code = """
                import pandas as pd
                import numpy as np
                import matplotlib.pyplot as plt

                plt.style.use("seaborn-v0_8-darkgrid" if "seaborn-v0_8-darkgrid" in plt.style.available else "default")

                df = pd.read_csv("labels.csv")
                print(f"Dataset shape: {df.shape}")
                display(df.head(10))

                print("\n--- Data Info ---")
                df.info()

                print("\n--- Missing Values ---")
                print(df.isna().sum())

                print("\n--- Numeric Summary ---")
                display(df[["observed_value", "percentile", "brightness", "green_pct", "yellow_brown_pct"]].describe().round(2))

                print("\n--- Domain Counts ---")
                print(df["domain"].value_counts(dropna=False))

                print("\n--- Myth Verdict Counts ---")
                print(df["myth_verdict"].value_counts(dropna=False))
            """.trimIndent()
        )

        val vizCell = makeCodeCell(
            id = "aslen-viz",
            code = """
                # Distribution & percentile comparison across observed values and on-device CV metrics
                fig, axes = plt.subplots(1, 3, figsize=(16, 4.5))

                # 1) Observed value distribution with Q1 / Median / Q3
                obs = df["observed_value"].dropna()
                if len(obs) > 0:
                    axes[0].hist(obs, bins=min(12, max(4, len(obs))), color="#38BDF8", edgecolor="#09090B", alpha=0.85)
                    q1, med, q3 = obs.quantile([0.25, 0.50, 0.75])
                    axes[0].axvline(med, color="#10B981", linestyle="--", linewidth=2, label=f"Median ({med:.1f})")
                    axes[0].axvline(q1, color="#F59E0B", linestyle=":", linewidth=1.5, label=f"Q1 ({q1:.1f})")
                    axes[0].axvline(q3, color="#EF4444", linestyle=":", linewidth=1.5, label=f"Q3 ({q3:.1f})")
                    axes[0].legend(fontsize=8)
                axes[0].set_title("Observed Value Distribution")
                axes[0].set_xlabel("observed_value")

                # 2) Percentile vs brightness scatter
                scatter = axes[1].scatter(
                    df["brightness"],
                    df["percentile"],
                    c=df["yellow_brown_pct"],
                    cmap="YlOrBr",
                    s=70,
                    alpha=0.85,
                    edgecolors="black",
                    linewidth=0.5,
                )
                plt.colorbar(scatter, ax=axes[1], label="yellow_brown_pct")
                axes[1].set_title("Brightness vs. Kaggle Percentile")
                axes[1].set_xlabel("brightness (0-100)")
                axes[1].set_ylabel("percentile (%)")

                # 3) Average CV color ratios by domain
                cv_means = df.groupby("domain")[["brightness", "green_pct", "yellow_brown_pct"]].mean()
                if len(cv_means) > 0:
                    cv_means.plot(kind="bar", ax=axes[2], color=["#38BDF8", "#10B981", "#F59E0B"])
                    axes[2].tick_params(axis="x", rotation=25)
                axes[2].set_title("Mean CV Metrics by Domain")
                axes[2].set_ylabel("Score / Percent")

                plt.tight_layout()
                plt.show()

                print("\n--- Correlation Matrix ---")
                display(df[["observed_value", "percentile", "brightness", "green_pct", "yellow_brown_pct"]].corr().round(3))
            """.trimIndent()
        )

        val mlCell = makeCodeCell(
            id = "aslen-baseline-ml",
            code = """
                # Reference Kaggle benchmark via kagglehub + Scikit-learn baseline with cross-validation
                import glob
                try:
                    import kagglehub
                    ref_path = kagglehub.dataset_download("$primarySlug")
                    ref_files = glob.glob(f"{ref_path}/**/*.csv", recursive=True) + glob.glob(f"{ref_path}/**/*.tsv", recursive=True)
                    print(f"Downloaded reference dataset '$primarySlug' -> {len(ref_files)} tabular file(s) at {ref_path}")
                    if ref_files:
                        sep = "\t" if ref_files[0].endswith(".tsv") else ","
                        ref_df = pd.read_csv(ref_files[0], sep=sep, nrows=5000, low_memory=False)
                        print("Reference sample shape:", ref_df.shape)
                except Exception as exc:
                    print(f"kagglehub download skipped ({exc}). Continuing with local labels.csv.")

                from sklearn.model_selection import cross_val_score, StratifiedKFold, KFold
                from sklearn.ensemble import RandomForestClassifier, GradientBoostingRegressor
                from sklearn.impute import SimpleImputer
                from sklearn.pipeline import Pipeline

                feature_cols = ["brightness", "green_pct", "yellow_brown_pct", "percentile"]
                X = df[feature_cols].apply(pd.to_numeric, errors="coerce")

                if len(df) < 6:
                    print(f"Need at least 6 observations for reliable cross-validation (currently {len(df)}). Collect more items in Aslen!")
                elif df["myth_verdict"].nunique() >= 2 and df["myth_verdict"].value_counts().min() >= 2:
                    y = df["myth_verdict"].astype(str)
                    n_splits = min(5, int(y.value_counts().min()))
                    clf = Pipeline([
                        ("imp", SimpleImputer(strategy="median")),
                        ("rf", RandomForestClassifier(n_estimators=150, random_state=42, class_weight="balanced"))
                    ])
                    cv = StratifiedKFold(n_splits=n_splits, shuffle=True, random_state=42)
                    scores = cross_val_score(clf, X, y, cv=cv, scoring="f1_weighted")
                    print(f"RandomForestClassifier ({n_splits}-Fold Weighted F1): {scores.mean():.3f} ± {scores.std():.3f}")
                    clf.fit(X, y)
                    print("Feature importances:", dict(zip(feature_cols, clf.named_steps["rf"].feature_importances_.round(3))))
                else:
                    y = df["observed_value"].fillna(df["observed_value"].median())
                    n_splits = min(5, len(df))
                    reg = Pipeline([
                        ("imp", SimpleImputer(strategy="median")),
                        ("gbr", GradientBoostingRegressor(random_state=42))
                    ])
                    cv = KFold(n_splits=n_splits, shuffle=True, random_state=42)
                    scores = cross_val_score(reg, X.drop(columns=["percentile"]), y, cv=cv, scoring="neg_mean_absolute_error")
                    print(f"GradientBoostingRegressor ({n_splits}-Fold MAE): {-scores.mean():.3f} ± {scores.std():.3f}")
                    reg.fit(X.drop(columns=["percentile"]), y)
                    print("Feature importances:", dict(zip(feature_cols[:-1], reg.named_steps["gbr"].feature_importances_.round(3))))
            """.trimIndent()
        )

        val notebook = JSONObject()
            .put("nbformat", 4)
            .put("nbformat_minor", 5)
            .put(
                "metadata",
                JSONObject()
                    .put(
                        "kernelspec",
                        JSONObject()
                            .put("display_name", "Python 3")
                            .put("language", "python")
                            .put("name", "python3")
                    )
                    .put(
                        "language_info",
                        JSONObject()
                            .put("name", "python")
                            .put("version", "3.11")
                            .put("mimetype", "text/x-python")
                            .put("file_extension", ".py")
                    )
            )
            .put(
                "cells",
                JSONArray()
                    .put(mdCell)
                    .put(edaCell)
                    .put(vizCell)
                    .put(mlCell)
            )

        return notebook.toString(2)
    }

    private fun makeMarkdownCell(id: String, text: String): JSONObject =
        JSONObject()
            .put("cell_type", "markdown")
            .put("id", id)
            .put("metadata", JSONObject())
            .put("source", toNotebookSourceArray(text))

    private fun makeCodeCell(id: String, code: String): JSONObject =
        JSONObject()
            .put("cell_type", "code")
            .put("id", id)
            .put("execution_count", JSONObject.NULL)
            .put("metadata", JSONObject())
            .put("outputs", JSONArray())
            .put("source", toNotebookSourceArray(code))

    private fun toNotebookSourceArray(content: String): JSONArray {
        val lines = content.split("\n")
        val arr = JSONArray()
        lines.forEachIndexed { idx, line ->
            arr.put(if (idx < lines.lastIndex) "$line\n" else line)
        }
        return arr
    }

    private fun buildReadmeMarkdown(
        history: List<AnalysisResult>,
        referencedSlugs: List<String>,
        domains: List<String>,
        imageCount: Int
    ): String {
        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).format(Date())
        val realSlugs = referencedSlugs.filter { it.contains('/') && it != "kaggle/search" }
        val slugsBlock = if (realSlugs.isEmpty()) {
            "- `openfoodfacts/world-food-facts`"
        } else {
            realSlugs.joinToString("\n") { "- `$it` — https://www.kaggle.com/datasets/$it" }
        }
        val domainText = if (domains.isEmpty()) "Genel / General" else domains.joinToString(", ")

        return """
            # Aslen Personal Observation & CV Dataset

            > Dışa aktarım tarihi / Exported at: `$exportedAt` · Gözlem / Observations: `${history.size}` · Görsel / Images: `$imageCount` · Alanlar / Domains: $domainText

            ## 🇹🇷 Türkçe — Genel Bakış
            Bu ZIP paketi **Aslen** Android uygulaması tarafından üretilmiştir. Cihaz-içi Google ML Kit görsel ölçümleri, bilimsel doğrulama (hurafe/gerçek) kararları ve referans Kaggle dağılımındaki persentil konumları tek bir standart Kaggle veri seti yapısında sunulur.

            ## 🇬🇧 English — Overview
            This archive was exported by the **Aslen** Android app. It packages on-device Google ML Kit computer-vision metrics, fact-check verdicts, and benchmark percentiles against reference Kaggle datasets into a ready-to-upload Kaggle Dataset bundle.

            ## Dosya Yapısı / File Structure
            | Dosya / File | Açıklama / Description |
            | --- | --- |
            | `dataset-metadata.json` | Kaggle Datasets metadata tanımı / Kaggle metadata manifest (CC0-1.0) |
            | `labels.csv` | Tüm gözlemlerin yapılandırılmış tablo verisi / Tabular observations & CV features |
            | `images/obs_*.jpg` | Ekli gözlem fotoğrafları (varsa) / Captured observation images (if present) |
            | `aslen_starter_notebook.ipynb` | EDA, görselleştirme, `kagglehub` kıyası ve baseline ML için hazır Jupyter Notebook v4 |
            | `README.md` | Türkçe + İngilizce veri seti kartı / Bilingual dataset card |

            ## `labels.csv` Sütun Sözlüğü / Column Dictionary
            | Sütun / Column | Tip / Type | Açıklama / Description |
            | --- | --- | --- |
            | `id` | string | Gözlem kimliği / Short unique observation ID |
            | `timestamp_ms` | int64 | Unix zaman damgası (ms) / Capture timestamp in milliseconds |
            | `title` | string | Analiz başlığı / Analysis title |
            | `domain` | string | Eşleşen veri alanı / Matched domain |
            | `kaggle_ref_slug` | string | Kıyaslanan Kaggle veri seti slug'ı / Reference Kaggle dataset slug |
            | `observed_value` | float | Gözlenen metrik değeri / Measured domain metric value |
            | `percentile` | int | Referans dağılımdaki persentil (5–99) / Percentile rank in reference distribution |
            | `brightness` | int | Cihaz-içi parlaklık skoru (0–100) / On-device brightness score |
            | `green_pct` | int | Yeşil piksel oranı (%) / Green pixel ratio (%) |
            | `yellow_brown_pct` | int | Sarı-kahve piksel oranı (%) / Yellow-brown pixel ratio (%) |
            | `myth_verdict` | enum | Doğrulama sonucu (`TRUE`, `PARTIAL`, `MYTH`, `INFO`) |
            | `image_file` | string | `images/obs_N.jpg` göreli yolu / Relative path inside archive |

            ## Referans Kaggle Veri Setleri / Referenced Datasets
            $slugsBlock

            ## Kaggle & Google Colab Kullanımı / Quick Start
            ### 1) Kaggle Datasets'e Yükleme / Upload to Kaggle Datasets
            - **Web:** [kaggle.com/datasets](https://www.kaggle.com/datasets) → **New Dataset** → bu ZIP dosyasını sürükleyip bırakın.
            - **CLI:**
              ```bash
              unzip aslen-kaggle-dataset-*.zip -d aslen-dataset
              cd aslen-dataset
              # dataset-metadata.json içindeki "id" alanını kendi kullanıcı adınızla güncelleyin
              kaggle datasets create -p .
              ```

            ### 2) Starter Notebook'u Çalıştırma / Run `aslen_starter_notebook.ipynb`
            - **Kaggle Notebooks:** Veri seti sayfasında **New Notebook** → **File → Import Notebook** → `aslen_starter_notebook.ipynb`.
            - **Google Colab:** [colab.research.google.com](https://colab.research.google.com) → **Upload** → `aslen_starter_notebook.ipynb` ve yan panele `labels.csv` yükleyin.
        """.trimIndent()
    }

    private fun formatNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    private fun formatPyNum(v: Double): String =
        String.format(Locale.US, "%.2f", v)
}
