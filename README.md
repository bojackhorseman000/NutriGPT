# NutriGPT Android + Wear OS — v0.3
Türkçe kişisel beslenme günlüğü; Android telefon, Galaxy Watch / Wear OS ve API anahtarı gerektirmeyen ChatGPT aktarımı.

Prototip: kalori ve makro takibi, Health Connect üzerinden izinli Samsung Health verileri, Wear OS Data Layer ile günlük özet, ChatGPT üzerinden metin/fotoğraf öğün tahmini. Besin değerleri tahmindir; klinik kararlar için kullanılmaz. API anahtarını ve sağlık verilerini GitHub'a yüklemeyin.

## Derleme
JDK 17, Android SDK 36, Gradle 8.13. GitHub Actions derlemesi tamamlandığında telefon ve saat APK dosyalarını aynı çalıştırmadan indirin; ikisi aynı imza ile üretilmelidir. Farklı CI çalıştırmalarındaki debug imzaları değişebilir; güncelleme için sabit bir imza gerekir.

## ChatGPT (API olmadan)
Öğün ekranında analiz isteğini kopyala, ChatGPT'yi aç ve panodaki metni yapıştır. Fotoğraf varsa ChatGPT'de ekle. JSON yanıtını kopyala, NutriGPT'ye dön, yanıt alanına yapıştır ve Besin değerlerini aktar düğmesine bas. Düzenleyip kaydet. İstek kimliği ve tarih eşleşmesi kontrol edilir. Günlük özeti de GPT ekranından isteğe bağlı olarak kopyalayabilirsin.
NutriGPT doğrudan ağ isteği yapmaz; API anahtarı veya backend gerekmez. ChatGPT kendi internet bağlantısını ve hesap kullanım limitlerini kullanır. Sohbet yanıtı otomatik okunmaz. Sağlık özeti sadece kullanıcı seçerse panoya dahil edilir. Eski backend ve Api.kt kaynakları geçmiş prototipten kalmıştır; yeni akışta çağrılmaz.

## Sağlık bağlantısı
Samsung Health > Health Connect veri yazma izinlerini açın; NutriGPT içinde okuma izinlerini verin. Tüm Samsung ölçümleri aktarılmayabilir. Saatin kalori tahmini kesin değildir. Telefon ve saat modüllerini ayrı cihazlara yükleyin.

## Durum
Kaynak prototip. Fiziksel cihaz, ChatGPT ile manuel aktarım ve cihazlar arası eşitleme henüz doğrulanmadı.
