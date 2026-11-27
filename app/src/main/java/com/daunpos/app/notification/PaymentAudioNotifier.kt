package com.daunpos.app.notification

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Offline Indonesian Text-to-Speech (TTS) + chime notifier for incoming QRIS/Transfer payments.
 */
object PaymentAudioNotifier {
    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady: Boolean = false
    @Volatile
    private var pendingSpeech: String? = null

    fun ensureInitialized(context: Context) {
        if (tts != null) return
        synchronized(this) {
            if (tts != null) return
            val appCtx = context.applicationContext
            tts = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale("id", "ID"))
                    isReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!isReady) {
                        tts?.setLanguage(Locale.getDefault())
                        isReady = true
                    }
                    tts?.setSpeechRate(1.02f)
                    val queued = pendingSpeech
                    pendingSpeech = null
                    if (!queued.isNullOrBlank()) {
                        speakNow(queued)
                    }
                } else {
                    isReady = false
                    tts = null
                }
            }
        }
    }

    fun playChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { tone.release() }
            }, 400L)
        }
    }

    fun announcePayment(context: Context, amount: Int, bankName: String = "") {
        ensureInitialized(context)
        playChime()
        val formatted = java.text.NumberFormat.getNumberInstance(Locale("id", "ID")).format(amount)
        val source = if (bankName.isNotBlank() && !bankName.equals("Bank / E-Wallet", ignoreCase = true)) {
            "dari $bankName "
        } else ""
        val speech = "Pembayaran masuk ${source}sebesar $formatted rupiah."
        speak(context, speech)
    }

    fun testSpeak(context: Context) {
        ensureInitialized(context)
        playChime()
        speak(context, "Tes suara DaunPOS. Pembayaran QRIS masuk sebesar dua puluh ribu rupiah.")
    }

    private fun speak(context: Context, message: String) {
        if (tts != null && isReady) {
            speakNow(message)
        } else {
            // Antrekan pesan agar langsung dibacakan begitu OnInitListener selesai (tanpa race 600ms)
            pendingSpeech = message
            ensureInitialized(context)
        }
    }

    private fun speakNow(message: String) {
        runCatching {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "daunpos_pay_${System.currentTimeMillis()}")
        }
    }
}
