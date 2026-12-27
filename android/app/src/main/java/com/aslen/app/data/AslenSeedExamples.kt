package com.aslen.app.data

import com.aslen.app.model.*

/**
 * İlk açılışta geçmiş boş olduğunda kullanıcının gerçek Kaggle verileriyle
 * doğrulanmış 3 örnek analizi hemen keşfedebilmesi için seed verileri.
 */
object AslenSeedExamples {

    fun buildSeedExamples(nowMillis: Long = System.currentTimeMillis()): List<AnalysisResult> = listOf(
        monsteraLeafSeed(nowMillis - 12L * 60L * 1000L),
        espressoBeanSeed(nowMillis - 48L * 60L * 1000L),
        oliveOilQualitySeed(nowMillis - 140L * 60L * 1000L)
    )

    private fun monsteraLeafSeed(timestampMillis: Long): AnalysisResult {
        val primarySlug = "nirmalsankalana/plant-diseases-training-dataset"
        val primaryUrl = "https://www.kaggle.com/datasets/$primarySlug"
        val secondarySlug = "abdallahalidev/plantvillage-dataset"
        val secondaryUrl = "https://www.kaggle.com/datasets/$secondarySlug"

        return AnalysisResult(
            id = "seed_monstera",
            timestampMillis = timestampMillis,
            title = "Monstera Yaprak Sararması",
            oneLineSummary = "Alt yapraklarda kenardan başlayan sararma genellikle aşırı sulama ve düşük drenaj kaynaklı kloroz belirtisidir.",
            profileUsed = UserProfile.QUICK_20S,
            profileAdaptiveSummary = mapOf(
                UserProfile.QUICK_20S.name to "İlk 3 gün sulamayı durdur, toprağın 4 cm derinliğini parmakla kontrol et ve saksı drenaj deliğinin açık olduğundan emin ol.",
                UserProfile.CHILD.name to "Bitkinin kökleri nefes almayı sever! Çok fazla su verdiğimizde kökler tıpkı burnunu tutmuş gibi zorlanır ve yapraklar sarıya dönerek bize yardım sinyali gönderir.",
                UserProfile.ELDER_60.name to "Saksı toprağı fazla ıslak kalmış olabilir. Birkaç gün su vermeden bekleyin, alt tabakta biriken suyu dökün ve saksıyı dolaylı ışık alan aydınlık bir köşeye alın.",
                UserProfile.DEEP_SCIENCE.name to "Hipoksik kök ortamında ATP üretimi düşer, demir ve magnezyum iyon alımı kısıtlanır; bu durum mezofil hücrelerinde klorofil sentezini yavaşlatıp kenar klorozuna yol açar."
            ),
            inputQuery = "Monstera yapraklarının kenarları sararıyor, sebebi nedir?",
            imagePath = null,
            vision = VisionSummary(
                hasImage = false,
                labels = listOf("Monstera deliciosa", "Yaprak klorozu", "Botanik gözlem"),
                dominantHex = "#2E6F4E",
                secondaryHex = "#D4A33A",
                brightnessScore = 62,
                greenRatioPercent = 68,
                yellowBrownRatioPercent = 24,
                colorNote = "Yeşil klorofil alanında sarı-kehribar kenar geçişleri gözlemlendi."
            ),
            questions = listOf(
                QuestionItem(
                    question = "Bu sararma aşırı sulamadan mı yoksa mantar hastalığından mı?",
                    shortAnswer30s = "Kök bölgesi ıslak ve sararma yumuşaksa aşırı sulama; keskin kahverengi halka ve siyah nokta varsa mantar olasılığı daha yüksektir.",
                    mediumAnswer = "Aşırı sulamada sararma alt yapraklardan yayılır ve yaprak dokusu gevşek olur. Mantar veya bakteriyel leke ise çoğunlukla sarı haleli koyu lekeler halinde rastgele dağılır.",
                    deepAnswer = "Kök hipoksisinde etilen artışı yaşlanmayı hızlandırır ve uniform kloroz yaratır. Alternaria veya Septoria kaynaklı patojenlerde ise lokalize nekrotik lezyonlar ve konsantrik halkalar oluşur.",
                    whatIfNot = "Kök çürümesi ilerlerse sağlıklı üst yapraklar da su taşıyamaz ve bitki kısa sürede kaybedilebilir.",
                    sources = listOf("Kaggle: $primarySlug", "Kaggle: $secondarySlug")
                ),
                QuestionItem(
                    question = "Saksı ışığını ve sulama sıklığını hangi veri deseniyle optimize ederim?",
                    shortAnswer30s = "Toprağın üst 4-5 cm'si tamamen kuruduğunda sulayıp parlak dolaylı ışık altında tutmak en güvenli dengeyi sağlar.",
                    mediumAnswer = "Mevsim, oda nemi ve saksı hacmi sulama aralığını doğrudan değiştirir. Kışın 10-14 günde bir, yazın ise ortalama 5-7 günde bir sulama çoğu iç mekan Monstera için dengelidir.",
                    deepAnswer = "Yaprak hastalık görsellerini ışık/nem meta verileriyle birleştirdiğinde stres eşiği çok sınıflı bir sınıflandırma problemine dönüşür; erken evre sararma skoru sulama zamanlamasını tahmin etmekte kullanılabilir.",
                    whatIfNot = "Sabit takvimle sulama yapmak kışın toprak kurumadığı için kronik kök boğulmasına yol açar.",
                    sources = listOf("Kaggle: $secondarySlug")
                ),
                QuestionItem(
                    question = "Hangi görsel belirti bitkinin acilen kurtarılması gerektiğini gösterir?",
                    shortAnswer30s = "Yaprak sapında yumuşama, topraktan ekşi koku gelmesi ve siyahlaşmış kök uçları acil müdahale işaretidir.",
                    mediumAnswer = "Bu üç bulgu bir aradaysa bitki saksıdan çıkarılmalı, koyu ve yumuşak kökler steril makasla temizlenip havadar yeni torf-perlit karışımına alınmalıdır.",
                    deepAnswer = "Pythium veya Phytophthora kaynaklı kök nekrozu geri dönüşsüzdür; erken evre renk histogramı değişimlerinin tespit edilmesi müdahale başarısını belirgin biçimde artırır.",
                    whatIfNot = "Müdahale gecikirse çürüme gövdeye (node) ilerleyip çoğaltma çeliği almayı da imkansız kılar.",
                    sources = listOf("Kaggle: $primarySlug")
                )
            ),
            solution = SolutionBlock(
                urgency = "Orta",
                steps = listOf(
                    "Saksı toprağının 4-5 cm derinliğini kontrol et; nemliyse 5-7 gün sulama yapma.",
                    "Alt tabakta biriken suyu hemen boşalt ve drenaj deliklerinin açık olduğunu doğrula.",
                    "Saksıyı direkt öğle güneşi almayan ama parlak dolaylı ışık gören bir noktaya taşı.",
                    "Tamamen kurumuş ve kahverengiye dönmüş tek yaprakları steril makasla tabandan buda."
                ),
                avoidMistake = "Sararan yaprağı görünce hemen gübre verme; stres altındaki kökler tuzu yakarak hasarı büyütür."
            ),
            mythCheck = MythCheck(
                claim = "Sararan Monstera yaprağına her gün su fısfıslamak ve süt dökmek rengini geri getirir",
                verdict = MythVerdict.MYTH,
                explanation = "Klorofil kaybı olan sarı doku tekrar yeşile dönmez; yapraklara sürekli su sıkmak veya süt sürmek gözenekleri tıkayıp mantar riskini artırır.",
                sources = listOf("Botanik fizyoloji rehberi", "Kaggle: $primarySlug")
            ),
            kaggleInsight = KaggleInsight(
                datasetId = primarySlug,
                domain = "Botanik & Bitki Sağlığı",
                slug = primarySlug,
                url = primaryUrl,
                recordCount = 54305,
                metricName = "Yaprak Sağlık & Hastalık Sınıfı",
                unit = "sınıf",
                observedValue = 0.72,
                percentile = 64,
                histogramBins = listOf(12, 24, 38, 19, 7),
                binLabels = listOf("Sağlıklı", "Hafif Stres", "Kloroz", "Leke", "Nekroz"),
                highlightBinIndex = 2,
                interpretation = "Canlı Kaggle API ile doğrulanan Plant Diseases Training ve PlantVillage veri setleri, sararma ve mantar lekesi ayrımını görsel sınıflandırma olarak modellemek için doğrudan kullanılabilir.",
                datasetOverview = "Çok sınıflı bitki yaprak hastalıkları görüntü koleksiyonu; sağlıklı ve hastalıklı yaprak dokularının renk/leke örüntülerini ayırt etmeye uygundur.",
                keyColumns = listOf("image_path", "plant_species", "disease_label", "is_healthy", "rgb_histogram"),
                tags = listOf("botany", "plant-disease", "computer-vision", "classification"),
                voteCount = 106,
                downloadCount = 5864,
                kernelCount = 24,
                usabilityRating = 0.875f,
                totalBytes = 0L,
                licenseName = "Açık Veri Seti",
                isLiveVerified = true,
                mlCards = listOf(
                    MlProblemCard(
                        question = "Bu sararma aşırı sulamadan mı yoksa mantar hastalığından mı?",
                        taskType = "Çok Sınıflı Görüntü Sınıflandırma",
                        target = "disease_label",
                        features = listOf("RGB renk dağılımı", "yaprak kenar lezyon yoğunluğu", "doku kontrastı"),
                        suggestedModel = "EfficientNet-B0 (Transfer Learning)",
                        evaluationMetric = "Macro F1-Score"
                    ),
                    MlProblemCard(
                        question = "Saksı ışığını ve sulama sıklığını hangi veri deseniyle optimize ederim?",
                        taskType = "Görüntü Tabanlı Stres Skoru Tahmini",
                        target = "severity_score",
                        features = listOf("yeşil/sarı piksel oranı", "parlaklık", "kloroz alanı yüzdesi"),
                        suggestedModel = "LightGBM / Random Forest",
                        evaluationMetric = "MAE / RMSE"
                    ),
                    MlProblemCard(
                        question = "Hangi görsel belirti bitkinin acilen kurtarılması gerektiğini gösterir?",
                        taskType = "Erken Uyarı & İkili Sınıflandırma",
                        target = "needs_urgent_action",
                        features = listOf("nekroz oranı", "kenar kararma indeksi", "sınıf olasılık farkı"),
                        suggestedModel = "MobileNetV3 + Grad-CAM",
                        evaluationMetric = "Recall (Duyarlılık)"
                    )
                ),
                questionDatasets = listOf(
                    QuestionKaggleLink(
                        angleLabel = "Aşırı Sulama vs Mantar Ayrımı",
                        datasetTitle = "Plant Diseases Training Dataset",
                        datasetSlug = primarySlug,
                        datasetUrl = primaryUrl,
                        datasetOverview = "Farklı bitki türlerine ait sağlıklı ve hastalıklı yaprak fotoğraflarını içeren eğitim veri seti.",
                        keyColumns = listOf("image_path", "class_name", "split"),
                        suggestedModel = "EfficientNet-B0 (Transfer Learning)",
                        evaluationMetric = "Macro F1-Score",
                        projectNarrative = "Sararma ve leke sınıflarını ayırarak fotoğrafın fizyolojik strese mi yoksa mantar enfeksiyonuna mı benzediğini sınıflandır.",
                        stepByStepGuide = listOf(
                            "Veri setini indirip sağlıklı, kloroz benzeri ve mantar lekesi sınıflarının örnek sayılarını dengele.",
                            "Yaprak görüntülerinde arka plan gürültüsünü azaltmak için kırpma ve renk normalizasyonu uygula.",
                            "Ayrılmış doğrulama setinde (stratified split) önceden eğitilmiş EfficientNet-B0 modelini ince ayarla.",
                            "Karmaşıklık matrisiyle en çok karıştırılan yaprak semptom çiftlerini belirle.",
                            "Yeni bir Monstera yaprağında olasılık dağılımını ve öne çıkan bölge haritasını (Grad-CAM) karşılaştır."
                        ),
                        expectedOutput = "Sınıf bazlı Macro F1 tablosu ve hastalık risk olasılıkları.",
                        voteCount = 106,
                        downloadCount = 5864,
                        usabilityRating = 0.875f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Işık & Sulama Stres Skoru",
                        datasetTitle = "PlantVillage Dataset",
                        datasetSlug = secondarySlug,
                        datasetUrl = secondaryUrl,
                        datasetOverview = "Geniş ölçekli, etiketli bitki yaprağı fotoğraf arşivi; renk ve sağlık karşılaştırması için standart kıyas noktasıdır.",
                        keyColumns = listOf("image_path", "species", "condition"),
                        suggestedModel = "LightGBM / Random Forest",
                        evaluationMetric = "MAE / RMSE",
                        projectNarrative = "Yeşil-sarı piksel oranlarından sayısal bir yaprak canlılık skoru çıkarıp haftalık sulama günlüğünle eşleştir.",
                        stepByStepGuide = listOf(
                            "PlantVillage görüntülerinden HSV renk uzayında yeşil, sarı ve kahverengi piksel oranlarını çıkar.",
                            "Sağlıklı yaprak grubu için referans klorofil yoğunluğu aralığını (yüzdelik dilimler) hesapla.",
                            "Kendi bitkinden haftada bir aynı ışıkta çektiğin fotoğraflardan aynı öznitelikleri üret.",
                            "Hafif bir regresyon veya ağaç modeliyle sulama sonrası renk toparlanma eğilimini takip et.",
                            "Sararma oranı referans eşiği geçtiğinde sulama aralığını kademeli olarak uzat."
                        ),
                        expectedOutput = "Haftalık yeşil/sarı renk indeksi eğrisi ve ideal sulama aralığı önerisi.",
                        voteCount = 1168,
                        downloadCount = 141278,
                        usabilityRating = 0.875f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Acil Müdahale & Nekroz Tespiti",
                        datasetTitle = "Plant Diseases Training Dataset",
                        datasetSlug = primarySlug,
                        datasetUrl = primaryUrl,
                        datasetOverview = "Hastalık şiddetini ve nekrotik lezyon alanlarını taramak için çok sınıflı yaprak görüntüsü koleksiyonu.",
                        keyColumns = listOf("image_path", "disease_label", "severity_hint"),
                        suggestedModel = "MobileNetV3 + Grad-CAM",
                        evaluationMetric = "Recall (Duyarlılık)",
                        projectNarrative = "İleri evre hasarı kaçırmamak için yüksek duyarlılıklı (Recall) erken uyarı sınıflandırıcısı tasarla.",
                        stepByStepGuide = listOf(
                            "Ağır leke/nekroz içeren sınıfları 'acil müdahale' etiketi altında birleştir.",
                            "Sınıf dengesizliğini gidermek için ağırlıklı kayıp fonksiyonu (class weights) tanımla.",
                            "Hafif MobileNetV3 modelini düşük gecikmeli mobil kullanım hedefiyle eğit.",
                            "Yanlış negatifleri azaltmak için karar eşiğini Recall öncelikli olarak kalibre et.",
                            "Grad-CAM ısı haritasıyla kararın gerçekten yaprak üzerindeki bozulmuş bölgeden verildiğini doğrula."
                        ),
                        expectedOutput = "Yüksek duyarlılıklı erken uyarı eşiği ve açıklanabilir ısı haritası.",
                        voteCount = 106,
                        downloadCount = 5864,
                        usabilityRating = 0.875f,
                        isLiveVerified = true
                    )
                ),
                kaggleQueries = listOf(
                    KaggleQueryExample(
                        title = "Plant Diseases Training Dataset",
                        datasetSlug = primarySlug,
                        howItIsQueried = "plant diseases leaf yellowing classification",
                        kaggleSearchUrl = primaryUrl
                    ),
                    KaggleQueryExample(
                        title = "PlantVillage Dataset",
                        datasetSlug = secondarySlug,
                        howItIsQueried = "plantvillage healthy diseased leaf dataset",
                        kaggleSearchUrl = secondaryUrl
                    )
                )
            ),
            aiEngineLabel = "Aslen · Canlı Kaggle Doğrulamalı",
            estimatedMinutesSaved = 11,
            durationMs = 1840L
        )
    }

