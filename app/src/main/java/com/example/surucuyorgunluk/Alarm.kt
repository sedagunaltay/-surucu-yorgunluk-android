package com.example.surucuyorgunluk

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Sesli ve titreşimli uyarı.
 *  ALARM : hızlı, sürekli bip + titreşim
 *  UYARI : 1,5 saniyede bir kısa bip
 *  Konuşma: her yeni uyarıda telefon Türkçe bir cümle okur (Text-to-Speech)
 * Bip sesi telefonun ALARM ses seviyesiyle çalar (medya sesi kapalı olsa bile).
 */
class Alarm(context: Context) {

    private val ton: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_ALARM, 100)
    } catch (e: RuntimeException) {
        null
    }
    private val titresim: Vibrator = titresimAl(context)
    private val isleyici = Handler(Looper.getMainLooper())
    private var seviye: Seviye? = null

    private var konusmaHazir = false
    private val konusma: TextToSpeech = TextToSpeech(context) { durum ->
        if (durum == TextToSpeech.SUCCESS) {
            val sonuc = konusmaMotoru().setLanguage(Locale.forLanguageTag("tr-TR"))
            konusmaHazir = sonuc != TextToSpeech.LANG_MISSING_DATA &&
                    sonuc != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun konusmaMotoru() = konusma

    /** Verilen cümleyi sesli okur (Türkçe ses paketi yoksa sessiz kalır). */
    fun konus(metin: String) {
        if (konusmaHazir && metin.isNotBlank()) {
            konusma.speak(metin, TextToSpeech.QUEUE_FLUSH, null, "uyari")
        }
    }

    private val dongu = object : Runnable {
        override fun run() {
            when (seviye) {
                Seviye.ALARM -> {
                    ton?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 400)
                    titret(400)
                    isleyici.postDelayed(this, 500)
                }
                Seviye.UYARI -> {
                    ton?.startTone(ToneGenerator.TONE_PROP_BEEP2, 200)
                    isleyici.postDelayed(this, 1500)
                }
                else -> Unit
            }
        }
    }

    /** seviye: ALARM, UYARI veya sessiz için null */
    fun ayarla(yeni: Seviye?) {
        val s = if (yeni == Seviye.ALARM || yeni == Seviye.UYARI) yeni else null
        if (s == seviye) return
        seviye = s
        isleyici.removeCallbacks(dongu)
        if (s != null) isleyici.post(dongu) else ton?.stopTone()
    }

    fun kapat() {
        isleyici.removeCallbacks(dongu)
        ton?.release()
        konusma.stop()
        konusma.shutdown()
    }

    private fun titret(ms: Long) {
        if (!titresim.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            titresim.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            titresim.vibrate(ms)
        }
    }

    private fun titresimAl(context: Context): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(VibratorManager::class.java) as VibratorManager).defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
}
