<p align="center">
  <a href="https://caca1403.github.io/aslen/">
    <img src="docs/assets/aslen-hero-banner.svg" width="100%" alt="Aslen — Her şeyin aslını net gör." />
  </a>
</p>

<p align="center">
  <a href="https://caca1403.github.io/aslen/">
    <img src="https://img.shields.io/badge/Canl%C4%B1%20Site%20%26%20%C3%96nizleme-a%C3%A7-7CC4E8?style=flat-square&labelColor=101216" alt="Canlı Site & Etkileşimli Önizleme" />
  </a>
  <a href="https://github.com/caca1403/aslen/releases/latest">
    <img src="https://img.shields.io/badge/Android%20APK-v2.3.8-C8D6CB?style=flat-square&labelColor=101216" alt="Android APK İndir v2.3.8" />
  </a>
  <a href="https://github.com/caca1403/aslen/releases/tag/v2.3.8">
    <img src="https://img.shields.io/badge/Release%20Notlar%C4%B1-v2.3.8-F2C96B?style=flat-square&labelColor=101216" alt="Release Notları v2.3.8" />
  </a>
</p>

<p align="center">
  <a href="https://caca1403.github.io/aslen/"><strong>Canlı Site &amp; Etkileşimli Önizleme</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/caca1403/aslen/releases/latest"><strong>Android APK İndir (v2.3.8)</strong></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/caca1403/aslen/releases/tag/v2.3.8"><strong>Release Notları</strong></a>
</p>

---

## Her şeyin aslını net gör.

Aslen; etiket, bitki, ürün fotoğrafını veya doğrudan yazdığınız bir soruyu aynı kadrajda analiz edip yaşa uygun açıklamaya, şeffaf veri bilimi rehberine ve kanıta dayalı karşılaştırmaya çeviren açık kaynaklı Android uygulamasıdır (**Kotlin + Jetpack Compose + Material 3 + ML Kit + Android WebView köprüsü**).

### Temel yetenekler

