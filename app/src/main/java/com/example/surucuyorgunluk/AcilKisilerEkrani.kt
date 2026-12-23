package com.example.surucuyorgunluk

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/**
 * Acil kişileri kaydetme ekranı. Her kullanıcı kendi sürücü adını ve
 * en fazla iki acil kişisini girer; bilgiler telefonda saklanır.
 */
@Composable
fun AcilKisilerEkrani(geri: () -> Unit) {
    val context = LocalContext.current
    var surucuAdi by remember { mutableStateOf(AcilKisiler.surucuAdi(context)) }
    val kisiler = remember { mutableStateListOf<AcilKisi>().apply { addAll(AcilKisiler.oku(context)) } }
    var bilgi by remember { mutableStateOf<Pair<String, Color>?>(null) }

    val izinIste = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { sonuc ->
        bilgi = if (sonuc[android.Manifest.permission.SEND_SMS] == true) {
            "Kaydedildi. Acil durumda bu kişilere SMS gönderilecek." to YESIL
        } else {
            "Kaydedildi, ama SMS izni verilmediği için mesaj gönderilemez." to TURUNCU
        }
    }

    BackHandler(onBack = geri)

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = geri) { Text("‹ Geri") }
                Text("Acil kişiler", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "Alarm ${Ayarlar.ACIL_BEKLEME_SURESI} saniye boyunca kesintisiz çalarsa ekranda " +
                        "\"İyiyim\" sorusu çıkar. ${Ayarlar.IYIYIM_GERI_SAYIM} saniye içinde yanıt vermezsen " +
                        "aşağıdaki kişilere konumunla birlikte otomatik SMS gönderilir.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = surucuAdi,
                onValueChange = { surucuAdi = it },
                label = { Text("Senin adın (mesajda görünür)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            kisiler.forEachIndexed { i, kisi ->
                Spacer(Modifier.height(20.dp))
                Text("${i + 1}. acil kişi", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = kisi.ad,
                    onValueChange = { kisiler[i] = kisi.copy(ad = it) },
                    label = { Text("Ad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = kisi.telefon,
                    onValueChange = { kisiler[i] = kisi.copy(telefon = it) },
                    label = { Text("Telefon (ör. 05xx xxx xx xx)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    AcilKisiler.kaydet(context, surucuAdi, kisiler.toList())
                    if (AcilKisiler.kayitliKisiler(context).isEmpty()) {
                        bilgi = "Kaydedildi. Hiç telefon numarası girilmedi." to TURUNCU
                    } else {
                        izinIste.launch(AcilMesaj.IZINLER)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Kaydet") }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    AcilKisiler.kaydet(context, surucuAdi, kisiler.toList())
                    bilgi = try {
                        val kime = AcilMesaj.gonder(context, KonumTakibi(context).enGuncelKonum(), deneme = true)
                        "Deneme mesajı gönderildi: ${kime.joinToString()}" to YESIL
                    } catch (e: Exception) {
                        "Gönderilemedi: ${e.message}" to KIRMIZI
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Deneme mesajı gönder") }

            bilgi?.let { (metin, renk) ->
                Spacer(Modifier.height(16.dp))
                Text(metin, color = renk)
            }
        }
    }
}
