# Başlayalım

**Başlayalım**, sınav hazırlık sürecini düzenli ve verimli hale getirmek için geliştirilmiş, tamamen çevrimdışı çalışabilen ve reklamsız bir Android çalışma yardımcısı uygulamasıdır.

Kaynak kodu deposu: [github.com/alierdemsenol/Baslayalim](https://github.com/alierdemsenol/Baslayalim)  
Geliştirici: [Ali Erdem Şenol](https://github.com/alierdemsenol)

## Özellikler

- **Kronometre:** TYT, AYT, YDT, LGS, KPSS derslerine göre veya karışık modda çalışma kaydı, tur (lap) takibi ve tur öncesi/sonrası isteğe bağlı ders etiketleme.
- **Zamanlayıcı (Geri Sayım):** Ders veya branş denemesi odaklı özelleştirilebilir süre takibi.
- **Pomodoro Tekniği:** Çalışma blokları, kısa/uzun molalar ve odak akışı yönetimi.
- **Tam Ekran Odak Kilidi:** Ekranı açık tutan simsiyah odak ekranı, kaydırarak kilit açma güvenliği ve müzik çalarken dikkat dağıtmayan medya kontrolleri.
- **Ajandam (Planlayıcı):** Günlük çalışma süresi, konu tekrarı, soru çözümü (test sayısı ve kaynak/kitap kaydı), deneme netleri ve gün sonu notları.
- **İstatistikler:** İlk kullanım tarihinden itibaren günlük ortalama (boş günler 0 sayılarak), haftalık ve tüm zamanlar ders dağılımı.
- **Ana Ekran Widget'ları:** Sınav sayacı, tüm sınavlar özeti, haftalık istatistikler ve senkronize kronometre widget'ı.
- **Yerel Ağ & Yedekleme:** Sunucusuz, aynı Wi-Fi ağı üzerinden cihazlar arası ilerleme aktarımı ve `.json` dosyası ile yedekleme/geri yükleme.

## Derleme ve Gizlilik

- Tamamen açık kaynaklı bileşenlerle derlenir; kapalı kaynaklı izleme, reklam veya bulut analitik SDK'sı içermez.
- Tüm veriler cihaz içinde yerel olarak saklanır (`Room` + `SharedPreferences`).

## Lisans

Bu proje **GNU Genel Kamu Lisansı v3.0 (GNU GPLv3)** altında lisanslanmıştır.  
Telif Hakkı (C) 2026 Ali Erdem Şenol.

Tam lisans metni için kök dizindeki [LICENSE](LICENSE) veya uygulama içindeki `app/src/main/assets/LICENSE.txt` dosyasına bakabilirsiniz.
