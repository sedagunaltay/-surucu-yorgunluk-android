# 🚗 Sürücü Yorgunluk Tespiti - Android

Telefonun ön kamerasıyla sürücünün yüzünü gerçek zamanlı izleyip **uyuklama, baş düşmesi, sık esneme ve dikkat dağınıklığını** tespit eden, gerektiğinde **sesli ve titreşimli alarm** veren, sürücü tepki vermezse **acil kişilere konumlu SMS gönderen** Android uygulaması.

Kotlin, Jetpack Compose, CameraX ve MediaPipe ile geliştirildi. Görüntü işleme dersinde Python ile yaptığım sürücü yorgunluk tespit sisteminin mobil versiyonudur; aynı algoritmalar (EAR, MAR, PERCLOS, kalibrasyon) Kotlin'e taşındı.

## Özellikler

| Tespit | Yöntem | Seviye |
|---|---|---|
| Mikro uyku (gözler 1,5 sn'den uzun kapalı) | EAR + zamanlayıcı | 🔴 ALARM |
| Baş düşmesi | Baş eğim açısı (pitch) | 🔴 ALARM |
| Yorgunluk (son 1 dk'da gözler sık kapanıyor) | PERCLOS | 🟠 UYARI |
| Sık esneme (5 dk'da 3+) | MAR + süre | 🟠 UYARI |
| Yola bakmama | Baş dönüş açısı (yaw) | 🟠 UYARI |
| Sürücü görünmüyor | Yüz algılanamıyor | 🟠 UYARI |

### 🆘 Acil durum sistemi (mobil versiyona özel)
1. Alarm **10 saniye** boyunca kesintisiz çalarsa (gözler açılmıyor, baş kalkmıyor veya sürücü kameradan kayboldu) ekranı kırmızı bir **"İyi misiniz?"** penceresi kaplar.
2. Sürücü **15 saniye** içinde **İYİYİM** düğmesine basmazsa, kayıtlı **iki acil kişiye** otomatik SMS gider.
3. Mesajda sürücünün adı, saat ve **Google Maps konum bağlantısı** bulunur.
4. Her kullanıcı kendi adını ve acil kişilerini **Acil kişiler** ekranından kaydeder; bilgiler telefonda kalıcı olarak saklanır. **Deneme mesajı** ile sistem test edilebilir.

### Diğer mobil özellikler
- **Sesli uyarı:** Her yeni uyarıda telefon Türkçe konuşur ("Uyanın! Gözleriniz kapalı.", "Lütfen mola verin.") — Text-to-Speech
- **Mola hatırlatıcı:** 2 saatlik sürüşten sonra "Mola zamanı" uyarısı
- **Sürüş geçmişi:** Her yolculuğun özeti (tarih, süre, PERCLOS, uyarılar, acil mesaj) telefonda saklanır ve **Geçmiş** ekranında listelenir

Ek olarak:
- **Kişiye özel kalibrasyon:** Sürüş başlarken 3 saniye boyunca sürücünün normal göz açıklığı ölçülür
- **Gece modu:** Karanlıkta görüntüye `ColorMatrix` ile kontrast germe uygulanır, ekran parlaklığı artırılarak yüz aydınlatılır
- **Ekran açık kalır** (sürüş boyunca)
- **Yolculuk özeti:** Sürüş bitince süre, ortalama PERCLOS ve uyarı sayıları gösterilir

## Mimari

```
CameraX (ön kamera)
   ├─ Preview ─────────────► PreviewView (ekranda görüntü)
   └─ ImageAnalysis ───────► KareAnalizcisi (arka plan thread'i)
                               1. OnIsleme        : döndür, ayna, parlaklık, gece modu
                               2. YuzNoktaBulucu  : MediaPipe, 478 nokta
                               3. Oznitelikler    : EAR, MAR, baş açıları
                               4. YorgunlukAnalizci: kalibrasyon, süreler, PERCLOS
                                        │
                                        ▼
                       AnaEkran (Compose) ── Alarm (bip + titreşim + konuşma)
                            │
                            ├─ 10 sn kesintisiz alarm → "İyiyim" ekranı (15 sn)
                            │        └─ yanıt yok → AcilMesaj (SMS + konum)
                            └─ Sürüş bitince → Gecmis (kalıcı kayıt)
```

| Dosya | Görev |
|---|---|
| `MainActivity.kt` | Kamera izni, Compose başlangıcı |
| `AnaEkran.kt` | Arayüz: bilgi paneli, uyarılar, butonlar, özet penceresi |
| `KameraOnizleme.kt` | CameraX önizleme + kare analizi |
| `KareAnalizcisi.kt` | Görüntü işleme hattı |
| `OnIsleme.kt` | Döndürme, parlaklık, gece modu |
| `YuzNoktaBulucu.kt` | MediaPipe Face Landmarker |
| `Oznitelikler.kt` | EAR, MAR, baş açıları |
| `YorgunlukAnalizci.kt` | Karar mekanizması |
| `Alarm.kt` | Bip (ToneGenerator), titreşim ve Türkçe konuşma (TextToSpeech) |
| `AcilDurum.kt` | Acil kişileri saklama, konum takibi, SMS gönderme |
| `AcilKisilerEkrani.kt` | Acil kişi kayıt ekranı |
| `Gecmis.kt` | Sürüş geçmişini saklama ve listeleme ekranı |
| `Gorsellestirme.kt` | Kontur çizimi, EAR grafiği, bilgi paneli |
| `Ayarlar.kt` | Tüm eşikler |

## Kurulum
1. Projeyi Android Studio ile aç.
2. `face_landmarker.task` model dosyasının `app/src/main/assets/` içinde olduğundan emin ol.
3. Telefonda **Geliştirici seçenekleri → USB hata ayıklama** açık olsun, telefonu bağla.
4. **Run ▶** düğmesine bas.

Minimum Android sürümü: 7.0 (API 24).

## İzinler
| İzin | Neden |
|---|---|
| Kamera | Sürücünün yüzünü izlemek |
| SMS gönderme | Acil durumda acil kişilere mesaj atmak |
| Konum | Acil mesaja Google Maps bağlantısı eklemek |
| Titreşim | Alarmda titreşim |

Görüntü hiçbir yere kaydedilmez veya gönderilmez; tüm işleme telefonun üzerinde yapılır.

## Kullanım
1. İlk açılışta **Acil kişiler** ekranından adını ve iki acil kişiyi kaydet.
2. Telefonu araçta, yüzünü görecek şekilde dikey tut (telefon tutucusu).
3. **Sürüşü başlat**'a bas ve 3 saniye normal şekilde kameraya bak (kalibrasyon).
4. Sürüş bitince **Sürüşü bitir**'e bas; özet gösterilir ve **Geçmiş**'e kaydedilir.

> ⚠️ Testleri araç park halindeyken yap. Uygulama bir yardımcı uyarı sistemidir; sürücünün dinlenme sorumluluğunu ortadan kaldırmaz.
