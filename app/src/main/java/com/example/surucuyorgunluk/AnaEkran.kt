package com.example.surucuyorgunluk

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale

private fun f(deger: Float, basamak: Int) = String.format(Locale.US, "%.${basamak}f", deger)

@Composable
fun AnaEkran() {
    val context = LocalContext.current
    var sonuc by remember { mutableStateOf(AnalizSonucu()) }
    var onIslemeGoster by remember { mutableStateOf(false) }
    val earGecmisi = remember { mutableStateListOf<Float>() }

    val kareAnalizcisi = remember {
        val anaThread = ContextCompat.getMainExecutor(context)
        KareAnalizcisi(context) { yeni ->
            anaThread.execute {
                sonuc = yeni
                // Yeni EAR değerini grafiğe ekle
                yeni.olcum?.let { earGecmisi.add(it.ear) }
                while (earGecmisi.size > EAR_GECMIS_UZUNLUK) earGecmisi.removeAt(0)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { kareAnalizcisi.kapat() }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        KameraOnizleme(kareAnalizcisi, Modifier.fillMaxSize())
        YuzCizimi(
            noktalar = sonuc.noktalar,
            goruntuGenislik = sonuc.goruntuGenislik,
            goruntuYukseklik = sonuc.goruntuYukseklik,
            gozRengi = YESIL,
            modifier = Modifier.fillMaxSize(),
        )

        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            val olcum = sonuc.olcum
            val satirlar = buildList<Pair<String, Color>> {
                if (olcum != null) {
                    add("EAR: ${f(olcum.ear, 3)}" to Color.White)
                    add("MAR: ${f(olcum.mar, 3)}" to Color.White)
                    if (olcum.pitch != null && olcum.yaw != null) {
                        add("Baş: eğim ${f(olcum.pitch, 0)}°  dönüş ${f(olcum.yaw, 0)}°" to Color.White)
                    }
                } else {
                    add("Yüz bulunamadı" to SARI)
                }
                add("${if (sonuc.geceModu) "GECE" else "GÜNDÜZ"} modu  |  FPS: ${f(sonuc.fps, 0)}" to Color.White)
            }
            BilgiPaneli(satirlar)

            Spacer(Modifier.weight(1f))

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
                EarGrafigi(earGecmisi.toList(), null, Modifier.size(width = 180.dp, height = 70.dp))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onIslemeGoster = !onIslemeGoster },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(if (onIslemeGoster) "Ön işlemeyi gizle" else "Ön işlemeyi göster", color = Color.White)
            }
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
