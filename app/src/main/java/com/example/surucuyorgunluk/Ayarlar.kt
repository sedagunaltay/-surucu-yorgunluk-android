package com.example.surucuyorgunluk

/**
 * Uygulamanın tüm ayarları tek yerde.
 * (Görüntü işleme projesindeki config.py dosyasının karşılığı.)
 */
object Ayarlar {
    // ------------------------------------------------------------
    // Ön işleme
    // ------------------------------------------------------------
    /** Ortalama parlaklık (0-255) bunun altındaysa gece modu açılır. */
    const val GECE_PARLAKLIK_ESIGI = 70f

    /** Gece modunda kontrast çarpanı ve eklenen parlaklık. */
    const val GECE_KONTRAST = 1.8f
    const val GECE_PARLAKLIK_EKLE = 25f

    // ------------------------------------------------------------
    // Yüz noktaları (MediaPipe Face Landmarker)
    // ------------------------------------------------------------
    /** app/src/main/assets klasöründeki model dosyasının adı. */
    const val MODEL_DOSYASI = "face_landmarker.task"

    // ------------------------------------------------------------
    // Karar mekanizması (süreler saniye cinsinden)
    // ------------------------------------------------------------
    const val KALIBRASYON_SURESI = 3.0
    const val EAR_ESIK_ORANI = 0.75f
    const val EAR_VARSAYILAN_ESIK = 0.21f
    const val EAR_MIN_ESIK = 0.15f
    const val EAR_MAX_ESIK = 0.28f
    const val YUMUSATMA_PENCERESI = 3

    const val GOZ_KAPALI_ALARM_SURESI = 1.5

    const val MAR_ESNEME_ESIGI = 0.55f
    const val ESNEME_MIN_SURESI = 1.0
    const val ESNEME_PENCERESI = 300.0
    const val ESNEME_UYARI_SAYISI = 3

    const val BAS_EGIM_ESIGI = 20f
    const val BAS_EGIM_SURESI = 1.5
    const val YANA_BAKMA_ESIGI = 35f
    const val YANA_BAKMA_SURESI = 2.0

    const val SURUCU_YOK_SURESI = 3.0

    const val PERCLOS_PENCERESI = 60.0
    const val PERCLOS_UYARI_ESIGI = 0.15f
}
