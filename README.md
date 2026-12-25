# Aslen — Her şeyin aslı, tek karede.

Native Android APK (**Kotlin + Jetpack Compose + Material 3 + Google ML Kit + Gemini Flash + Kaggle Veri Bilimi Köprüsü**) ve statik Landing Site (`web/`).

## Klasör Yapısı
- `android/` — Tek başına çalışan Native Android APK (cihaz içi ML Kit nesne tespiti + OCR + renk analizi, 5 doğrulanmış Kaggle veri seti indeksi, 4 profil modu, Türkçe offline TTS, 1080×1350 PNG Poster, A vs. B kıyas, 1 tık Kaggle ZIP export)
- `worker/` — İsteğe bağlı 25 satırlık ücretsiz Cloudflare Worker (`GEMINI_API_KEY` gizlemek için; kullanıcı sıfır ayar yapar)
- `web/` — GitHub Pages'te yayınlanabilir tanıtım + Benchmark karşılaştırma + APK İndir sitesi

## Hızlı Kurulum (AI Motoru)
1. **Doğrudan APK'da (en hızlı):** `android/local.properties` içine `GEMINI_API_KEY=...` yazıp derle veya uygulama içi **Ayarlar** ekranından ücretsiz Google AI Studio anahtarını gir.
2. **Kullanıcıya sıfır ayar (önerilen yayın):** `worker/` klasöründe `npx wrangler secret put GEMINI_API_KEY` ve `npx wrangler deploy` çalıştır; çıkan URL'i `android/local.properties` içine `WORKER_URL=https://...` olarak ekle.
