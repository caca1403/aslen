package com.aslen.app.ai

import com.aslen.app.data.KaggleDatasetPreview
import com.aslen.app.data.KaggleLiveDataset
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.data.describeRepresentations
import com.aslen.app.model.KaggleColumnNote
import java.util.Locale

/**
 * Modelin seçtiği veri setine dair yapılandırılmış alanlar. Amaç: kullanıcının sorusuna özel,
 * yalnızca veri setinde gerçekten görünen dosya/klasör/sınıf/sütun adlarına dayanan rehber üretmek.
 */
internal data class KaggleGuideFields(
    val matchVerdict: String = "",
    val datasetGeneral: String = "",
    val datasetFit: String = "",
    val datasetPurpose: String = "",
    val whatToTake: String = "",
    val targetDefinition: String = "",
    val preprocessing: String = "",
    val suitability: String = "",
    val whatElseToDo: String = "",
    val expectedResult: String = "",
    val howToImprove: String = "",
    val approachNotes: String = "",
    val keyColumns: List<String> = emptyList(),
    val columnDescriptions: List<KaggleColumnNote> = emptyList(),
    val practicalTips: String = "",
    val rawSteps: List<String> = emptyList()
)

internal data class KaggleComposedGuide(
    val steps: List<String>,
    val expectedOutput: String,
    val overview: String,
    val isMismatch: Boolean,
    val purpose: String = "",
    val columnNotes: List<KaggleColumnNote> = emptyList(),
    val approach: String = ""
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

    private val GENERIC_PREVIEW_COLUMNS = setOf("Dosya", "Klasör / Sınıf", "Tür")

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
            "DERİN BİLİM MODU: Veri bilimi rehberini teknik ama anlaşılır biçimde zengin tut (özellik mühendisliği, validasyon stratejisi, sınıf dengesizliği/veri sızıntısı uyarısı dahil). Adımlar dahil her bölüm ne yapılacağını, nasıl yapılacağını ve sonunda ne elde edileceğini anlatsın."
        } else {
            "HIZLI ÖZET MODU: Her rehber bölümünü öz ve pratik tut; yine de adımlar en az 2 kısa cümleyle ne yapılacağını ve nasıl yapılacağını anlatsın."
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
            1b. VERİ SETİNİN AMACI (datasetPurpose): 1-2 net Türkçe cümleyle bu veri setinin hangi amaçla toplandığını ve hangi soruyu yanıtlamak için kullanıldığını yaz (desc ve başlığa dayan). Amaç açıklamada yazmıyorsa "Amaç açıklamada yazmıyor; görünen içerik: ..." de. Metadata'da olmayan sayı, skor, kurum veya iddia UYDURMA.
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
               Her adımın detayı 2-4 net cümle olsun: (i) ne yapılacak, (ii) nasıl ve nereye bakılacak (gerçek dosya/klasör/sınıf/sütun adıyla), (iii) sonunda ne elde edilir veya nelere dikkat edilir. Tek cümlelik yüzeysel geçiştirme ve kalıp laf yazma.
            7. goDeeperAdvice: "Bu sorunun üstüne gitmek istersen ..." diye başlasın; bu veri setiyle yapılabilecek 2-3 somut öneri sıralasın. Önerilerin en az biri günlük ve kolay olsun (örnek: veri seti sayfasını açıp ilk 5-10 görsele/satıra göz atmak, tabloyu Excel veya Google Sheets'e alıp basit özet çıkarmak); biri orta (hızlı bir taban çizgi denemesi), biri ileri düzey (ek doğrulama veya hata analizi) olabilir. Veri setinde olmayan veri toplama/ölçüm önermesin, uydurma skor yazmasın.
            8. suggestedModel ve evaluationMetric: Yalnızca veri setinin gerçekten yapabildiği göreve uygun model/metrik olsun. Soru bu veri setiyle yanıtlanamıyorsa yara/uyku vb. için uydurma model yazma; veri setinin gerçekten yapabildiği en yakın görevin modelini/metriğini yaz ve bunu whyThisDataset'te belirt.
            9. keyColumns ve columnDescriptions: keyColumns yalnızca metadata'da (desc, fileDigest, files veya API columns/önizleme başlıkları) açıkça görünen gerçek sütun/klasör adları olsun; görünmüyorsa [] bırak ve uydurma. columnDescriptions listesinde bu gerçek adların HER BİRİ için {"name": "birebir gerçek ad", "description": "..."} ver (en fazla 12): açıklama, o sütunun/sınıfın ne anlama geldiğini, varsa birimini veya hangi değerleri aldığını söyler. Birim/değer aralığı yalnızca metadata veya örnek satırda görünüyorsa yaz; görünmüyorsa "tanım Kaggle metadata'sında yok, örnek değerlerden çıkarım: ..." de ve uydurma. Görüntü veri setlerinde sütunlar sınıf klasörleridir; örnek: "Tulsi/Diseased: Tulsi yapraklarının hastalıklı görüntülerini içeren sınıf klasörü". Listede olmayan ad ekleme.
            10. pythonSnippet: 10-18 satırlık çalıştırılabilir başlangıç kodu; gerçek "ref" ile kagglehub.dataset_download kullanır, indirilen klasörün gerçek yapısını (dosya/klasör listesi veya gerçek sütunlar) yazdırır. Soruyla ilgisiz hazır "ResNet50 eğit" kalıbı koyma; gerçek bir model adımı gerekiyorsa veri setinin gerçek klasör/sınıf adlarını kullanır.
            11. NASIL YAKLAŞILMALI (approachNotes): "Bu veri setine nasıl yaklaşılmalı" sorusunu TÜRKÇE, 2-4 net cümleyle yanıtla; bu veri setinin gerçek yapısına özel olsun: (i) ilk olarak neye bakılmalı (gerçek sınıf/klasör veya sütunlar), (ii) bu veri türüne (görüntü / tablo / metin) uygun model veya yöntem ailesi ve neden, (iii) hangi değerlendirme metriği kullanılmalı, (iv) bu veri setine özgü dikkat edilecek tuzak (sınıf dengesizliği, sızıntı, küçük veri, kopya görüntü vb). Kalıp/genel geçer laf, uydurma doğruluk/skor veya başka bir veri setine ait öneri yazma. "Benzer yaklaşımlar" diye ayrı bölüm açma; doğrulanmamış notebook/çalışma adı, yazarı veya çıktısı anma.
            12. whyThisDataset: Veri setinin bu soruya neden uygun olduğunu ya da olmadığını 2 net Türkçe cümleyle söyle.
            13. expectedOutput: "Beklenen çıktı: ..." ve "Geliştirme: ..." satırlarından oluşsun; kesin/uydurma skor yazma.
            14. practicalTips: Bu soruyu ilerletmek için 2-4 kısa, somut öneri yaz; normal ve günlük hayatta yapılabilecek kolay başlangıçlar da olsun (örnek: veri seti sayfasında ilk 5-10 görsele/satıra bakmak, tabloyu Excel veya Google Sheets'te açıp satır-sütun özeti çıkarmak, tek bir sınıfın/sütunun dağılımına göz atmak). Ağır model veya GPU şart değil; veri setinde olmayan veri toplama/ölçüm önerme, uydurma skor yazma.
            15. Sadece geçerli JSON döndür:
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
                  "datasetPurpose": "Bu veri setinin amacı: hangi amaçla toplanmış, hangi soruyu yanıtlamak için kullanılır (1-2 cümle; açıklamada yoksa bunu söyle)",
                  "datasetFit": "(b) Bu veri seti bu soruyla ne kadar örtüşüyor?",
                  "whatToTake": "(c) Bu soru için bu veri setinden alınacak gerçek sınıf/klasör/sütunlar",
                  "targetDefinition": "(d) Hedef değişken/sınıf tanımı",
                  "preprocessing": "(e1) Soruna gelecek olursak önce ön işleme: bu veri setinin gerçek yapısına özel ilk işlemler",
                  "suitability": "(e2) Sonra uygunluk: bu ön işlemeden sonra veri seti soruyu hangi gerçek sınıf/sütunla ne ölçüde yanıtlar",
                  "whatElseToDo": "(e) Ön işleme ve uygunluktan sonra kalan adımlar (veri seti dışı varsa etiketli)",
                  "expectedResult": "(f) Beklenen çıktı/karşılaştırma (uydurma skor yok)",
                  "howToImprove": "(g) Bu veri setiyle somut geliştirme",
                  "approachNotes": "Bu veri setine nasıl yaklaşılmalı: ... (Türkçe, 2-4 cümle; bu veri setinin gerçek sınıf/sütun yapısına özel ilk bakış, uygun model/yöntem ve nedeni, değerlendirme metriği, dikkat edilecek tuzak)",
                  "practicalTips": "Bu soruyu ilerletmek için 2-4 kısa pratik öneri; en az biri günlük/kolay başlangıç (ör. veri seti sayfasında ilk 5-10 örneğe bakmak, tabloyu Excel/Sheets'te açmak), biri orta, biri ileri düzey olabilir; ağır model/GPU şart değil",
                  "whyThisDataset": "Bu veri setinin bu soruyla neden uygun olduğu/olmadığı (2 cümle)",
                  "whatUsersDo": "Kullanıcıların bu veriyle neler yaptığı (1-2 cümle; doğrulanmış notebook yoksa bunu belirt)",
                  "whatElseCanBeDone": "Bu veriyle başka neler yapılabileceği (1-2 cümle)",
                  "howToApproach": "Projeye nasıl yaklaşılması gerektiği (1-2 cümle)",
                  "bestApproaches": "İyi çalışan model/yaklaşım ailesi ve kısa gerekçesi (1-2 cümle)",
                  "goDeeperAdvice": "Bu sorunun üstüne gitmek istersen ... (bu veri setiyle somut sonraki deney)",
                  "suggestedModel": "Veri setinin gerçek görevine uygun model (ör. CNN / LightGBM / Regresyon)",
                  "evaluationMetric": "Bu göreve uygun metrik (ör. Macro F1 / RMSE / ROC-AUC)",
                  "keyColumns": ["yalnızca metadata'da görünen gerçek sütun/klasör adları; yoksa []"],
                  "columnDescriptions": [{"name": "keyColumns'taki birebir gerçek ad", "description": "Bu sütun/sınıf ne anlama geliyor; birim/değer yalnızca metadata veya örnek satırda görünüyorsa yaz, görünmüyorsa tanım olmadığını söyle"}],
                  "projectNarrative": "Kısa özet (2 cümle, uydurma skor yok)",
                  "stepByStepGuide": ["Veri seti: ... (2-4 cümle: ne, nasıl bakılır, sonuç)", "Bu soru için al: ... (2-4 cümle)", "Hedef: ... (2-4 cümle)", "Ne yapmalı: Önce ön işleme: ... Sonra uygunluk: ... Ardından: ... (2-4 cümle)", "Sonuç ve geliştirme: ... (2-4 cümle: beklenen çıktı, geliştirme, dikkat)"],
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
    fun compose(
        fields: KaggleGuideFields,
        ds: KaggleLiveDataset,
        questionText: String,
        preview: KaggleDatasetPreview? = null
    ): KaggleComposedGuide {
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
        // "Benzer yaklaşımlar" (notebook) bölümü kaldırıldı; yerine modelin Türkçe "nasıl yaklaşılmalı" rehberi gelir.
        val steps = baseSteps
        val overview = listOf(groundedGeneral, fields.datasetFit.trim())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val baseExpected = when {
            fields.expectedResult.isNotBlank() || fields.howToImprove.isNotBlank() -> buildString {
                append("Beklenen çıktı: ")
                append(fields.expectedResult.trim().ifBlank { metadataExpectedResult(ds, questionText) })
                append("\nGeliştirme: ")
                append(fields.howToImprove.trim().ifBlank { metadataHowToImprove(ds) })
            }
            fields.rawSteps.isNotEmpty() && structuredTitlesOk ->
                fields.rawSteps.getOrNull(4)?.substringAfter("Sonuç ve geliştirme:", "")?.trim().orEmpty().ifBlank { metadataExpectedResult(ds, questionText) }
            else -> "Beklenen çıktı: ${metadataExpectedResult(ds, questionText)}\nGeliştirme: ${metadataHowToImprove(ds)}"
        }
        val practical = practicalTipsFor(fields.practicalTips, ds)
        val expected = if (practical.isNotBlank()) "$baseExpected\nPratik öneriler: $practical" else baseExpected
        val rawPurpose = fields.datasetPurpose.replace(Regex("\\s+"), " ").trim()
        val purpose = if (rawPurpose.length >= 12 && !hasUngroundedCounts(rawPurpose, ds)) rawPurpose.take(400) else fallbackPurpose(ds)
        val keyCols = sanitizeKeyColumns(fields.keyColumns, ds, preview)
        val columnNotes = groundedColumnNotes(fields.columnDescriptions, keyCols, ds, preview)
        val rawApproach = fields.approachNotes.replace(Regex("\\s+"), " ").trim()
        val approach = if (rawApproach.length >= 24 && !hasUngroundedCounts(rawApproach, ds)) {
            rawApproach.take(700)
        } else {
            metadataApproach(ds)
        }
        return KaggleComposedGuide(
            steps = steps,
            expectedOutput = expected,
            overview = overview,
            isMismatch = isMismatch,
            purpose = purpose,
            columnNotes = columnNotes,
            approach = approach
        )
    }

    /** Model "nasıl yaklaşılmalı" yazmadıysa veri setinin gerçek türüne göre Türkçe, dürüst yaklaşım özeti. */
    fun metadataApproach(ds: KaggleLiveDataset): String {
        val exts = ds.files.mapNotNull { n ->
            n.substringAfterLast('.', "").lowercase(Locale.ROOT).takeIf { it.isNotBlank() && it.length <= 5 }
        }.distinct()
        val cols = knownColumns(ds).take(6).joinToString(", ")
        val colHint = if (cols.isNotBlank()) " Gerçek alanlar: $cols." else ""
        return when {
            exts.any { it in IMAGE_EXTS } -> "Bu veri setine nasıl yaklaşılmalı: Önce sınıf klasörlerini ve her sınıftaki görüntü sayısını çıkar; bozuk veya kopya görüntüleri ayıkla.$colHint Görüntü sınıflandırma için transfer öğrenmeli bir CNN taban çizgisi kur ve sınıf dengesizliği varsa sınıf başına sonuçları Macro F1 ile raporla. Eğitim/doğrulama ayrımını sınıf dengesine göre yap ve aynı görüntünün kopyalarının iki bölüme düşmemesine dikkat et."
            exts.any { it in TABULAR_EXTS } -> "Bu veri setine nasıl yaklaşılmalı: Önce df.shape, eksik değerler, sütun türleri ve hedef sütunun dağılımını çıkar.$colHint Tablo verisi için Gradient Boosting veya Random Forest taban çizgisi kur; hedefle aynı bilgiyi taşıyan sütunlarda sızıntı olup olmadığını kontrol et ve göreve uygun metrikle (sınıflandırmada Macro F1, regresyonda RMSE) değerlendir."
            exts.any { it in TEXT_EXTS } -> "Bu veri setine nasıl yaklaşılmalı: Önce dosya ve sınıf dağılımını çıkar, metin temizliği ve kopya kayıt kontrolü yap.$colHint Metin sınıflandırma için TF-IDF + doğrusal model ile hızlı bir taban çizgisi kur, ardından dil modeli tabanlı bir yaklaşımla Macro F1 üzerinden karşılaştır."
            else -> "Bu veri setine nasıl yaklaşılmalı: Önce indirilen gerçek dosya/klasör ve sütun listesini çıkar, eksik veya bozuk kayıtları ayıkla.$colHint Veri setinin gerçekten ölçtüğü hedefe uygun basit bir taban çizgisi kur, eğitim/doğrulama ayrımını sızıntısız yap ve sonucu sınıf/sütun dağılımıyla raporla."
        }
    }

    /** Modelin pratik önerilerini doğrular; yoksa veya uydurma sayı içeriyorsa veri türüne göre günlük öneriler döner. */
    fun practicalTipsFor(rawTips: String, ds: KaggleLiveDataset): String {
        val clean = rawTips.replace(Regex("\\s+"), " ").trim().trim('"', '\'', '“', '”')
        if (clean.length >= 24 && !hasUngroundedCounts(clean, ds)) return clean.take(560)
        return metadataPracticalTips(ds)
    }

    /** Veri setinin gerçek türüne göre günlük ve kolay başlangıç önerileri (modele ihtiyaç duymadan). */
    fun metadataPracticalTips(ds: KaggleLiveDataset): String {
        val exts = ds.files.mapNotNull { n ->
            n.substringAfterLast('.', "").lowercase(Locale.ROOT).takeIf { it.isNotBlank() && it.length <= 5 }
        }.distinct()
        return when {
            exts.any { it in IMAGE_EXTS } ->
                "Veri seti sayfasını açıp ilk 5-10 görsele göz at ve sınıflar arasındaki farkı not et; birkaç örneğe bakmak bile hangi sınıfın zor ayırt edildiğini gösterir. Ücretsiz bir not defterinde küçük bir örnekle basit bir taban çizgi denemesi yap, sonuçları karışıklık matrisiyle kontrol et."
            exts.any { it in TABULAR_EXTS } ->
                "Dosyayı Excel veya Google Sheets'te açıp ilk 10 satıra ve sütun dağılımlarına göz at; boş hücreleri işaretle. Küçük bir örnek üzerinde basit bir taban çizgi (ör. ortalama veya en sık sınıf) deneyip sonucu asıl modelle karşılaştır."
            exts.any { it in TEXT_EXTS } ->
                "Örnek dosyaları açıp ilk birkaç metni oku ve sık geçen kelimeleri not et; kopya kayıt var mı diye birkaç dosyayı yan yana karşılaştır. Küçük bir örnekle basit bir kelime sayımı taban çizgisi denemesi yap."
            else ->
                "Veri seti sayfasını açıp dosya/klasör yapısına ve ilk birkaç örneğe göz at; satır ve sütun sayısını not et. Küçük bir örnekle basit bir taban çizgi denemesi yapıp sonucu asıl modelle karşılaştır."
        }
    }

    /** Gerçek sütun/klasör adlarının yanında gösterilecek açıklamalar; metadata'da karşılığı olmayan ad atılır. */
    fun sanitizeKeyColumns(raw: List<String>, ds: KaggleLiveDataset, preview: KaggleDatasetPreview? = null, max: Int = 8): List<String> {
        val grounded = raw.map { it.trim() }.filter { it.isNotEmpty() && isColumnGrounded(it, ds, preview) }
            .distinctBy { foldForMatch(it) }.take(max).toMutableList()
        if (grounded.isEmpty()) {
            knownColumns(ds, preview).filter { it.length >= 2 }.take(max.coerceAtMost(6)).forEach { col ->
                if (grounded.none { foldForMatch(it) == foldForMatch(col) }) grounded.add(col)
            }
        }
        return grounded
    }

    /** Sütun açıklamalarını doğrular: adı metadata'da gerçekten geçmeyen veya sayı uyduran notları atar; eksikleri dürüst notla tamamlar. */
    fun groundedColumnNotes(
        rawNotes: List<KaggleColumnNote>,
        keyColumns: List<String>,
        ds: KaggleLiveDataset,
        preview: KaggleDatasetPreview? = null
    ): List<KaggleColumnNote> {
        val out = LinkedHashMap<String, KaggleColumnNote>()
        for (note in rawNotes) {
            val name = note.name.trim().take(80)
            val desc = note.description.replace(Regex("\\s+"), " ").trim().take(280)
            if (name.isEmpty() || desc.length < 8) continue
            if (!isColumnGrounded(name, ds, preview)) continue
            if (hasUngroundedCounts(desc, ds)) continue
            val key = foldForMatch(name)
            if (key !in out) out[key] = KaggleColumnNote(name, desc)
        }
        for (col in keyColumns) {
            val key = foldForMatch(col)
            if (key !in out) out[key] = KaggleColumnNote(col, fallbackColumnNote(col, preview))
        }
        return out.values.take(12).toList()
    }

    /** Model açıklama vermediğinde gösterilecek dürüst not: yalnızca örnek değer veya "tanım metadata'da yok". */
    fun fallbackColumnNote(column: String, preview: KaggleDatasetPreview? = null): String {
        val idx = preview?.columns?.indexOfFirst { it.equals(column, ignoreCase = true) } ?: -1
        if (idx >= 0) {
            val sample = preview?.rows?.asSequence()?.mapNotNull { row -> row.getOrNull(idx)?.trim()?.takeIf { it.isNotEmpty() } }?.firstOrNull()
            if (!sample.isNullOrBlank()) {
                return "Kaggle metadata'sında tanım yazmıyor. İlk satırdaki örnek değer: \"${sample.take(40)}\"."
            }
        }
        return "Kaggle metadata'sında bu sütun/sınıf için tanım yazmıyor; indirince değer dağılımını (value_counts veya klasör sayımı) incele."
    }

    /** Metadata'da gerçekten görünen sütun/klasör adları: önizleme başlıkları, dosya özetindeki "sütunları" ve klasör yolları. */
    fun knownColumns(ds: KaggleLiveDataset, preview: KaggleDatasetPreview? = null): List<String> {
        val out = LinkedHashSet<String>()
        preview?.columns?.forEach { c ->
            val t = c.trim()
            if (t.isNotEmpty() && t !in GENERIC_PREVIEW_COLUMNS) out.add(t)
        }
        Regex("([^|]+?)\\s+sütunları:\\s*([^|]+)").findAll(ds.fileSummary).forEach { m ->
            m.groupValues[2].split(',').map { it.trim() }.filter { it.length in 1..60 }.forEach { out.add(it) }
        }
        val dirs = LinkedHashSet<String>()
        ds.files.map { it.substringBeforeLast('/', "") }.filter { it.isNotBlank() }.forEach { dirs.add(it) }
        Regex("([^\\s|]+)/\\s+—\\s+\\d+\\s+dosya").findAll(ds.fileSummary).forEach { m -> dirs.add(m.groupValues[1]) }
        dirs.forEach { out.add(it) }
        return out.toList()
    }

    /** Bir sütun/sınıf adının gerçekten veri seti metadata'sında geçip geçmediğini denetler (uydurma adları eler). */
    fun isColumnGrounded(name: String, ds: KaggleLiveDataset, preview: KaggleDatasetPreview? = null): Boolean {
        val n = name.trim()
        if (n.length < 2 || n.length > 80) return false
        val folded = foldForMatch(n)
        if (preview?.columns?.any { foldForMatch(it.trim()) == folded } == true) return true
        if (knownColumns(ds, preview).any { foldForMatch(it.trim()) == folded }) return true
        val corpus = foldForMatch(
            listOf(ds.title, ds.subtitle, ds.description, ds.fileSummary, ds.files.joinToString(" "), ds.tags.joinToString(" ")).joinToString(" ")
        )
        return Regex("(?<![a-z0-9])" + Regex.escape(folded) + "(?![a-z0-9])").containsMatchIn(corpus)
    }

    /** Veri setinin amacı modelden gelmediyse ya da doğrulanamayan sayı içeriyorsa Kaggle açıklamasından dürüst özet. */
    fun fallbackPurpose(ds: KaggleLiveDataset): String {
        val desc = ds.description.replace(Regex("\\s+"), " ").trim()
        if (desc.isNotBlank()) {
            val cut = desc.take(260).trimEnd()
            return "Kaggle açıklamasına göre: \"$cut${if (desc.length > 260) "…" else ""}\""
        }
        val tags = ds.tags.take(5).joinToString(", ")
        return if (tags.isNotBlank()) {
            "Kaggle'da ayrı amaç açıklaması yok; başlık \"${ds.title}\", etiketler: $tags."
        } else {
            "Kaggle API'sinde bu veri setinin amacına dair açıklama yok."
        }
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
