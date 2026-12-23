package com.example.surucuyorgunluk

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.os.SystemClock
import java.util.Locale

/**
 * Alarmın ne kadar süredir devam ettiğini ölçer.
 * Göz bir an açılır gibi olsa ya da yüz bir kare kaybolsa sayaç sıfırlanmasın diye,
 * alarm ancak TOLERANS_MS boyunca hiç görülmezse tehlike bitmiş sayılır.
 */
private class TehlikeTakibi {
    private var baslangic: Long? = null
    private var sonAlarmAni = 0L

    val aktif get() = baslangic != null

    /** Dönüş: tehlikenin kaç milisaniyedir sürdüğü (yoksa 0). */
    fun guncelle(alarmda: Boolean, simdi: Long): Long {
        if (alarmda) {
            sonAlarmAni = simdi
            if (baslangic == null) baslangic = simdi
        } else if (baslangic != null && simdi - sonAlarmAni > TOLERANS_MS) {
            baslangic = null
        }
        return baslangic?.let { simdi - it } ?: 0L
    }

    fun sifirla() {
        baslangic = null
    }

    companion object {
        const val TOLERANS_MS = 2000L
    }
}

/** Uyarı mesajlarının öncelik sırası: ekranda en önemlisi gösterilir. */
private val ONCELIK = listOf(
    Olay.GOZ_KAPALI, Olay.BAS_DUSMESI, Olay.SURUCU_YOK, Olay.YOLA_BAKMIYOR,
    Olay.MOLA_ZAMANI, Olay.YORGUNLUK_PERCLOS, Olay.SIK_ESNEME,
)

private fun f(deger: Float, basamak: Int) = String.format(Locale.US, "%.${basamak}f", deger)

