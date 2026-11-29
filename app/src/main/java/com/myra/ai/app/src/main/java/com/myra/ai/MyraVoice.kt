package com.myra.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class MyraVoice(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech = TextToSpeech(context, this)
    private var lang: Locale = Locale.US

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setPitch(1.22f)
            tts.setSpeechRate(0.88f)
            tts.language = Locale.US
        }
    }

    fun speak(text: String, emotion: String = "calm") {
        val isHindi = text.any { it.code in 0x0900..0x097F }
        val newLang = if (isHindi) Locale("hi", "IN") else Locale.US
        if (newLang != lang) {
            tts.language = newLang
            lang = newLang
        }

        when (emotion.lowercase()) {
            "romantic" -> { tts.setPitch(1.30f); tts.setSpeechRate(0.82f) }
            "caring"   -> { tts.setPitch(1.15f); tts.setSpeechRate(0.85f) }
            "happy"    -> { tts.setPitch(1.30f); tts.setSpeechRate(1.00f) }
            "excited"  -> { tts.setPitch(1.38f); tts.setSpeechRate(1.08f) }
            else       -> { tts.setPitch(1.22f); tts.setSpeechRate(0.88f) }
        }

        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "myra_${System.currentTimeMillis()}")
    }

    fun stop() = tts.stop()

    fun shutdown() = tts.shutdown()
}
