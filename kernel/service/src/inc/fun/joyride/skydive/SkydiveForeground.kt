package inc.`fun`.joyride.skydive

import android.accessibilityservice.AccessibilityService
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.*
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import inc.`fun`.joyride.MainActivity
import inc.`fun`.joyride.R
import inc.`fun`.joyride.StartWidget
import inc.`fun`.joyride.SessionLimit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class SkydiveForeground : android.app.Service() {
    companion object {
        private val current = MutableStateFlow<SkydiveForeground?>(null)
        val session = current.asStateFlow()
        val active get() = current.value
        internal var lastScreenReport: String? = null
            private set
    }
    private val main = Handler(Looper.getMainLooper())
    private val timing by lazy { JSONObject(assets.open("skydive/timing.json").bufferedReader()
        .use { it.readText() }) }
    private val transport get() = timing.getJSONObject("transport")
    val handshake get() = transport.getInt("skydiveHandshakeMs")
    private val deadline = Runnable { end("Connection timed out") }
    private val start = SystemClock.elapsedRealtime()
    internal var endsAt = 0L
        private set
    private lateinit var ax: SkydiveWindows
    private lateinit var screen: Rect
    private var controls: SkydiveOverlays? = null
    private var gesture: SkydiveGesture? = null
    private var peer: SkydivePeer? = null
    private var microphone: SessionMicrophone? = null
    internal val voiceControls get() = microphone
    internal val recordingAllowed get() = microphone?.recordingAllowed == true
    internal var guide = false
        private set
    private var target: SkydiveWindows.Target? = null
    private val health = ScreenHealth()
    private var visible = true
    private var connected = false
    private var retryDelay = 100L
    private val retryWindow = Runnable { observe() }
    private var unavailableSince: Long? = null
    private var unavailableMs = 0L
    private var taps = 0
    private var delivered = 0
    private var lastWarning = -30_000L
    private var serial = 0L
    private var w = 0
    private var h = 0
    private var count = 0
    // Use the encoder clock. Main-thread delivery can batch several callbacks.
    private var secondStart = 0L
    private var inSecond = 0
    private var peak = 0
    @Volatile var generation = -1L
        private set
    private val locked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = end("Screen locked")
    }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { end(); stopSelf(); return START_NOT_STICKY }
        if (active != null) return START_NOT_STICKY
        val projection = intent?.getParcelableExtra("projection", Intent::class.java)
        val task = intent?.getStringExtra("task")
        val access = SkydiveWindows.instance
        if (access == null || task == null || projection == null) { stopSelf(); return START_NOT_STICKY }
        guide = task.isEmpty() && getSharedPreferences("setup", MODE_PRIVATE).getBoolean("guide", false)
        ax = access
        ax.dismissEndAlert()
        val manager = getSystemService(NotificationManager::class.java)!!
        manager.createNotificationChannel(NotificationChannel("session", getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, javaClass).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this, "session").setSmallIcon(R.drawable.notification_cursor)
            .setContentTitle(getString(R.string.session_active)).setContentText("Tap to stop sharing and control")
            .setContentIntent(stop).setOngoing(true).build()
        val audio = if (task.isEmpty()) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or audio)
        val limit = SessionLimit.read(this)
        endsAt = SystemClock.elapsedRealtime() + limit.durationMs
        microphone = if (task.isEmpty()) SessionMicrophone(
            record = { enabled, applied -> peer?.setRecording(enabled, applied) },
            status = { if (active === this) MainActivity.update(getString(it)) }
        ) else null
        current.value = this
        registerReceiver(locked, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
        try {
            screen = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
            controls = SkydiveOverlays(ax, timing.getJSONObject("overlay").getLong("announcementMs"))
            gesture = SkydiveGesture(ax, screen, controls!!, timing.getJSONObject("input").getLong("skydiveHoldMs"))
            MainActivity.update(getString(R.string.connecting))
            StartWidget.refresh(this)
            if (intent.getBooleanExtra("home", true)) check(ax.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME))
            peer = SkydivePeer(this, task, projection, captureSize()).also { it.start() }
            main.postDelayed(deadline, handshake.toLong())
            main.postDelayed({
                end(getString(R.string.pill_timeout, limit.minutes), timedOut = true)
            }, (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
        } catch (_: Exception) { end("Could not start screen sharing. Check app control and try again.") }
        return START_NOT_STICKY
    }

    fun connected(voice: Boolean) {
        if (active !== this) return
        main.removeCallbacks(deadline)
        connected = true
        controls?.connected(voice && microphone?.muted != true)
        if (voice) microphone?.connect() else MainActivity.update(getString(R.string.working))
        observe()
        Log.i("Joyride", "Connected in ${SystemClock.elapsedRealtime()-start} ms")
    }

    internal fun setMicrophoneMuted(value: Boolean) {
        if (active !== this) return
        val mic = microphone ?: return
        if (mic.paused || mic.muted == value) return
        if (value) controls?.dismissGreeting()
        if (mic.connected) MainActivity.update(if (value) "Muting…" else "Unmuting…")
        mic.mute(value)
    }

    internal fun setSharingPaused(value: Boolean) {
        if (active !== this) return
        val mic = microphone ?: return
        if (!mic.connected || mic.paused == value) return
        // Invalidate frames and gestures before the recording change reaches WebRTC.
        target = null
        w = 0
        h = 0
        interruptInput()
        main.removeCallbacks(retryWindow)
        unavailableSince?.let { unavailableMs += SystemClock.elapsedRealtime() - it }
        unavailableSince = null
        retryDelay = 100L
        health.resetWindow()
        controls?.targetChanged(false)
        mic.pause(value)
        MainActivity.update(if (value) "Pausing…" else "Resuming…")
        if (!value) observe()
    }

    private fun captureSize() = SkydiveVideo.captureSize(screen.width(), screen.height())

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::screen.isInitialized) observe()
    }

    internal fun visibilityChanged(value: Boolean) {
        if (visible == value) return
        visible = value
        observe()
    }

    internal fun sample(epoch: Long, black: Boolean) {
        if (active !== this || epoch != generation || !health.sample(black)) return
        // Retire pre-mask pictures and require a fresh picture after recovery.
        interruptInput()
        val now = SystemClock.elapsedRealtime()
        if (health.paused && now - lastWarning >= 30_000) {
            lastWarning = now
            Toast.makeText(this, "Flick sees black. Taps paused. Check screen sharing protection.", Toast.LENGTH_LONG).show()
        }
    }

    fun observe() {
        if (active !== this || microphone?.paused == true) return
        val bounds = ax.getSystemService(WindowManager::class.java)!!.maximumWindowMetrics.bounds
        val resized = bounds != screen
        val next = if (visible) runCatching { ax.target() }.getOrNull() else null
        // A popup or a new activity can gain focus before its accessibility root is ready.
        // There may be no second event. Retry observation only, with the same safety checks.
        if (connected && next == null) {
            if (unavailableSince == null) unavailableSince = SystemClock.elapsedRealtime()
            if (visible && !main.hasCallbacks(retryWindow)) {
                main.postDelayed(retryWindow, retryDelay)
                retryDelay = minOf(1500L, retryDelay * 2)
            }
        } else {
            main.removeCallbacks(retryWindow)
            retryDelay = 100L
            unavailableSince?.let { unavailableMs += SystemClock.elapsedRealtime() - it }
            unavailableSince = null
        }
        if (!resized && target == next) return
        health.resetWindow()
        if (resized) {
            // The gesture mapper shares this Rect. Invalidate old coordinates even
            // when the same app and focused view survive rotation.
            screen.set(bounds)
            w = 0
            h = 0
            peer?.resize(captureSize())
        }
        controls?.targetChanged(next != null)
        target = next
        interruptInput()
    }

    fun interruptInput() {
        generation = if (target == null) -1L else ++serial
        gesture?.cancel()
        peer?.interrupt()
    }

    fun frame(epoch: Long, stamp: Long, width: Int, height: Int): Boolean {
        if (active !== this || epoch != generation || epoch < 0 || health.paused) return false
        // The encoder can still have a picture from the previous orientation queued.
        if ((width > height) != (screen.width() > screen.height())) return false
        if (w != 0 && (w != width || h != height)) {
            end("Video resolution changed")
            return false
        }
        w = width
        h = height
        if (stamp - secondStart >= 1000) {
            secondStart = stamp
            inSecond = 0
        }
        peak = maxOf(peak, ++inSecond)
        if (++count == 1) Log.i("Joyride", "First picture ${w}x$h in ${SystemClock.elapsedRealtime()-start} ms")
        return true
    }

    fun dispatch(method: String, p: JSONObject, done: (Boolean) -> Unit) {
        if (active !== this || microphone?.paused == true) return done(false)
        if (method == "drag" && p.optString("phase") == "cancel") {
            gesture?.cancel(p.optLong("gesture_id", -1))
            return done(true)
        }
        observe()
        if (health.paused) return done(false)
        val window = target ?: return done(false)
        if (p.optLong("input_window", -1) != generation || w == 0) return done(false)
        try {
            if (guide) when (guideAction(method)) {
                GuideAction.BLOCK -> return done(false)
                GuideAction.POINT -> {
                    val hint = when {
                        method == "drag" -> "Swipe from here"
                        p.optString("mouse_button") == "right" -> "Touch and hold here"
                        else -> "Tap here"
                    }
                    return gesture!!.apply("skydive_cursor", p, w, h) { shown ->
                        if (shown) controls?.announce(hint)
                        // The user still has to act. Never acknowledge a suggestion as a delivered tap.
                        done(false)
                    }
                }
                GuideAction.EXPLAIN -> {
                    val hint = when {
                        method == "type_text" -> "Enter the text yourself"
                        p.optString("key").lowercase() in listOf("back","esc","escape","browser_back","browserback","alt+left") -> "Go back"
                        else -> "Use your keyboard to continue"
                    }
                    controls?.announce(hint)
                    return done(false)
                }
                GuideAction.SHOW -> Unit
            }
            // Shortcuts and typing can start an action without moving the pointer.
            if (method == "press_key" || method == "type_text") controls?.dismissGreeting()
            when (method) {
                "skydive_label" -> done(controls?.announce(p.getString("text")) == true)
                "skydive_ink" -> done(controls?.draw(p, w, h) == true)
                "type_text" -> done(SkydiveEditor.apply(ax, window, p, p.getString("text")))
                "press_key" -> done(when (p.getString("key").lowercase()) {
                    "back","esc","escape","browser_back","browserback","alt+left" ->
                        ax.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                    "spotlight" -> {
                        val home = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                        val pkg = home?.activityInfo?.packageName ?: return done(false)
                        ax.startActivity(Intent(Intent.ACTION_ALL_APPS).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        true
                    }
                    else -> SkydiveEditor.apply(ax, window, p, null)
                })
                "click" -> {
                    taps++
                    gesture!!.apply(method, p, w, h) { ok ->
                        if (ok) delivered++
                        done(ok)
                    }
                }
                else -> gesture!!.apply(method, p, w, h, done)
            }
        } catch (_: Exception) { done(false) }
    }

    fun end(reason: String? = null, timedOut: Boolean = false, accessDenied: Boolean = false) {
        if (active !== this) return
        if (connected) {
            unavailableSince?.let { unavailableMs += SystemClock.elapsedRealtime() - it }
            lastScreenReport = "Video frames ready for control · $count\n" +
                "Near-black samples · ${health.blackSamples} of ${health.samples}\n" +
                "Pauses for a black picture · ${health.pauses}\n" +
                "No eligible window · ${unavailableMs / 1000} s\n" +
                "Taps completed by Android · $delivered of $taps"
        }
        current.value = null
        ax.clearBinding()
        generation = -1
        main.removeCallbacksAndMessages(null)
        gesture?.cancel()
        unregisterReceiver(locked)
        peer?.close()
        val pillShown = try {
            timedOut && reason != null && controls?.showEndPill(reason) == true
        } catch (e: RuntimeException) {
            Log.w("Joyride", "Could not show timeout message", e)
            false
        }
        if (!pillShown) controls?.close()
        StartWidget.refresh(this)
        if (reason == null && count > 0) StartWidget.sessionCompleted(this)
        if (accessDenied) {
            MainActivity.skydiveDenied()
            // We sent the user home for startup. Don't interrupt another app
            // if they moved on while waiting for the server.
            runCatching {
                val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                val launcher = packageManager.resolveActivity(home, 0)?.activityInfo?.packageName
                if (launcher != null && ax.target()?.app == launcher) {
                    ax.startActivity(Intent(ax, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }.onFailure { Log.w("Joyride", "Could not return to Joyride") }
        } else MainActivity.update(reason.orEmpty())
        val message = reason ?: "Session ended"
        if (reason != null && !pillShown && !accessDenied) Toast.makeText(this, reason, Toast.LENGTH_SHORT).show()
        Log.i("Joyride", "$message · $count usable frames · peak $peak in one second")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    override fun onDestroy() { end(); super.onDestroy() }
}
