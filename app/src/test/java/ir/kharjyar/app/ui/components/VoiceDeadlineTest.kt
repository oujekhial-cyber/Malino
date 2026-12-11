package ir.kharjyar.app.ui.components

import org.junit.Assert.*
import org.junit.Test

class VoiceDeadlineTest {
    @Test fun earlyTimeoutsRetryOnlyBeforeTheOriginalFiveSecondDeadline() {
        val start=1000L; val deadline=start+VOICE_SILENCE_TIMEOUT_MS
        assertTrue(canRetrySilentVoice(false,start+1_000,deadline))
        assertTrue(canRetrySilentVoice(false,start+4_999,deadline))
        assertFalse(canRetrySilentVoice(false,start+5_000,deadline))
        assertFalse(canRetrySilentVoice(true,start+4_000,deadline))
    }
}
