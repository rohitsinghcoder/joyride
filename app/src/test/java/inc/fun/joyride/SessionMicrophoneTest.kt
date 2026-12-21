package inc.`fun`.joyride.skydive

import inc.`fun`.joyride.R
import org.junit.Assert.*
import org.junit.Test

class SessionMicrophoneTest {
    private val requests = mutableListOf<Boolean>()
    private val callbacks = mutableListOf<() -> Unit>()
    private val messages = mutableListOf<Int>()
    private val mic = SessionMicrophone({ enabled, applied ->
        requests.add(enabled)
        callbacks.add(applied)
    }, { messages.add(it) })

    @Test fun mutedStartNeverEnablesCaptureUntilUnmute() {
        mic.mute(true)
        assertEquals(R.string.connecting_muted, messages.last())
        mic.connect()
        mic.connect()
        assertTrue(requests.isEmpty())
        assertEquals(R.string.microphone_muted, messages.last())
        mic.mute(false)
        assertEquals(listOf(true), requests)
        assertEquals(R.string.microphone_muted, messages.last())
        callbacks.single()()
        assertEquals(R.string.listening, messages.last())
    }

    @Test fun unmuteDuringSetupWaitsForConnection() {
        mic.mute(true)
        mic.mute(false)
        assertEquals(R.string.connecting, messages.last())
        assertTrue(requests.isEmpty())
        mic.connect()
        assertEquals(listOf(true), requests)
    }

    @Test fun lateStartCallbackCannotOverrideMute() {
        mic.connect()
        mic.mute(true)
        assertEquals(listOf(true, false), requests)
        callbacks.first()()
        assertTrue(messages.isEmpty())
        callbacks.last()()
        assertEquals(R.string.microphone_muted, messages.last())
    }

    @Test fun resumePreservesAnEarlierMute() {
        mic.connect()
        mic.mute(true)
        mic.pause(true)
        assertFalse(mic.recordingAllowed)
        mic.mute(false)
        assertTrue(mic.muted)
        callbacks.last()()
        assertEquals(R.string.sharing_paused, messages.last())
        mic.pause(false)
        callbacks.last()()
        assertEquals(listOf(true, false, false, false), requests)
        assertEquals(R.string.microphone_muted, messages.last())
        assertFalse(mic.recordingAllowed)
    }

    @Test fun pauseOverridesStartupAndRejectsObsoleteCallbacks() {
        mic.pause(true)
        assertFalse(mic.paused)
        mic.connect()
        mic.pause(true)
        mic.pause(true)
        mic.pause(false)
        callbacks[0]()
        callbacks[1]()
        assertTrue(mic.changing)
        assertTrue(messages.isEmpty())
        assertEquals(listOf(true, false, true), requests)
        assertTrue(mic.recordingAllowed)
        callbacks.last()()
        assertFalse(mic.changing)
        assertEquals(R.string.listening, messages.last())
    }
}