- **4 anlatım profili:** Aynı konu tek dokunuşla **Hızlı Özet**, **Çocuk (8–12)**, **Büyük Yazı (60+)** ve **Derin Bilim** modlarına döner; anlatım dili, derinliği ve yazı ölçeği hedef kişiye göre uyarlanır.
- **Canlı Kaggle 3-Rota veri bilimi rehberi:** Her soru için gerçek Kaggle metadata'sına dayanan 5 adımlı rehber verir: Veri seti (genel özellikler: dosya/klasör, sütun, temsil, varsa satır sayısı) → Bu soru için al → Hedef → Ne yapmalı (önce ön işleme, sonra uygunluk, ardından modelleme) → Sonuç ve geliştirme. Tek veri setine bağlı kalmaz; adaylar soruyu yanıtlamıyorsa canlı Kaggle aramasını genişletip soruyu gerçekten yanıtlayan veri setini arar. Soruyla örtüşmeyen veri setini açıkça reddeder; kalıp adımlar, uydurma satır/sütun sayıları ve veri setinde olmayan veri toplama önerileri üretmez. Sahte "benzer çalışmalar" bölümü kaldırıldı; onun yerine model her veri seti için Türkçe **"Bu veri setine nasıl yaklaşılmalı"** rehberi yazar (ilk bakış, uygun model/yöntem, metrik ve tuzağa dikkat); model yazmazsa veri türüne göre dürüst yedek metin gösterilir. **Görsel Veri Seti Profili:** Veri Seti sekmesinde genel bilgiler (sütun sayısı, dosya, boyut, lisans, oy/indirme, temsil), **veri setinin amacı**, **sütunlar ve açıklamaları** ile gerçek örnek satır tablosu gösterilir. Sütun açıklamaları gerçek metadata adlarına bağlanır; metadata'da karşılığı olmayan ad veya uydurma sayı içeren açıklama elenir, açıklaması olmayan sütun için "tanım metadata'da yok, örnek değer..." dürüst notu yazılır. Tablo veri setlerinde CSV'nin ilk 16 KB'ı aralık isteğiyle çekilip ilk 5 gerçek satır gösterilir; görüntü veri setlerinde dosya yolu + klasör/sınıf + tür listelenir. **Uygulama içi güncelleme:** Ayarlar > Uygulama Güncellemesi kartı cihazdan GitHub Releases'teki son sürümü denetler; yeni sürüm varsa bildirim gönderir, APK'yı indirir, sha256 ve imza doğrulamasından sonra sistem kurulum ekranını açar (Android 13+ bildirim izni ve "bilinmeyen kaynaklardan yükleme" izni istenir). Açılışta 6 saatte bir sessiz denetim yapılır. Rehber adımları ne yapılacağını, nasıl yapılacağını ve beklenen çıktıyı anlatan 2-4 cümleyle gelir; **Öneriler** sekmesi "veri setini açıp ilk 5-10 örneğe bakmak, tabloyu Excel/Google Sheets'te özetlemek" gibi günlük ve kolay başlangıç önerilerini de içerir. **İsteğe bağlı Kaggle API Token:** Kaggle `kernels/list` anonim istekte 401 verdiği için Ayarlar'da opsiyonel `KGAT_...` alanı durur; token yalnızca Kaggle API isteklerine eklenir, sahte çalışma/çıktı üretilmez.
- **Gemini API anahtarı girişi:** Ayarlar > Gemini Bağlantısı hem eski `AIza...` hem de 28 Mayıs 2026'dan beri AI Studio'nun ürettiği yeni `AQ.` anahtarlarını kabul eder. Kopyala-yapıştırla anahtarın içine karışan görünmez karakterler (kelime birleştirici U+2060, sıfır genişlikli boşluklar, yön işaretleri, yumuşak tire, BOM), satır sonları, sekme, saran tırnaklar ve `GEMINI_API_KEY=` öneki kaydetmeden önce temizlenir. Anahtar kısaltılmış (`AQ.Ab8...` gibi), çok kısa, boşluklu ya da geçersiz karakterliyse kaydedilmez ve alanın altında nedenini söyleyen Türkçe mesaj gösterilir ("çok kısa", "kısaltılmış görünüyor", "geçersiz bir karakter var").
- **Cihaz içi ML Kit, Türkçe TTS ve çevrimdışı mod:** Nesne tespiti, OCR metin okuma, baskın renk analizi, doğal Türkçe sesli okuma ve kayıtlı arşiv internet bağlantısı olmadan çalışır.
- **Konu fotoğrafı (`Topic3DRenderEngine`):** Her yeni konu için önce konu cümlesinden Türkçe/İngilizce dolgu kelimeleri atılıp anahtar kelimeler çıkarılır; Wikimedia Commons (bulunamazsa Türkçe Wikipedia sayfa görseli) aranır. Adaylar basit kelime torbası (word bagging) puanıyla sıralanır; küçük, logolu, SVG veya aşırı en-boy oranlı görseller elenir. Seçilen serbest lisanslı fotoğraf ortadan kare kırpılıp 512 px JPEG olarak cihaz içinde önbelleklenir; kaynak sayfa ve lisans `<sha256>.credit.txt` yan dosyasına yazılır. İnternet yoksa veya uygun görsel bulunamazsa yerel stüdyo görsel havuzu yedeğine otomatik düşer; görsel üretme modeli çağrılmaz.
- **Kanıta dayalı A/B Karşılaştırma:** İki fotoğrafı veya seçeneği aynı kriterlerde ve seçili hedefe göre yan yana puanlar.

---

## Gerçek uygulamalarla karşılaştırma

| Özellik | Aslen | Google Lens | Yuka (Gıda/Etiket) | PlantNet / PictureThis | ChatGPT / Gemini |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Yaşa göre 4 anlatım modu (Çocuk 8–12 & 60+) | ✓ | — | — | — | — |
| Canlı Kaggle 3-rota veri bilimi süreci | ✓ | — | — | — | — |
| Kanıta dayalı A/B fotoğraf kıyaslama | ✓ | — | — | — | — |
| Cihaz içi çevrimdışı mod & arşiv | ✓ | — | — | — | — |
| Doğal Türkçe sesli anlatım | ✓ | — | — | — | ✓ |
| Tek uygulama & ücretsiz açık kaynak | ✓ | — | — | — | — |

