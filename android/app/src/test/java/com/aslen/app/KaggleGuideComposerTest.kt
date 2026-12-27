package com.aslen.app

import com.aslen.app.ai.KaggleGuideComposer
import com.aslen.app.ai.KaggleGuideFields
import com.aslen.app.data.KaggleEndpointStatus
import com.aslen.app.data.KaggleLiveDataset
import com.aslen.app.data.KaggleLiveKernel
import com.aslen.app.data.buildFileRowsPreview
import com.aslen.app.data.parseCsvPreview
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
        assertTrue(prompt.contains("Ne yapmalı: Önce ön işleme: (e1) Sonra uygunluk: (e2) Ardından: (e)"))
        assertTrue(prompt.contains("Sonuç ve geliştirme: (f) (g)"))
        // Veri setinin genel özellikleri, ön işleme ve çoklu veri seti arama kuralları prompt'ta yer almalı.
        assertTrue(prompt.contains("Veri setinin genel özellikleri şunlardır:"))
        assertTrue(prompt.contains("NASIL YAKLAŞILMALI"))
        assertTrue(prompt.contains("TÜRKÇE"))
        assertTrue(prompt.contains("\"approachNotes\""))
        assertTrue(prompt.contains("datasetPurpose"))
        assertTrue(prompt.contains("\"columnDescriptions\""))
        // Benzer yaklaşımlar (notebook) bölümü artık istenmiyor; yerine modele Türkçe yaklaşım rehberi yazdırılıyor.
        assertFalse(prompt.contains("liveKernels veya descKernelLinks alanında GERÇEK"))
        assertTrue(prompt.contains("satır sayısı API metadata'sında yok, indirince df.shape ile doğrula"))
        assertTrue(prompt.contains("needMoreSearch"))
        assertTrue(prompt.contains("ÇOKLU VERİ SETİ"))
        assertTrue(prompt.contains("önce ön işleme"))
        assertTrue(prompt.contains("\"preprocessing\""))
        assertTrue(prompt.contains("\"suitability\""))
        assertTrue(prompt.contains("\"needMoreSearch\""))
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
        assertTrue(guide.steps[0].startsWith("Veri seti: Veri setinin genel özellikleri şunlardır:"))
        assertTrue(guide.steps[0].contains("Indian Medicinal Plant Disease Detection"))
        assertTrue(guide.steps[0].contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        assertTrue(guide.steps[0].contains("Temsil: görüntü (jpg)"))
        assertTrue(guide.steps[0].contains("API metadata'sında yok"))
        assertTrue(guide.steps[1].startsWith("Bu soru için al: "))
        assertTrue(guide.steps[2].startsWith("Hedef: "))
        assertTrue(guide.steps[3].startsWith("Ne yapmalı: Önce ön işleme: "))
        assertTrue(guide.steps[3].contains("Sonra uygunluk: "))
        assertTrue(guide.steps[3].contains("Ardından: "))
        assertTrue(guide.steps[3].contains("Tulsi/Diseased"))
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
            files = listOf("synthetic_coffee_health_10000.csv"),
            description = "Synthetic dataset with 10000 rows and columns Coffee_Intake, Caffeine_mg, Sleep_Hours, Sleep_Quality."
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
        assertTrue(summary.contains("temsil: görüntü (jpg/jpeg), tablo (csv), metin/belge (md)"))
        assertEquals("", com.aslen.app.data.buildFileDigestSummary(emptyList()))
    }

    @Test
    fun inventedRowOrColumnCountsAreReplacedByGroundedMetadata() {
        val fields = KaggleGuideFields(
            matchVerdict = "DOGRUDAN_YANITLAR",
            datasetGeneral = "Veri setinin genel özellikleri şunlardır: 25.000 satır ve 14 sütun vardır; sütunlar age, bmi, outcome'dur.",
            datasetFit = "Soruyla doğrudan örtüşüyor.",
            whatToTake = "Aloe Vera klasörü.",
            targetDefinition = "Aloe Vera sınıfı.",
            preprocessing = "Aloe Vera klasörlerini etiket kabul et ve sınıf dengesini çıkar.",
            suitability = "Yara izi bu veri setinde ölçülmüyor.",
            whatElseToDo = "Veri seti dışı: klinik veri gerekir.",
            expectedResult = "Yara karşılaştırması çıkmaz.",
            howToImprove = "Sınıf dengesini incele."
        )
        assertTrue(KaggleGuideComposer.hasUngroundedCounts(fields.datasetGeneral, aloeDataset))
        val guide = KaggleGuideComposer.compose(fields, aloeDataset, question)
        assertTrue(guide.steps[0].startsWith("Veri seti: Veri setinin genel özellikleri şunlardır:"))
        assertFalse(guide.steps[0].contains("25.000"))
        assertFalse(guide.steps[0].contains("14 sütun"))
        assertTrue(guide.steps[0].contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
        // Prompt'taki sıra: önce ön işleme, sonra uygunluk, ardından kalan adımlar.
        assertTrue(guide.steps[3].contains("Önce ön işleme: Aloe Vera klasörlerini etiket kabul et"))
        assertTrue(guide.steps[3].contains("Sonra uygunluk: Yara izi bu veri setinde ölçülmüyor"))
        assertTrue(guide.steps[3].contains("Ardından: Veri seti dışı: klinik veri gerekir."))
        val order = listOf("Önce ön işleme", "Sonra uygunluk", "Ardından").map { guide.steps[3].indexOf(it) }
        assertTrue(order == order.sorted() && order.all { it >= 0 })
    }

    @Test
    fun groundedScaleNoteAndRepresentationAreDescribedFromMetadata() {
        val withScale = aloeDataset.copy(
            description = "A dataset of 1500 images of leaves from Tulsi, Neem and Aloe Vera."
        )
        assertTrue(KaggleGuideComposer.extractScaleNote(withScale.description).contains("1500 images"))
        assertTrue(KaggleGuideComposer.extractScaleNote(aloeDescription).contains("metadata'sında yok"))
        // Gerçek sayı metadata'da geçtiği için ceza uygulanmamalı.
        assertFalse(KaggleGuideComposer.hasUngroundedCounts("Veri setinin genel özellikleri şunlardır: 1500 görüntü, Aloe Vera sınıfları Healthy ve Rust.", withScale))
        val general = KaggleGuideComposer.fallbackGeneral(aloeDataset)
        assertTrue(general.startsWith("Veri setinin genel özellikleri şunlardır: Indian Medicinal Plant Disease Detection"))
        assertTrue(general.contains("Temsil: görüntü (jpg)"))
        assertTrue(general.contains("Listelenen dosya sayısı: 40"))
        assertTrue(general.contains("Satır sayısı: API metadata'sında yok"))
        assertTrue(general.contains("Aloe Vera - Healthy, Rust, Basal Rot, Leaf Spot"))
    }

    @Test
    fun approachComesFromModelInTurkishAndSimilarNotebooksAreNotAppended() {
        val fields = KaggleGuideFields(
            matchVerdict = "DOGRUDAN_YANITLAR",
            datasetGeneral = "Veri setinin genel özellikleri şunlardır: Aloe Vera sınıfları Healthy, Rust, Basal Rot, Leaf Spot; temsil görüntü.",
            datasetFit = "Yara izi sorusuyla doğrudan örtüşmüyor.",
            whatToTake = "Aloe Vera klasörü.",
            targetDefinition = "Aloe Vera sınıfı.",
            preprocessing = "Aloe Vera klasörlerini etiket kabul et.",
            suitability = "Yara izi ölçülmüyor.",
            whatElseToDo = "Yaprak hastalığı sınıflandırıcısı kur.",
            expectedResult = "Yaprak hastalığı karışıklık matrisi elde edilir.",
            howToImprove = "Sınıf dengesini incele."
        )
        val withKernel = aloeDataset.copy(
            liveKernels = listOf(
                KaggleLiveKernel(
                    ref = "someone/aloe-leaf-baseline",
                    title = "Aloe Leaf Disease Baseline",
                    author = "someone",
                    url = "https://www.kaggle.com/code/someone/aloe-leaf-baseline",
                    totalVotes = 14
                )
            )
        )
        val guide = KaggleGuideComposer.compose(fields, withKernel, question)
        assertFalse(guide.steps[4].contains("Benzer yaklaşımlar"))
        assertFalse(guide.expectedOutput.contains("Benzer yaklaşımlar"))
        // Model yaklaşım yazmadıysa bile Türkçe, veri türüne özel dürüst yaklaşım rehberi döner.
        assertTrue(guide.approach.startsWith("Bu veri setine nasıl yaklaşılmalı:"))
        assertTrue(guide.approach.contains("CNN"))
        assertTrue(guide.approach.contains("Macro F1"))

        // Model Türkçe yaklaşım yazdıysa (ve uydurma sayı yoksa) aynen o kullanılır.
        val modelApproach = "Bu veri setine nasıl yaklaşılmalı: Önce Aloe Vera, Rust ve Basal Rot sınıf klasörlerinin sayısını çıkar; küçük veri setinde transfer öğrenmeli CNN ile sınıf başına F1 raporla ve kopya görüntülerin eğitim/doğrulama arasına sızmamasına dikkat et."
        val withApproach = KaggleGuideComposer.compose(fields.copy(approachNotes = modelApproach), aloeDataset, question)
        assertEquals(modelApproach, withApproach.approach)
    }

    @Test
    fun purposeAndColumnNotesAreGroundedAndNeverInvented() {
        val preview = com.aslen.app.data.KaggleDatasetPreview(
            columns = listOf("flower_id", "sepal_length", "species"),
            rows = listOf(listOf("1", "5.1", "setosa"), listOf("2", "4.9", "setosa"))
        )
        val iris = KaggleLiveDataset(
            ref = "someone/iris", title = "Iris Dataset", subtitle = "Flower measurements", url = "https://www.kaggle.com/datasets/someone/iris",
            voteCount = 1, downloadCount = 1, kernelCount = 0, usabilityRating = 0.5f, totalBytes = 1000, licenseName = "CC0",
            tags = listOf("flowers", "classification"),
            files = listOf("Iris.csv"), fileSummary = "listelenen dosya: 1 | kök dosyalar: Iris.csv | Iris.csv sütunları: flower_id, sepal_length, species | temsil: tablo (csv)",
            description = "Iris dataset contains flower measurements of three species: setosa, versicolor and virginica."
        )
        val fields = KaggleGuideFields(
            matchVerdict = "DOGRUDAN_YANITLAR",
            datasetGeneral = "Veri setinin genel özellikleri şunlardır: Iris Dataset üç türün çiçek ölçümlerini içerir.",
            datasetFit = "Soruyla doğrudan örtüşüyor.",
            datasetPurpose = "Bu veri seti üç iris türünü çiçek ölçümlerinden ayırt etmek amacıyla toplanmıştır.",
            whatToTake = "Tüm sütunlar.",
            targetDefinition = "species.",
            preprocessing = "Eksik değerleri kontrol et.",
            suitability = "Uygun.",
            whatElseToDo = "Model kur.",
            expectedResult = "Tür sınıflandırması.",
            howToImprove = "Hata analizi.",
            approachNotes = "Bu veri setine nasıl yaklaşılmalı: Önce species dağılımına bak; sepal_length ve flower_id sütunlarını incele, küçük veri olduğu için çapraz doğrulama ve Macro F1 kullan.",
            keyColumns = listOf("sepal_length", "species", "uydurma_sutun"),
            columnDescriptions = listOf(
                com.aslen.app.model.KaggleColumnNote("sepal_length", "Sepal uzunluğu; örnek değerler 5.1 ve 4.9."),
                com.aslen.app.model.KaggleColumnNote("uydurma_sutun", "Bu sütun metadata'da yok, uydurma."),
                com.aslen.app.model.KaggleColumnNote("species", "Çiçek türü: setosa gibi sınıf etiketleri içerir.")
            )
        )
        val guide = KaggleGuideComposer.compose(fields, iris, question, preview)
        assertEquals("Bu veri seti üç iris türünü çiçek ölçümlerinden ayırt etmek amacıyla toplanmıştır.", guide.purpose)
        // Metadata'da olmayan sütun elenir; kalanlar gerçek adlardır.
        assertFalse(guide.columnNotes.any { it.name == "uydurma_sutun" })
        assertEquals("sepal_length", guide.columnNotes.first { it.name == "sepal_length" }.name)
        assertTrue(guide.columnNotes.first { it.name == "sepal_length" }.description.contains("Sepal uzunluğu"))
        assertTrue(guide.columnNotes.first { it.name == "species" }.description.contains("Çiçek türü"))
        // Açıklaması olmayan gerçek sütun için dürüst yedek not: örnek değer verilir, anlam uydurulmaz.
        assertTrue(KaggleGuideComposer.sanitizeKeyColumns(listOf("flower_id"), iris, preview) == listOf("flower_id"))
        val fallbackNote = KaggleGuideComposer.fallbackColumnNote("flower_id", preview)
        assertTrue(fallbackNote.contains("tanım yazmıyor"))
        assertTrue(fallbackNote.contains("örnek değer"))
        // Model amaç yazmadıysa açıklamadan dürüst alıntı döner.
        val noPurpose = KaggleGuideComposer.compose(fields.copy(datasetPurpose = ""), iris, question, preview)
        assertTrue(noPurpose.purpose.startsWith("Kaggle açıklamasına göre:"))
        // Görüntü veri seti: sınıf klasörleri gerçek adlardır, açıklamaları modele yazdırılır.
        val aloeNotes = listOf(
            com.aslen.app.model.KaggleColumnNote("Tulsi/Diseased", "Tulsi yapraklarının hastalıklı görüntülerini içeren sınıf klasörü."),
            com.aslen.app.model.KaggleColumnNote("Aloe Vera: Healthy", "Bu ad metadata'da geçmiyor, elenmeli.")
        )
        val aloeGuide = KaggleGuideComposer.compose(
            KaggleGuideFields(
                datasetGeneral = "Veri setinin genel özellikleri şunlardır: Aloe Vera sınıfları Healthy, Rust, Basal Rot, Leaf Spot.",
                whatToTake = "Aloe Vera klasörü.", targetDefinition = "Aloe Vera sınıfı.", preprocessing = "Klasörleri etiket kabul et.",
                suitability = "Yara izi ölçülmüyor.", whatElseToDo = "Sınıflandırıcı kur.", expectedResult = "Karışıklık matrisi.",
                howToImprove = "Dengeyi incele.", datasetPurpose = "Yaprak hastalıklarını görüntüden sınıflandırmak için toplanmış görüntü veri seti.",
                keyColumns = listOf("Tulsi/Diseased", "Rust"), columnDescriptions = aloeNotes
            ),
            aloeDataset, question
        )
        assertEquals("Tulsi/Diseased", aloeGuide.columnNotes.first { it.name == "Tulsi/Diseased" }.name)
        assertFalse(aloeGuide.columnNotes.any { it.name == "Aloe Vera: Healthy" })
        // Rust için model not vermedi: dürüst yedek not eklenir.
        assertTrue(aloeGuide.columnNotes.first { it.name == "Rust" }.description.contains("tanım yazmıyor"))
    }

    @Test
    fun csvPreviewParsesQuotedFieldsAndIgnoresTruncatedTailRow() {
        val raw = "id,name,score\n1,\"Aloe, Vera\",0.91\n2,\"He said \"\"hi\"\"\",0.82\n3,trunc"
        val preview = parseCsvPreview(raw, maxRows = 5)
        assertEquals(listOf("id", "name", "score"), preview.columns)
        assertEquals(2, preview.rows.size)
        assertEquals(listOf("1", "Aloe, Vera", "0.91"), preview.rows[0])
        assertEquals("He said \"hi\"", preview.rows[1][1])

        val semicolon = parseCsvPreview("a;b\r\n1;2\r\n3;4\r\n", maxRows = 5)
        assertEquals(listOf("a", "b"), semicolon.columns)
        assertEquals(2, semicolon.rows.size)
        assertTrue(parseCsvPreview("").columns.isEmpty())
        assertTrue(parseCsvPreview("onlyheader").rows.isEmpty())
    }

    @Test
    fun filePreviewListsPathFolderAndType() {
        val p = buildFileRowsPreview(listOf("Tulsi/Diseased/td1.JPG", "Tulsi/Healthy/th1.JPG", "labels.csv"))
        assertEquals(listOf("Dosya", "Klasör / Sınıf", "Tür"), p.columns)
        assertEquals(listOf("Tulsi/Diseased/td1.JPG", "Diseased", "JPG"), p.rows[0])
        assertEquals(listOf("labels.csv", "—", "CSV"), p.rows[2])
        assertTrue(p.note.contains("klasör adından"))
    }

    @Test
    fun promptAsksForDetailedStepsAndEverydayPracticalSuggestions() {
        val prompt = KaggleGuideComposer.buildSelectionPrompt(
            title = "Aloe Vera Yaprak Hastalığı",
            domain = "Bitki Sağlığı",
            query = question,
            visionLabels = emptyList(),
            ocrText = "",
            questionsBlock = "Soru 1: $question",
            deepScience = false,
            catalogText = KaggleGuideComposer.buildCatalogEntry(0, aloeDataset)
        )
        // Adımlar artık tek cümlelik yüzeysel geçiştirme değil; ne + nasıl + beklenen çıktı istiyor.
        assertTrue(prompt.contains("Her adımın detayı 2-4 net cümle olsun"))
        assertTrue(prompt.contains("(i) ne yapılacak, (ii) nasıl ve nereye bakılacak"))
        assertTrue(prompt.contains("(iii) sonunda ne elde edilir"))
        // Kaggle önerileri yalnızca ileri düzey değil, günlük ve kolay başlangıçları da içermeli.
        assertTrue(prompt.contains("practicalTips"))
        assertTrue(prompt.contains("günlük ve kolay"))
        assertTrue(prompt.contains("Excel veya Google Sheets"))
        assertTrue(prompt.contains("ilk 5-10 görsele/satıra"))
        assertTrue(prompt.contains("\"practicalTips\": \"Bu soruyu ilerletmek için 2-4 kısa pratik öneri"))
    }

    @Test
    fun practicalSuggestionsAreAppendedToExpectedOutputWithHonestFallback() {
        val fields = KaggleGuideFields(
            matchVerdict = "DOGRUDAN_YANITLAR",
            datasetGeneral = "Veri setinin genel özellikleri şunlardır: Aloe Vera sınıfları Healthy, Rust, Basal Rot, Leaf Spot; temsil görüntü.",
            datasetFit = "Yaprak hastalığı sorusuyla örtüşüyor.",
            whatToTake = "Aloe Vera klasörü.",
            targetDefinition = "Aloe Vera sınıfı.",
            preprocessing = "Aloe Vera klasörlerini etiket kabul et.",
            suitability = "Uygun.",
            whatElseToDo = "Sınıflandırıcı kur.",
            expectedResult = "Karışıklık matrisi elde edilir.",
            howToImprove = "Sınıf dengesini incele.",
            practicalTips = "Veri seti sayfasını açıp ilk 5-10 görsele bak; tabloyu Excel'de açıp sütun özetini çıkar."
        )
        val guide = KaggleGuideComposer.compose(fields, aloeDataset, question)
        assertTrue(guide.expectedOutput.contains("Pratik öneriler: Veri seti sayfasını açıp ilk 5-10 görsele bak"))
        assertTrue(guide.expectedOutput.contains("Geliştirme: Sınıf dengesini incele."))

        // Model pratik öneri yazmadıysa görüntü veri setine uygun günlük bir öneri eklenir.
        val fallback = KaggleGuideComposer.compose(fields.copy(practicalTips = ""), aloeDataset, question)
        assertTrue(fallback.expectedOutput.contains("Pratik öneriler: Veri seti sayfasını açıp ilk 5-10 görsele göz at"))
        assertTrue(fallback.expectedOutput.contains("Ücretsiz bir not defterinde küçük bir örnekle"))

        // Uydurma sayı içeren öneri olduğu gibi gösterilmez, dürüst yedeğe düşer.
        val invented = KaggleGuideComposer.compose(fields.copy(practicalTips = "Veri seti 25.000 görüntü içeriyor, hepsini tek tek incele."), aloeDataset, question)
        assertFalse(invented.expectedOutput.contains("25.000 görüntü"))
        assertTrue(invented.expectedOutput.contains("Pratik öneriler: Veri seti sayfasını açıp ilk 5-10 görsele göz at"))
    }
}
