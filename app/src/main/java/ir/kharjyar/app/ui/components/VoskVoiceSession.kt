package ir.kharjyar.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipInputStream
import kotlin.math.sqrt

/** Self-contained offline engine. Never starts the system recognizer or accesses the network. */
internal class VoskVoiceSession(
    private val context: Context,
    private val onLevel: (Float) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onSilence: () -> Unit
) {
    private val active = AtomicBoolean(false)
    private val handler = Handler(Looper.getMainLooper())
    private var worker: Thread? = null
    @Volatile private var recorder: AudioRecord? = null
    private fun post(action: () -> Unit) { handler.post { if (active.get()) action() } }

    fun start() {
        if (!active.compareAndSet(false, true)) return
        worker = Thread({ runSession() }, "vosk-offline-speech").also { it.start() }
    }

    @SuppressLint("MissingPermission")
    private fun runSession() {
        var audio: AudioRecord? = null
        var model: Model? = null
        var recognizer: Recognizer? = null
        try {
            post { onStatus("در حال آماده‌سازی گفتار آفلاین…") }
            val directory = prepareModel()
            if (!active.get()) return
            val loadedModel = Model(directory.absolutePath)
            model = loadedModel
            val decoder = Recognizer(loadedModel, 16000f)
            recognizer = decoder
            val bufferSize = maxOf(AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), 6400)
            val recording = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize)
            audio = recording
            if (recording.state != AudioRecord.STATE_INITIALIZED) error("microphone unavailable")
            recorder = recording
            if (!active.get()) return
            recording.startRecording()
            if (recording.recordingState != AudioRecord.RECORDSTATE_RECORDING) error("microphone unavailable")
            post { onStatus("فرمان خود را بگویید ...") }
            val samples = ShortArray(3200)
            val started = SystemClock.elapsedRealtime()
            var speechSeen = false
            var lastSpeech = started
            var previousPartial = ""
            while (active.get()) {
                val count = recording.read(samples, 0, samples.size)
                if (count <= 0) { if (active.get()) error("microphone read failed"); break }
                val sum = (0 until count).sumOf { samples[it].toDouble() * samples[it] }
                val rms = sqrt(sum / count) / 32768.0
                val level = (sqrt(rms) * 3.4).toFloat().coerceIn(0f, 1f)
                post { onLevel(level) }
                val now = SystemClock.elapsedRealtime()
                if (rms > .008) { speechSeen = true; lastSpeech = now }
                val completed = decoder.acceptWaveForm(samples, count)
                val json = if (completed) decoder.result else decoder.partialResult
                val text = JSONObject(json).optString(if (completed) "text" else "partial", "").trim().take(1000)
                if (text.isNotBlank() && text != previousPartial) {
                    previousPartial = text; speechSeen = true; lastSpeech = now; post { onPartial(text) }
                }
                if (completed && text.isNotBlank()) { post { onResult(text) }; return }
                if (!speechSeen && now - started >= VOICE_SILENCE_TIMEOUT_MS) { post { onSilence() }; return }
                if (speechSeen && now - lastSpeech >= 1500 || now - started >= 30_000) {
                    val finalText = JSONObject(decoder.finalResult).optString("text", "").trim().take(1000)
                    if (finalText.isNotBlank()) post { onResult(finalText) }
                    else post { onError("گفتار آفلاین شناسایی نشد؛ دوباره تلاش کنید.") }
                    return
                }
            }
        } catch (_: Exception) {
            post { onError("تشخیص آفلاین آماده نشد؛ می‌توانید موتور گوشی را انتخاب کنید.") }
        } finally {
            recorder = null
            runCatching { audio?.stop() }; audio?.release()
            recognizer?.close(); model?.close()
        }
    }

    private fun prepareModel(): File = synchronized(modelLock) {
        val root = File(context.filesDir, "vosk-fa-0.42")
        if (File(root, ".complete").isFile) return@synchronized root
        root.deleteRecursively()
        check(root.mkdirs())
        try {
            ZipInputStream(context.assets.open("vosk-fa-0.42.zip").buffered()).use { zip ->
                while (true) {
                    if (!active.get()) throw InterruptedException()
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.substringAfter('/', "")
                    if (name.isNotEmpty()) {
                        val target = File(root, name)
                        require(target.canonicalPath.startsWith(root.canonicalPath + File.separator))
                        if (entry.isDirectory) target.mkdirs() else {
                            target.parentFile?.mkdirs()
                            target.outputStream().buffered().use { zip.copyTo(it) }
                        }
                    }
                    zip.closeEntry()
                }
            }
            check(File(root, "am/final.mdl").isFile && File(root, "conf/model.conf").isFile)
            File(root, ".complete").writeText("0.42")
            root
        } catch (e: Exception) { root.deleteRecursively(); throw e }
    }

    companion object { private val modelLock = Any() }

    fun cancel() {
        active.set(false)
        runCatching { recorder?.stop() }
        worker?.interrupt()
    }
}