> **Dürüst kapsam notu:** Listedeki uygulamalar kendi tekil uzmanlıklarında (Google Lens görsel aramada, Yuka barkodlu gıda puanlamada, PlantNet/PictureThis bitki türü tanımada, ChatGPT/Gemini genel amaçlı sohbette ve sesli diyalogda) çok güçlüdür. Aslen bu ihtiyaçları yaşa uygun anlatım, canlı veri bilimi rehberi ve cihaz içi gizlilik odağıyla tek açık kaynaklı uygulamada toplar.

---

## 4 katmanlı mimari

| Katman | Başlık | Kapsam |
| :---: | :--- | :--- |
| **01** | **Optik Giriş** | Kamera kadrajı, galeri seçimi, A/B kıyaslama veya fotoğrafsız metin sorusu. |
| **02** | **Cihaz İçi Zekâ** | ML Kit nesne/renk/OCR ön taraması, `Topic3DRenderEngine` önbelleği, çevrimdışı mod ve yerel arşiv. |
| **03** | **4 Anlatım Profili** | Hızlı Özet, Çocuk (8–12), Büyük Yazı (60+) ve doğal Türkçe TTS seslendirme. |
| **04** | **Canlı Kaggle 3-Rota** | Canlı API doğrulaması, şeffaf veri seti gerekçesi ve 5 adımlı veri bilimi süreci. |

---

## Klasör yapısı

- `android/` — Native Android APK kaynağı (Kotlin, Jetpack Compose, Material 3, ML Kit, `Topic3DRenderEngine`, WebView arayüzü ve testler).
- `docs/` — GitHub Pages vitrin sitesi ([caca1403.github.io/aslen](https://caca1403.github.io/aslen/)), canlı etkileşimli `aslen_ui.html` önizlemesi ve marka varlıkları (`docs/assets/`).
- `worker/` — İsteğe bağlı Cloudflare Worker vekili (`GEMINI_API_KEY` anahtarını sunucu tarafında tutmak için).

---

## Yerel derleme ve test

Gereksinimler: **JDK 21**, Android SDK (API 26+ hedef) ve Gradle **8.14.3+**.

```bash
cd android
gradle testDebugUnitTest assembleDebug
```

> Not: Depoda `./gradlew` wrapper betiği bulunmaz; CI hattı (`.github/workflows/build-apk.yml`) doğrudan `gradle testDebugUnitTest assembleDebug` komutunu kullanır. Kendi ortamınızda wrapper oluşturduysanız `./gradlew testDebugUnitTest assembleDebug` komutuyla da aynı adımı çalıştırabilirsiniz.

Çıktı APK yolu: `android/app/build/outputs/apk/debug/app-debug.apk`

### İsteğe bağlı yapay zekâ bağlantısı

1. **Doğrudan APK / Ayarlar:** `android/local.properties` dosyasına `GEMINI_API_KEY=...` ekleyin veya uygulama içi **Ayarlar** ekranından kendi Google AI Studio anahtarınızı girin.
2. **Cloudflare Worker (sıfır kullanıcı ayarı):** `worker/` klasöründe `npx wrangler secret put GEMINI_API_KEY` ve `npx wrangler deploy` çalıştırın; oluşan URL'i `android/local.properties` içine `WORKER_URL=https://...` olarak ekleyin.

---

## Gizlilik ve çevrimdışı kullanım

- Analiz geçmişiniz, görsel önizlemeleriniz, `Topic3DRenderEngine` önbelleğiniz ve dışa aktarılan ZIP araştırma paketleriniz telefonunuzda saklanır.
- İnternet yokken cihaz içi ML Kit ön taraması, OCR, Türkçe sesli okuma, kayıtlı arşiv ve yerel görsel havuzu çalışmaya devam eder.
- Çevrimiçi analiz yalnızca kendi girdiğiniz Gemini API anahtarına veya kendi Cloudflare Worker adresinize gider. Reklam, abonelik veya zorunlu hesap yoktur.
