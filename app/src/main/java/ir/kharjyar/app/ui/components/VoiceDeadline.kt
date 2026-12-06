package ir.kharjyar.app.ui.components

/** A retry never extends the original listening window and never restarts after speech begins. */
internal fun canRetrySilentVoice(speechStarted: Boolean, nowMillis: Long, deadlineMillis: Long): Boolean =
    !speechStarted && nowMillis < deadlineMillis
