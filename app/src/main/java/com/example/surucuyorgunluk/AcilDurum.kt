package com.example.surucuyorgunluk

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bir acil kişi: adı ve telefon numarası. */
data class AcilKisi(val ad: String, val telefon: String) {
    val doluMu get() = telefon.isNotBlank()
}

/**
 * Acil kişileri ve sürücünün adını telefonda kalıcı olarak saklar
 * (SharedPreferences: uygulama kapansa da silinmez).
 */
object AcilKisiler {
    private const val DOSYA = "acil_durum"

    fun kaydet(context: Context, surucuAdi: String, kisiler: List<AcilKisi>) {
        val duzenle = context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).edit()
        duzenle.putString("surucu_adi", surucuAdi.trim())
        kisiler.forEachIndexed { i, kisi ->
            duzenle.putString("ad_$i", kisi.ad.trim())
            duzenle.putString("tel_$i", kisi.telefon.trim())
        }
        duzenle.apply()
    }

    fun surucuAdi(context: Context): String =
        context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).getString("surucu_adi", "") ?: ""

    /** Her zaman ACIL_KISI_SAYISI kadar kayıt döner (boş olanlar dahil). */
    fun oku(context: Context): List<AcilKisi> {
        val tercihler = context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE)
        return (0 until Ayarlar.ACIL_KISI_SAYISI).map { i ->
            AcilKisi(tercihler.getString("ad_$i", "") ?: "", tercihler.getString("tel_$i", "") ?: "")
        }
    }

    fun kayitliKisiler(context: Context) = oku(context).filter { it.doluMu }
}

/**
 * Sürüş boyunca telefonun konumunu takip eder; acil mesajda
 * en güncel konum Google Maps bağlantısı olarak gönderilir.
 */
class KonumTakibi(context: Context) {
    private val uygulama = context.applicationContext
    private val konumYoneticisi = uygulama.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @Volatile
    private var sonKonum: Location? = null

    private val dinleyici = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            sonKonum = location
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}

        @Deprecated("Eski Android sürümleri için gerekli")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    private fun izinVar() = ContextCompat.checkSelfPermission(
        uygulama, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
        uygulama, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    private fun saglayicilar() = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { konumYoneticisi.isProviderEnabled(it) }

    @SuppressLint("MissingPermission")
    fun baslat() {
        if (!izinVar()) return
        for (saglayici in saglayicilar()) {
            try {
                konumYoneticisi.requestLocationUpdates(saglayici, 30_000L, 25f, dinleyici, Looper.getMainLooper())
            } catch (_: Exception) {
            }
        }
    }

    fun durdur() {
        try {
            konumYoneticisi.removeUpdates(dinleyici)
        } catch (_: Exception) {
        }
    }

    /** Takipte alınan son konum, yoksa telefonun bildiği en yeni konum. */
    @SuppressLint("MissingPermission")
    fun enGuncelKonum(): Location? {
        sonKonum?.let { return it }
        if (!izinVar()) return null
        return saglayicilar().mapNotNull {
            try {
                konumYoneticisi.getLastKnownLocation(it)
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.time }
    }
}

/** Acil kişilere otomatik SMS gönderir. */
object AcilMesaj {
    /** Kullanıcıdan istenecek izinler. */
    val IZINLER = arrayOf(
        Manifest.permission.SEND_SMS,
        // Yeni Android sürümlerinde SMS bölme/gönderme işlemi SIM bilgisini okuyor
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    fun smsIzniVar(context: Context) = ContextCompat.checkSelfPermission(
        context, Manifest.permission.SEND_SMS
    ) == PackageManager.PERMISSION_GRANTED

    private fun smsYoneticisi(context: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java) as SmsManager
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

    fun mesajMetni(context: Context, konum: Location?, deneme: Boolean): String {
        val ad = AcilKisiler.surucuAdi(context).ifBlank { "Sürücü" }
        val saat = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
        val konumSatiri = if (konum != null) {
            "Konum: https://maps.google.com/?q=${konum.latitude},${konum.longitude}"
        } else {
            "Konum alınamadı."
        }
        val baslik = if (deneme) "DENEME MESAJI: " else "ACİL DURUM: "
        return "$baslik$ad saat $saat itibarıyla sürüş sırasında uyarılara yanıt vermiyor. " +
                "$konumSatiri (Sürücü Yorgunluk Tespit uygulaması tarafından otomatik gönderildi.)"
    }

    /**
     * Kayıtlı tüm acil kişilere mesaj gönderir.
     * Dönüş: mesajın gönderildiği kişilerin adları (veya numaraları).
     */
    fun gonder(context: Context, konum: Location?, deneme: Boolean = false): List<String> {
        if (!smsIzniVar(context)) throw IllegalStateException("SMS izni verilmemiş")
        val kisiler = AcilKisiler.kayitliKisiler(context)
        if (kisiler.isEmpty()) throw IllegalStateException("Kayıtlı acil kişi yok")

        val sms = smsYoneticisi(context)
        val metin = mesajMetni(context, konum, deneme)
        // Türkçe karakterli uzun mesajlar birden fazla SMS'e bölünür
        val parcalar = try {
            sms.divideMessage(metin)
        } catch (e: Exception) {
            // Bazı cihazlarda divideMessage izin hatası verir: elle 60 karakterlik parçalara böl
            ArrayList(metin.chunked(60))
        }
        val gonderilenler = mutableListOf<String>()
        var sonHata: Exception? = null
        for (kisi in kisiler) {
            val numara = kisi.telefon.filter { it.isDigit() || it == '+' }
            try {
                sms.sendMultipartTextMessage(numara, null, parcalar, null, null)
                gonderilenler.add(kisi.ad.ifBlank { numara })
            } catch (e: Exception) {
                android.util.Log.w("AcilMesaj", "Gönderilemedi: $numara", e)
                sonHata = e
            }
        }
        if (gonderilenler.isEmpty()) {
            throw IllegalStateException(
                "SMS gönderilemedi (${sonHata?.javaClass?.simpleName}: ${sonHata?.message}). " +
                        "Telefon izinlerini kontrol et."
            )
        }
        return gonderilenler
    }
}
