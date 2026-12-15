# volkanhocam hizliokumak.com (Volkan Drive Cockpit) — Aşama 13 (yeni ana sayfa)

Özel kullanım için Android uygulaması (Kotlin / Jetpack Compose). Veriler yalnızca cihazda tutulur; sunucu yoktur.

## DÜRÜST DURUM
`:app` modülü bu ortamda **hiç derlenmedi ve hiçbir cihazda çalıştırılmadı** (Android SDK/Maven erişimi yok). Yalnızca saf Kotlin `:core` modülü derlendi ve **102 birim testi geçti**; ayrıca rota oturumu mantığı (`NavSessionTest`, 16 kontrol) sahte servisle burada çalıştırılıp geçti. Ekranlar (Compose) ve harita görünümleri hiç derlenmedi/çalıştırılmadı. İlk Android Studio derlemesinde küçük derleme hataları çıkabilir.

| Aşama | Özellik | Kod | Test durumu |
|---|---|---|---|
| 3 | GPS hız göstergesi (4 model: Kadran/Halka/Dijital/HUD; 6 tema) | yazıldı | çekirdek testli; cihazda denenmedi |
| 4 | Yolculuk/km kaydı (ön plan servisi) | yazıldı | çekirdek testli; cihazda denenmedi |
| 5 | İstatistikler | yazıldı | çekirdek testli; cihazda denenmedi |
| 6 | VOLKAN AI sesli komut (butonla, tek cümle) | yazıldı | ayrıştırıcı testli (60); ses tanıma cihazda denenmedi |
| 7 | Müzik (medya tuşu, Spotify/YT Music açma) | yazıldı | cihazda denenmedi; sonuç doğrulanamaz |
| 8 | Navigasyon (Google Maps'e devir) | yazıldı | cihazda denenmedi; ETA okunamaz |
| 9 | OBD2 (ELM327, Bluetooth Klasik) | yazıldı | ayrıştırıcı testli; gerçek araçta denenmedi |
| 10 | Yakıt, bakım, tahmini km, CSV/PDF | yazıldı | hesaplar testli; ekranlar denenmedi |
| 11 | Android Auto özet ekranı | yazıldı | yalnızca DHU/geliştirici modu; denenmedi |
| 13 | Yeni ana sayfa: kadran, müzik şeridi, 5 kutucuk, altta navigasyon haritası (OSM veya Google), tema/model/harita/birim değiştirme | yazıldı | renk kontrastı, kadran geometrisi, rota ayrıştırma/ilerleme, oturum mantığı testli; ekran ve harita cihazda denenmedi |
| 12 | Bağlantı, test planı, CI iş akışı | yazıldı | bağımsız ajan incelemesi yapılamadı (limit); kendi elle incelemem yapıldı |

Ücretli/Pro altyapısı uyuyor (`PlanConfig.PRO_ENFORCED_FROM_EPOCH_MS = null`), her şey açık.

## Derleme
Android Studio (Ladybug+) ile klasörü açın, Gradle sync, çalıştırın. Ya da GitHub'a yükleyip Actions > "Android debug APK" çalıştırın (`.github/workflows/android.yml`).

Belgeler: `docs/MIMARI.md`, `docs/IZINLER.md`, `docs/TEST_PLANI.md`, `docs/ANDROID_AUTO.md`.

## Ana sayfa ve görünüm
Sağ üstteki palet düğmesi: 6 tema (Gün batımı, Gündüz, Buz, Zümrüt, Kehribar, Kızıl), 4 gösterge modeli, harita kaynağı, km/s–mph.
Not: Gündüz temasının vurgu rengi okunabilirlik için tasarım örneğinden biraz koyulaştırıldı (#C2410C; beyaz yazı kontrastı ≥ 4,5:1).
Halka modelinin iç halkası (devir) yalnızca OBD2 devir verirse çizilir; şu an ana sayfa OBD2'ye bağlı değildir, bu yüzden "Devir: OBD2 bağlı değil" yazar.
Tasarımdaki hız limiti işareti uygulamada YOK: veri kaynağımız yok, uydurmuyoruz.

## Navigasyon kutusu (altta)
- Adres yazıp "Rota" deyince harita, kalan mesafe/süre, varış saati ve sıradaki manevra kutuda görünür. Rotadan 60 m sapılırsa (en çok 30 sn'de bir) yeniden hesaplanır.
- **Sesli yönlendirme yoktur.** Sesli yön için "Haritalar'da aç" düğmesi Google Haritalar'a devreder. Google Maps'in kendi ekranı/ETA'sı yakalanamaz ve gömülemez.
- Kutu yalnızca ana sayfa açıkken konumu izler; başka ekrana geçince kutudaki ilerleme durur.
- **OpenStreetMap (varsayılan, anahtarsız):** Nominatim (adres) + OSRM (rota) halka açık DEMO sunucuları; hafif kişisel kullanım içindir, sınır/politika değişebilir. Haritada "© OpenStreetMap katkıcıları" görünür.
- **Google Haritalar (isteğe bağlı):** Maps SDK + Routes API. Google Cloud'da faturalandırma hesabı ve API anahtarı gerekir (ücretsiz aylık kotalar vardır ama kota/fiyat Google'ın güncel tablosuna bakın). Navigation SDK kullanılmaz.

### Harita anahtarı (isteğe bağlı)
Projenin kökündeki `local.properties` dosyasına `MAPS_API_KEY=...` yazın (ya da ortam değişkeni `MAPS_API_KEY`). Cloud Console'da anahtarı paket adı + SHA-1 ile kısıtlayın; "Maps SDK for Android" ve "Routes API" etkin olsun. Anahtar yoksa uygulama yine derlenir, Google seçeneği pasif görünür.

## Gizlilik
Ağ yalnızca siz rota isteyince (adres + başlangıç koordinatı seçili sunucuya) ve harita karoları yüklenirken kullanılır; arka planda sessiz bağlantı yoktur. Gizlilik bildirimi sürüm 6.

## Araç ekranında kullanım (Android tabanlı ekran / AI Box)
Android Auto/CarPlay şablonlu bir sistemdir; kendi tasarımımızı oraya çizemeyiz. Android tabanlı araç ekranlarında ve AI Box'larda ise bu uygulama sıradan bir Android uygulaması gibi APK ile kurulur ve tam ekran çalışır.
Ekran yatay ve geniş (≥ 600 dp) ise ana sayfa 3 sütuna geçer: solda kadran + müzik + kutucuklar, ortada büyük harita/navigasyon, sağda dikey sekme çubuğu. Ana sayfanın sol üstünde sürüm numarası (v0.13.1) görünür; eski APK'yı ayırt etmek içindir.
Bilinmeyenler: AI Box'ların çoğunda kendi GPS'i yoktur. GPS yoksa hız "--" kalır ve rota başlatılamaz; bu uydurulmaz. Cihazın konum kaynağı (kendi GPS'i veya dışarıdan konum aktaran bir uygulama) gerçek cihazda denenmeli. Yatay düzen hiçbir ekranda denenmedi; düşük yükseklikte sol sütun kaydırılır.