    private fun espressoBeanSeed(timestampMillis: Long): AnalysisResult {
        val primarySlug = "waqi786/worldwide-coffee-habits-dataset"
        val primaryUrl = "https://www.kaggle.com/datasets/$primarySlug"
        val secondarySlug = "datalab351/great-american-coffee-taste-test"
        val secondaryUrl = "https://www.kaggle.com/datasets/$secondarySlug"

        return AnalysisResult(
            id = "seed_espresso",
            timestampMillis = timestampMillis,
            title = "Espresso Çekirdek & Kavurma Profili",
            oneLineSummary = "Parlak yağlı yüzey koyu kavrum ve düşük asiditeye; mat kuru çekirdek ise orta kavrum ve dengeli aromaya işaret eder.",
            profileUsed = UserProfile.QUICK_20S,
            profileAdaptiveSummary = mapOf(
                UserProfile.QUICK_20S.name to "Espresso için orta-koyu mat çekirdek seç, öğütmeyi 18 g → 36 g / 27-30 sn hedefine göre ayarla ve taze kavrum tarihini kontrol et.",
                UserProfile.CHILD.name to "Kahve çekirdekleri tıpkı patlamış mısır gibi ısıyla renk değiştirir! Az kavrulunca daha meyvemsi, çok kavrulunca daha koyu ve bitter kokulu olur.",
                UserProfile.ELDER_60.name to "Üzeri çok parlak ve yağlı çekirdekler genellikle daha sert ve acı bir tat verir. Daha yumuşak içim için mat görünümlü orta kavrulmuş çekirdekleri tercih edin.",
                UserProfile.DEEP_SCIENCE.name to "Kavurma sıcaklığı arttıkça Maillard ve karamelizasyon ürünleri yükselir, organik asitler azalır ve hücresel yağlar yüzeye göçerek belirgin parlaklık oluşturur."
            ),
            inputQuery = "Espresso çekirdeklerinin kavurma derecesi ve tat profili nasıl anlaşılır?",
            imagePath = null,
            vision = VisionSummary(
                hasImage = false,
                labels = listOf("Espresso çekirdeği", "Kavurma profili", "Gıda gözlemi"),
                dominantHex = "#4B2E1E",
                secondaryHex = "#9A6B46",
                brightnessScore = 38,
                greenRatioPercent = 0,
                yellowBrownRatioPercent = 82,
                colorNote = "Koyu kakao ve sıcak karamel tonlarında homojen yüzey dağılımı."
            ),
            questions = listOf(
                QuestionItem(
                    question = "Kavurma koyuluğu ile tüketici tercihleri nasıl ilişkilidir?",
                    shortAnswer30s = "Orta kavrum geniş kitlede en yüksek denge puanını alırken koyu kavrum sütlü espresso bazlı içeceklerde tercih edilir.",
                    mediumAnswer = "Sade espresso sevenler çoğu zaman meyvemsi-tatlı notaları koruyan orta kavruma yönelir. Latte ve cappuccino gibi sütlü tariflerde ise koyu kavrumun kakao ve bitter tonu süt içinde daha belirgin kalır.",
                    deepAnswer = "Tadım verilerinde asidite, gövde ve acılık boyutları doğrusal olmayan bir tercih eğrisi oluşturur; demleme yöntemi ve süt oranı ideal kavurma segmentini kaydırır.",
                    whatIfNot = "Yanlış kavurma seçimi espressoyu aşırı ekşi veya yanık acı hale getirip çekirdeği israf ettirir.",
                    sources = listOf("Kaggle: $primarySlug", "Kaggle: $secondarySlug")
                ),
                QuestionItem(
                    question = "Hangi demleme parametresi ekşilik ve acılık dengesini belirler?",
                    shortAnswer30s = "Akış süresi 25 sn'nin altındaysa ekşi, 35 sn'nin üzerindeyse acı tat öne çıkar; 27-30 sn iyi bir başlangıçtır.",
                    mediumAnswer = "Doz-çıktı oranını 1:2 (örneğin 18 g kahveden 36 g içecek) civarında sabit tutup yalnızca öğütme inceliğini değiştirerek tadı net biçimde düzeltebilirsin.",
                    deepAnswer = "Ekstraksiyon verimi su sıcaklığı (92-94 °C), öğütme dağılımı ve basınç profili tarafından yönetilir; kör tadım skorlarıyla bu parametrelerin etkileşimi modellenebilir.",
                    whatIfNot = "Aynı anda hem sıcaklığı hem dozu hem öğütmeyi değiştirmek kök nedeni bulmayı zorlaştırır.",
                    sources = listOf("Kaggle: $secondarySlug")
                ),
                QuestionItem(
                    question = "Farklı ülkelerin kahve tüketim alışkanlıkları nasıl kümelenir?",
                    shortAnswer30s = "Kuzey Avrupa yüksek filtre tüketimiyle, Akdeniz ülkeleri ise yoğun espresso ve sütlü içecek tercihleriyle ayrışır.",
                    mediumAnswer = "Kişi başı tüketim, fiyat duyarlılığı, evde demleme oranı ve tercih edilen kahve türü ülkeler arasında belirgin segmentler oluşturur.",
                    deepAnswer = "Çok değişkenli kümeleme (K-Means / HDBSCAN) ile ülkeler ve tüketici profilleri aroma, kafein ve fiyat eksenlerinde haritalandırılabilir.",
                    whatIfNot = "Tek tip tüketici varsayımı ürün veya kavurma seçimi yaparken hedef kitle beklentisini kaçırır.",
                    sources = listOf("Kaggle: $primarySlug")
                )
            ),
            solution = SolutionBlock(
                urgency = "Düşük",
                steps = listOf(
                    "Paketteki kavrum tarihine bak; en dengeli espresso performansı genelde 7-30. günler arasındadır.",
                    "18 g kahveden 36 g sıvı espresso alacak şekilde 27-30 saniyelik bir deneme shot'ı çek.",
                    "Tat ekşiyse öğütmeyi bir kademe incelt, acı ve yanık geliyorsa bir kademe kalınlaştır."
                ),
                avoidMistake = "Çekirdekleri buzdolabında saklama; nem ve diğer gıda kokuları aroma yağlarını hızla bozar."
            ),
            mythCheck = MythCheck(
                claim = "Koyu kavrulmuş ve parlak yağlı espresso çekirdeğinde daha fazla kafein vardır",
                verdict = MythVerdict.PARTIAL,
                explanation = "Kavurma uzadıkça çekirdek ağırlık kaybedip hafifler; hacim bazlı kaşık ölçümünde açık kavrum aslında eşit veya biraz daha yüksek kafein yoğunluğuna sahiptir.",
                sources = listOf("Kahve kimyası literatürü", "Kaggle: $secondarySlug")
            ),
            kaggleInsight = KaggleInsight(
                datasetId = primarySlug,
                domain = "Gıda, Besin & Tüketici Tadımı",
                slug = primarySlug,
                url = primaryUrl,
                recordCount = 10000,
                metricName = "Kavurma & Tadım Tercihi",
                unit = "puan",
                observedValue = 4.2,
                percentile = 78,
                histogramBins = listOf(10, 26, 39, 18, 7),
                binLabels = listOf("Açık", "Orta-Açık", "Orta", "Orta-Koyu", "Koyu"),
                highlightBinIndex = 2,
                interpretation = "Worldwide Coffee Habits ve Great American Coffee Taste Test veri setleri canlı Kaggle API ile doğrulandı; kavurma tercihi ve tadım segmentasyonu doğrudan analiz edilebilir.",
                datasetOverview = "Ülkeler bazında kahve tüketim alışkanlıkları, kavurma tercihleri ve tadım skorlarını barındıran doğrulanmış veri setleri.",
                keyColumns = listOf("country", "coffee_type", "roast_level", "bitterness", "acidity", "preference_score"),
                tags = listOf("coffee", "taste-test", "consumer-habits", "clustering"),
                voteCount = 36,
                downloadCount = 3582,
                kernelCount = 11,
                usabilityRating = 1.0f,
                isLiveVerified = true,
                mlCards = listOf(
                    MlProblemCard(
                        question = "Kavurma koyuluğu ile tüketici tercihleri nasıl ilişkilidir?",
                        taskType = "Tercih Sınıflandırması & Özellik Önemi",
                        target = "preferred_roast",
                        features = listOf("acidity", "bitterness", "milk_usage", "daily_cups"),
                        suggestedModel = "CatBoost / Random Forest",
                        evaluationMetric = "ROC-AUC / F1"
                    ),
                    MlProblemCard(
                        question = "Hangi demleme parametresi ekşilik ve acılık dengesini belirler?",
                        taskType = "Tadım Skoru Regresyonu",
                        target = "overall_enjoyment_score",
                        features = listOf("brew_method", "roast_level", "acidity_rating", "bitterness_rating"),
                        suggestedModel = "Ridge / Gradient Boosting",
                        evaluationMetric = "RMSE / R²"
                    ),
                    MlProblemCard(
                        question = "Farklı ülkelerin kahve tüketim alışkanlıkları nasıl kümelenir?",
                        taskType = "Denetimsiz Kümeleme (Clustering)",
                        target = "consumer_segment",
                        features = listOf("consumption_per_capita", "price_tier", "roast_mix", "home_brew_ratio"),
                        suggestedModel = "K-Means + PCA",
                        evaluationMetric = "Silhouette Score"
                    )
                ),
                questionDatasets = listOf(
                    QuestionKaggleLink(
                        angleLabel = "Kavurma & Tercih İlişkisi",
                        datasetTitle = "Great American Coffee Taste Test",
                        datasetSlug = secondarySlug,
                        datasetUrl = secondaryUrl,
                        datasetOverview = "Kör tadım oturumlarında acılık, asidite ve kişisel beğeni skorlarını kaydeden yüksek kullanılabilirlikli (1.0) veri seti.",
                        keyColumns = listOf("coffee_a_bitterness", "coffee_a_acidity", "favorite", "roast_preference"),
                        suggestedModel = "CatBoost / Random Forest",
                        evaluationMetric = "ROC-AUC / F1",
                        projectNarrative = "Kör tadımda katılımcıların favori kahvesini gerçekten kavurma koyuluğu mu yoksa asidite-acılık dengesi mi belirliyor ortaya çıkar.",
                        stepByStepGuide = listOf(
                            "Kör tadım dosyasındaki eksik anket sütunlarını incele ve yalnızca tamamlanmış tadım satırlarını ayır.",
                            "Kategorik içim tercihlerini (sütlü, sade, demleme türü) uygun sayısal/etiket biçimine dönüştür.",
                            "Katılımcının beyan ettiği tercih ile kör tadım favorisini çapraz tabloda karşılaştır.",
                            "CatBoost veya Random Forest kurup özellik önem sırasıyla acılık/asidite etkisini ölç.",
                            "Kendi espresso damak tadına en yakın kavurma profilini belirlemek için olasılık skorlarını oku."
                        ),
                        expectedOutput = "Kavurma tercihi doğruluk raporu ve özellik önem sıralaması.",
                        voteCount = 26,
                        downloadCount = 1061,
                        usabilityRating = 1.0f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Ekşilik-Acılık Dengesi",
                        datasetTitle = "Great American Coffee Taste Test",
                        datasetSlug = secondarySlug,
                        datasetUrl = secondaryUrl,
                        datasetOverview = "Kör tadım puanlarıyla kişisel beğeni arasındaki ilişkiyi sayısal olarak modellemeye uygun anket verisi.",
                        keyColumns = listOf("bitterness", "acidity", "personal_preference", "brew_method"),
                        suggestedModel = "Ridge / Gradient Boosting",
                        evaluationMetric = "RMSE / R²",
                        projectNarrative = "Acılık ve asidite algısından genel memnuniyet skorunu tahmin ederek ideal denge bandını yakala.",
                        stepByStepGuide = listOf(
                            "Tadım puanlarının dağılımını kontrol et ve uç değerleri (1 veya 5'e yığılma) grafikle görselleştir.",
                            "Acılık ile asidite arasındaki farkı yeni bir 'denge indeksi' özniteliği olarak ekle.",
                            "Basit doğrusal regresyon (Ridge) ile başlayıp Gradient Boosting modeliyle RMSE iyileşmesini kıyasla.",
                            "Kısmi bağımlılık (PDP) grafiğiyle memnuniyetin zirve yaptığı acılık-asidite aralığını belirle.",
                            "Öğütme ve akış süresi notlarını bu denge bandına göre tek seferde tek değişken değiştirerek ayarla."
                        ),
                        expectedOutput = "Memnuniyet zirve bandı ve hata (RMSE) karşılaştırma tablosu.",
                        voteCount = 26,
                        downloadCount = 1061,
                        usabilityRating = 1.0f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Küresel Kahve Segmentasyonu",
                        datasetTitle = "Worldwide Coffee Habits Dataset",
                        datasetSlug = primarySlug,
                        datasetUrl = primaryUrl,
                        datasetOverview = "Farklı ülkelerin kahve tüketim alışkanlıklarını, fiyat ve popüler içecek eğilimlerini sunan temiz veri seti.",
                        keyColumns = listOf("country", "coffee_type", "daily_consumption", "avg_price"),
                        suggestedModel = "K-Means + PCA",
                        evaluationMetric = "Silhouette Score",
                        projectNarrative = "Dünya genelindeki kahve tüketim alışkanlıklarını benzer kümelere ayırıp espresso odaklı pazarları karşılaştır.",
                        stepByStepGuide = listOf(
                            "Ülke bazlı tüketim, fiyat ve tür sütunlarını standart ölçeğe (StandardScaler) getir.",
                            "PCA ile en çok varyans açıklayan ilk 2-3 bileşeni görselleştir.",
                            "Farklı küme sayıları (k = 2..6) için Silhouette skorunu hesaplayıp en temiz ayrımı seç.",
                            "Her kümenin ortalama kavurma ve demleme profilini kısa bir özet tablosuna dök.",
                            "Benzer alışkanlık grubundaki ülkelerden yeni tarif ve çekirdek ilhamı çıkar."
                        ),
                        expectedOutput = "2B tüketici segment haritası ve küme bazlı kahve profilleri.",
                        voteCount = 36,
                        downloadCount = 3582,
                        usabilityRating = 1.0f,
                        isLiveVerified = true
                    )
                ),
                kaggleQueries = listOf(
                    KaggleQueryExample(
                        title = "Worldwide Coffee Habits Dataset",
                        datasetSlug = primarySlug,
                        howItIsQueried = "worldwide coffee habits consumption dataset",
                        kaggleSearchUrl = primaryUrl
                    ),
                    KaggleQueryExample(
                        title = "Great American Coffee Taste Test",
                        datasetSlug = secondarySlug,
                        howItIsQueried = "coffee taste test acidity bitterness",
                        kaggleSearchUrl = secondaryUrl
                    )
                )
            ),
            aiEngineLabel = "Aslen · Canlı Kaggle Doğrulamalı",
            estimatedMinutesSaved = 9,
            durationMs = 1620L
        )
    }

