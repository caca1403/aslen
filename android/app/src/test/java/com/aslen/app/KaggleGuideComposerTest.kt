package com.aslen.app

import com.aslen.app.ai.KaggleGuideComposer
import com.aslen.app.ai.KaggleGuideFields
import com.aslen.app.data.KaggleEndpointStatus
import com.aslen.app.data.KaggleLiveDataset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kullanıcı geri bildirimi: Kaggle rehberi "veri setini indir, görüntüleri boyutlandır, eğitim/test ayır,
 * ResNet50 uygula" gibi kalıp adımlar ve veri setinde olmayan "aloe vera yaprak fotoğrafı topla" önerileri
 * veriyordu. Bu testler rehberin veri setinin gerçek içeriğine bağlı, dürüst ve 5 başlıklı kaldığını garanti eder.
 */
class KaggleGuideComposerTest {

    // Kaggle API'sinin manassinghbhadauria/indian-medicinal-plant-disease-detection için döndürdüğü
    // açıklamanın birebir ilgili kısmı (2026-12-27 canlı yanıt).
    private val aloeDescription = """
        Indian medicinal plants have been used since ancient times to cure and heal diseases and play a crucial role in traditional healthcare systems like Ayurveda, Unani and Siddha. This dataset focuses on three of the most important Indian medicinal plants - Tulsi (Ocimum sanctum), Neem (Azadirachta indica) and Aloe Vera (Aloe barbadensis miller).
        About the Plants:
        Tulsi (Ocimum sanctum), commonly known as Holy Basil, is widely known for its antibacterial, antifungal and immunity-enhancing properties. It is also used for spiritual purposes across different cultures and religions in India. Neem (Azadirachta indica) is valued for its antifungal and anti-inflammatory properties and is widely used in Ayurvedic treatments. Aloe Vera (Aloe barbadensis miller) is commonly used for skin care, digestive health and wound healing.
        About the Dataset:
        The dataset consists of healthy and diseased leaf images organized into the following categories:

        Tulsi - Healthy, Powdery Mildew, Leaf Spot
        Neem - Healthy, Sooty Mould, Anthracnose, Leaf Blight
        Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot .
    """.trimIndent()

    private val aloeDataset = KaggleLiveDataset(
        ref = "manassinghbhadauria/indian-medicinal-plant-disease-detection",
        title = "Indian Medicinal Plant Disease Detection",
        subtitle = "Tulsi Leaf Health Dataset for Automated Disease Detection",
        url = "https://www.kaggle.com/datasets/manassinghbhadauria/indian-medicinal-plant-disease-detection",
        voteCount = 12,
        downloadCount = 340,
        kernelCount = 4,
        usabilityRating = 0.75f,
        totalBytes = 9_079_188L,
        licenseName = "CC BY-NC-ND 4.0",
        tags = listOf("plants", "image classification", "healthcare"),
        files = listOf("Tulsi/Diseased/td1.JPG", "Tulsi/Healthy/th1.JPG"),
        fileSummary = "listelenen dosya: 40 | Tulsi/Diseased/ — 20 dosya (jpg/jpeg); ör: Tulsi/Diseased/td1.JPG, Tulsi/Diseased/td10.jpeg | Tulsi/Healthy/ — 20 dosya (jpg/jpeg)",
        description = aloeDescription,
        liveKernels = emptyList(),
        kernelScanStatus = KaggleEndpointStatus.AUTH_REQUIRED,
        kernelScanNote = "kernels/list anonim erişimde HTTP 401/403"
    )

    private val question = "Hangi tür yara izlerinde aloe vera daha etkili olur?"

