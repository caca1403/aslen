package com.aslen.app.ai

import com.aslen.app.data.KaggleLiveDataset
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.data.describeRepresentations
import java.util.Locale

/**
 * Modelin seçtiği veri setine dair yapılandırılmış alanlar. Amaç: kullanıcının sorusuna özel,
 * yalnızca veri setinde gerçekten görünen dosya/klasör/sınıf/sütun adlarına dayanan rehber üretmek.
 */
internal data class KaggleGuideFields(
    val matchVerdict: String = "",
    val datasetGeneral: String = "",
    val datasetFit: String = "",
    val whatToTake: String = "",
    val targetDefinition: String = "",
    val preprocessing: String = "",
    val suitability: String = "",
    val whatElseToDo: String = "",
    val expectedResult: String = "",
    val howToImprove: String = "",
    val rawSteps: List<String> = emptyList()
)

internal data class KaggleComposedGuide(
    val steps: List<String>,
    val expectedOutput: String,
    val overview: String,
    val isMismatch: Boolean
)

/**
 * Saf (ağ/Android bağımlılığı olmayan) rehber derleyicisi. [GeminiFlashClient] canlı Kaggle
 * sonuçlarını burada üretilen istemle modele sorar ve dönen alanları burada adım adım rehbere çevirir.
 */
internal object KaggleGuideComposer {

    private val REQUIRED_STEP_TITLES = listOf("Veri seti", "Bu soru için al", "Hedef", "Ne yapmalı", "Sonuç ve geliştirme")

    private val STOPWORDS = setOf(
        "veri", "verisi", "veriler", "verinin", "veriye", "seti", "setin", "setinin", "dataset", "data",
        "için", "olan", "olarak", "gibi", "veya", "daha", "çoğu", "diğer", "birçok", "kadar", "sonra", "önce",
        "değil", "ancak", "fakat", "ayrıca", "bunun", "bunlar", "şekilde", "üzerinde", "içinde", "yapılan",
        "kapsamlı", "faydalı", "bilgiler", "içerir", "içermektedir", "bulunur", "bulunmaktadır", "genel", "olarak",
        "şunlardır", "genel", "özellikleri", "satır", "sütun", "sütunlar", "sütunları", "temsil", "temsilleri",
        "metadata", "api", "görünmüyor", "indirince", "doğrula", "dosya", "dosyalar", "klasör", "sayısı"
    )

    private val SCALE_PATTERN = Regex(
        "(?i)(\\d[\\d.,]{0,11})\\s*(rows?|records?|samples?|images?|entries|observations?|patients?|kayıt|satır|görüntü|örnek|gözlem|hasta|kişi)\\b"
    )

