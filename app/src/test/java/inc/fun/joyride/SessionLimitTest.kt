package inc.`fun`.joyride

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionLimitTest {
    @Test fun presetsScheduleTheRequestedTimeout() {
        val choices = mapOf(10 to 600_000L, 15 to 900_000L, 30 to 1_800_000L, 60 to 3_600_000L)
        assertEquals(choices.keys.toList(), SessionLimit.entries.map { it.minutes })
        choices.forEach { (minutes, durationMs) ->
            assertEquals(durationMs, SessionLimit.fromMinutes(minutes).durationMs)
        }
    }

    @Test fun invalidValuesFallBackToThirtyMinutes() {
        for (value in listOf(-1, 0, 1, 61, Int.MAX_VALUE)) {
            assertEquals(SessionLimit.THIRTY, SessionLimit.fromMinutes(value))
        }
    }
}
