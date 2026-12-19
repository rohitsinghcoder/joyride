package inc.`fun`.joyride

import android.content.Context

/** Store minutes rather than a menu index so reordering choices won't change existing settings. */
internal enum class SessionLimit(val minutes: Int) {
    TEN(10), FIFTEEN(15), THIRTY(30), SIXTY(60);

    val durationMs get() = minutes * 60_000L

    fun save(context: Context) {
        context.getSharedPreferences("setup", Context.MODE_PRIVATE).edit().putInt(KEY, minutes).apply()
    }

    companion object {
        private const val KEY = "session_limit_minutes"

        fun fromMinutes(minutes: Int) = entries.firstOrNull { it.minutes == minutes } ?: THIRTY

        fun read(context: Context) = fromMinutes(
            context.getSharedPreferences("setup", Context.MODE_PRIVATE).getInt(KEY, THIRTY.minutes)
        )
    }
}