    private val COUNT_PATTERN = Regex(
        "(\\d[\\d.,]*)\\s*(?:satir|kayit|sutun|sutunu|kolon|goruntu|fotograf|ornek|sinif|dosya|degisken|etiket|gozlem|kisi|hasta|denek|rows?|records?|samples?|images?|columns?|files?|classes|entries|observations?|patients?)\\b"
    )

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "bmp", "gif", "tif", "tiff", "webp")
    private val TABULAR_EXTS = setOf("csv", "tsv", "xlsx", "xls", "parquet", "json", "jsonl")
    private val TEXT_EXTS = setOf("txt", "md", "pdf", "docx", "html")

    fun buildCatalogEntry(idx: Int, ds: KaggleLiveDataset): String {
        val usability = String.format(Locale.US, "%.1f/10", ds.usabilityRating * 10f)
        val sizeLabel = KaggleReferenceEngine.formatBytes(ds.totalBytes).ifBlank { "?" }
        val title = ds.title.replace("\"", "'")
        val subtitle = ds.subtitle.replace("\"", "'").take(240)
        val desc = ds.description.replace(Regex("\\s+"), " ").trim().take(2400)
            .ifBlank { ds.subtitle.take(240) }
            .replace("\"", "'")
        val digest = ds.fileSummary.ifBlank { ds.files.joinToString(", ") }.take(1200).replace("\"", "'")
        val filesStr = ds.files.take(8).joinToString(", ").ifBlank { "belirtilmedi" }.replace("\"", "'")
        val tagsStr = ds.tags.take(8).joinToString(", ").ifBlank { "-" }.replace("\"", "'")
        val liveKernelsStr = if (ds.liveKernels.isNotEmpty()) {
            ds.liveKernels.take(3).joinToString(" | ") { "${it.title} (${it.ref}, oy=${it.totalVotes})" }
        } else {
            when (ds.kernelScanStatus) {
                com.aslen.app.data.KaggleEndpointStatus.AUTH_REQUIRED -> "kernels/list anonim erişimde HTTP 401/403 (proje adı uydurma)"
                else -> "canlı notebook listesi boş"
            }
        }
        val refKernelUrls = ds.referencedKernelUrls.take(2).joinToString(", ").ifBlank { "yok" }
        val scaleNote = extractScaleNote(ds.description)
        return "${idx + 1}. ref=\"${ds.ref}\" | title=\"$title\" | subtitle=\"$subtitle\" | owner=\"${ds.ownerName}\" | " +
            "desc=\"$desc\" | fileDigest=\"$digest\" | files=[$filesStr] | olcekNotu=\"$scaleNote\" | " +
            "downloads=${ds.downloadCount}, votes=${ds.voteCount}, views=${ds.viewCount}, " +
            "notebooks=${ds.kernelCount}, topics=${ds.topicCount}, version=${ds.currentVersionNumber}, " +
            "usability=$usability, size=$sizeLabel, license=\"${ds.licenseName}\", tags=[$tagsStr], " +
            "liveKernels=[$liveKernelsStr], descKernelLinks=[$refKernelUrls]"
    }

    fun buildSelectionPrompt(
        title: String,
        domain: String,
        query: String,
        visionLabels: List<String>,
        ocrText: String,
        questionsBlock: String,
        deepScience: Boolean,
        catalogText: String
    ): String {
        val depthDirective = if (deepScience) {
            "DERİN BİLİM MODU: Veri bilimi rehberini teknik ama anlaşılır biçimde zengin tut (özellik mühendisliği, validasyon stratejisi, sınıf dengesizliği/veri sızıntısı uyarısı dahil)."
        } else {
            "HIZLI ÖZET MODU: Her rehber bölümünü 1-2 net, doğrudan uygulanabilir cümleyle öz ve pratik tut."
        }
        return """
            Sen Aslen'in veri bilimi uzmanısın. Aşağıda Kaggle canlı API'sinden AZ ÖNCE çekilmiş, GERÇEK ve varlığı doğrulanmış aday veri setleri; açıklamaları, dosya özetleri ve etiketleri var. Bu metinlerde YAZMAYAN hiçbir dosya, klasör, sütun, sınıf, ölçüm, kayıt sayısı veya skoru bilmiyorsun; UYDURMA. Kullanıcının sorusu tek bir veri setine bağlı değildir: adaylar arasından soruyu GERÇEKTEN yanıtlayanı seç; hiçbiri yanıtlamıyorsa uydurma, needMoreSearch ile daha uygununu arat.

            KONU: $title ($domain)
            KULLANICI SORUSU: "${query.ifBlank { "Fotoğraf analizi" }}"
            CİHAZ İÇİ ETİKETLER: ${visionLabels.joinToString().ifBlank { "Yok" }}
            OCR: ${ocrText.take(240).ifBlank { "Yok" }}
            3 SORU:
            $questionsBlock
            $depthDirective

            CANLI KAGGLE ADAYLARI (YALNIZCA bu listedeki gerçek "ref" değerlerini seç; listede olmayan slug, dosya, sınıf, sütun veya notebook adı UYDURMA!):
            $catalogText

            DÜŞÜNME VE CEVAPLAMA KURALLARI (hepsi zorunlu):
            1. ÖNCE VERİ SETİNİ TANI (genel özellikler): Her adayın title, subtitle, desc, fileDigest, files, olcekNotu ve tags alanlarını oku. (a) datasetGeneral alanına TAM OLARAK "Veri setinin genel özellikleri şunlardır:" diye başla ve sırasıyla şunları yaz: (i) veri seti genel olarak nedir, (ii) satır/kayıt/örnek sayısı (YALNIZCA metadata'da yazıyorsa; yazmıyorsa "satır sayısı API metadata'sında yok, indirince df.shape ile doğrula" yaz), (iii) her satırda/sınıfta hangi gerçek sütunlar veya klasör/sınıf adları var (YALNIZCA metadata'da görünen adlar), (iv) temsil türü (görüntü / tablo / metin; fileDigest'teki "temsil" alanına bak). Metadata'da olmayan sayı, sütun, sınıf veya dosya adı UYDURMA.
            2. SORUYLA DÜRÜST EŞLEŞME VE ÇOKLU VERİ SETİ: Kullanıcının sorduğu sonucu (hastalık, iyileşme, uyku, fiyat, davranış vb.) bu veri seti gerçekten ölçüyor mu?
               - Ölçüyorsa matchVerdict = "DOGRUDAN_YANITLAR".
               - Yalnızca dolaylı bir benzerlik/komşu konu varsa matchVerdict = "KISMI_YAKIN" yaz ve neyi kanıtlayamayacağını açıkça belirt.
               - Aynı kelime geçse bile (örnek: "aloe vera" bir yaprak hastalığı veri setinde geçiyor diye) sorunun asıl sonucunu (örnek: yara izi türü / iyileşme) ölçmüyorsa matchVerdict = "SORUYU_YANITLAMAZ" yaz. Bu durumda "Bu veri seti bu soruyu yanıtlamaz" diye açıkça söyle; kılıf uydurma, konuyu zorla bağlama.
               - ÇOKLU VERİ SETİ: Her soru için aday listesinin TAMAMINA bak ve o soruyu doğrudan yanıtlayan EN İYİ veri setini seç; ilk adaya veya aynı veri setine bağlı kalma. Farklı sorular farklı veri setlerine bağlanabilir. Bir aday soruyu yanıtlamıyorsa onu seçmek yerine yanıtlayan başka adayı seç.
            2b. DAHA UYGUN VERİ SETİ ARA (needMoreSearch): Adayların hiçbiri kullanıcının sorusunu doğrudan yanıtlamıyorsa (yani seçimlerin hepsi KISMI_YAKIN veya SORUYU_YANITLAMAZ ise) needMoreSearch alanına sorunun asıl sonucunu ölçebilecek veri setlerini bulduracak 2-4 net İngilizce Kaggle arama sorgusu yaz (örnek: "aloe vera wound healing clinical trial", "scar treatment randomized trial"). Bu sorgularla canlı Kaggle araması yeniden yapılıp sana yeni adaylar getirilecek. Adaylar arasında soruyu doğrudan yanıtlayan varsa needMoreSearch = [] bırak.
            3. UYDURMA YASAK: Veri setinde olmayan yeni veri toplama (örnek: "farklı olgunluk evrelerinde yaprak fotoğrafı topla", "laboratuvarda ölçüm yap", "alt küme oluştur") önerme. Yalnızca veri setinde gerçekten olan dosya/klasör/sınıf/sütunlarla çalış. Soruyu yanıtlamak için veri seti dışı kaynak şart ise bunu açıkça "Veri seti dışı: ... gerekir" diye etiketle ve kısa tut. Metadata'da görünmeyen bir sütun/sınıf adı gerekiyorsa "metadata'da görünmüyor; notebook'ta df.columns / klasör listesiyle doğrula" de.
            4. KALIP ADIM YASAK: "Veri setini indir, görüntüleri boyutlandır, eğitim/test ayır, ResNet50 uygula" gibi her veri setine kopyalanabilen genel adımlar yazma. Her adım bu veri setindeki gerçek içerikle ve bu soruyla bağlantılı olsun. Görsel veri setinde gerçek klasör/sınıf adlarını, tablo veri setinde gerçek sütun adlarını kullan.
            5. HER SEÇİM İÇİN İSTENEN AKIŞ (3 soru için 3 ayrı seçim; her seçim kendi sorusuna özel olsun):
               (a) datasetGeneral: "Veri setinin genel özellikleri şunlardır: ..." diye başlasın; veri setinin ne olduğu, satır/kayıt sayısı (yalnızca metadata'da varsa), sütunlar/klasör-sınıf adları, temsil türü.
               (b) datasetFit: Bu veri seti bu soruyla ne kadar örtüşüyor? Doğrudan yanıtlıyorsa nasıl, yanıtlamıyorsa neden; net söyle.
               (c) whatToTake: Bu soru için bu veri setinden tam olarak ne alınacak (hangi sınıf/klasör/sütunlar)? Uyumsuzsa "doğrudan alınacak kısım yok" de ve en yakın kullanılabilir kısmı söyle.
               (d) targetDefinition: Hedef değişken/sınıf ne olacak? Bu veri setinde soru için hedef yoksa "Bu veri setinde bu soru için hedef yok" de ve veri setiyle yapılabilecek en yakın hedefi belirt.
               (e1) preprocessing: "Soruna gelecek olursak önce ön işleme" adımı. Bu veri setinin gerçek yapısına (temsil, dosya/klasör adları, sütunlar) özel ilk işlemler: görüntüde sınıf klasörlerini etiket kabul etme, bozuk/çift görüntü ve sınıf dengesi kontrolü; tabloda eksik değer, tür, sızıntı kontrolü. Veri setinde olmayan işlem uydurma.
               (e2) suitability: "Sonra uygunluk" adımı. Bu ön işlemeden sonra bu veri seti soruyu hangi GERÇEK sınıf/sütunla ne ölçüde yanıtlar; yanıtlamıyorsa açıkça söyle.
               (e) whatElseToDo: Ön işleme ve uygunluktan sonra kalan modelleme/doğrulama adımları; veri seti dışı ek gereksinim varsa "Veri seti dışı" etiketiyle.
               (f) expectedResult: Sonuç ne olabilir? Hangi çıktı/karşılaştırma elde edilir? Uydurma doğruluk/F1/RMSE skoru yazma; soru yanıtlanamıyorsa bunu net söyle.
               (g) howToImprove: Bu veri setiyle nasıl geliştirilir? Yalnızca mevcut veri setiyle yapılabilecek somut sonraki deney (örnek: sınıf dengesi, hata analizi, farklı bölme, karışıklık matrisi incelemesi).
            6. stepByStepGuide: 5 adım; TAM OLARAK şu başlıklarla ve her adım "Başlık: detay" biçiminde:
               ["Veri seti: (a)", "Bu soru için al: (c)", "Hedef: (d)", "Ne yapmalı: Önce ön işleme: (e1) Sonra uygunluk: (e2) Ardından: (e)", "Sonuç ve geliştirme: (f) (g)"]
            7. goDeeperAdvice: "Bu sorunun üstüne gitmek istersen ..." diye başlasın; bu veri setiyle yapılabilecek somut bir sonraki deneyi anlatsın. Veri setinde olmayan veri toplama/ölçüm önermesin.
            8. suggestedModel ve evaluationMetric: Yalnızca veri setinin gerçekten yapabildiği göreve uygun model/metrik olsun. Soru bu veri setiyle yanıtlanamıyorsa yara/uyku vb. için uydurma model yazma; veri setinin gerçekten yapabildiği en yakın görevin modelini/metriğini yaz ve bunu whyThisDataset'te belirt.
            9. keyColumns: Yalnızca metadata'da (desc, fileDigest, files veya API columns) açıkça görünen gerçek sütun adları; görünmüyorsa [] bırak ve uydurma.
            10. pythonSnippet: 10-18 satırlık çalıştırılabilir başlangıç kodu; gerçek "ref" ile kagglehub.dataset_download kullanır, indirilen klasörün gerçek yapısını (dosya/klasör listesi veya gerçek sütunlar) yazdırır. Soruyla ilgisiz hazır "ResNet50 eğit" kalıbı koyma; gerçek bir model adımı gerekiyorsa veri setinin gerçek klasör/sınıf adlarını kullanır.
            11. BENZER YAKLAŞIMLAR VE NOTEBOOK'LAR: liveKernels veya descKernelLinks alanında GERÇEK bir proje/notebook varsa son bölümde "Benzer yaklaşımlar:" diye başlayıp yalnızca orada yazan proje adını/ref'ini ve doğrulanmış bilgiyi (oy, bağlantı) aktar; çıktı, skor veya bulgu UYDURMA. Bu alanlar boşsa veya HTTP 401/403 yazıyorsa "benzer çalışmalar doğrulanamadı" de; sahte notebook adı, yazarı, skoru veya çıktısı üretme. Veri seti açıklamasında/notlarında benzer soruya dair gerçek bir bulgu yazıyorsa onu "açıklamada şöyle geçiyor" diye aktar; yazmıyorsa çıktı iddia etme.
            12. whyThisDataset: Veri setinin bu soruya neden uygun olduğunu ya da olmadığını 2 net Türkçe cümleyle söyle.
            13. expectedOutput: "Beklenen çıktı: ..." ve "Geliştirme: ..." satırlarından oluşsun; kesin/uydurma skor yazma.
            14. Sadece geçerli JSON döndür:
            {
              "primaryRef": "listeden en iyi tek ref",
              "projectTitle": "Konuya özel veri bilimi proje başlığı (Türkçe)",
              "metricName": "Bu konuda incelenecek ana ölçüm/hedef (Türkçe; soru veri setiyle yanıtlanamıyorsa bunu belirt)",
              "interpretation": "Seçilen veri setinin bu fotoğraf/soruyla neden eşleştiğini veya eşleşmediğini anlatan 2 net Türkçe cümle",
              "needMoreSearch": ["adaylar soruyu doğrudan yanıtlamıyorsa 2-4 İngilizce Kaggle arama sorgusu; yanıtlıyorsa boş liste"],
              "whatUsersDoSummary": "(a) Kaggle kullanıcılarının bu tür veri setiyle genelde yaptığı çalışmalar (uydurma proje adı/skor yok)",
              "whatElseSummary": "(b) Bu veriyle geliştirilebilecek ek/yaratıcı fikirler",
              "approachSummary": "(c) Bu veri bilimi projesine nasıl yaklaşılmalı (veri kalitesi, split, leakage dikkati)",
              "bestModelsSummary": "(e) Bu tarz verilerde hangi yaklaşım/modeller iyi çalışır ve neden",
              "roadmap": [
                {"phase": "01 · KEŞİF", "title": "Veriyi Tanıma", "action": "...", "toolOrMethod": "pandas / EDA"}
              ],
              "selections": [
                {
                  "angleIndex": 0,
                  "ref": "listeden gerçek ref",
                  "angleLabel": "01 · MEKANİZMA",
                  "matchVerdict": "DOGRUDAN_YANITLAR | KISMI_YAKIN | SORUYU_YANITLAMAZ",
                  "taskType": "Bu soruya özel ML görev tipi (örn. Sınıflandırma / Regresyon / Kümeleme)",
                  "targetVariable": "Tahmin edilecek hedef değişken; soru bu veri setiyle yanıtlanamıyorsa 'Bu veri setinde bu soru için hedef yok; en yakın: ...'",
                  "datasetGeneral": "Veri setinin genel özellikleri şunlardır: ... (satır sayısı yalnızca metadata'da varsa; sütunlar/klasör-sınıf adları; temsil türü)",
                  "datasetFit": "(b) Bu veri seti bu soruyla ne kadar örtüşüyor?",
                  "whatToTake": "(c) Bu soru için bu veri setinden alınacak gerçek sınıf/klasör/sütunlar",
                  "targetDefinition": "(d) Hedef değişken/sınıf tanımı",
                  "preprocessing": "(e1) Soruna gelecek olursak önce ön işleme: bu veri setinin gerçek yapısına özel ilk işlemler",
                  "suitability": "(e2) Sonra uygunluk: bu ön işlemeden sonra veri seti soruyu hangi gerçek sınıf/sütunla ne ölçüde yanıtlar",
                  "whatElseToDo": "(e) Ön işleme ve uygunluktan sonra kalan adımlar (veri seti dışı varsa etiketli)",
                  "expectedResult": "(f) Beklenen çıktı/karşılaştırma (uydurma skor yok)",
                  "howToImprove": "(g) Bu veri setiyle somut geliştirme",
                  "whyThisDataset": "Bu veri setinin bu soruyla neden uygun olduğu/olmadığı (2 cümle)",
                  "whatUsersDo": "Kullanıcıların bu veriyle neler yaptığı (1-2 cümle; doğrulanmış notebook yoksa bunu belirt)",
                  "whatElseCanBeDone": "Bu veriyle başka neler yapılabileceği (1-2 cümle)",
                  "howToApproach": "Projeye nasıl yaklaşılması gerektiği (1-2 cümle)",
                  "bestApproaches": "İyi çalışan model/yaklaşım ailesi ve kısa gerekçesi (1-2 cümle)",
                  "goDeeperAdvice": "Bu sorunun üstüne gitmek istersen ... (bu veri setiyle somut sonraki deney)",
                  "suggestedModel": "Veri setinin gerçek görevine uygun model (ör. CNN / LightGBM / Regresyon)",
                  "evaluationMetric": "Bu göreve uygun metrik (ör. Macro F1 / RMSE / ROC-AUC)",
                  "keyColumns": ["yalnızca metadata'da görünen gerçek sütun adları; yoksa []"],
                  "projectNarrative": "Kısa özet (2 cümle, uydurma skor yok)",
                  "stepByStepGuide": ["Veri seti: ...", "Bu soru için al: ...", "Hedef: ...", "Ne yapmalı: Önce ön işleme: ... Sonra uygunluk: ... Ardından: ...", "Sonuç ve geliştirme: ..."],
                  "pythonSnippet": "10-18 satırlık kagglehub.dataset_download('<ref>') Python kodu (\\n ile kaçışlı)",
                  "expectedOutput": "Beklenen çıktı: ...\nGeliştirme: ..."
                }
              ]
            }
        """.trimIndent()
    }

    /**
     * Modelin yapılandırılmış alanlarını kullanıcının istediği 5 adımlı akışa çevirir.
     * Model eski/generic adımlar döndürdüyse onları göstermek yerine yalnızca doğrulanmış veri seti
     * metadata'sıyla dürüst bir rehber üretir.
     */
    fun compose(fields: KaggleGuideFields, ds: KaggleLiveDataset, questionText: String): KaggleComposedGuide {
        val normVerdict = normalizeVerdict(fields.matchVerdict + " " + fields.datasetFit)
        val isMismatch = normVerdict.contains("YANITLAMAZ") || normVerdict.contains("KISMI")
        val hasStructured = listOf(
            fields.datasetGeneral, fields.whatToTake, fields.targetDefinition,
            fields.whatElseToDo, fields.expectedResult, fields.howToImprove
        ).any { it.isNotBlank() }

        val structuredTitlesOk = fields.rawSteps.size >= 5 && requiredTitlesMatch(fields.rawSteps)
        // Modelin "genel" diye yazdığı cümle veri setine ait hiçbir gerçek ad/terim içermiyorsa onu göstermek
        // yerine canlı metadata'dan üretilen somut açıklamayı kullan (kopyalanabilir genel geçer laf kalmasın).
        val rawGeneral = fields.datasetGeneral.trim()
        val groundedGeneral = rawGeneral.takeIf {
            hasStructured && isGroundedInDataset(it, ds) && !hasUngroundedCounts(it, ds)
        } ?: if (hasStructured) fallbackGeneral(ds) else ""

        val baseSteps: List<String> = when {
            hasStructured -> buildStructuredSteps(fields, ds, questionText, groundedGeneral)
            structuredTitlesOk -> fields.rawSteps.take(5).map { it.trim() }
            else -> metadataSteps(ds, questionText)
        }
        // Benzer yaklaşımlar: yalnızca canlı doğrulanmış notebook/proje varsa son adıma gerçek adlarıyla eklenir.
        val similar = similarApproachesNote(ds)
        val steps = if (similar.isNotBlank() && baseSteps.size == 5) {
            baseSteps.dropLast(1) + "${baseSteps.last()} $similar"
        } else baseSteps
        val overview = listOf(groundedGeneral, fields.datasetFit.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val expected = when {
            fields.expectedResult.isNotBlank() || fields.howToImprove.isNotBlank() -> buildString {
                append("Beklenen çıktı: ")
                append(fields.expectedResult.trim().ifBlank { metadataExpectedResult(ds, questionText) })
                append("\nGeliştirme: ")
                append(fields.howToImprove.trim().ifBlank { metadataHowToImprove(ds) })
                if (similar.isNotBlank()) append("\n").append(similar)
            }
            fields.rawSteps.isNotEmpty() && structuredTitlesOk ->
                fields.rawSteps.getOrNull(4)?.substringAfter("Sonuç ve geliştirme:", "")?.trim().orEmpty().ifBlank { metadataExpectedResult(ds, questionText) } +
                    if (similar.isNotBlank()) "\n$similar" else ""
            else -> "Beklenen çıktı: ${metadataExpectedResult(ds, questionText)}\nGeliştirme: ${metadataHowToImprove(ds)}" +
                if (similar.isNotBlank()) "\n$similar" else ""
        }
        return KaggleComposedGuide(steps = steps, expectedOutput = expected, overview = overview, isMismatch = isMismatch)
    }

    fun normalizeVerdict(raw: String): String = buildString {
        for (ch in raw.uppercase(Locale.ROOT)) {
            append(
                when (ch) {
                    'İ', 'I', 'ı', 'i' -> 'I'
                    'Ş', 'ş' -> 'S'
                    'Ç', 'ç' -> 'C'
                    'Ğ', 'ğ' -> 'G'
                    'Ü', 'ü' -> 'U'
                    'Ö', 'ö' -> 'O'
                    'Â', 'â' -> 'A'
                    else -> ch
                }
            )
        }
    }

    fun metadataSteps(ds: KaggleLiveDataset, questionText: String): List<String> {
        val q = questionText.trim().take(90)
        val general = fallbackGeneral(ds)
        val visibleFiles = ds.files.take(4).joinToString(", ").ifBlank { "dosya adları API'de listelenmedi" }
        val take = if (q.isNotBlank()) {
            "'$q' sorusunun sonucunu bu veri setindeki hangi gerçek sınıf/sütun ölçüyor, açıklama ve dosya özetine bakarak doğrula. Doğrudan ölçen bir alan yoksa bu veri seti bu soruyu yanıtlamaz; en yakın kullanılabilir kısım: $visibleFiles."
        } else {
            "Veri setindeki gerçek sınıf/sütunlardan soruyla örtüşeni seç; yoksa bu veri seti bu soruyu yanıtlamaz. Görünen dosyalar: $visibleFiles."
        }
        return listOf(
            "Veri seti: $general",
            "Bu soru için al: $take",
            "Hedef: ${metadataTarget(ds)}",
            "Ne yapmalı: Önce ön işleme: ${metadataPreprocessing(ds)} Sonra uygunluk: ${metadataSuitability(ds, questionText)} Ardından: Veri setindeki gerçek sınıf/sütunlardan soruyla örtüşen hedef için referans model kur, eğitim/doğrulama ayır ve sonucu karışıklık matrisi ya da dağılımla raporla. Soru bu veri setinin kapsamı dışındaysa yalnızca veri setinin gerçekten ölçtüğü şeyi raporla; konuyla ilgisiz model adımı ekleme.",
            "Sonuç ve geliştirme: Beklenen çıktı: ${metadataExpectedResult(ds, questionText)} Geliştirme: ${metadataHowToImprove(ds)}"
        )
    }

    fun fallbackGeneral(ds: KaggleLiveDataset): String {
        val fullDesc = ds.description.replace(Regex("\\s+"), " ").trim()
        // Uzun açıklamalarda sınıf/sütun listesi sonda olabildiği için baştan ve sondan birlikte al.
        val desc = if (fullDesc.length > 760) {
            fullDesc.take(420).trimEnd() + " … " + fullDesc.takeLast(320).trimStart()
        } else {
            fullDesc
        }
        val files = ds.files.take(4).joinToString(", ")
        val repr = Regex("temsil:\\s*([^|]+)").find(ds.fileSummary)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .ifBlank { describeRepresentations(ds.files) }
        val listedCount = Regex("listelenen dosya:\\s*(\\d+)").find(ds.fileSummary)?.groupValues?.getOrNull(1)
        return buildString {
            append("Veri setinin genel özellikleri şunlardır: ")
            append(ds.title.ifBlank { ds.ref })
            if (ds.subtitle.isNotBlank()) append(" — ${ds.subtitle}")
            append(". ")
            if (desc.isNotBlank()) append(desc.trimEnd('.', ' ') + ". ")
            if (listedCount != null) append("Listelenen dosya sayısı: $listedCount. ")
            if (repr.isNotBlank()) append("Temsil: $repr. ")
            if (files.isNotBlank()) append("Görünen dosyalar/klasörler: $files. ")
            append("Satır sayısı: ${extractScaleNote(ds.description)} ")
            append("Bu bilgiler yalnızca canlı Kaggle metadata'sından alındı; satır sayısı, sütun veya skor uydurulmadı.")
        }.trim()
    }

    /** Yalnızca doğrulanmış benzer Kaggle çalışmaları varsa (canlı kernels listesi veya açıklamadaki gerçek bağlantılar) döndürür. */
    fun similarApproachesNote(ds: KaggleLiveDataset): String = when {
        ds.liveKernels.isNotEmpty() -> "Benzer yaklaşımlar: " + ds.liveKernels.take(3).joinToString("; ") {
            "'${it.title}' (${it.ref}, ${it.totalVotes} oy)"
        } + ". Bu doğrulanmış Kaggle notebook'larının çıktıları için ilgili ref'e bak; burada skor uydurulmadı."
        ds.referencedKernelUrls.isNotEmpty() -> "Benzer yaklaşımlar: veri seti açıklamasında bağlanan ${ds.referencedKernelUrls.size} gerçek Kaggle projesi var: ${ds.referencedKernelUrls.take(2).joinToString(", ")}"
        else -> ""
    }

    fun fallbackGoDeeper(ds: KaggleLiveDataset): String {
        val firstKernel = ds.liveKernels.firstOrNull()
        return if (firstKernel != null) {
            "Bu sorunun üstüne gitmek istersen: '${ds.title}' için doğrulanmış '${firstKernel.title}' projesindeki sınıf/sütun ve doğrulama tercihlerini inceleyip aynı veri setinde ikinci bir doğrulama turu çalıştır."
        } else {
            "Bu sorunun üstüne gitmek istersen: '${ds.ref}' verisindeki gerçek dosya/klasör veya sütunları çıkar; soruyla doğrudan örtüşen hedef için sınıf dengesine bakıp farklı bir eğitim/doğrulama bölmesiyle hata analizini tekrarla."
        }
    }

    fun isGroundedInDataset(text: String, ds: KaggleLiveDataset): Boolean {
        val textTokens = significantTokens(text)
        if (textTokens.isEmpty()) return false
        val datasetTokens = significantTokens(
            listOf(ds.title, ds.subtitle, ds.tags.joinToString(" "), ds.fileSummary, ds.files.joinToString(" "), ds.description.take(2600)).joinToString(" ")
        ).toSet()
        return textTokens.any { it in datasetTokens }
    }

    /**
     * Modelin yazdığı "10.000 satır", "5 sütun" gibi sayıların metadata'da gerçekten geçip geçmediğini denetler.
     * Metadata'da olmayan bir sayı varsa genel açıklama güvenilmez sayılır ve canlı metadata özetiyle değiştirilir.
     */
    fun hasUngroundedCounts(text: String, ds: KaggleLiveDataset): Boolean {
        val corpus = normalizeNumbers(
            listOf(ds.title, ds.subtitle, ds.description, ds.fileSummary, ds.files.joinToString(" "), ds.tags.joinToString(" ")).joinToString(" ")
        )
        val folded = foldForMatch(text)
        for (m in COUNT_PATTERN.findAll(folded)) {
            val digits = m.groupValues[1].replace(Regex("[.,]"), "")
            if (digits.isNotEmpty() && digits !in corpus) return true
        }
        return false
    }

    /** Açıklamada açıkça geçen ölçek ifadesini (ör. "15000 images") döndürür; yoksa dürüst yokluk notu. */
    fun extractScaleNote(description: String): String {
        val clean = description.replace(Regex("\\s+"), " ")
        val m = SCALE_PATTERN.find(clean) ?: return "API metadata'sında yok; indirince df.shape veya klasör sayımıyla doğrula"
        val number = m.groupValues[1]
        val unit = m.groupValues[2]
        return "\"$number $unit\" (açıklamada geçiyor)"
    }

    /** Veri setinin gerçek dosya yapısına (temsil türü, klasör adları) dayalı ilk ön işleme adımı. */
    fun metadataPreprocessing(ds: KaggleLiveDataset): String {
        val exts = ds.files.mapNotNull { n ->
            n.substringAfterLast('.', "").lowercase(Locale.ROOT).takeIf { it.isNotBlank() && it.length <= 5 }
        }.distinct()
        val dirs = ds.files.filter { it.contains('/') }
            .map { it.substringBeforeLast('/', "") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
        val listed = Regex("listelenen dosya:\\s*(\\d+)").find(ds.fileSummary)?.groupValues?.getOrNull(1)
        val scale = extractScaleNote(ds.description)
        val cols = Regex("sütunları:\\s*([^|]+)").find(ds.fileSummary)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return when {
            exts.any { it in IMAGE_EXTS } -> buildString {
                append("Bu bir görüntü veri seti")
                if (dirs.isNotEmpty()) append("; klasörleri sınıf etiketi kabul et (${dirs.joinToString(", ")})")
                if (listed != null) append("; listelenen $listed dosyayı kapsa")
                append(". Bozuk veya çift görüntüleri ayıkla, boyut/kanal dağılımını ve sınıf dengesini çıkar, eğitim/doğrulama ayrımını sınıf dengesine göre yap.")
            }
            exts.any { it in TABULAR_EXTS } -> buildString {
                append("Bu bir tablo veri seti; CSV/parquet dosyalarını okuyup gerçek satır ve sütun sayısını (df.shape) çıkar")
                if (cols.isNotBlank()) append("; metadata'da görünen sütunlar: $cols")
                append(". Eksik değer, sütun türleri, aykırı değer ve hedef sızıntısını kontrol et; kategorikleri kodla, sayısal alanları ölçekle.")
            }
            exts.any { it in TEXT_EXTS } -> "Bu bir metin/belge veri seti; dosyaları okuyup metin temizliği (boşluk, noktalama, dil) yap, sınıf/etiket dengesini çıkar ve eğitim/doğrulama ayır."
            else -> "Veri setinin dosya yapısı API'de sınırlı görünüyor; indirip gerçek dosya/klasör ve sütun listesini çıkar; ölçek: $scale. Eksik/bozuk kayıtları ve sınıf dengesini kontrol et."
        }
    }

    /** Ön işleme sonrası "bu veri seti bu soruyu yanıtlıyor mu?" sorusunun dürüst, metadata'ya bağlı cevabı. */
    fun metadataSuitability(ds: KaggleLiveDataset, questionText: String): String {
        val q = questionText.trim().take(80).ifBlank { "kullanıcının sorusu" }
        return "'$q' sorusunun sonucunu bu veri setindeki hangi gerçek sınıf/sütun ölçüyor, açıklama ve dosya özetiyle doğrula; doğrudan ölçülüyorsa uygun, ölçülmüyorsa bu veri seti soruyu yanıtlamaz (en yakın çıktı veri setinin gerçek sınıf/sütun dağılımıdır)."
    }

    private fun foldForMatch(text: String): String = buildString {
        for (raw in text) {
            val ch = raw.lowercaseChar()
            append(
                when (ch) {
                    'ı' -> 'i'; 'ş' -> 's'; 'ç' -> 'c'; 'ğ' -> 'g'; 'ü' -> 'u'; 'ö' -> 'o'; 'â' -> 'a'; 'î' -> 'i'
                    else -> ch
                }
            )
        }
    }

    private fun normalizeNumbers(text: String): String = text.replace(Regex("(?<=\\d)[.,](?=\\d)"), "")

    private fun significantTokens(text: String): List<String> {
        val folded = buildString {
            for (raw in text) {
                val ch = raw.lowercaseChar()
                append(
                    when (ch) {
                        'ı' -> 'i'; 'ş' -> 's'; 'ç' -> 'c'; 'ğ' -> 'g'; 'ü' -> 'u'; 'ö' -> 'o'; 'â' -> 'a'; 'î' -> 'i'
                        else -> ch
                    }
                )
            }
        }
        return folded.split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 && it !in STOPWORDS }
            .distinct()
    }

    private fun buildStructuredSteps(fields: KaggleGuideFields, ds: KaggleLiveDataset, questionText: String, general: String): List<String> {
        val take = fields.whatToTake.trim().ifBlank {
            "Bu soru için doğrudan alınacak kısım belirtilmedi; görünen dosya/özetten soruyla örtüşen gerçek alanı doğrula: ${ds.files.take(4).joinToString(", ").ifBlank { "dosya adları listelenmedi" }}"
        }
        val target = fields.targetDefinition.trim().ifBlank { metadataTarget(ds) }
        val pre = fields.preprocessing.trim().ifBlank { metadataPreprocessing(ds) }.trimEnd('.')
        val fit = fields.suitability.trim().trimEnd('.')
        val rest = fields.whatElseToDo.trim()
        val todo = buildString {
            append("Önce ön işleme: $pre. ")
            if (fit.isNotBlank()) append("Sonra uygunluk: $fit. ")
            if (rest.isNotBlank()) {
                append("Ardından: $rest")
            } else {
                append("Ardından: Veri setindeki gerçek sınıf/sütunlardan soruyla örtüşen hedef için referans model kur, eğitim/doğrulama ayır ve sonucu karışıklık matrisi ya da dağılımla raporla. Soru bu veri setinin kapsamı dışındaysa yalnızca veri setinin gerçekten ölçtüğü şeyi raporla.")
            }
        }
        val expected = fields.expectedResult.trim().ifBlank { metadataExpectedResult(ds, questionText) }
        val improve = fields.howToImprove.trim().ifBlank { metadataHowToImprove(ds) }
        val generalText = general.trim().ifBlank { fallbackGeneral(ds) }
        return listOf(
            "Veri seti: $generalText",
            "Bu soru için al: $take",
            "Hedef: $target",
            "Ne yapmalı: $todo",
            "Sonuç ve geliştirme: $expected $improve"
        ).map { it.replace(Regex("\\s+"), " ").trim() }
    }

    private fun requiredTitlesMatch(rawSteps: List<String>): Boolean {
        for (i in REQUIRED_STEP_TITLES.indices) {
            val cleaned = rawSteps.getOrNull(i).orEmpty().trim().trimStart { it.isDigit() || it == '.' || it == ' ' || it == ')' }
            if (!cleaned.startsWith(REQUIRED_STEP_TITLES[i], ignoreCase = true)) return false
        }
        return true
    }

    private fun metadataTarget(ds: KaggleLiveDataset): String {
        val summary = listOf(ds.tags.joinToString(", "), ds.subtitle).filter { it.isNotBlank() }.joinToString("; ")
        return if (summary.isBlank()) {
            "Bu veri setinde bu soru için hazır hedef görünmüyor; açıklama/dosya özetindeki gerçek sınıf veya sütunlardan soruya en yakın olanı seç, yoksa 'bu veri seti bu soru için hedef içermiyor' olarak işaretle."
        } else {
            "Açıklama ve metadata'da görünen sınıf/sütun yapısına bak ($summary); sorunun sonucunu doğrudan ölçen gerçek bir hedef yoksa 'bu veri seti bu soru için hedef içermiyor' olarak işaretle."
        }
    }

    private fun metadataExpectedResult(ds: KaggleLiveDataset, questionText: String): String {
        val q = questionText.trim().take(70)
        return if (q.isNotBlank()) {
            "Bu veri setiyle '$q' sorusu için yalnızca veri setinin gerçekten ölçtüğü çıktı (gerçek sınıf/sütun karşılaştırması, karışıklık matrisi veya temel dağılım) elde edilir; soru veri setinin kapsamı dışındaysa 'bu veri seti soruyu yanıtlamaz' sonucu çıkar, uydurma skor yok."
        } else {
            "Veri setinin gerçek sınıf/sütunlarından çıkan karşılaştırma veya temel dağılım; kapsam dışıysa 'bu veri seti soruyu yanıtlamaz' sonucu, uydurma skor yok."
        }
    }

    private fun metadataHowToImprove(ds: KaggleLiveDataset): String = "Bu veri setiyle sınıf dengesini, yanlış sınıflanan örnekleri ve farklı bir eğitim/doğrulama bölmesini incele; yeni veri toplama veya veri setinde olmayan ölçüm ekleme."
}
