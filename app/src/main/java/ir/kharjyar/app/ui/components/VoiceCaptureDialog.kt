package ir.kharjyar.app.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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

internal const val VOICE_SILENCE_TIMEOUT_MS = 3_000L

/** A single, explicitly started session; late callbacks are ignored after cancellation. */
internal class VoiceRecognitionSession(
    private val context: android.content.Context,
    private val onLevel: (Float) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) : RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var active = false
    private var speechStarted = false
    private val silenceTimeout = Runnable {
        if (active && !speechStarted) fail("صدایی دریافت نشد؛ برای تلاش دوباره روی میکروفون بزنید.")
    }
    private val startupTimeout = Runnable { if (active) fail("سرویس گفتار آماده نشد؛ دوباره تلاش کنید یا تایپ کنید.") }
    private val resultTimeout = Runnable { if (active) fail("پاسخی دریافت نشد؛ برای تلاش دوباره روی میکروفون بزنید.") }

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("سرویس تبدیل گفتار به متن در دسترس نیست؛ لطفاً تایپ کنید.")
            return
        }
        active = true
        try {
            val engine = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = engine
            engine.setRecognitionListener(this)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, VOICE_SILENCE_TIMEOUT_MS)
            }
            handler.postDelayed(startupTimeout, 10_000L)
            engine.startListening(intent)
        } catch (_: Exception) { fail("شروع تشخیص گفتار ممکن نشد؛ دوباره تلاش کنید یا تایپ کنید.") }
    }
    fun cancel() {
        active = false
        handler.removeCallbacksAndMessages(null)
        val engine = recognizer
        recognizer = null
        runCatching { engine?.cancel() }
        runCatching { engine?.destroy() }
    }
    private fun fail(message: String) { if (active) { cancel(); onError(message) } }
    override fun onReadyForSpeech(params: Bundle?) {
        if (!active) return
        handler.removeCallbacks(startupTimeout)
        onStatus("در حال گوش دادن…")
        handler.postDelayed(silenceTimeout, VOICE_SILENCE_TIMEOUT_MS)
    }
    override fun onBeginningOfSpeech() {
        if (!active) return
        speechStarted = true
        handler.removeCallbacks(silenceTimeout)
    }
    override fun onEndOfSpeech() {
        if (!active) return
        handler.removeCallbacks(silenceTimeout)
        handler.removeCallbacks(startupTimeout)
        onLevel(0f)
        onStatus("در حال تبدیل گفتار…")
        handler.postDelayed(resultTimeout, 10_000L)
    }
    override fun onRmsChanged(rmsdB: Float) { if (active) onLevel(((rmsdB + 2f) / 12f).coerceIn(0f, 1f)) }
    override fun onResults(results: Bundle?) {
        if (!active) return
        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
        if (text.isNullOrEmpty()) fail("گفتار شناسایی نشد؛ دوباره تلاش کنید یا تایپ کنید.")
        else { cancel(); onResult(text) }
    }
    override fun onError(error: Int) {
        fail(when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "دسترسی میکروفون داده نشده است؛ می‌توانید تایپ کنید."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_NO_MATCH -> "صدایی شناسایی نشد؛ برای تلاش دوباره روی میکروفون بزنید."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ارتباط سرویس گفتار برقرار نشد؛ دوباره تلاش کنید یا تایپ کنید."
            else -> "تشخیص گفتار انجام نشد؛ دوباره تلاش کنید یا تایپ کنید."
        })
    }
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}

@Composable
internal fun VoiceCaptureDialog(onResult: (String) -> Unit, onDismiss: () -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestResult by rememberUpdatedState(onResult)
    val latestError by rememberUpdatedState(onError)
    val latestDismiss by rememberUpdatedState(onDismiss)
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var status by remember { mutableStateOf("در حال آماده‌سازی…") }
    var level by remember { mutableFloatStateOf(0f) }
    val session = remember(context) { VoiceRecognitionSession(context, { level = it }, { status = it }, { latestResult(it) }, { latestError(it) }) }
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
        VoiceListeningPanel(status = status, level = level, onClose = { session.cancel(); onDismiss() })
    }
}

@Composable
internal fun VoiceListeningPanel(status: String, level: Float, onClose: () -> Unit) {
    val cyan = Color(0xFF00DDFE)
    val violet = Color(0xFF8B30FF)
    val transition = rememberInfiniteTransition(label = "voice-wave")
    val pulse by transition.animateFloat(initialValue = .2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "voice-pulse")
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).shadow(14.dp, RoundedCornerShape(30.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF03132B), Color(0xFF050B23))), RoundedCornerShape(30.dp))
        .border(2.dp, Brush.linearGradient(listOf(cyan, Color(0xFF147BFF), violet)), RoundedCornerShape(30.dp))
        .testTag("voice-listening-panel")) {
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).testTag("voice-close")) {
            Icon(Icons.Filled.Close, contentDescription = "بستن تشخیص صوتی", tint = Color.White)
        }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 46.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(110.dp).shadow(12.dp, CircleShape).background(Color(0xFF061836), CircleShape)
                .border(5.dp, Brush.linearGradient(listOf(cyan, Color(0xFF306FFF), violet)), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(58.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(status, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.height(62.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val heights = listOf(.16f,.26f,.4f,.55f,.75f,.52f,.68f,.9f,1f,.82f,.6f,.46f,.7f,.52f,.32f,.18f)
                heights.forEachIndexed { index, peak ->
                    val energy = (.23f + .34f * pulse + .43f * level).coerceIn(.2f, 1f)
                    Box(Modifier.width(7.dp).height((8 + 48 * peak * energy).dp)
                        .background(Brush.verticalGradient(listOf(if (index < 7) cyan else violet, if (index < 7) Color(0xFF117DFF) else Color(0xFFE123FF))), CircleShape))
                }
            }
            Text("اگر تا ۳ ثانیه صحبت نکنید، برای تلاش دوباره روی میکروفون بزنید.", color = Color(0xFFBBD1F5), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            Text("گفتار ممکن است توسط سرویس گوشی و از طریق اینترنت پردازش شود.", color = Color(0xFFBBD1F5), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}
