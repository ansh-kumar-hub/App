package com.anssh.study
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

// ALPHA's voice: Android's built-in text-to-speech (works offline if a voice is installed)
object Voice {
    fun say(ctx: Context, text: String, done: () -> Unit = {}) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(ctx.applicationContext) { st ->
            val t = tts
            if (st == TextToSpeech.SUCCESS && t != null) {
                t.setLanguage(Locale.US)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { t.shutdown(); done() }
                    override fun onError(id: String?) { t.shutdown(); done() }
                })
                t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alpha")
            } else { done() }
        }
    }
}
