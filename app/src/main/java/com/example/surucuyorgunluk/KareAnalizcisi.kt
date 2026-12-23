package com.example.surucuyorgunluk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/** Her kare için ekrana gönderilen sonuç. */
data class AnalizSonucu(
    val parlaklik: Float = 0f,
    val geceModu: Boolean = false,
    val goruntuGenislik: Int = 0,
    val goruntuYukseklik: Int = 0,
    val fps: Float = 0f,
    val islenmisKucuk: Bitmap? = null,
    val noktalar: List<PointF>? = null,
    val olcum: Olcum? = null,
    val durum: Durum = Durum(),
)

/**
 * CameraX her yeni kareyi buraya gönderir. Tüm görüntü işleme hattı
 * burada, arka plandaki bir thread'de çalışır:
 *   ön işleme -> yüz noktaları -> öznitelikler -> karar mekanizması
 */
class KareAnalizcisi(
    context: Context,
    private val sonucGeldi: (AnalizSonucu) -> Unit,
) : ImageAnalysis.Analyzer {

    private val bulucu = YuzNoktaBulucu(context)
    val analizci = YorgunlukAnalizci()

    /** Sürüş başlatılınca true olur; o zamana kadar karar mekanizması çalışmaz. */
    @Volatile
    var izleniyor = false

    @Volatile
    private var kapali = false

    private var oncekiZaman = 0L
    private var fps = 0f

    override fun analyze(image: ImageProxy) {
        if (kapali) {
            image.close()
            return
        }
        try {
            isle(image)
        } catch (e: Exception) {
            // Uygulama kapanırken veya tek bir bozuk karede çökmemek için
            android.util.Log.w("KareAnalizcisi", "Kare işlenemedi", e)
        }
    }

    private fun isle(image: ImageProxy) {
        // 1) Görüntü edinme ve düzeltme
        val kare = try {
            OnIsleme.duzKare(image)
        } finally {
            image.close()
        }

        // 2) Ön işleme
        val parlaklik = OnIsleme.ortalamaParlaklik(kare)
        val gece = parlaklik < Ayarlar.GECE_PARLAKLIK_ESIGI
        val islenmis = if (gece) OnIsleme.geceModuUygula(kare) else kare

        // 3-4) Yüz algılama + yüz noktaları
        val simdi = SystemClock.elapsedRealtime()
        val yuz = bulucu.bul(islenmis, simdi)

        // 5) Öznitelik çıkarma
        val olcum = yuz?.let { Oznitelikler.olc(it.noktalar, it.matris) }

        // 6) Zamansal analiz ve karar
        val durum = if (izleniyor) analizci.guncelle(simdi / 1000.0, olcum) else Durum(ear = olcum?.ear ?: 0f)

        if (oncekiZaman > 0) {
            val anlik = 1000f / (simdi - oncekiZaman).coerceAtLeast(1)
            fps = 0.9f * fps + 0.1f * anlik
        }
        oncekiZaman = simdi

        sonucGeldi(
            AnalizSonucu(
                parlaklik = parlaklik,
                geceModu = gece,
                goruntuGenislik = kare.width,
                goruntuYukseklik = kare.height,
                fps = fps,
                islenmisKucuk = OnIsleme.kucukKopya(islenmis),
                noktalar = yuz?.noktalar,
                olcum = olcum,
                durum = durum,
            )
        )
    }

    fun kapat() {
        kapali = true
        bulucu.kapat()
    }
}
