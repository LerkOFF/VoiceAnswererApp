package ru.babushkaneyro.voiceanswerer.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class TtsSpeaker(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var initialized = false

    fun init(onReady: () -> Unit) {
        if (tts != null) {
            onReady()
            return
        }
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("ru")
                initialized = true
                onReady()
            }
        }
    }

    fun speak(text: String, onDone: () -> Unit, onError: (Throwable) -> Unit) {
        if (!initialized || tts == null) {
            onError(IllegalStateException("TTS not ready"))
            return
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                onDone()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onError(Exception("TTS error"))
            }
        })
        val ok = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "utterance") == TextToSpeech.SUCCESS
        if (!ok) {
            onError(Exception("TTS speak failed"))
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
    }
}
