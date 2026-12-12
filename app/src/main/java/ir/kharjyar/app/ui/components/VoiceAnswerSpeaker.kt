package ir.kharjyar.app.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Only an installed offline Persian voice may read potentially sensitive answers aloud. */
internal class VoiceAnswerSpeaker(private val context: Context, private val unavailable: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var closed = false
    private var foreground = true
    private var pending: String? = null
    private var completion: (() -> Unit)? = null
    private var utterance = 0
    private fun finish() { val callback = completion; completion = null; callback?.invoke() }

    fun speak(text: String, onComplete: (() -> Unit)? = null) {
        if (closed || !foreground) { onComplete?.invoke(); return }
        completion = onComplete
        utterance++
        pending = text
        if (initialized) { speakPending(); return }
        if (engine != null) return
        try {
            engine = TextToSpeech(context.applicationContext) { status ->
                handler.post {
                    if (closed) return@post
                    val tts = engine
                    if (status != TextToSpeech.SUCCESS || tts == null) { pending = null; tts?.shutdown(); engine = null; if(foreground) unavailable(); finish(); return@post }
                    val voice = runCatching { tts.voices?.firstOrNull { it.locale.language == "fa" && !it.isNetworkConnectionRequired } }.getOrNull()
                    if (voice == null || runCatching { tts.setVoice(voice) }.getOrNull() != TextToSpeech.SUCCESS) { pending = null; tts.shutdown(); engine = null; if(foreground) unavailable(); finish(); return@post }
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) { handler.post { if (utteranceId == "voice-answer-$utterance") finish() } }
                        @Deprecated("Android callback") override fun onError(utteranceId: String?) { handler.post { if (utteranceId == "voice-answer-$utterance") finish() } }
                    })
                    initialized = true; speakPending()
                }
            }
        } catch (_: Exception) { pending = null; unavailable(); finish() }
    }
    private fun speakPending() {
        val text = pending ?: return
        pending = null
        if (engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice-answer-$utterance") != TextToSpeech.SUCCESS) { unavailable(); finish() }
    }
    fun stop() { foreground = false; pending = null; completion = null; engine?.stop() }
    fun resume() { foreground = true }
    fun close() { closed = true; pending = null; handler.removeCallbacksAndMessages(null); engine?.stop(); engine?.shutdown(); engine = null }
}

@Composable internal fun rememberVoiceAnswerSpeaker(onUnavailable: () -> Unit): VoiceAnswerSpeaker {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onUnavailable)
    val speaker = remember(context) { VoiceAnswerSpeaker(context) { callback() } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(speaker, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> when(event) { Lifecycle.Event.ON_STOP -> speaker.stop(); Lifecycle.Event.ON_START -> speaker.resume(); else -> Unit } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); speaker.close() }
    }
    return speaker
}
