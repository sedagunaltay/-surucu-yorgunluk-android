package com.example.surucuyorgunluk

import kotlin.math.abs

enum class Seviye { BEKLEMEDE, KALIBRASYON, NORMAL, UYARI, ALARM }

/**
 * mesaj      : ekranda gösterilen yazı
 * sesliMesaj : telefonun sesli okuduğu cümle (Text-to-Speech)
 * alarmMi    : true ise ALARM, false ise UYARI seviyesi
 */
enum class Olay(val mesaj: String, val sesliMesaj: String, val alarmMi: Boolean) {
    GOZ_KAPALI("UYKU ALARMI! Gözler kapalı", "Uyanın! Gözleriniz kapalı.", true),
    BAS_DUSMESI("BAŞ DÜŞMESİ! Uyanın", "Uyanın! Başınız öne düştü.", true),
    SURUCU_YOK("Sürücü görünmüyor", "Sürücü görünmüyor.", false),
    YOLA_BAKMIYOR("Yola bakın!", "Lütfen yola bakın.", false),
    MOLA_ZAMANI("Mola zamanı! Uzun süredir sürüyorsunuz", "Uzun süredir sürüyorsunuz. Mola vermenizi öneririm.", false),
    YORGUNLUK_PERCLOS("Yorgunluk belirtisi, mola verin", "Yorgun görünüyorsunuz. Lütfen mola verin.", false),
    SIK_ESNEME("Sık esneme, mola verin", "Sık esniyorsunuz. Lütfen mola verin.", false),
    ESNEME("Esneme", "", false),
}

/** Ekrana gösterilen anlık durum. */
data class Durum(
    val seviye: Seviye = Seviye.BEKLEMEDE,
    val aktifOlaylar: Set<Olay> = emptySet(),
    val ear: Float = 0f,
    val earEsik: Float = Ayarlar.EAR_VARSAYILAN_ESIK,
    val gozKapaliSure: Float = 0f,
    val perclos: Float = 0f,
    val esnemeSayisi: Int = 0,
    val pitchSapma: Float = 0f,
    val yawSapma: Float = 0f,
    val kalibrasyonIlerleme: Float = 0f,
)

/** Sürüş bitince gösterilen özet. */
data class YolculukOzeti(val sureSn: Double, val ortalamaPerclos: Float, val olaylar: Map<Olay, Int>)

/** Bir koşulun kaç saniyedir kesintisiz doğru olduğunu ölçer. */
private class Zamanlayici {
    private var baslangic: Double? = null
    fun guncelle(kosul: Boolean, t: Double): Double {
        if (!kosul) { baslangic = null; return 0.0 }
        val b = baslangic ?: t.also { baslangic = it }
        return t - b
    }
}

/**
 * Zamansal analiz ve karar mekanizması (Python projesindeki drowsiness.py'nin karşılığı).
 *
 *  ALARM : gözler GOZ_KAPALI_ALARM_SURESI'nden uzun kapalı (mikro uyku)
 *  ALARM : baş uzun süre öne düşmüş
 *  UYARI : PERCLOS yüksek, sık esneme, yola bakmama, sürücü görünmüyor
 *
 * Süreler kare sayısıyla değil saniyeyle ölçülür; böylece yavaş ve hızlı
 * telefonlarda aynı şekilde çalışır.
 */
class YorgunlukAnalizci {
    private var kalibrasyonBaslangic: Double? = null
    private val kalEar = mutableListOf<Float>()
    private val kalPitch = mutableListOf<Float>()
    private val kalYaw = mutableListOf<Float>()
    private var kalibre = false
    private var earEsik = Ayarlar.EAR_VARSAYILAN_ESIK
    private var pitch0 = 0f
    private var yaw0 = 0f

    private val earTampon = ArrayDeque<Float>()
    private val perclosTampon = ArrayDeque<Pair<Double, Boolean>>()
    private val esnemeZamanlari = ArrayDeque<Double>()
    private var esniyor = false
    private var sonYuzZamani: Double? = null
    private var oncekiOlaylar = emptySet<Olay>()

    private val gozZ = Zamanlayici()
    private val agizZ = Zamanlayici()
    private val basZ = Zamanlayici()
    private val yawZ = Zamanlayici()