    @Test
    fun catalogEntryKeepsTheFullDescriptionBeyondTheFirst240Chars() {
        val entry = KaggleGuideComposer.buildCatalogEntry(0, aloeDataset)
        // Eski kod açıklamayı 240 karakterde kesiyordu; sınıf adları çok sonra geliyor.
        assertTrue(entry.length > 700)
        assertTrue(entry.contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        assertTrue(entry.contains("fileDigest=\"listelenen dosya: 40"))
        assertTrue(entry.contains("Tulsi/Diseased/"))
        assertTrue(entry.contains("title=\"Indian Medicinal Plant Disease Detection\""))
        assertTrue(entry.contains("subtitle=\"Tulsi Leaf Health Dataset"))
    }

    @Test
    fun selectionPromptForbidsGenericStepsAndInventedDataCollection() {
        val prompt = KaggleGuideComposer.buildSelectionPrompt(
            title = "Aloe Vera Yara İzlerini İyileştirir mi?",
            domain = "Cilt Bakımı ve Sağlık",
            query = question,
            visionLabels = listOf("Skin (0.72)"),
            ocrText = "",
            questionsBlock = "Soru 1: $question",
            deepScience = false,
            catalogText = KaggleGuideComposer.buildCatalogEntry(0, aloeDataset)
        )
        // Veri setinin gerçek sınıfları modele ulaşmalı.
        assertTrue(prompt.contains("Basal Rot"))
        // Dürüst uyum kararı ve kalıp adım yasağı açıkça yazılmalı.
        assertTrue(prompt.contains("SORUYU_YANITLAMAZ"))
        assertTrue(prompt.contains("DOGRUDAN_YANITLAR"))
        assertTrue(prompt.contains("KISMI_YAKIN"))
        assertTrue(prompt.contains("KALIP ADIM YASAK"))
        assertTrue(prompt.contains("ResNet50"))
        assertTrue(prompt.contains("farklı olgunluk evrelerinde yaprak fotoğrafı topla"))
        assertTrue(prompt.contains("Veri seti: (a)"))
        assertTrue(prompt.contains("Bu soru için al: (c)"))
        assertTrue(prompt.contains("Hedef: (d)"))
        assertTrue(prompt.contains("Ne yapmalı: (e)"))
        assertTrue(prompt.contains("Sonuç ve geliştirme: (f) (g)"))
        // 5 zorunlu başlık JSON örneğinde de yer almalı.
        assertTrue(prompt.contains("\"datasetGeneral\""))
        assertTrue(prompt.contains("\"whatToTake\""))
        assertTrue(prompt.contains("\"targetDefinition\""))
        assertTrue(prompt.contains("\"whatElseToDo\""))
        assertTrue(prompt.contains("\"expectedResult\""))
        assertTrue(prompt.contains("\"howToImprove\""))
    }

    @Test
    fun composeBuildsTheRequestedFiveStepQuestionSpecificFlow() {
        val fields = KaggleGuideFields(
            matchVerdict = "SORUYU_YANITLAMAZ",
            datasetGeneral = "Veri seti Tulsi, Neem ve Aloe Vera yapraklarını sağlıklı/hastalıklı sınıflara ayırır; Aloe Vera sınıfları Healthy, Rust, Basal Rot ve Leaf Spot'tur.",
            datasetFit = "Bu veri seti yara izi türü veya iyileşme ölçmüyor; bu soruyu yanıtlamaz.",
            whatToTake = "Yara izi sorusu için doğrudan alınacak kısım yok. En yakın kullanılabilir kısım: Aloe Vera klasöründeki yaprak görüntüleri (Healthy, Rust, Basal Rot, Leaf Spot).",
            targetDefinition = "Bu veri setinde yara izi için hedef yok. Yaprak hastalığı görevi için hedef: Aloe Vera sınıflarından biri.",
            whatElseToDo = "Yara izi karşılaştırması için veri seti dışı klinik veri gerekir. Bu veri setiyle yalnızca Aloe Vera yaprak hastalığı sınıflandırıcısı kurulabilir.",
            expectedResult = "Yara türü karşılaştırması çıkmaz; yaprak hastalığı karışıklık matrisi elde edilir.",
            howToImprove = "Aloe Vera sınıfları arası karışıklığı ve sınıf dengesini incele.",
            rawSteps = listOf("1. Veri setini indir", "2. Görüntüleri boyutlandır", "3. Eğitim ve test oluştur", "4. ResNet50 uygula")
        )
        val guide = KaggleGuideComposer.compose(fields, aloeDataset, question)
        assertTrue(guide.isMismatch)
        assertEquals(5, guide.steps.size)
        assertTrue(guide.steps[0].startsWith("Veri seti: ") && guide.steps[0].contains("Basal Rot"))
        assertTrue(guide.steps[1].startsWith("Bu soru için al: ") && guide.steps[1].contains("doğrudan alınacak kısım yok"))
        assertTrue(guide.steps[2].startsWith("Hedef: ") && guide.steps[2].contains("yara izi için hedef yok"))
        assertTrue(guide.steps[3].startsWith("Ne yapmalı: ") && guide.steps[3].contains("veri seti dışı"))
        assertTrue(guide.steps[4].startsWith("Sonuç ve geliştirme: "))
        assertTrue(guide.expectedOutput.contains("Beklenen çıktı: Yara türü karşılaştırması çıkmaz"))
        assertTrue(guide.expectedOutput.contains("Geliştirme: Aloe Vera sınıfları arası"))
        assertTrue(guide.overview.contains("Aloe Vera sınıfları Healthy, Rust, Basal Rot ve Leaf Spot"))
        // Eski kalıp adımlar asla son kullanıcıya gitmemeli.
        val joined = guide.steps.joinToString(" ") + " " + guide.expectedOutput
        assertFalse(joined.contains("ResNet50"))
        assertFalse(joined.contains("Görüntüleri boyutlandır"))
        assertFalse(joined.contains("Eğitim ve test oluştur"))
    }

    @Test
    fun legacyGenericStepsAreReplacedByMetadataGroundedSteps() {
        val legacy = KaggleGuideFields(
            rawSteps = listOf(
                "1. Veri setini indir.",
                "2. Görüntüleri boyutlandır.",
                "3. Eğitim ve test veri seti oluştur.",
                "4. ResNet50 uygula.",
                "5. Değerlendir."
            )
        )
        val guide = KaggleGuideComposer.compose(legacy, aloeDataset, question)
        assertEquals(5, guide.steps.size)
        assertTrue(guide.steps[0].startsWith("Veri seti: Indian Medicinal Plant Disease Detection"))
        assertTrue(guide.steps[0].contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        assertTrue(guide.steps[1].startsWith("Bu soru için al: "))
        assertTrue(guide.steps[2].startsWith("Hedef: "))
        assertTrue(guide.steps[3].startsWith("Ne yapmalı: "))
        assertTrue(guide.steps[4].startsWith("Sonuç ve geliştirme: "))
        val joined = guide.steps.joinToString(" ") + " " + guide.expectedOutput
        assertFalse(joined.contains("ResNet"))
        assertFalse(joined.contains("boyutlandır"))
        assertFalse(joined.contains("eğitim ve test", ignoreCase = true))
        assertTrue(joined.contains("uydurma skor yok", ignoreCase = true))
    }

    @Test
    fun composeCompressesWhitespaceAndKeepsStepsReadable() {
        val fields = KaggleGuideFields(
            matchVerdict = "DOGRUDAN_YANITLAR",
            datasetGeneral = "Veri seti 10.000 satırlık sentetik kahve-uyku kaydı içerir.\n\nSütunlar: Coffee_Intake, Caffeine_mg, Sleep_Hours, Sleep_Quality.",
            datasetFit = "Soruyla doğrudan örtüşüyor.",
            whatToTake = "Coffee_Intake / Caffeine_mg girdi; Sleep_Hours hedef.",
            targetDefinition = "Sleep_Hours (regresyon).",
            whatElseToDo = "Age, BMI, Stress değişkenlerini karıştırıcı olarak ekle.",
            expectedResult = "Caffeine_mg arttıkça Sleep_Hours azalır; katsayı ve RMSE raporlanır.",
            howToImprove = "Sentetik veri olduğunu not et, farklı bölmelerle katsayı kararlılığını ölç."
        )
        val coffee = aloeDataset.copy(
            ref = "uom190346a/global-coffee-health-dataset",
            title = "Global Coffee Health Dataset",
            subtitle = "Synthetic coffee, sleep and health records",
            files = listOf("synthetic_coffee_health_10000.csv")
        )
        val guide = KaggleGuideComposer.compose(fields, coffee, "Kahve uykuyu bozar mı?")
        assertEquals(5, guide.steps.size)
        guide.steps.forEach { step ->
            assertFalse(step.contains("\n"))
            assertFalse(step.contains("  "))
        }
        assertTrue(guide.steps[1].contains("Coffee_Intake"))
        assertFalse(guide.isMismatch)
        assertTrue(guide.overview.contains("Coffee_Intake"))
    }

    @Test
    fun verdictNormalizationHandlesTurkishCharacters() {
        assertTrue(KaggleGuideComposer.normalizeVerdict("soruyu yanıtlamaz").contains("YANITLAMAZ"))
        assertTrue(KaggleGuideComposer.normalizeVerdict("kısmi yakın").contains("KISMI"))
        assertTrue(KaggleGuideComposer.normalizeVerdict("doğrudan yanıtlar").contains("DOGRUDAN"))
    }

    @Test
    fun genericDatasetGeneralIsReplacedByGroundedMetadataDescription() {
        val fields = KaggleGuideFields(
            matchVerdict = "SORUYU_YANITLAMAZ",
            datasetGeneral = "Bu veri seti kapsamlı ve faydalı bilgiler içermektedir.",
            datasetFit = "Bu soruyla doğrudan örtüşmüyor.",
            whatToTake = "Doğrudan alınacak kısım yok.",
            targetDefinition = "Bu veri setinde bu soru için hedef yok.",
            whatElseToDo = "Veri seti dışı veri gerekir.",
            expectedResult = "Soru yanıtlanamaz.",
            howToImprove = "Sınıf dengesini incele."
        )
        val guide = KaggleGuideComposer.compose(fields, aloeDataset, question)
        assertEquals(5, guide.steps.size)
        assertTrue(guide.steps[0].contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        assertFalse(guide.steps[0].contains("kapsamlı ve faydalı bilgiler"))
        assertTrue(guide.overview.contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        assertFalse(KaggleGuideComposer.isGroundedInDataset("Bu veri seti çok güzel bilgiler içerir.", aloeDataset))
        assertTrue(KaggleGuideComposer.isGroundedInDataset("Aloe Vera sınıfları Healthy, Rust, Basal Rot ve Leaf Spot'tur.", aloeDataset))
    }

    @Test
    fun fileDigestSummaryDescribesFoldersRootFilesAndColumns() {
        val files = listOf(
            "Tulsi/Diseased/td1.JPG", "Tulsi/Diseased/td10.jpeg",
            "Tulsi/Healthy/th1.JPG", "Tulsi/Healthy/th2.jpg",
            "README.md", "labels.csv"
        )
        val summary = com.aslen.app.data.buildFileDigestSummary(
            files,
            mapOf("labels.csv" to listOf("id", "title", "verdict"))
        )
        assertTrue(summary.startsWith("listelenen dosya: 6"))
        assertTrue(summary.contains("Tulsi/Diseased/ — 2 dosya (jpg/jpeg); ör: Tulsi/Diseased/td1.JPG, Tulsi/Diseased/td10.jpeg"))
        assertTrue(summary.contains("Tulsi/Healthy/ — 2 dosya (jpg)"))
        assertTrue(summary.contains("kök dosyalar: README.md, labels.csv"))
        assertTrue(summary.contains("labels.csv sütunları: id, title, verdict"))
        assertEquals("", com.aslen.app.data.buildFileDigestSummary(emptyList()))
    }
}