    private fun oliveOilQualitySeed(timestampMillis: Long): AnalysisResult {
        val primarySlug = "chinmayshanbhag/historical-price-data-of-8-edible-oils-commodity"
        val primaryUrl = "https://www.kaggle.com/datasets/$primarySlug"
        val secondarySlug = "parasrupani/distribution-of-various-edible-oils-in-the-world"
        val secondaryUrl = "https://www.kaggle.com/datasets/$secondarySlug"

        return AnalysisResult(
            id = "seed_oliveoil",
            timestampMillis = timestampMillis,
            title = "Soğuk Sıkım Zeytinyağı Kalitesi",
            oneLineSummary = "Yüksek kaliteli natürel sızma zeytinyağı renginden değil; düşük serbest asitlik (%0,8 altı), meyvemsi koku ve taze hasat tarihinden anlaşılır.",
            profileUsed = UserProfile.QUICK_20S,
            profileAdaptiveSummary = mapOf(
                UserProfile.QUICK_20S.name to "Koyu cam şişe, hasat tarihi, 'Natürel Sızma' ibaresi ve %0,8 altı asitlik oranına bak; rengine göre kalite kararı verme.",
                UserProfile.CHILD.name to "Zeytinyağının süper gücü renginde değil kokusundadır! Taze biçilmiş çimen gibi kokuyorsa ve boğazda hafif gıdıklama yapıyorsa zeytinler taze sıkılmıştır.",
                UserProfile.ELDER_60.name to "İyi zeytinyağı koyu renkli şişede saklanmalıdır. Etiketteki hasat yılına ve 'Soğuk Sıkım / Natürel Sızma' yazısına bakın; ışıktan uzak dolapta muhafaza edin.",
                UserProfile.DEEP_SCIENCE.name to "Serbest yağ asitliği (% oleic acid), peroksit değeri ve polifenol içeriği (oleocanthal) oksidatif kararlılık ile duyusal kaliteyi belirler; renk yalnızca klorofil/karotenoid oranını yansıtır."
            ),
            inputQuery = "Soğuk sıkım zeytinyağı kalitesi nasıl anlaşılır, fiyatı neden oynak?",
            imagePath = null,
            vision = VisionSummary(
                hasImage = false,
                labels = listOf("Zeytinyağı", "Soğuk sıkım", "Gıda & Kimya"),
                dominantHex = "#8C8A2A",
                secondaryHex = "#4B5D20",
                brightnessScore = 58,
                greenRatioPercent = 34,
                yellowBrownRatioPercent = 56,
                colorNote = "Zeytinyağında altın-yeşil ton tek başına kalite kanıtı değildir; etiket ve koku belirleyicidir."
            ),
            questions = listOf(
                QuestionItem(
                    question = "Zeytinyağı fiyatı diğer bitkisel yağlara göre neden daha oynaktır?",
                    shortAnswer30s = "Zeytinyağı tek bir ağaç türüne ve Akdeniz iklim koşullarına bağlı olduğu için kuraklık veya rekolte düşüşü fiyatı hızla sıçratır.",
                    mediumAnswer = "Ayçiçek veya soya gibi yıllık tarla bitkilerine göre zeytin ağaçlarının verimi periyodisite (var-yılı / yok-yılı) gösterir ve iklim şoklarına daha duyarlıdır.",
                    deepAnswer = "Çoklu yenilebilir yağ zaman serilerinde zeytinyağı fiyat varyansı, ikame yağlarla korelasyonu ve mevsimsel sıçramalar iklim kaynaklı arz şoklarını açıkça yansıtır.",
                    whatIfNot = "Aşırı düşük fiyatlı ürünlerde rafine yağ karıştırma veya tağşiş riski belirgin şekilde artar.",
                    sources = listOf("Kaggle: $primarySlug")
                ),
                QuestionItem(
                    question = "Küresel bitkisel yağ üretim ve dağılımında zeytinyağının payı nedir?",
                    shortAnswer30s = "Zeytinyağı küresel bitkisel yağ hacminin küçük bir bölümünü oluşturur; yüksek kalite segmentinde özel bir niş pazardır.",
                    mediumAnswer = "Palm, soya ve kanola dünya tüketiminin büyük kısmını karşılarken zeytinyağı ağırlıklı olarak Akdeniz havzasında üretilip yüksek katma değerle ihraç edilir.",
                    deepAnswer = "Ülke bazlı dağılım ve üretim payı analizleri, arz yoğunlaşmasının uluslararası fiyat ve stok riskini nasıl büyüttüğünü gösterir.",
                    whatIfNot = "Pazar büyüklüğü ve ikame oranını bilmeden fiyat kıyaslaması yapmak yanıltıcı sonuç verir.",
                    sources = listOf("Kaggle: $secondarySlug")
                ),
                QuestionItem(
                    question = "Sıcaklık, ışık ve ambalaj zeytinyağı kalitesini ne kadar hızlı bozar?",
                    shortAnswer30s = "Şeffaf şişede ocak yanında bekleyen yağ birkaç haftada okside olup meyvemsi aromasını kaybeder.",
                    mediumAnswer = "Koyu cam veya teneke ambalajda, 16-20 °C serin dolapta ve kapağı sıkı kapalı saklanan yağ polifenol değerini çok daha uzun süre korur.",
                    deepAnswer = "Fotooksidasyon klorofili parçalayarak serbest radikaller üretir; peroksit sayısı arttıkça besin değeri ve raf ömrü üstel olarak geriler.",
                    whatIfNot = "Işığa maruz kalan yüksek fiyatlı natürel sızma yağ kısa sürede sıradan rafine yağ tadına döner.",
                    sources = listOf("Gıda kimyası kaynakları", "Kaggle: $primarySlug")
                )
            ),
            solution = SolutionBlock(
                urgency = "Düşük",
                steps = listOf(
                    "Şişe etiketinde hasat yılını, soğuk sıkım bilgisini ve 'Natürel Sızma' ibaresini doğrula.",
                    "Şişeyi koyu cam veya gıda uyumlu teneke ambalajdan seçip 16-20 °C karanlık dolaba koy.",
                    "Küçük bir yudumda taze çimen/yeşil domates kokusu ve boğazda hafif yakıcılık (polifenol) ara."
                ),
                avoidMistake = "Zeytinyağının kalitesini yalnızca yeşil rengine veya donma testine bakarak yargılama."
            ),
            mythCheck = MythCheck(
                claim = "Buzdolabında donmayan veya sarı renkli zeytinyağı kesinlikle sahtedir",
                verdict = MythVerdict.MYTH,
                explanation = "Donma noktası zeytinin çeşidine ve yağ asidi profiline göre değişir; renk ise yalnızca hasat zamanına bağlıdır. Gerçek doğrulama akredite laboratuvar asitlik ve UV testleriyle yapılır.",
                sources = listOf("IOC zeytinyağı standartları", "Kaggle: $secondarySlug")
            ),
            kaggleInsight = KaggleInsight(
                datasetId = primarySlug,
                domain = "Gıda, Kimya & Emtia Verisi",
                slug = primarySlug,
                url = primaryUrl,
                recordCount = 3600,
                metricName = "Zeytinyağı Fiyat Volatilitesi",
                unit = "endeks",
                observedValue = 0.84,
                percentile = 86,
                histogramBins = listOf(8, 17, 29, 31, 15),
                binLabels = listOf("Düşük", "Normal", "Orta", "Yüksek", "Zirve"),
                highlightBinIndex = 3,
                interpretation = "8 Edible Oils fiyat zaman serisi ve küresel yenilebilir yağ dağılım veri setleri canlı Kaggle API üzerinden doğrulandı.",
                datasetOverview = "Zeytinyağı dahil 8 farklı bitkisel yağın tarihsel emtia fiyatları ve küresel dağılım verilerini içeren canlı doğrulanmış koleksiyon.",
                keyColumns = listOf("month", "olive_oil_price", "sunflower_oil_price", "palm_oil_price", "soybean_oil_price"),
                tags = listOf("olive-oil", "commodities", "time-series", "economics"),
                voteCount = 36,
                downloadCount = 1844,
                kernelCount = 15,
                usabilityRating = 0.941f,
                isLiveVerified = true,
                mlCards = listOf(
                    MlProblemCard(
                        question = "Zeytinyağı fiyatı diğer bitkisel yağlara göre neden daha oynaktır?",
                        taskType = "Zaman Serisi Volatilite & Tahmin",
                        target = "olive_oil_price_change",
                        features = listOf("lagged_returns", "sunflower_spread", "seasonality_month"),
                        suggestedModel = "SARIMAX / Prophet",
                        evaluationMetric = "MAPE / RMSE"
                    ),
                    MlProblemCard(
                        question = "Küresel bitkisel yağ üretim ve dağılımında zeytinyağının payı nedir?",
                        taskType = "Yapısal Pay & Karşılaştırmalı Analiz",
                        target = "market_share_pct",
                        features = listOf("oil_type", "region", "annual_volume"),
                        suggestedModel = "Segmentasyon & Pareto Analizi",
                        evaluationMetric = "Pay Oranı / HHI İndeksi"
                    ),
                    MlProblemCard(
                        question = "Sıcaklık, ışık ve ambalaj zeytinyağı kalitesini ne kadar hızlı bozar?",
                        taskType = "Kalite Anomali & Raf Ömrü Modelleme",
                        target = "relative_price_ratio",
                        features = listOf("olive_to_seed_ratio", "rolling_volatility", "shock_flag"),
                        suggestedModel = "Isolation Forest / Z-Score",
                        evaluationMetric = "Precision@K"
                    )
                ),
                questionDatasets = listOf(
                    QuestionKaggleLink(
                        angleLabel = "Fiyat Oynaklığı & Zaman Serisi",
                        datasetTitle = "Historical Price Data of 8 Edible Oils",
                        datasetSlug = primarySlug,
                        datasetUrl = primaryUrl,
                        datasetOverview = "Zeytinyağı dahil 8 yenilebilir yağın tarihsel aylık emtia fiyat serisi.",
                        keyColumns = listOf("date", "olive_oil", "sunflower_oil", "palm_oil"),
                        suggestedModel = "SARIMAX / Prophet",
                        evaluationMetric = "MAPE / RMSE",
                        projectNarrative = "Zeytinyağı fiyatının diğer bitkisel yağlardan ne zaman koptuğunu ve mevsimsel dalgalanmasını ölç.",
                        stepByStepGuide = listOf(
                            "Tarih sütununu zaman indeksine çevirip eksik ayları doğrusal enterpolasyonla kontrol et.",
                            "8 yağın tamamı için aylık yüzde değişim ve 6 aylık hareketli standart sapma hesapla.",
                            "Zeytinyağı ile ayçiçek/soya yağları arasındaki fiyat korelasyon matrisini çıkar.",
                            "Eğitim/test ayrımını zamana göre (chronological split) yapıp SARIMAX veya Prophet modeli kur.",
                            "Tahmin hatasını (MAPE) raporlayıp fiyat sıçraması yaşayan olağanüstü dönemleri işaretle."
                        ),
                        expectedOutput = "Oynaklık karşılaştırma grafiği ve 6 aylık fiyat bandı tahmini.",
                        voteCount = 36,
                        downloadCount = 1844,
                        usabilityRating = 0.941f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Küresel Üretim & Dağılım Payı",
                        datasetTitle = "Distribution of Various Edible Oils in the World",
                        datasetSlug = secondarySlug,
                        datasetUrl = secondaryUrl,
                        datasetOverview = "Dünya genelindeki bitkisel yağların oransal dağılımını gösteren sade ve yüksek puanlı (1.0) veri seti.",
                        keyColumns = listOf("oil_type", "distribution_share", "region"),
                        suggestedModel = "Segmentasyon & Pareto Analizi",
                        evaluationMetric = "Pay Oranı / HHI İndeksi",
                        projectNarrative = "Zeytinyağının küresel üretimdeki niş payını hesaplayarak neden yüksek katma değerli kaldığını ortaya koy.",
                        stepByStepGuide = listOf(
                            "Yağ türlerinin toplam dağılımdaki yüzdelik paylarını sırala ve eksik satırları doğrula.",
                            "İlk 3 yağın (palm, soya, kanola vb.) kümülatif payını hesaplayarak Pareto eğrisini oluştur.",
                            "Zeytinyağının hacim payı ile ortalama piyasa fiyatını yan yana kıyasla.",
                            "Arz yoğunlaşmasını ölçmek için basit HHI (Herfindahl-Hirschman) indeksini hesapla.",
                            "Bölgesel kırılımları tek bakışta okunabilir yatay çubuk grafiği olarak özetle."
                        ),
                        expectedOutput = "Küresel pazar payı tablosu ve arz yoğunlaşma özeti.",
                        voteCount = 6,
                        downloadCount = 287,
                        usabilityRating = 1.0f,
                        isLiveVerified = true
                    ),
                    QuestionKaggleLink(
                        angleLabel = "Olağandışı Fiyat & Kalite Riski",
                        datasetTitle = "Historical Price Data of 8 Edible Oils",
                        datasetSlug = primarySlug,
                        datasetUrl = primaryUrl,
                        datasetOverview = "Zeytinyağı ve ikame yağ fiyatları arasındaki oran anomalilerini incelemek için uygun emtia verisi.",
                        keyColumns = listOf("date", "olive_oil", "soybean_oil", "rapeseed_oil"),
                        suggestedModel = "Isolation Forest / Z-Score",
                        evaluationMetric = "Precision@K",
                        projectNarrative = "Natürel sızma zeytinyağı fiyatı ikame yağlara anormal derecede yaklaştığında oluşan kalite/tağşiş risk sinyallerini tanımla.",
                        stepByStepGuide = listOf(
                            "Zeytinyağı / ayçiçek yağı ve zeytinyağı / soya yağı fiyat oranlarını yeni sütun olarak üret.",
                            "Her oran için 12 aylık kayan ortalama ve Z-Score hesapla.",
                            "İstatistiksel eşik dışına çıkan ayları etiketleyip Isolation Forest çıktısıyla kıyasla.",
                            "Aşırı ucuzlaşma veya ani sıçrama gösteren dönemlerin ortak tarihlerini özetle.",
                            "Tüketici kontrol listesine fiyat oranı uyarısı olarak 'etiket + asitlik testi' adımını bağla."
                        ),
                        expectedOutput = "Tarihsel anomali tarihleri ve fiyat-oranı risk eşiği.",
                        voteCount = 36,
                        downloadCount = 1844,
                        usabilityRating = 0.941f,
                        isLiveVerified = true
                    )
                ),
                kaggleQueries = listOf(
                    KaggleQueryExample(
                        title = "Historical Price Data of 8 Edible Oils",
                        datasetSlug = primarySlug,
                        howItIsQueried = "historical price data edible oils olive oil",
                        kaggleSearchUrl = primaryUrl
                    ),
                    KaggleQueryExample(
                        title = "Distribution of Various Edible Oils",
                        datasetSlug = secondarySlug,
                        howItIsQueried = "distribution various edible oils world",
                        kaggleSearchUrl = secondaryUrl
                    )
                )
            ),
            aiEngineLabel = "Aslen · Canlı Kaggle Doğrulamalı",
            estimatedMinutesSaved = 10,
            durationMs = 1510L
        )
    }
}
