package ir.kharjyar.app.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kharjyar.app.data.prefs.VoiceEngine

internal const val VOICE_SILENCE_TIMEOUT_MS = 5_000L

/** The recognizer may time out early; retry only during the original five-second window. */
internal class VoiceRecognitionSession(
    private val context: android.content.Context,
    private val onLevel: (Float) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onSilence: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var active = false
    private var speechStarted = false
    private var firstReady = false
    private var deadline = 0L
    private var generation = 0
    private val silenceTimeout = Runnable { if (active && !speechStarted) { cancel(); onSilence() } }
    private val startupTimeout = Runnable { if (active && !firstReady) fail("سرویس گفتار آماده نشد؛ دوباره تلاش کنید یا تایپ کنید.") }
    private val resultTimeout = Runnable { if (active) fail("پاسخی دریافت نشد؛ برای تلاش دوباره روی میکروفون بزنید.") }

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("سرویس تبدیل گفتار به متن در دسترس نیست؛ لطفاً تایپ کنید.")
            return
        }
        onPartial("")
        active = true; speechStarted = false; firstReady = false
        deadline = SystemClock.elapsedRealtime() + VOICE_SILENCE_TIMEOUT_MS
        handler.postDelayed(startupTimeout, 10_000L)
        startAttempt()
    }
    private fun startAttempt() {
        if (!active) return
        val attempt = ++generation
        try {
            val engine = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = engine
            engine.setRecognitionListener(object : RecognitionListener {
                private fun valid() = active && attempt == generation
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!valid()) return
                    handler.removeCallbacks(startupTimeout)
                    if (!firstReady) {
                        firstReady = true
                        deadline = SystemClock.elapsedRealtime() + VOICE_SILENCE_TIMEOUT_MS
                        handler.postDelayed(silenceTimeout, VOICE_SILENCE_TIMEOUT_MS)
                    }
                    onStatus("فرمان خود را بگویید ...")
                }
                override fun onBeginningOfSpeech() {
                    if (!valid()) return
                    speechStarted = true
                    handler.removeCallbacks(silenceTimeout)
                }
                override fun onEndOfSpeech() {
                    if (!valid()) return
                    handler.removeCallbacks(startupTimeout)
                    onLevel(0f); onStatus("در حال تبدیل گفتار…")
                    handler.postDelayed(resultTimeout, 10_000L)
                }
                override fun onRmsChanged(rmsdB: Float) { if (valid() && rmsdB.isFinite()) onLevel(voiceVisualLevel(rmsdB)) }
                override fun onResults(results: Bundle?) {
                    if (!valid()) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                    if (text.isNullOrEmpty()) retryOrFinish() else { cancel(); onResult(text) }
                }
                override fun onError(error: Int) {
                    if (!valid()) return
                    if (error in setOf(SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT) && !speechStarted) {
                        retryOrFinish(); return
                    }
                    fail(when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "دسترسی میکروفون داده نشده است؛ می‌توانید تایپ کنید."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_NO_MATCH -> "گفتار شناسایی نشد؛ دوباره تلاش کنید یا تایپ کنید."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ارتباط سرویس گفتار برقرار نشد؛ دوباره تلاش کنید یا تایپ کنید."
                        else -> "تشخیص گفتار انجام نشد؛ دوباره تلاش کنید یا تایپ کنید."
                    })
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onPartialResults(partialResults: Bundle?) {
                    if (!valid()) return
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.trim().orEmpty().take(1000)
                    if (text.isNotBlank()) onPartial(text)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, VOICE_SILENCE_TIMEOUT_MS)
            }
            engine.startListening(intent)
        } catch (_: Exception) { fail("شروع تشخیص گفتار ممکن نشد؛ دوباره تلاش کنید یا تایپ کنید.") }
    }
    private fun retryOrFinish() {
        if (!active) return
        if (speechStarted) { fail("گفتار شناسایی نشد؛ دوباره تلاش کنید یا تایپ کنید."); return }
        if (!canRetrySilentVoice(speechStarted, SystemClock.elapsedRealtime(), deadline)) { cancel(); onSilence(); return }
        generation++ // Ignore late events from the previous recognizer.
        val engine = recognizer; recognizer = null
        runCatching { engine?.cancel() }; runCatching { engine?.destroy() }
        onLevel(0f)
        onPartial("")
        handler.postDelayed({ if (active && !speechStarted) startAttempt() }, 200L)
    }
    fun cancel() {
        active = false; generation++
        handler.removeCallbacksAndMessages(null)
        val engine = recognizer; recognizer = null
        runCatching { engine?.cancel() }; runCatching { engine?.destroy() }
    }
    private fun fail(message: String) { if (active) { cancel(); onError(message) } }
}

@Composable
internal fun VoiceCaptureDialog(
    onResult: (String) -> Unit,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    startEngine: VoiceEngine? = null,
    allowEngineSwitch: Boolean = true
) {
    var engine by remember { mutableStateOf(startEngine) }
    when (engine) {
        null -> AlertDialog(onDismissRequest = onDismiss, title = { Text("انتخاب روش تشخیص گفتار") },
            text = { Text("روش آفلاین Vosk آزمایشی است. موتور گوشی ممکن است به اینترنت نیاز داشته باشد.") },
            confirmButton = { TextButton(onClick = { engine = VoiceEngine.VOSK }) { Text("Vosk آفلاین") } },
            dismissButton = { TextButton(onClick = { engine = VoiceEngine.SYSTEM }) { Text("موتور گوشی") } })
        VoiceEngine.VOSK -> VoskCaptureDialog(onResult, onDismiss, onError,
            onSwitchEngine = if (allowEngineSwitch) ({ engine = VoiceEngine.SYSTEM }) else null)
        VoiceEngine.SYSTEM -> SystemVoiceCaptureDialog(onResult, onDismiss, onError,
            onSwitchEngine = if (allowEngineSwitch) ({ engine = VoiceEngine.VOSK }) else null)
    }
}

