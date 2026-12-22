package com.example.surucuyorgunluk

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors

/**
 * Ön kamera önizlemesi (CameraX PreviewView) + her kareyi analizciye gönderen
 * ImageAnalysis. Analiz ayrı bir thread'de çalışır, arayüz donmaz.
 */
@Composable
fun KameraOnizleme(analizci: ImageAnalysis.Analyzer, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val yasamDongusu = context as LifecycleOwner
    val onizlemeGorunumu = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(analizci) {
        val isParcacigi = Executors.newSingleThreadExecutor()
        val saglayiciGelecek = ProcessCameraProvider.getInstance(context)
        saglayiciGelecek.addListener({
            val saglayici = saglayiciGelecek.get()
            val onizleme = Preview.Builder().build()
            onizleme.setSurfaceProvider(onizlemeGorunumu.surfaceProvider)

            val analiz = ImageAnalysis.Builder()
                // Analiz yetişemezse eski kareleri at, hep en yenisini işle
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
            analiz.setAnalyzer(isParcacigi, analizci)

            saglayici.unbindAll()
            saglayici.bindToLifecycle(yasamDongusu, CameraSelector.DEFAULT_FRONT_CAMERA, onizleme, analiz)
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                saglayiciGelecek.get().unbindAll()
            } catch (_: Exception) {
            }
            isParcacigi.shutdown()
        }
    }

    AndroidView(factory = { onizlemeGorunumu }, modifier = modifier)
}
