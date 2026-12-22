package com.example.surucuyorgunluk

import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

val YESIL = Color(0xFF50DC50)
val SARI = Color(0xFFFFD23A)
val TURUNCU = Color(0xFFFFA500)
val KIRMIZI = Color(0xFFFF4D4D)

/**
 * Göz ve ağız konturlarını kamera görüntüsünün üstüne çizer.
 * PreviewView görüntüyü FILL_CENTER ile ekrana sığdırdığı için aynı
 * ölçek ve kaydırmayı noktalara da uyguluyoruz.
 */
@Composable
fun YuzCizimi(
    noktalar: List<PointF>?,
    goruntuGenislik: Int,
    goruntuYukseklik: Int,
    gozRengi: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        if (noktalar == null || noktalar.size < 468 || goruntuGenislik == 0) return@Canvas
        val olcek = max(size.width / goruntuGenislik, size.height / goruntuYukseklik)
        val dx = (size.width - goruntuGenislik * olcek) / 2f
        val dy = (size.height - goruntuYukseklik * olcek) / 2f
        fun nokta(i: Int) = Offset(noktalar[i].x * olcek + dx, noktalar[i].y * olcek + dy)

        val konturlar = listOf(
            Oznitelikler.SOL_GOZ_KONTUR to gozRengi,
            Oznitelikler.SAG_GOZ_KONTUR to gozRengi,
            Oznitelikler.AGIZ_KONTUR to SARI,
        )
        for ((kontur, renk) in konturlar) {
            val yol = Path()
            val ilk = nokta(kontur[0])
            yol.moveTo(ilk.x, ilk.y)
            for (i in kontur.drop(1)) {
                val p = nokta(i)
                yol.lineTo(p.x, p.y)
            }
            yol.close()
            drawPath(yol, renk, style = Stroke(width = 3.dp.toPx()))
        }
    }
}

/** Son birkaç saniyenin EAR değerlerini ve eşiği çizgi grafiği olarak çizer. */
@Composable
fun EarGrafigi(degerler: List<Float>, esik: Float?, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        val ust = 0.45f
        fun y(v: Float) = size.height * (1f - min(v, ust) / ust)
        if (esik != null) {
            drawLine(KIRMIZI, Offset(0f, y(esik)), Offset(size.width, y(esik)), strokeWidth = 2f)
        }
        if (degerler.size > 1) {
            val adim = size.width / (EAR_GECMIS_UZUNLUK - 1)
            val yol = Path()
            degerler.forEachIndexed { i, v ->
                if (i == 0) yol.moveTo(0f, y(v)) else yol.lineTo(i * adim, y(v))
            }
            drawPath(yol, YESIL, style = Stroke(width = 2.dp.toPx()))
        }
    }
}

const val EAR_GECMIS_UZUNLUK = 150

/** Sol üstteki yarı saydam bilgi paneli. */
@Composable
fun BilgiPaneli(satirlar: List<Pair<String, Color>>, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        for ((metin, renk) in satirlar) {
            Text(metin, color = renk, fontSize = 14.sp)
        }
    }
}
