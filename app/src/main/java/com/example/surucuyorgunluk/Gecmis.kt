package com.example.surucuyorgunluk

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Telefonda saklanan bir yolculuk kaydı. */
data class GecmisKaydi(
    val tarih: Long,
    val sureSn: Double,
    val ortalamaPerclos: Float,
    val olaylar: Map<String, Int>,
    val acilMesaj: Boolean,
)

/**
 * Sürüş geçmişini telefonda kalıcı olarak saklar.
 * Kayıtlar JSON dizisi olarak SharedPreferences'ta tutulur.
 */
object Gecmis {
    private const val DOSYA = "surus_gecmisi"
    private const val ANAHTAR = "kayitlar"
    private const val EN_FAZLA = 50

    fun ekle(context: Context, ozet: YolculukOzeti, acilMesaj: Boolean) {
        val olaylar = JSONObject()
        for ((olay, adet) in ozet.olaylar) olaylar.put(olay.mesaj, adet)
        val yeni = JSONObject()
            .put("tarih", System.currentTimeMillis())
            .put("sure", ozet.sureSn)
            .put("perclos", ozet.ortalamaPerclos.toDouble())
            .put("olaylar", olaylar)
            .put("acil", acilMesaj)

        val eski = dizi(context)
        val sonuc = JSONArray().put(yeni)
        for (i in 0 until minOf(eski.length(), EN_FAZLA - 1)) sonuc.put(eski.getJSONObject(i))
        context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).edit()
            .putString(ANAHTAR, sonuc.toString()).apply()
    }

    /** En yeni kayıt başta olacak şekilde tüm kayıtlar. */
    fun oku(context: Context): List<GecmisKaydi> {
        val d = dizi(context)
        return (0 until d.length()).map { i ->
            val o = d.getJSONObject(i)
            val olaylarJson = o.getJSONObject("olaylar")
            val olaylar = olaylarJson.keys().asSequence().associateWith { olaylarJson.getInt(it) }
            GecmisKaydi(
                tarih = o.getLong("tarih"),
                sureSn = o.getDouble("sure"),
                ortalamaPerclos = o.getDouble("perclos").toFloat(),
                olaylar = olaylar,
                acilMesaj = o.optBoolean("acil", false),
            )
        }
    }

    fun temizle(context: Context) {
        context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).edit().remove(ANAHTAR).apply()
    }

    private fun dizi(context: Context): JSONArray {
        val metin = context.getSharedPreferences(DOSYA, Context.MODE_PRIVATE).getString(ANAHTAR, null)
        return try {
            if (metin == null) JSONArray() else JSONArray(metin)
        } catch (_: Exception) {
            JSONArray()
        }
    }
}

/** Geçmiş yolculukların listelendiği ekran. */
@Composable
fun GecmisEkrani(geri: () -> Unit) {
    val context = LocalContext.current
    var kayitlar by remember { mutableStateOf(Gecmis.oku(context)) }
    val tarihBicimi = remember { SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")) }
    BackHandler(onBack = geri)

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = geri) { Text("‹ Geri") }
                Text("Sürüş geçmişi", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f))
                if (kayitlar.isNotEmpty()) {
                    TextButton(onClick = { Gecmis.temizle(context); kayitlar = emptyList() }) {
                        Text("Temizle")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (kayitlar.isEmpty()) {
                Text("Henüz kayıtlı sürüş yok. Bir sürüşü bitirdiğinde özeti burada görünecek.")
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(kayitlar) { k ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(tarihBicimi.format(Date(k.tarih)), fontWeight = FontWeight.Bold)
                            Text("Süre: ${String.format(Locale.US, "%.1f", k.sureSn / 60)} dk   " +
                                    "PERCLOS: %${String.format(Locale.US, "%.1f", k.ortalamaPerclos * 100)}")
                            if (k.olaylar.isEmpty()) {
                                Text("Uyarı yok", color = YESIL)
                            } else {
                                for ((olay, adet) in k.olaylar) Text("• $olay: $adet")
                            }
                            if (k.acilMesaj) Text("Acil kişilere mesaj gönderildi", color = KIRMIZI)
                        }
                    }
                }
            }
        }
    }
}
