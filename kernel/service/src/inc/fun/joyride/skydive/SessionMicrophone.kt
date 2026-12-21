package inc.`fun`.joyride.skydive

import inc.`fun`.joyride.R

/** Main thread owns the controls. WebRTC reads recordingAllowed on its worker. */
internal class SessionMicrophone(
    private val record: (Boolean, () -> Unit) -> Unit,
    private val status: (Int) -> Unit
) {
    var muted = false
        private set
    var paused = false
        private set
    var changing = false
        private set
    var connected = false
        private set
    @Volatile var recordingAllowed = false
        private set
    private var revision = 0L

    fun connect() {
        if (connected) return
        connected = true
        if (muted) status(R.string.microphone_muted) else updateRecording()
    }

    fun mute(value: Boolean) {
        if (paused || muted == value) return
        muted = value
        if (connected) updateRecording()
        else status(if (value) R.string.connecting_muted else R.string.connecting)
    }

    // Pause temporarily overrides the user's mute setting, even on a rapid resume.
    fun pause(value: Boolean) {
        if (!connected || paused == value) return
        paused = value
        updateRecording()
    }

    private fun updateRecording() {
        val request = ++revision
        changing = true
        recordingAllowed = !paused && !muted
        record(recordingAllowed) {
            if (revision != request) return@record
            changing = false
            status(when {
                paused -> R.string.sharing_paused
                muted -> R.string.microphone_muted
                else -> R.string.listening
            })
        }
    }
}
