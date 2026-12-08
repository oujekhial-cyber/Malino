package ir.kharjyar.app.ui

/** Session state starts closed until persisted security settings are actually loaded. */
internal class LockSession {
    var ready = false
        private set
    var locked = true
        private set
    private var enabled = true
    private var timeoutSeconds = 0
    private var backgroundedAt: Long? = null

    fun settingsLoaded(lockEnabled: Boolean, timeout: Int) {
        enabled = lockEnabled
        timeoutSeconds = timeout.coerceAtLeast(0)
        if (!ready) {
            locked = lockEnabled
            ready = true
        }
    }

    fun failClosed() {
        ready = false
        locked = true
    }

    fun background(now: Long) { backgroundedAt = now }

    fun foreground(now: Long) {
        val since = backgroundedAt
        if (enabled && since != null && (now < since || now - since >= timeoutSeconds * 1000L)) {
            locked = true
        }
        backgroundedAt = null
    }

    /** This is called only from the system's successful authentication callback. */
    fun authenticated() {
        if (ready && enabled && locked) {
            locked = false
            // Device credential UI may stop the activity; the successful result starts
            // a new session and must not be immediately invalidated by that same stop.
            backgroundedAt = null
        }
    }
}
