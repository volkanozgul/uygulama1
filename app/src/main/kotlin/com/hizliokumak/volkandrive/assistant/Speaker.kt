package com.hizliokumak.volkandrive.assistant

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Türkçe sesli yanıt (cihazın kendi TTS motoru). Türkçe ses verisi yoksa sessiz kalır; yanıt yine ekranda yazar. */
class Speaker(context: Context) {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale.forLanguageTag("tr-TR"))
                ready = r != null && r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    fun speak(text: String) {
        if (ready) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "volkan_reply")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
