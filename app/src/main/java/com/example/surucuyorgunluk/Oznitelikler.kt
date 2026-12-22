package com.example.surucuyorgunluk

import android.graphics.PointF
import kotlin.math.atan2
import kotlin.math.hypot

/** Bir karedeki ölçümler. Baş açıları bulunamazsa null olur. */
data class Olcum(val ear: Float, val mar: Float, val pitch: Float?, val yaw: Float?)

/**
 * Öznitelik çıkarma: yüz noktalarından sayısal ölçümler.
 *   EAR (Eye Aspect Ratio)   : gözün ne kadar açık olduğu
 *   MAR (Mouth Aspect Ratio) : ağzın ne kadar açık olduğu (esneme)
 *   Baş açıları              : pitch (öne/arkaya), yaw (sağa/sola)
 */
object Oznitelikler {
    // MediaPipe yüz ağı nokta numaraları.
    // Sıra: p1 (köşe), p2, p3 (üst kapak), p4 (diğer köşe), p5, p6 (alt kapak)
    val SOL_GOZ = listOf(33, 160, 158, 133, 153, 144)
    val SAG_GOZ = listOf(362, 385, 387, 263, 373, 380)
    val AGIZ_KOSELERI = 61 to 291
    val AGIZ_DIKEY = listOf(81 to 178, 13 to 14, 311 to 402)

    // Sadece çizim için tam konturlar
    val SOL_GOZ_KONTUR = listOf(33, 7, 163, 144, 145, 153, 154, 155, 133,
        173, 157, 158, 159, 160, 161, 246)
    val SAG_GOZ_KONTUR = listOf(362, 382, 381, 380, 374, 373, 390, 249, 263,
        466, 388, 387, 386, 385, 384, 398)
    val AGIZ_KONTUR = listOf(78, 191, 80, 81, 82, 13, 312, 311, 310, 415,
        308, 324, 318, 402, 317, 14, 87, 178, 88, 95)

    private fun mesafe(a: PointF, b: PointF) = hypot(a.x - b.x, a.y - b.y)

    /** EAR = (|p2-p6| + |p3-p5|) / (2 * |p1-p4|) */
    fun ear(n: List<PointF>, goz: List<Int>): Float {
        val p1 = n[goz[0]]
        val p2 = n[goz[1]]
        val p3 = n[goz[2]]
        val p4 = n[goz[3]]
        val p5 = n[goz[4]]
        val p6 = n[goz[5]]
        val yatay = mesafe(p1, p4)
        if (yatay < 1e-6f) return 0f
        return (mesafe(p2, p6) + mesafe(p3, p5)) / (2f * yatay)
    }

    /** İki gözün ortalama EAR değeri. */
    fun ortalamaEar(n: List<PointF>) = (ear(n, SOL_GOZ) + ear(n, SAG_GOZ)) / 2f

    /** MAR = ortalama dikey ağız açıklığı / ağız genişliği */
    fun mar(n: List<PointF>): Float {
        val genislik = mesafe(n[AGIZ_KOSELERI.first], n[AGIZ_KOSELERI.second])
        if (genislik < 1e-6f) return 0f
        val dikey = AGIZ_DIKEY.map { (a, b) -> mesafe(n[a], n[b]) }.average().toFloat()
        return dikey / genislik
    }

    /**
     * 4x4 dönüşüm matrisinin dönme kısmından Euler açıları (derece).
     * Mutlak değerler telefonun konumuna bağlıdır; karar mekanizması
     * kalibrasyondaki değere göre sapmaya baktığı için bu sorun olmaz.
     */
    fun basAcilari(m: FloatArray?): Pair<Float, Float>? {
        if (m == null || m.size < 16) return null
        fun r(satir: Int, sutun: Int) = m[sutun * 4 + satir]
        val sy = hypot(r(0, 0), r(1, 0))
        val pitch = Math.toDegrees(atan2(r(2, 1), r(2, 2)).toDouble()).toFloat()
        val yaw = Math.toDegrees(atan2(-r(2, 0), sy).toDouble()).toFloat()
        return pitch to yaw
    }

    fun olc(n: List<PointF>, matris: FloatArray?): Olcum {
        val acilar = basAcilari(matris)
        return Olcum(ortalamaEar(n), mar(n), acilar?.first, acilar?.second)
    }
}
