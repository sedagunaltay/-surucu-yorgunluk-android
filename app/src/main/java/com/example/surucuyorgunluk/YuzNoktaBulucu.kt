package com.example.surucuyorgunluk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker

/** Bulunan yüz: piksel cinsinden 478 nokta ve baş dönüşüm matrisi (4x4 = 16 sayı). */
class YuzSonucu(val noktalar: List<PointF>, val matris: FloatArray?)

/**
 * Yüz algılama + yüz noktaları.
 * MediaPipe Face Landmarker önce yüzü bulur, sonra yüzün üzerinde
 * 478 noktanın koordinatlarını çıkarır.
 */
class YuzNoktaBulucu(context: Context) {

    private val bulucu: FaceLandmarker
    private var sonZamanMs = -1L

    init {
        val temel = BaseOptions.builder()
            .setModelAssetPath(Ayarlar.MODEL_DOSYASI)
            .setDelegate(Delegate.CPU)
            .build()
        val secenekler = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(temel)
            .setRunningMode(RunningMode.VIDEO)
            .setNumFaces(1)
            .setMinFaceDetectionConfidence(0.5f)
            .setMinFacePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setOutputFacialTransformationMatrixes(true)
            .build()
        bulucu = try {
            FaceLandmarker.createFromOptions(context, secenekler)
        } catch (e: Exception) {
            throw IllegalStateException(
                "Yüz modeli yüklenemedi. app/src/main/assets/${Ayarlar.MODEL_DOSYASI} dosyası var mı?", e
            )
        }
    }

    fun bul(kare: Bitmap, zamanMs: Long): YuzSonucu? {
        // VIDEO modunda zaman damgası her karede artmak zorunda
        val zaman = if (zamanMs <= sonZamanMs) sonZamanMs + 1 else zamanMs
        sonZamanMs = zaman

        val sonuc = bulucu.detectForVideo(BitmapImageBuilder(kare).build(), zaman)
        val yuzler = sonuc.faceLandmarks()
        if (yuzler.isEmpty()) return null

        // MediaPipe 0-1 arası koordinat verir, piksele çeviriyoruz
        val noktalar = yuzler[0].map { PointF(it.x() * kare.width, it.y() * kare.height) }
        val matris = sonuc.facialTransformationMatrixes().orElse(null)?.firstOrNull()
        return YuzSonucu(noktalar, matris)
    }

    fun kapat() = bulucu.close()
}