@Composable
fun AnaEkran(ekranAc: (Ekran) -> Unit) {
    val context = LocalContext.current
    var sonuc by remember { mutableStateOf(AnalizSonucu()) }
    var izleniyor by remember { mutableStateOf(false) }
    var onIslemeGoster by remember { mutableStateOf(false) }
    var ozet by remember { mutableStateOf<YolculukOzeti?>(null) }
    val earGecmisi = remember { mutableStateListOf<Float>() }

    // --- Acil durum durumu ---
    val tehlike = remember { TehlikeTakibi() }
    var iyiyimSoruluyor by remember { mutableStateOf(false) }
    var kalanSaniye by remember { mutableStateOf(Ayarlar.IYIYIM_GERI_SAYIM) }
    var acilMesajGitti by remember { mutableStateOf(false) }
    var acilBilgi by remember { mutableStateOf<String?>(null) }

    val kareAnalizcisiAktif = { izleniyor }
    val alarm = remember { Alarm(context) }
    val konumTakibi = remember { KonumTakibi(context) }
    val kareAnalizcisi = remember {
        val anaThread = ContextCompat.getMainExecutor(context)
        KareAnalizcisi(context) { yeni ->
            anaThread.execute {
                sonuc = yeni
                // Yeni EAR değerini grafiğe ekle
                yeni.olcum?.let { earGecmisi.add(it.ear) }
                while (earGecmisi.size > EAR_GECMIS_UZUNLUK) earGecmisi.removeAt(0)
                // Tehlike: alarm çalıyor, sürücü görünmüyor (bayılmış/düşmüş olabilir)
                // ya da alarm başladıktan sonra yüz kayboldu
                val alarmda = yeni.durum.seviye == Seviye.ALARM ||
                        Olay.SURUCU_YOK in yeni.durum.aktifOlaylar ||
                        (tehlike.aktif && yeni.olcum == null)
                val sureMs = tehlike.guncelle(alarmda, SystemClock.elapsedRealtime())
                if (sureMs >= Ayarlar.ACIL_BEKLEME_SURESI * 1000 && kareAnalizcisiAktif() &&
                    !acilMesajGitti && !iyiyimSoruluyor
                ) {
                    iyiyimSoruluyor = true
                }
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            alarm.kapat()
            konumTakibi.durdur()
            kareAnalizcisi.kapat()
        }
    }

    // Sürüş başlarken acil kişiler kayıtlıysa SMS ve konum izinlerini iste
    val izinIste = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { konumTakibi.baslat() }

    // Geri sayım: sürücü "İyiyim"e basmazsa acil kişilere SMS gönder
    LaunchedEffect(iyiyimSoruluyor) {
        if (!iyiyimSoruluyor) return@LaunchedEffect
        for (s in Ayarlar.IYIYIM_GERI_SAYIM downTo 1) {
            kalanSaniye = s
            delay(1000)
        }
        iyiyimSoruluyor = false
        acilMesajGitti = true
        acilBilgi = try {
            val kime = AcilMesaj.gonder(context, konumTakibi.enGuncelKonum())
            "Acil kişilere mesaj gönderildi: ${kime.joinToString()}"
        } catch (e: Exception) {
            "Acil mesaj gönderilemedi: ${e.message}"
        }
    }

    val durum = sonuc.durum

    // Uyarı seviyesi değişince alarmı güncelle
    LaunchedEffect(durum.seviye) { alarm.ayarla(durum.seviye) }

    // Yeni bir uyarı çıkınca telefon onu sesli okusun
    val anaOlay = ONCELIK.firstOrNull { it in durum.aktifOlaylar }
    LaunchedEffect(anaOlay) { anaOlay?.let { alarm.konus(it.sesliMesaj) } }

    // Sürüş boyunca ekran kapanmasın
    val gorunum = LocalView.current
    DisposableEffect(izleniyor) {
        gorunum.keepScreenOn = izleniyor
        onDispose { gorunum.keepScreenOn = false }
    }

    // Gece modunda ekran parlaklığını artır: ekran ışığı sürücünün yüzünü aydınlatır
    LaunchedEffect(sonuc.geceModu, izleniyor) {
        val pencere = (context as? Activity)?.window ?: return@LaunchedEffect
        val ayarlar = pencere.attributes
        ayarlar.screenBrightness = if (izleniyor && sonuc.geceModu) 1f
        else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        pencere.attributes = ayarlar
    }

    val seviyeRengi = when (durum.seviye) {
        Seviye.ALARM -> KIRMIZI
        Seviye.UYARI -> TURUNCU
        Seviye.KALIBRASYON -> SARI
        Seviye.NORMAL -> YESIL
        Seviye.BEKLEMEDE -> Color.White
    }
    val cerceve = when (durum.seviye) {
        Seviye.ALARM -> 14.dp
        Seviye.UYARI -> 6.dp
        else -> 0.dp
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        KameraOnizleme(kareAnalizcisi, Modifier.fillMaxSize())
        YuzCizimi(
            noktalar = sonuc.noktalar,
            goruntuGenislik = sonuc.goruntuGenislik,
            goruntuYukseklik = sonuc.goruntuYukseklik,
            gozRengi = if (durum.gozKapaliSure > 0f) KIRMIZI else YESIL,
            modifier = Modifier.fillMaxSize(),
        )

        // Uyarı seviyesine göre renkli çerçeve
        if (cerceve > 0.dp) {
            Box(Modifier.fillMaxSize().border(cerceve, seviyeRengi))
        }

        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            // --- Üst: bilgi paneli ---
            val olcum = sonuc.olcum
            val satirlar = buildList<Pair<String, Color>> {
                add("Durum: ${durum.seviye.name}" to seviyeRengi)
                if (olcum != null) {
                    add("EAR: ${f(olcum.ear, 3)}  (eşik ${f(durum.earEsik, 3)})" to Color.White)
                    add("MAR: ${f(olcum.mar, 3)}" to Color.White)
                } else {
                    add("Yüz bulunamadı" to SARI)
                }
                if (izleniyor) {
                    add("Göz kapalı: ${f(durum.gozKapaliSure, 1)} sn" to Color.White)
                    add("PERCLOS: %${f(durum.perclos * 100, 1)}" to Color.White)
                    add("Esneme (5 dk): ${durum.esnemeSayisi}" to Color.White)
                    add("Baş: eğim ${f(durum.pitchSapma, 0)}°  dönüş ${f(durum.yawSapma, 0)}°" to Color.White)
                }
                add("${if (sonuc.geceModu) "GECE" else "GÜNDÜZ"} modu  |  FPS: ${f(sonuc.fps, 0)}" to Color.White)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                BilgiPaneli(satirlar)
                Spacer(Modifier.weight(1f))
                if (!izleniyor) {
                    Column(horizontalAlignment = Alignment.End) {
                        OutlinedButton(onClick = { ekranAc(Ekran.ACIL_KISILER) }) {
                            Text("Acil kişiler", color = Color.White)
                        }
                        OutlinedButton(onClick = { ekranAc(Ekran.GECMIS) }) {
                            Text("Geçmiş", color = Color.White)
                        }
                    }
                }
            }
            acilBilgi?.let {
                Text(
                    it, color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .background(KIRMIZI.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            // --- Orta: büyük uyarı mesajı veya kalibrasyon ---
            if (durum.seviye == Seviye.KALIBRASYON) {
                Text(
                    "Kalibrasyon: kameraya normal bakın",
                    color = SARI, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                )
                LinearProgressIndicator(
                    progress = { durum.kalibrasyonIlerleme },
                    color = SARI,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 8.dp),
                )
            } else {
                val olay = ONCELIK.firstOrNull { it in durum.aktifOlaylar }
                if (olay != null) {
                    Text(
                        olay.mesaj,
                        color = seviyeRengi,
                        fontSize = if (olay.alarmMi) 30.sp else 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // --- Alt: ön işleme görüntüsü, EAR grafiği, butonlar ---
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                val kucuk = sonuc.islenmisKucuk
                if (onIslemeGoster && kucuk != null) {
                    Image(
                        bitmap = kucuk.asImageBitmap(),
                        contentDescription = "Ön işlenmiş görüntü",
                        modifier = Modifier.width(120.dp).clip(RoundedCornerShape(8.dp)),
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                EarGrafigi(
                    earGecmisi.toList(),
                    if (izleniyor) durum.earEsik else null,
                    Modifier.size(width = 180.dp, height = 70.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { onIslemeGoster = !onIslemeGoster },
                    modifier = Modifier.height(56.dp),
                ) {
                    Text(if (onIslemeGoster) "Ön işleme ✓" else "Ön işleme", color = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = {
                        if (izleniyor) {
                            kareAnalizcisi.izleniyor = false
                            izleniyor = false
                            iyiyimSoruluyor = false
                            konumTakibi.durdur()
                            val yeniOzet = kareAnalizcisi.analizci.ozet()
                            Gecmis.ekle(context, yeniOzet, acilMesajGitti)
                            ozet = yeniOzet
                        } else {
                            kareAnalizcisi.analizci.sifirla()
                            kareAnalizcisi.izleniyor = true
                            izleniyor = true
                            acilMesajGitti = false
                            acilBilgi = null
                            tehlike.sifirla()
                            if (AcilKisiler.kayitliKisiler(context).isNotEmpty()) {
                                izinIste.launch(AcilMesaj.IZINLER)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (izleniyor) KIRMIZI else YESIL,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text(if (izleniyor) "Sürüşü bitir" else "Sürüşü başlat", fontSize = 18.sp)
                }
            }
        }
        // --- "İyiyim" sorusu: tüm ekranı kaplar ---
        if (iyiyimSoruluyor) {
            IyiyimEkrani(kalanSaniye) {
                iyiyimSoruluyor = false
                acilBilgi = null
                tehlike.sifirla() // sayım baştan başlasın
            }
        }
    }

    ozet?.let { o ->
        AlertDialog(
            onDismissRequest = { ozet = null },
            confirmButton = { TextButton(onClick = { ozet = null }) { Text("Tamam") } },
            title = { Text("Yolculuk özeti") },
            text = {
                Column {
                    Text("Süre: ${f((o.sureSn / 60).toFloat(), 1)} dk")
                    Text("Ortalama PERCLOS: %${f(o.ortalamaPerclos * 100, 1)}")
                    Spacer(Modifier.height(8.dp))
                    if (o.olaylar.isEmpty()) {
                        Text("Hiç uyarı yok, iyi yolculuklar!")
                    } else {
                        for ((olay, adet) in o.olaylar) Text("${olay.mesaj}: $adet")
                    }
                }
            },
        )
    }
}

/**
 * Alarm uzun süre çalınca çıkan ekran. Sürücü geri sayım bitmeden
 * "İyiyim"e basmazsa acil kişilere mesaj gönderilir.
 */
@Composable
fun IyiyimEkrani(kalanSaniye: Int, iyiyim: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(KIRMIZI.copy(alpha = 0.92f)).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("İyi misiniz?", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Text(
            "$kalanSaniye saniye içinde yanıt vermezseniz acil kişilerinize konumunuzla birlikte mesaj gönderilecek.",
            color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Text("$kalanSaniye", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = iyiyim,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = KIRMIZI),
            modifier = Modifier.fillMaxWidth().height(96.dp),
        ) {
            Text("İYİYİM", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** Kamera izni verilmediyse gösterilen ekran. */
@Composable
fun IzinEkrani(izinIste: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Sürücünün yüzünü izleyebilmek için ön kameraya erişim izni gerekiyor.",
            color = Color.White, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = izinIste) { Text("İzin ver") }
    }
}
