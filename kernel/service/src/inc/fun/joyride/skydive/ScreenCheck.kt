package inc.`fun`.joyride.skydive

import org.webrtc.VideoFrame
import java.nio.ByteBuffer

/** Inspect a small grid of brightness values on the capture thread. Keep only the result. */
internal object ScreenCheck {
    private const val WIDTH = 64
    private const val HEIGHT = 96

    fun black(buffer: VideoFrame.Buffer): Boolean? {
        val small = buffer.cropAndScale(0, 0, buffer.width, buffer.height, WIDTH, HEIGHT)
        try {
            val yuv = small.toI420() ?: return null
            try {
                return black(yuv.dataY, yuv.strideY)
            } finally { yuv.release() }
        } finally { small.release() }
    }

    fun black(y: ByteBuffer, stride: Int): Boolean {
        // Ignore system bars and allow a small cursor over an otherwise black projection.
        // Limited-range YUV represents black as 16. A dark UI still has text and controls.
        var lit = 0
        for (row in 8 until HEIGHT - 8) for (col in 0 until WIDTH) {
            if ((y.get(row * stride + col).toInt() and 255) > 20 && ++lit > 32) return false
        }
        return true
    }
}

/** Main thread. A short black transition should not interrupt a gesture. */
internal class ScreenHealth {
    private var streak = 0
    var samples = 0
        private set
    var blackSamples = 0
        private set
    var pauses = 0
        private set
    val paused get() = streak >= 2

    fun resetWindow() { streak = 0 }

    fun sample(black: Boolean): Boolean {
        val previous = paused
        samples++
        if (black) {
            blackSamples++
            streak++
        } else streak = 0
        if (!previous && paused) pauses++
        return paused != previous
    }
}
