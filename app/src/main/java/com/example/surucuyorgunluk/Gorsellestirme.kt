package com.example.surucuyorgunluk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val YESIL = Color(0xFF50DC50)
val SARI = Color(0xFFFFD23A)
val TURUNCU = Color(0xFFFFA500)
val KIRMIZI = Color(0xFFFF4D4D)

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