    // Yolculuk istatistikleri
    private var yolculukBaslangic: Double? = null
    private var sonZaman = 0.0
    private val olaySayilari = mutableMapOf<Olay, Int>()
    private var perclosToplam = 0.0
    private var perclosAdet = 0

    @Synchronized
    fun sifirla() {
        kalibrasyonBaslangic = null
        kalEar.clear(); kalPitch.clear(); kalYaw.clear()
        kalibre = false
        earEsik = Ayarlar.EAR_VARSAYILAN_ESIK
        earTampon.clear(); perclosTampon.clear(); esnemeZamanlari.clear()
        esniyor = false
        sonYuzZamani = null
        oncekiOlaylar = emptySet()
        for (z in listOf(gozZ, agizZ, basZ, yawZ)) z.guncelle(false, 0.0)
        yolculukBaslangic = null
        olaySayilari.clear()
        perclosToplam = 0.0
        perclosAdet = 0
    }

    @Synchronized
    fun ozet(): YolculukOzeti {
        val sure = yolculukBaslangic?.let { sonZaman - it } ?: 0.0
        val ort = if (perclosAdet > 0) (perclosToplam / perclosAdet).toFloat() else 0f
        return YolculukOzeti(sure, ort, olaySayilari.toMap())
    }

    private fun kalibrasyonAdimi(t: Double, olcum: Olcum?): Float {
        if (olcum == null) return 0f
        val bas = kalibrasyonBaslangic ?: t.also { kalibrasyonBaslangic = it }
        kalEar.add(olcum.ear)
        if (olcum.pitch != null && olcum.yaw != null) {
            kalPitch.add(olcum.pitch); kalYaw.add(olcum.yaw)
        }
        val gecen = t - bas
        if (gecen < Ayarlar.KALIBRASYON_SURESI) {
            return (gecen / Ayarlar.KALIBRASYON_SURESI).toFloat()
        }
        // Medyan, kalibrasyon sırasındaki göz kırpmalardan etkilenmez
        val acikGozEar = medyan(kalEar)
        earEsik = (acikGozEar * Ayarlar.EAR_ESIK_ORANI)
            .coerceIn(Ayarlar.EAR_MIN_ESIK, Ayarlar.EAR_MAX_ESIK)
        if (kalPitch.isNotEmpty()) {
            pitch0 = medyan(kalPitch); yaw0 = medyan(kalYaw)
        }
        kalibre = true
        yolculukBaslangic = t
        return 1f
    }

