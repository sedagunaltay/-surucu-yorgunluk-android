package com.example.surucuyorgunluk

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.camera.core.ImageProxy

/**
 * Ön işleme adımları:
 *  1) Kamera görüntüsünü döndürme ve ayna çevirme (ön kamera)
 *  2) Ortalama parlaklık ölçümü -> gece / gündüz modu
 *  3) Gece modunda kontrast germe ve parlaklık artırma (ColorMatrix)
 */
object OnIsleme {

    /** CameraX görüntüsünü dik ve ayna görüntüsü (ön kamera) haline getirir. */
    fun duzKare(image: ImageProxy): Bitmap {
        val ham = image.toBitmap()
        val matris = Matrix().apply {
            postRotate(image.imageInfo.rotationDegrees.toFloat())
            postScale(-1f, 1f) // ön kamera: ayna görüntüsü
        }
        return Bitmap.createBitmap(ham, 0, 0, ham.width, ham.height, matris, true)
    }

    /** Görüntüyü 32x24'e küçültüp ortalama aydınlığı (0-255) hesaplar. */
    fun ortalamaParlaklik(kare: Bitmap): Float {
        val kucuk = Bitmap.createScaledBitmap(kare, 32, 24, true)
        val pikseller = IntArray(32 * 24)
        kucuk.getPixels(pikseller, 0, 32, 0, 0, 32, 24)
        var toplam = 0f
        for (p in pikseller) {
            // İnsan gözünün renklere duyarlılığına göre ağırlıklı gri değer
            toplam += 0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
        }
        return toplam / pikseller.size
    }

    /**
     * Gece modu: her renk kanalı için  yeni = eski * kontrast + parlaklık
     * Bu doğrusal dönüşüm karanlık görüntüyü açar ve kontrastı artırır.
     */
    fun geceModuUygula(kare: Bitmap): Bitmap {
        val k = Ayarlar.GECE_KONTRAST
        val b = Ayarlar.GECE_PARLAKLIK_EKLE
        val renkMatrisi = ColorMatrix(
            floatArrayOf(
                k, 0f, 0f, 0f, b,
                0f, k, 0f, 0f, b,
                0f, 0f, k, 0f, b,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        val sonuc = Bitmap.createBitmap(kare.width, kare.height, Bitmap.Config.ARGB_8888)
        val boya = Paint().apply { colorFilter = ColorMatrixColorFilter(renkMatrisi) }
        Canvas(sonuc).drawBitmap(kare, 0f, 0f, boya)
        return sonuc
    }

    /** Ekranda göstermek için küçük bir kopya. */
    fun kucukKopya(kare: Bitmap, genislik: Int = 180): Bitmap {
        val yukseklik = (kare.height * genislik.toFloat() / kare.width).toInt()
        return Bitmap.createScaledBitmap(kare, genislik, yukseklik, true)
    }
}