@Composable
private fun SystemVoiceCaptureDialog(onResult: (String) -> Unit, onDismiss: () -> Unit, onError: (String) -> Unit, onSwitchEngine: (() -> Unit)?) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    val latestDismiss by rememberUpdatedState(onDismiss)
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var status by remember { mutableStateOf("در حال آماده‌سازی…") }
    var level by remember { mutableFloatStateOf(0f) }
    var partialText by remember { mutableStateOf("") }
    val session = remember(context) { VoiceRecognitionSession(context, { level = it }, { status = it }, { partialText = it }, { latestResult(it) }, { latestError(it) }, { latestDismiss() }) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) granted = true else latestError("دسترسی میکروفون داده نشده است؛ می‌توانید تایپ کنید.")
    }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.RECORD_AUDIO) }
    LaunchedEffect(granted) { if (granted) session.start() }
    DisposableEffect(session, lifecycle, granted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && granted) { session.cancel(); latestDismiss() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); session.cancel() }
    }
    Dialog(onDismissRequest = { session.cancel(); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        VoiceListeningPanel(status = status, level = level, partialText = partialText, onSwitchEngine = onSwitchEngine?.let { switch -> { session.cancel(); switch() } }, onClose = { session.cancel(); onDismiss() })
    }
}

@Composable
internal fun VoiceListeningPanel(status: String, level: Float, partialText: String = "", offline: Boolean = false, onSwitchEngine: (() -> Unit)? = null, onClose: () -> Unit) {
    val skin = ir.kharjyar.app.ui.theme.LocalAppSkin.current
    val ink = skin.onBackdrop
    val badge = if (skin.dark) Color(0xFF9959A6) else Color(0xFFE7A8E3)
    val border = if (skin.dark) Color.White.copy(alpha = .28f) else Color.White.copy(alpha = .72f)
    val transition = rememberInfiniteTransition(label = "voice-wave")
    val phase by transition.animateFloat(initialValue = 0f, targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart), label = "voice-phase")
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).shadow(18.dp, RoundedCornerShape(30.dp))
        .background(Brush.linearGradient(listOf(skin.dialogColor, skin.cardColor, skin.dialogColor)), RoundedCornerShape(30.dp))
        .border(1.dp, border, RoundedCornerShape(30.dp))
        .testTag("voice-listening-panel")) {
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).testTag("voice-close")) {
            Icon(Icons.Filled.Close, contentDescription = "بستن تشخیص صوتی", tint = skin.onBackdrop)
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 46.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(58.dp).shadow(8.dp, CircleShape).background(badge, CircleShape)
                .border(1.dp, Color.White.copy(alpha = .6f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(status, color = skin.onBackdrop, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(if (offline) "موتور فعال: Vosk آفلاین" else "موتور فعال: موتور گوشی", color = ink.copy(alpha = .85f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            NeonVoiceWave(level = level, phase = phase)
            Spacer(Modifier.height(8.dp))
            if (partialText.isNotBlank()) {
                Text("متن در حال تشخیص", color = ink.copy(alpha = .7f), style = MaterialTheme.typography.labelSmall)
                Text(partialText, modifier = Modifier.fillMaxWidth().testTag("voice-partial-text"),
                    color = ink, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, maxLines = 4)
                Spacer(Modifier.height(10.dp))
            }
            Text(if (offline) "تشخیص گفتار روی گوشی و بدون اینترنت انجام می‌شود." else "گفتار ممکن است توسط سرویس گوشی و از طریق اینترنت پردازش شود.", color = skin.onBackdrop.copy(alpha = .8f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            if (onSwitchEngine != null) TextButton(onClick = onSwitchEngine) { Text(if (offline) "تغییر موقت به موتور گوشی" else "تغییر موقت به Vosk آفلاین") }
        }
    }
}

@Composable
private fun VoskCaptureDialog(onResult: (String) -> Unit, onDismiss: () -> Unit, onError: (String) -> Unit, onSwitchEngine: (() -> Unit)?) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    val latestDismiss by rememberUpdatedState(onDismiss)
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var status by remember { mutableStateOf("در حال آماده‌سازی…") }
    var level by remember { mutableFloatStateOf(0f) }
    var partialText by remember { mutableStateOf("") }
    val session = remember(context) { VoskVoiceSession(context, { level = it }, { status = it }, { partialText = it }, { latestResult(it) }, { latestError(it) }, { latestDismiss() }) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) granted = true else latestError("دسترسی میکروفون داده نشده است؛ می‌توانید تایپ کنید.")
    }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.RECORD_AUDIO) }
    LaunchedEffect(granted) { if (granted) session.start() }
    DisposableEffect(session, lifecycle, granted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && granted) { session.cancel(); latestDismiss() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); session.cancel() }
    }
    Dialog(onDismissRequest = { session.cancel(); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        VoiceListeningPanel(status = status, level = level, partialText = partialText, offline = true, onSwitchEngine = onSwitchEngine?.let { switch -> { session.cancel(); switch() } }, onClose = { session.cancel(); onDismiss() })
    }
}