    /** t: saniye, olcum: yüz yoksa null */
    @Synchronized
    fun guncelle(t: Double, olcum: Olcum?): Durum {
        if (!kalibre) {
            val ilerleme = kalibrasyonAdimi(t, olcum)
            if (!kalibre) {
                return Durum(seviye = Seviye.KALIBRASYON, ear = olcum?.ear ?: 0f,
                    kalibrasyonIlerleme = ilerleme)
            }
        }
        sonZaman = t
        val olaylar = mutableSetOf<Olay>()
        val yeniOlaylar = mutableListOf<Olay>()
        var earY = 0f
        var gozKapaliSure = 0.0
        var pitchSapma = 0f
        var yawSapma = 0f

        if (olcum == null) {
            val son = sonYuzZamani ?: t.also { sonYuzZamani = it }
            if (t - son >= Ayarlar.SURUCU_YOK_SURESI) olaylar.add(Olay.SURUCU_YOK)
            for (z in listOf(gozZ, agizZ, basZ, yawZ)) z.guncelle(false, t)
        } else {
            sonYuzZamani = t

            // --- Gözler (hareketli ortalama ile yumuşatılmış EAR) ---
            earTampon.addLast(olcum.ear)
            while (earTampon.size > Ayarlar.YUMUSATMA_PENCERESI) earTampon.removeFirst()
            earY = earTampon.average().toFloat()
            val kapali = earY < earEsik
            gozKapaliSure = gozZ.guncelle(kapali, t)
            if (gozKapaliSure >= Ayarlar.GOZ_KAPALI_ALARM_SURESI) olaylar.add(Olay.GOZ_KAPALI)
            perclosTampon.addLast(t to kapali)

            // --- Esneme ---
            val agizSure = agizZ.guncelle(olcum.mar > Ayarlar.MAR_ESNEME_ESIGI, t)
            if (agizSure >= Ayarlar.ESNEME_MIN_SURESI && !esniyor) {
                esniyor = true
                esnemeZamanlari.addLast(t)
                yeniOlaylar.add(Olay.ESNEME)
            } else if (agizSure == 0.0) {
                esniyor = false
            }

            // --- Baş pozisyonu (kalibrasyondaki duruşa göre sapma) ---
            if (olcum.pitch != null && olcum.yaw != null) {
                pitchSapma = aciFarki(olcum.pitch, pitch0)
                yawSapma = aciFarki(olcum.yaw, yaw0)
                if (basZ.guncelle(abs(pitchSapma) > Ayarlar.BAS_EGIM_ESIGI, t) >= Ayarlar.BAS_EGIM_SURESI)
                    olaylar.add(Olay.BAS_DUSMESI)
                if (yawZ.guncelle(abs(yawSapma) > Ayarlar.YANA_BAKMA_ESIGI, t) >= Ayarlar.YANA_BAKMA_SURESI)
                    olaylar.add(Olay.YOLA_BAKMIYOR)
            }
        }

        // --- Pencere dışında kalan eski kayıtları at ---
        while (perclosTampon.isNotEmpty() && t - perclosTampon.first().first > Ayarlar.PERCLOS_PENCERESI)
            perclosTampon.removeFirst()
        while (esnemeZamanlari.isNotEmpty() && t - esnemeZamanlari.first() > Ayarlar.ESNEME_PENCERESI)
            esnemeZamanlari.removeFirst()

        // PERCLOS: son pencerede gözlerin kapalı olduğu karelerin oranı
        var perclos = 0f
        if (perclosTampon.isNotEmpty()) {
            perclos = perclosTampon.count { it.second }.toFloat() / perclosTampon.size
            val yeterliVeri = t - perclosTampon.first().first >= 10.0
            if (yeterliVeri && perclos > Ayarlar.PERCLOS_UYARI_ESIGI) olaylar.add(Olay.YORGUNLUK_PERCLOS)
            perclosToplam += perclos
            perclosAdet++
        }
        if (esnemeZamanlari.size >= Ayarlar.ESNEME_UYARI_SAYISI) olaylar.add(Olay.SIK_ESNEME)

        // --- Mola hatırlatıcı: her MOLA_SURESI_DK dakikada bir, kısa süreliğine ---
        val surusSuresi = yolculukBaslangic?.let { t - it } ?: 0.0
        val molaAraligi = Ayarlar.MOLA_SURESI_DK * 60.0
        if (surusSuresi >= molaAraligi && surusSuresi % molaAraligi < Ayarlar.MOLA_UYARI_SURESI) {
            olaylar.add(Olay.MOLA_ZAMANI)
        }

        val seviye = when {
            olaylar.any { it.alarmMi } -> Seviye.ALARM
            olaylar.isNotEmpty() -> Seviye.UYARI
            else -> Seviye.NORMAL
        }

        yeniOlaylar.addAll(olaylar - oncekiOlaylar)
        oncekiOlaylar = olaylar
        for (o in yeniOlaylar) olaySayilari[o] = (olaySayilari[o] ?: 0) + 1

        return Durum(
            seviye = seviye,
            aktifOlaylar = olaylar,
            ear = earY,
            earEsik = earEsik,
            gozKapaliSure = gozKapaliSure.toFloat(),
            perclos = perclos,
            esnemeSayisi = esnemeZamanlari.size,
            pitchSapma = pitchSapma,
            yawSapma = yawSapma,
            kalibrasyonIlerleme = 1f,
        )
    }

    private fun medyan(liste: List<Float>): Float {
        val s = liste.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2f
    }

    /** İki açı arasındaki farkı -180..180 aralığına getirir. */
    private fun aciFarki(a: Float, b: Float): Float {
        var d = (a - b + 180f) % 360f
        if (d < 0) d += 360f
        return d - 180f
    }
}
