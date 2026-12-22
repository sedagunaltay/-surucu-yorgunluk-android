package com.example.surucuyorgunluk

import android.graphics.Bitmap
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
)

/**
 * CameraX her yeni kareyi buraya gönderir. Görüntü işleme hattı burada,
 * arka plandaki bir thread'de çalışır. Şimdilik sadece ön işleme var.
 */
class KareAnalizcisi(
    private val sonucGeldi: (AnalizSonucu) -> Unit,
) : ImageAnalysis.Analyzer {

    private var oncekiZaman = 0L
    private var fps = 0f

    override fun analyze(image: ImageProxy) {
        try {
            isle(image)
        } catch (e: Exception) {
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

        val simdi = SystemClock.elapsedRealtime()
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
            )
        )
    }
}
