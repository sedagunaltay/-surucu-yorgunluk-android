package com.example.surucuyorgunluk

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/** Uygulamadaki ekranlar. */
enum class Ekran { ANA, ACIL_KISILER, GECMIS }

class MainActivity : ComponentActivity() {

    private var izinVar by mutableStateOf(false)

    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            izinVar = verildi
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        izinVar = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (!izinVar) izinIste.launch(Manifest.permission.CAMERA)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var ekran by rememberSaveable { mutableStateOf(Ekran.ANA) }
                when {
                    !izinVar -> IzinEkrani { izinIste.launch(Manifest.permission.CAMERA) }
                    ekran == Ekran.ACIL_KISILER -> AcilKisilerEkrani(geri = { ekran = Ekran.ANA })
                    ekran == Ekran.GECMIS -> GecmisEkrani(geri = { ekran = Ekran.ANA })
                    else -> AnaEkran(ekranAc = { ekran = it })
                }
            }
        }
    }
}
