package ir.kharjyar.app.ui

import org.junit.Assert.*
import org.junit.Test

class LockSessionTest {
    @Test fun startsClosedUntilRealSettingsLoaded() {
        val s = LockSession()
        assertFalse(s.ready); assertTrue(s.locked)
        s.authenticated() // Cannot unlock while preferences are unresolved.
        assertTrue(s.locked)
        s.settingsLoaded(true, 60)
        assertTrue(s.ready); assertTrue(s.locked)
        s.background(1000); s.foreground(1100) // cancelled prompt and immediate return
        assertTrue(s.locked)
        s.authenticated(); assertFalse(s.locked)
    }
    @Test fun disabledLockOpensOnlyAfterSettingsAreRead() {
        val s = LockSession()
        assertTrue(s.locked)
        s.settingsLoaded(false, 60)
        assertTrue(s.ready); assertFalse(s.locked)
    }
    @Test fun timeoutAndImmediateLockUseMonotonicTime() {
        val s = LockSession(); s.settingsLoaded(true, 60); s.authenticated()
        s.background(1000); s.foreground(60999); assertFalse(s.locked)
        s.background(1000); s.foreground(61000); assertTrue(s.locked)
        s.authenticated(); s.settingsLoaded(true, 0)
        s.background(100000); s.foreground(100000); assertTrue(s.locked)
    }
    @Test fun deviceCredentialSuccessIsNotUndoneByCredentialActivityReturn() {
        val s = LockSession(); s.settingsLoaded(true, 0)
        s.background(100); s.authenticated(); s.foreground(200)
        assertFalse(s.locked)
        s.background(300); s.foreground(301); assertTrue(s.locked)
    }
    @Test fun readErrorFailsClosed() {
        val s = LockSession(); s.settingsLoaded(true, 60); s.authenticated()
        s.failClosed(); assertFalse(s.ready); assertTrue(s.locked)
        s.authenticated(); assertTrue(s.locked)
    }
    @Test fun updatesAndRecreationDoNotAccidentallyUnlock() {
        val s = LockSession(); s.settingsLoaded(true, 60)
        s.settingsLoaded(true, 60); assertTrue(s.locked)
        s.authenticated(); s.background(10); s.foreground(70)
        assertFalse(s.locked)
        s.background(100); s.foreground(99); assertTrue(s.locked)
    }
}
