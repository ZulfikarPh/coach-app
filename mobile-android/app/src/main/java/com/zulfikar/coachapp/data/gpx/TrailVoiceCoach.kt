package com.zulfikar.coachapp.data.gpx

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class TrailVoiceCoach(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    var isEnabled: Boolean = true

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val idLocale = Locale.forLanguageTag("id-ID")
            val result = tts?.setLanguage(idLocale)
            isReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!isReady) {
                tts?.setLanguage(Locale.getDefault())
                isReady = true
            }
            tts?.setSpeechRate(0.95f)
        }
    }

    fun speak(message: String, flush: Boolean = false) {
        if (!isEnabled || !isReady || message.isBlank()) return
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(message, mode, null, System.currentTimeMillis().toString())
    }

    fun announceKmSplit(km: Int, paceSecPerKm: Int, elevM: Int, remainingKm: Double) {
        val paceMin = paceSecPerKm / 60
        val paceRem = paceSecPerKm % 60
        val remStr = String.format(Locale.US, "%.1f", remainingKm.coerceAtLeast(0.0))
        speak("Kilometer $km. Pace $paceMin menit $paceRem detik per kilometer. Elevasi $elevM meter. Sisa jarak $remStr kilometer.")
    }

    fun announceOffRoute(distanceMeters: Int) {
        speak("Perhatian, Anda melenceng sekitar $distanceMeters meter dari jalur rute.", flush = true)
    }

    fun announceNutrition(note: String = "Waktunya minum dan isi ulang energi.") {
        speak(note)
    }

    fun announceSteepClimb(gradientPct: Int) {
        speak("Tanjakan di depan, gradien sekitar $gradientPct persen. Jaga ritme dan napas.")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}

