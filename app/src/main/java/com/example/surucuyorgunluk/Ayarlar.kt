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

    // ------------------------------------------------------------
    // Mola hatırlatıcı
    // ------------------------------------------------------------
    /** Bu kadar dakika sürüşten sonra "mola zamanı" uyarısı verilir. Sunumda denemek için 1.0 yap. */
    const val MOLA_SURESI_DK = 120.0
    /** Mola uyarısı ekranda kaç saniye kalsın. */
    const val MOLA_UYARI_SURESI = 15.0

    // ------------------------------------------------------------
    // Acil durum
    // ------------------------------------------------------------
    /** Alarm bu kadar saniye kesintisiz sürerse "İyiyim" sorusu çıkar. */
    const val ACIL_BEKLEME_SURESI = 10L
    /** Sürücü bu kadar saniye içinde "İyiyim"e basmazsa acil kişilere SMS gider. */
    const val IYIYIM_GERI_SAYIM = 15
    /** Kaç acil kişi kaydedilebilsin. */
    const val ACIL_KISI_SAYISI = 2
}
