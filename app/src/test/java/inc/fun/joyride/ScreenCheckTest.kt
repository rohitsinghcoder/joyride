package inc.`fun`.joyride.skydive

import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class ScreenCheckTest {
    @Test fun ignoresPaddingBarsAndSmallCursorButDetectsDarkUi() {
        val stride = 80
        val y = ByteBuffer.wrap(ByteArray(stride * 96) { i ->
            if (i / stride in 8..87 && i % stride < 64) 16 else -1
        })
        assertTrue(ScreenCheck.black(y, stride))
        for (i in 0..19) y.put(32 * stride + i, 235.toByte())
        assertTrue(ScreenCheck.black(y, stride))
        for (i in 0..40) y.put(65 * stride + i, 32)
        assertFalse(ScreenCheck.black(y, stride))
    }

    @Test fun transitionsAndUnrelatedWindowsDoNotCombine() {
        val health = ScreenHealth()
        assertFalse(health.sample(true))
        assertFalse(health.sample(false))
        assertFalse(health.sample(true))
        health.resetWindow()
        assertFalse(health.sample(true))
        assertFalse(health.paused)
        assertTrue(health.sample(true))
        assertTrue(health.paused)
        assertFalse(health.sample(true))
        assertTrue(health.sample(false))
        assertFalse(health.paused)
        assertEquals(7, health.samples)
        assertEquals(5, health.blackSamples)
        assertEquals(1, health.pauses)
    }
}
