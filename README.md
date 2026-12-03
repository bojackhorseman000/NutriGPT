# NutriGPT Android + Wear OS — v0.2

Türkçe kişisel beslenme günlüğü; Android telefon, Galaxy Watch / Wear OS ve isteğe bağlı OpenAI entegrasyonu.

Prototip: kalori ve makro takibi, Health Connect üzerinden izinli Samsung Health verileri, Wear OS Data Layer ile günlük özet, metin/fotoğraf öğün tahmini. Besin değerleri tahmindir; klinik kararlar için kullanılmaz. API anahtarını ve sağlık verilerini GitHub'a yüklemeyin.

## Derleme
JDK 17, Android SDK 36, Gradle 8.13. `gradle :app:assembleDebug :wear:assembleDebug`.
GitHub Actions derlemesi tamamlandığında telefon ve saat APK dosyalarını aynı çalıştırmadan indirin; ikisi aynı imza ile üretilmelidir. Farklı CI çalıştırmalarındaki debug imzaları değişebilir; güncelleme için sabit bir imza gerekir.

## GPT sunucusu
Python 3.10+. Sunucu yalnızca yerel geliştirme içindir. `backend` dizininde OPENAI_API_KEY, NUTRI_TOKEN (en az 16 karakter), OPENAI_MODEL ve isteğe bağlı NUTRI_DAILY_REQUESTS ortam değişkenlerini tanımlayın; `python server.py` ile çalıştırın. USB üzerinden `adb reverse tcp:8765 tcp:8765`. Uygulama profilinde sunucu adresi ve erişim kodunu girin. Üretim için güvenli HTTPS sunucusu gerekir. Sağlık özeti yalnızca izinli kullanıcı isteğiyle GPT'ye gönderilir.

## Sağlık bağlantısı
Samsung Health > Health Connect veri yazma izinlerini açın; NutriGPT içinde okuma izinlerini verin. Tüm Samsung ölçümleri aktarılmayabilir. Saatin kalori tahmini kesin değildir. Telefon ve saat modüllerini ayrı cihazlara yükleyin.

## Durum
Kaynak prototip. Fiziksel cihaz, canlı GPT çağrısı ve cihazlar arası eşitleme henüz doğrulanmadı.
