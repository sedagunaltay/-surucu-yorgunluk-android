# 🚗 Sürücü Yorgunluk Tespiti - Android

Telefonun ön kamerasıyla sürücünün yüzünü izleyip uyuklama ve yorgunluk belirtilerinde alarm veren Android uygulaması. Kotlin, Jetpack Compose, CameraX ve MediaPipe ile geliştiriliyor.

> 🛠️ Proje geliştirme aşamasında.

## Şu ana kadar yapılanlar
- [x] Kamera izni, CameraX ön kamera önizlemesi, arka planda kare analizi
- [x] Ön işleme: döndürme ve ayna çevirme, parlaklık ölçümü, gece modu (`ColorMatrix`)
- [x] **MediaPipe Face Landmarker** ile yüz algılama ve 478 yüz noktası
- [x] **EAR** (göz açıklık oranı), **MAR** (ağız açıklık oranı) ve baş açıları
- [x] Göz ve ağız konturlarını kamera görüntüsünün üstüne çizme (Compose `Canvas`)
- [x] Canlı EAR grafiği
- [ ] Yorgunluk karar mekanizması, alarm ve yolculuk özeti

### EAR (Eye Aspect Ratio)
```
EAR = (|p2 − p6| + |p3 − p5|) / (2 × |p1 − p4|)
```
Göz açıkken yaklaşık 0,25–0,30, kapalıyken 0,15'in altındadır.

## Çalıştırma
`face_landmarker.task` model dosyası `app/src/main/assets/` klasöründe olmalı. Telefonu bağlayıp **Run ▶** düğmesine bas.
