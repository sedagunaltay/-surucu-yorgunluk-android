# 🚗 Sürücü Yorgunluk Tespiti - Android

Telefonun ön kamerasıyla sürücünün yüzünü izleyip uyuklama ve yorgunluk belirtilerinde alarm veren Android uygulaması. Kotlin, Jetpack Compose, CameraX ve MediaPipe ile geliştiriliyor.

> 🛠️ Proje geliştirme aşamasında.

## Şu ana kadar yapılanlar
- [x] Kamera izni isteme (Activity Result API)
- [x] CameraX ile ön kamera önizlemesi (Compose içinde `PreviewView`)
- [x] `ImageAnalysis` ile kareleri arka plan thread'inde işleme
- [x] Ön işleme: döndürme ve ayna çevirme, ortalama parlaklık ölçümü, gece modunda `ColorMatrix` ile kontrast artırma
- [x] Ön işlenmiş görüntüyü ekranın köşesinde gösterme
- [ ] Yüz noktaları ve EAR / MAR hesaplama
- [ ] Yorgunluk karar mekanizması ve alarm

## Çalıştırma
Android Studio'da projeyi aç, telefonunu USB hata ayıklama açıkken bağla ve **Run ▶** düğmesine bas.
