package ir.kharjyar.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ir.kharjyar.app.notify.Notifier
import ir.kharjyar.app.ui.AppRoot
import ir.kharjyar.app.ui.AppViewModel
import androidx.activity.viewModels

/**
 * FragmentActivity برای پشتیبانی BiometricPrompt.
 * اعلان‌ها به مقصد مناسب deep link می‌شوند؛ قفل برنامه با اعلان دور زده نمی‌شود
 * (AppRoot تا باز شدن قفل فقط صفحه قفل را نشان می‌دهد).
 */
class MainActivity : FragmentActivity() {

    private val viewModel: AppViewModel by viewModels()
    private var authenticationInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        /*
         * FLAG_SECURE: جلوی اسکرین‌شات و ضبط صفحه را می‌گیرد و پیش‌نمایش برنامه را در
         * فهرست برنامه‌های اخیر خالی می‌کند تا مبالغ لو نروند.
         * قابل خاموش کردن از تنظیمات است.
         */
        lifecycleScope.launch {
            viewModel.settings.collect { s ->
                if (s.secureScreen) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        enableEdgeToEdge()
        viewModel.onAppStart()

        // درخواست معافیت باتری یک بار و با تأخیر کوتاه تا مزاحم صفحه اول نشود؛
        // بدون آن پیامک در پس‌زمینه به گیرنده نمی‌رسد.
        lifecycleScope.launch {
            kotlinx.coroutines.delay(1_500)
            ir.kharjyar.app.core.BatteryExemption.requestOnce(applicationContext)
        }

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackground()
                Lifecycle.Event.ON_START -> {
                    viewModel.onAppForeground()
                    lifecycleScope.launch {
                        runCatching {
                            ir.kharjyar.app.core.sms.UnreadBankSmsRecovery.scanOnAppOpen(applicationContext)
                        }
                        runCatching {
                            // پیامک‌های شهروندی (جریمه/قبض/بیمه) هم که هنگام بسته‌بودن به
                            // SmsReceiver نرسیده‌اند هنگام باز شدن برنامه بازیابی می‌شوند.
                            ir.kharjyar.app.core.sms.CivicSmsRecovery.scan(applicationContext)
                        }
                    }
                }
                else -> {}
            }
        })

        val initialDest = parseDest(intent)
        setContent {
            AppRoot(
                viewModel = viewModel,
                initialDestination = initialDest,
                onRequestBiometric = { onSuccess -> showBiometricPrompt(onSuccess) },
                onRequestDeviceCredential = { onSuccess -> showBiometricPrompt(onSuccess, credentialOnly = true) }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // مقصد اعلان جدید از طریق state ویومدل به UI می‌رسد
        parseDest(intent)?.let { PendingDest.value = it }
    }

    private fun parseDest(intent: Intent?): String? {
        intent ?: return null
        intent.getStringExtra(Notifier.EXTRA_ROUTE)?.takeIf { it.isNotBlank() }?.let { return it }
        val dest = intent.getStringExtra(Notifier.EXTRA_DEST) ?: return null
        val smsId = intent.getLongExtra(Notifier.EXTRA_SMS_ID, -1)
        val txId = intent.getLongExtra(Notifier.EXTRA_TX_ID, -1)
        return when (dest) {
            Notifier.DEST_CONFIRM_TX -> if (txId > 0) "tx/$txId" else "review"
            Notifier.DEST_NEEDS_ACCOUNT -> if (smsId > 0) "accountFromSms/$smsId" else "review"
            Notifier.DEST_NEEDS_TEMPLATE -> if (smsId > 0) "template/$smsId" else "review"
            else -> null
        }
    }

    fun canUseBiometric(): Boolean {
        val bm = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** احراز هویت برای فعال‌سازی قفل یا بازکردن آن. */
    fun authenticate(onSuccess: () -> Unit) = showBiometricPrompt(onSuccess)

    private fun showBiometricPrompt(onSuccess: () -> Unit, credentialOnly: Boolean = false) {
        if (authenticationInProgress) return
        val authenticators = if (credentialOnly) BiometricManager.Authenticators.DEVICE_CREDENTIAL else
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "برای ورود، ابتدا رمز، پین یا الگوی گوشی را در تنظیمات دستگاه فعال کنید.", Toast.LENGTH_LONG).show()
            return
        }
        authenticationInProgress = true
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                authenticationInProgress = false
                onSuccess()
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                authenticationInProgress = false
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("باز کردن خرج‌یار")
            .setSubtitle("برای مشاهده اطلاعات مالی هویت خود را تأیید کنید")
            .setAllowedAuthenticators(authenticators)
            .build()
        try {
            prompt.authenticate(info)
        } catch (_: IllegalStateException) {
            authenticationInProgress = false
            Toast.makeText(this, "باز کردن پنجره احراز هویت ممکن نشد؛ دوباره تلاش کنید.", Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        /** مقصد ناوبری معلق از اعلان (وقتی Activity زنده است). */
        val PendingDest = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    }
}
