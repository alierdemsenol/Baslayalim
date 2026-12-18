# Başlayalım

**Dil:** [English](README.md) | Türkçe

**Başlayalım**, YKS (MSÜ, TYT, AYT, YDT), LGS ve KPSS sınavlarına hazırlanan öğrenciler için Kotlin ve Jetpack Compose ile geliştirilmiş, çevrimdışı öncelikli, reklamsız ve açık kaynaklı bir Android çalışma sayacı ve sınav planlayıcı uygulamasıdır.

![Başlayalım Tanıtım Görseli](docs/screenshots/hero-banner.jpg)

Kaynak kodu deposu: [github.com/alierdemsenol/Baslayalim](https://github.com/alierdemsenol/Baslayalim)  
Geliştirici: [Ali Erdem Şenol](https://github.com/alierdemsenol)  
Paket kimliği: `com.alierdemsenol.baslayalim`  
Güncel sürüm: `0.0.9`

## Temel Özellikler

- **Kronometre:** Ders bazlı veya **Karma** kipte çalışma kaydı, tur takibi, kayıt öncesi tur düzenleme/silme ve yatay ekranda iki sütunlu tam sayfa kayıt ekranında hızlı artır/azalt düğmeleriyle Tekrar, Soru Sayısı ve Test Sayısı girişi.
- **Geri Sayım Sayacı:** Ders veya branş/genel deneme odaklı özelleştirilebilir süre takibi. Deneme seçildiğinde ders düğmeleri gizlenir; seçili düğmedeki ok ile ders görünümüne hızla dönülür.
- **Pomodoro Tekniği:** Çalışma aralıkları, kısa/uzun molalar ve odak oturumları.
- **Kilitli Odak Kipi:** Simsiyah AMOLED tam ekran odak deneyimi, ışık algılayıcısı/otomatik parlaklık/pil tasarrufu durumuna göre otomatik karartma, kaydırarak kilit açma, medya denetimleri, açık **Sayaç Süresi / Geçen Süre** etiketleri ve kronometrede basılı tutarak tur ekleme.
- **Ajanda ve Kitaplık:** Günlük çalışma kaydı, konu tekrarı, soru ve test sayıları, deneme netleri, gün sonu notları ve isteğe bağlı yerel ağ eşitlemeli kitaplık.
- **İstatistikler ve Raporlar:** Günlük ortalama, haftalık özetler, ders dağılımları ve haftalık/aylık raporlar.
- **Ana Ekran Widget'ları:** Sınav sayaçları, tüm sınavlar özeti, haftalık istatistikler ve ders seçimi gerektiğinde tam sayfa seçici açan etkileşimli kronometre widget'ı.
- **Yerleşik Hesap Makinesi:** Yatay ekranda iki sütunlu tam sayfa hesap makinesi.
- **Yerel Ağ Eşitlemesi ve Yedekleme:** Sunucusuz, aynı Wi-Fi ağı üzerinden alıcı onaylı veri aktarımı, yalnızca çevrim içi olduğunda en üstte gösterilen kayıtlı cihazlar ve `.json` yedekleme/geri yükleme.
- **Elle Güncelleme Denetimi:** Hakkında bölümünden GitHub sürüm notlarını güvenli HTTPS bağlantısıyla denetleme.

![Başlayalım Odak ve Analiz Görünümü](docs/screenshots/focus-modes.jpg)

## 0.0.9 Sürümündeki Yenilikler

- Pomodoro ve kronometre kipinde "Karışık" ifadesi "Karma" olarak güncellendi.
- Geri sayım ekranında genel veya branş denemesi seçildiğinde ders seçiciler gizlenerek seçili düğmeye geri dönüş oku eklendi.
- Kronometre bitiş onay ekranı tam sayfaya taşındı; Tekrar, Soru Sayısı ve Test Sayısı için artır/azalt düğmeleri ile tur düzenleme/silme eklendi.
- Hesap makinesi ve widget ders seçme ekranı yatay kullanıma uygun tam sayfa düzene geçirildi.
- Kilitli odak kipinde tam ekran iyileştirmesi, otomatik parlaklık kapalı/algılayıcı yok durumunda otomatik karartma, basılı tutarak tur ekleme ve pil tasarrufu performans iyileştirmesi yapıldı.
- Ayarlarda "Profili Düzenle" kartı açılıp kapanır hâle getirildi ve rol değiştirme düğmesi bu bölümün içine taşındı; sınav tarihleri hedef sınava ve alana göre filtrelenip özel sayaç ekleme ile birleştirildi.
- Hakkında bölümüne "Güncellemeleri Denetle" düğmesi eklendi; sürüm ve lisans alt bilgisi 7 dokunuşla geliştirici hata raporu açma tetikleyicisi olarak güncellendi.
- Yerel ağ aktarımlarında alıcı cihazın açık onayı zorunlu kılındı; kayıtlı cihazlar yalnızca çevrim içi keşfedildiğinde listenin en üstünde gösteriliyor.

## Gizlilik ve Açık Kaynak Standartları

- Kapalı kaynaklı izleme, reklam veya bulut analitik kitaplığı içermez.
- Tüm kullanıcı verileri cihazda yerel olarak saklanır (`Room` + `SharedPreferences`).
- Yerel ağ aktarımı dış sunucu olmadan doğrudan aynı Wi-Fi ağındaki cihazlar arasında gerçekleşir.
- Ağ isteği yalnızca kullanıcı Ayarlar'dan "Güncellemeleri Denetle" düğmesine bastığında yapılır.

## Derleme

1. Depoyu klonlayın: `git clone https://github.com/alierdemsenol/Baslayalim.git`
2. Projeyi Android Studio ile açın veya `./gradlew :app:assembleDebug` komutunu çalıştırın.
3. Yerel birim testlerini çalıştırmak için: `./gradlew :app:testDebugUnitTest`.

## Lisans

Bu proje **GNU Genel Kamu Lisansı v3.0 (GNU GPLv3)** altında lisanslanmıştır.  
Telif Hakkı (C) 2026 Ali Erdem Şenol.

Tam lisans metni için kök dizindeki [LICENSE](LICENSE) veya uygulama içindeki `app/src/main/assets/LICENSE.txt` dosyasına bakabilirsiniz.
