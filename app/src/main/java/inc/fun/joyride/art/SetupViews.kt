// Adapted for Skydroid from nOS setup. Copyright 2026 Fun Limited Liability Company.
// SPDX-License-Identifier: Apache-2.0
// Modified for Flick with local previews, permission summaries and session controls.
package inc.`fun`.joyride.art

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*
import android.widget.LinearLayout.LayoutParams
import inc.`fun`.joyride.AccessGuide
import inc.`fun`.joyride.MainActivity
import inc.`fun`.joyride.R
import inc.`fun`.joyride.SessionLimit
import inc.`fun`.joyride.skydive.SkydiveForeground
import kotlin.math.roundToInt

internal fun Context.dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
private val Context.ink get() = getColor(R.color.ink)
private val Context.muted get() = getColor(R.color.muted)
private val Context.accent get() = getColor(R.color.flick_accent)
private fun Context.shape(color: Int, radius: Int) = GradientDrawable().apply {
    cornerRadius = dp(radius).toFloat()
    setColor(color)
}

private fun Context.label(words: CharSequence, size: Int = 14, color: Int = muted, weight: Int = 400) =
    TextView(this).apply {
        text = words
        textSize = size.toFloat()
        includeFontPadding = false
        setTextColor(color)
        setLineSpacing(dp(if (size < 17) 3 else 1).toFloat(), 1f)
        typeface = Typeface.create(Typeface.DEFAULT, weight, false)
        if (size >= 20) letterSpacing = -.028f
    }

private fun Context.title(words: CharSequence) = label(words, 22, ink, 650).apply { isAccessibilityHeading = true }

private fun Context.pill(words: String, primary: Boolean = true, tap: () -> Unit) = Button(this).apply {
    text = words
    isAllCaps = false
    textSize = 16f
    letterSpacing = 0f
    typeface = Typeface.create(Typeface.DEFAULT, 600, false)
    minimumHeight = dp(54)
    setPadding(dp(16), dp(12), dp(16), dp(12))
    filterTouchesWhenObscured = true
    stateListAnimator = null
    setTextColor(if (primary) getColor(R.color.paper) else ink)
    background = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(((if (primary) getColor(R.color.paper) else ink) and 0xffffff) or 0x30000000),
        shape(if (primary) ink else getColor(R.color.tonal), 40), null)
    setOnClickListener { tap() }
}

private fun LinearLayout.row(view: View, gap: Int = 0) {
    addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(gap) })
}

private fun LinearLayout.page() {
    orientation = LinearLayout.VERTICAL
    val pad = context.dp(22)
    setPadding(pad, context.dp(24), pad, context.dp(34))
}

private fun Context.toolbarButton(icon: Int, description: String) = ImageButton(this).apply {
    setImageResource(icon)
    contentDescription = description
    scaleType = ImageView.ScaleType.CENTER
    filterTouchesWhenObscured = true
    background = android.graphics.drawable.RippleDrawable(
        android.content.res.ColorStateList.valueOf((ink and 0xffffff) or 0x24000000),
        shape(getColor(R.color.panel), 32), null)
}

private fun Context.themeButton(): ImageButton {
    val light = resources.getBoolean(R.bool.dark_bars)
    return toolbarButton(if (light) R.drawable.moon else R.drawable.sun,
        if (light) "Switch to dark theme" else "Switch to light theme").apply {
        setOnClickListener { (context as? MainActivity)?.toggleAppearance() }
        setOnLongClickListener { (context as? MainActivity)?.appearance(); true }
    }
}

private class FlickHeader(context: Context, menu: View? = null) : LinearLayout(context) {
    val themeToggle = context.themeButton()
    init {
        gravity = Gravity.CENTER_VERTICAL
        val hit = context.dp(48)
        addView(themeToggle, hit, hit)
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER
            addView(ImageView(context).apply {
                setImageResource(R.drawable.flick)
                setColorFilter(context.ink)
            }, context.dp(27), context.dp(27))
            addView(context.label("Flick", 25, context.ink, 740).apply {
                letterSpacing = -.04f
            }, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = context.dp(5) })
        }, LayoutParams(0, WRAP_CONTENT, 1f))
        addView(menu ?: Space(context), hit, hit)
    }
}

private fun Context.panel() = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    val pad = dp(18)
    setPadding(pad, pad, pad, pad)
    background = shape(getColor(R.color.panel), 23)
}

private fun LinearLayout.fact(icon: Int, title: String, detail: String) {
    val ctx = context
    if (childCount != 0) {
        addView(View(ctx).apply { setBackgroundColor(ctx.getColor(R.color.line)) },
            LinearLayout.LayoutParams(MATCH_PARENT, 1).apply {
                marginStart = ctx.dp(40)
                topMargin = ctx.dp(16)
                bottomMargin = ctx.dp(16)
            })
    }
    row(LinearLayout(ctx).apply {
        addView(ImageView(ctx).apply {
            setImageResource(icon)
            setColorFilter(ctx.accent)
        }, LayoutParams(ctx.dp(23), ctx.dp(23)).apply { topMargin = ctx.dp(2); marginEnd = ctx.dp(16) })
        addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            row(ctx.label(title, 16, ctx.ink, 600))
            row(ctx.label(detail), 4)
        }, LayoutParams(0, WRAP_CONTENT, 1f))
    })
}

internal class WelcomeView(context: Context, next: () -> Unit) : LinearLayout(context) {
    init {
        page()
        row(FlickHeader(context))
        row(context.label("Set up Flick", 29, context.ink, 670).apply {
            gravity = Gravity.CENTER
            isAccessibilityHeading = true
        }, 26)
        row(context.label("Control your phone by voice.", 15).apply { gravity = Gravity.CENTER }, 6)
        val preview = FlickPreview(context, interactive = true)
        addView(preview, LayoutParams(MATCH_PARENT, context.dp(148), 1f))
        row(context.pill("Try the pointer offline", false) { preview.performClick() })
        row(context.panel().apply {
            fact(R.drawable.account, "ChatGPT account", "Sign in with a workspace that has Skydive access.")
            fact(R.drawable.touch, "App controls", "Let Flick tap, swipe and type using Accessibility.")
            fact(R.drawable.mic, "Voice and screen", "OpenAI receives your voice and screen during a session.")
        }, 12)
        row(context.pill("Continue", tap = next), 18)
        row(context.label(context.getString(R.string.welcome_limit, SessionLimit.read(context).minutes), 13).apply {
            gravity = Gravity.CENTER
        }, 13)
    }
}

internal class SetupView(
    context: Context, access: Boolean, back: () -> Unit, private val primary: () -> Unit, skip: () -> Unit
) : LinearLayout(context) {
    private val heading = context.title("")
    private val detail = context.label("", 15).apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private val action = context.pill("", tap = primary)
    private val later = context.pill("Skip for now", false, skip)
    private val center = FrameLayout(context)

    init {
        page()
        row(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(context.toolbarButton(R.drawable.back, "Back").apply {
                setOnClickListener { back() }
            }, context.dp(48), context.dp(48))
            addView(context.label(if (access) "App controls" else "Account", 21, context.ink, 650).apply {
                gravity = Gravity.CENTER
            }, LayoutParams(0, WRAP_CONTENT, 1f))
            addView(context.themeButton(), context.dp(48), context.dp(48))
        })
        center.addView(FlickPreview(context), MATCH_PARENT, MATCH_PARENT)
        addView(center, LayoutParams(MATCH_PARENT, context.dp(133)).apply { topMargin = context.dp(12) })
        row(heading, 24)
        row(detail, 10)
        row(context.panel().apply {
            if (access) {
                fact(R.drawable.shield, "Revoke access", "Choose Privacy and controls in Flick or turn off Flick Controls in Android settings.")
                fact(R.drawable.screen, "Screen sharing", "Android asks you to confirm each session separately.")
            } else {
                fact(R.drawable.shield, "Private sign-in", "Enter your password only on OpenAI’s site. Flick stores encrypted tokens on your phone.")
                fact(R.drawable.clock, "Skydive access", "Sign-in alone doesn’t guarantee access. OpenAI checks your workspace when a session starts.")
            }
        }, 18)
        row(action, 20)
        row(later, 10)
    }

    fun showAccessHelp(retrying: Boolean, appInfo: () -> Unit, guide: () -> Unit,
                       profile: AccessGuide = AccessGuide.ANDROID) {
        detail.setTextColor(context.ink)
        detail.textSize = 17f
        val galaxy = profile != AccessGuide.ANDROID
        val artwork = center.getChildAt(0)
        val controls = context.getString(R.string.controls_name)
        if (retrying || galaxy) {
            later.background = null
            later.setTextColor(context.muted)
            later.textSize = 15f
        }
        if (retrying) {
            if (artwork is GalaxyGuideView) {
                center.removeAllViews()
                center.layoutParams.height = context.dp(133)
                center.addView(FlickPreview(context),
                    FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
            }
            val retry = if (galaxy) context.getString(R.string.galaxy_retry, controls)
                else TextUtils.expandTemplate(context.getText(R.string.retry_help), controls)
            show(context.getString(R.string.retry_title), retry,
                context.getString(R.string.open_accessibility), canSkip = true)
            action.setOnClickListener { primary() }
            later.setText(R.string.still_blocked)
            later.setOnClickListener { guide() }
        } else if (galaxy) {
            if (artwork !is GalaxyGuideView) {
                center.removeAllViews()
                center.layoutParams.height = context.dp(256)
                center.addView(GalaxyGuideView(context, profile), MATCH_PARENT, MATCH_PARENT)
            }
            show(context.getString(R.string.access_help_title), context.getString(R.string.galaxy_help, controls),
                context.getString(R.string.open_app_info), canSkip = true)
            action.setOnClickListener { appInfo() }
            later.setText(R.string.open_accessibility)
            later.setOnClickListener { primary() }
        } else {
            show(context.getString(R.string.access_help_title), context.getText(R.string.access_help),
                context.getString(R.string.open_accessibility), canSkip = true)
        }
    }

    fun show(title: String, body: CharSequence, button: String, canSkip: Boolean = false, busy: Boolean = false) {
        heading.text = title
        detail.text = body
        action.text = button
        action.isEnabled = !busy
        action.alpha = if (busy) .6f else 1f
        later.visibility = if (canSkip) VISIBLE else GONE
    }
}

/** Account selection after the service rejects a session. */
private class SkydiveAccessView(context: Context, switch: () -> Unit) :
    LinearLayout(context) {
    private val title = context.title("")
    private val detail = context.label("").apply {
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        setLinkTextColor(context.accent)
        movementMethod = LinkMovementMethod.getInstance()
    }
    private val action = context.pill(context.getString(R.string.switch_account), tap = switch)

    init {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, context.dp(24), 0, context.dp(24))
        row(context.panel().apply { fact(R.drawable.account, "ChatGPT", "Skydive access required") })
        row(title, 16)
        addView(detail, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(10) })
        addView(action, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            topMargin = context.dp(24)
            action.setPadding(context.dp(28), context.dp(12), context.dp(28), context.dp(12))
        })
    }

    fun show(signing: Boolean, finishing: Boolean, canResume: Boolean, error: String?) {
        title.setText(if (signing) R.string.switch_account else R.string.skydive_access_title)
        detail.text = when {
            signing && !finishing -> "Finish sign-in in your browser, then return here."
            signing || !error.isNullOrEmpty() -> error
            else -> context.getText(R.string.skydive_access_detail)
        }
        detail.visibility = if (detail.text.isEmpty()) GONE else VISIBLE
        action.text = when {
            finishing -> "Finishing sign-in…"
            !signing -> context.getString(R.string.switch_account)
            canResume -> "Continue sign-in"
            else -> "Opening sign-in…"
        }
        action.isEnabled = !signing || canResume
        action.alpha = if (action.isEnabled) 1f else .6f
    }
}

private fun Context.settingRow(icon: Int, name: String, value: TextView? = null, action: () -> Unit) =
    LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(71)
        setPadding(dp(16), dp(8), dp(16), dp(8))
        isFocusable = true
        filterTouchesWhenObscured = true
        background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf((ink and 0xffffff) or 0x18000000), null, shape(ink, 14))
        addView(ImageView(context).apply {
            setImageResource(icon)
            setPadding(dp(9), dp(9), dp(9), dp(9))
            background = shape(getColor(R.color.paper), 20)
        }, dp(39), dp(39))
        addView(label(name, 16, ink, 550), LayoutParams(0, WRAP_CONTENT, 1f).apply {
            marginStart = dp(14)
            marginEnd = dp(6)
        })
        if (value != null) addView(value)
        addView(ImageView(context).apply { setImageResource(R.drawable.next) },
            LayoutParams(dp(18), dp(18)).apply { marginStart = dp(8) })
        setOnClickListener { action() }
    }

internal class HomeView(context: Context, start: () -> Unit, options: (View) -> Unit, privacy: () -> Unit) :
    LinearLayout(context) {
    private val menu = context.toolbarButton(R.drawable.more, context.getString(R.string.more_options)).apply {
        setOnClickListener { options(it) }
    }
    private val header = FlickHeader(context, menu)
    private val title = context.label("Voice session", 30, context.ink, 660).apply {
        gravity = Gravity.CENTER
        isAccessibilityHeading = true
    }
    private val status = context.label("", 15, context.muted, 450).apply {
        gravity = Gravity.CENTER
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        compoundDrawablePadding = context.dp(8)
    }
    private val countdown = Chronometer(context).apply {
        isCountDown = true
        format = "%s remaining"
        gravity = Gravity.CENTER
        textSize = 15f
        setTextColor(context.muted)
        fontFeatureSettings = "tnum"
        visibility = GONE
    }
    private val stage = InkControl(context, start) { options(menu) }
    private val limitCaption = context.label("", 15, context.muted, 450)
    private val limit = context.settingRow(R.drawable.clock, context.getString(R.string.session_limit), limitCaption) {
        (context as? MainActivity)?.chooseSessionLimit()
    }
    private val privacyAction = context.settingRow(R.drawable.shield, "Privacy and controls", action = privacy)
    private val divider = View(context).apply { setBackgroundColor(context.getColor(R.color.line)) }
    private val settings = LinearLayout(context).apply {
        orientation = VERTICAL
        background = context.shape(context.getColor(R.color.panel), 26)
        row(limit)
        addView(divider, LayoutParams(MATCH_PARENT, 1).apply {
            marginStart = context.dp(69)
            marginEnd = context.dp(18)
        })
        row(privacyAction)
    }
    private val sessionActions = LinearLayout(context).apply {
        orientation = VERTICAL
        visibility = GONE
        background = context.shape(context.getColor(R.color.panel), 26)
    }

    private fun showActions(session: SkydiveForeground?) {
        sessionActions.removeAllViews()
        val mic = session?.voiceControls
        sessionActions.visibility = if (mic == null) GONE else VISIBLE
        if (session == null || mic == null) return
        val muted = mic.muted
        val paused = mic.paused
        if (!paused) {
            val title = if (muted) R.string.unmute_microphone else R.string.mute_microphone
            sessionActions.row(context.settingRow(R.drawable.mic, context.getString(title)) {
                session.setMicrophoneMuted(!muted)
            })
        }
        if (mic.connected) {
            if (!paused) sessionActions.addView(View(context).apply {
                setBackgroundColor(context.getColor(R.color.line))
            }, LayoutParams(MATCH_PARENT, 1).apply {
                marginStart = context.dp(69)
                marginEnd = context.dp(18)
            })
            val title = if (paused) R.string.resume_sharing else R.string.pause_sharing
            sessionActions.row(context.settingRow(R.drawable.screen, context.getString(title)) {
                session.setSharingPaused(!paused)
            })
        }
    }

    private val notice = context.label("", 13).apply {
        gravity = Gravity.CENTER
        setPadding(context.dp(18), 0, context.dp(18), 0)
        setLineSpacing(context.dp(4).toFloat(), 1f)
    }
    private val offer = context.label(context.getText(R.string.add_widget), 15, context.ink, 600).apply {
        minimumHeight = context.dp(48)
        gravity = Gravity.CENTER
        visibility = GONE
    }
    private val hero = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        row(stage)
        row(title, 12)
        addView(status, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = context.dp(7) })
        row(countdown, 5)
    }
    private var access: SkydiveAccessView? = null

    init {
        page()
        row(header)
        addView(hero, LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f).apply {
            topMargin = context.dp(20)
            bottomMargin = context.dp(10)
        })
        row(settings)
        row(sessionActions)
        row(notice, 18)
        row(offer, 10)
    }

    fun showAccount(signing: Boolean, finishing: Boolean, canResume: Boolean, error: String?, switch: () -> Unit) {
        countdown.stop()
        listOf(hero, limit, notice, offer, divider, sessionActions).forEach { it.visibility = GONE }
        settings.visibility = if (signing) INVISIBLE else VISIBLE
        privacyAction.visibility = settings.visibility
        header.themeToggle.visibility = privacyAction.visibility
        menu.visibility = privacyAction.visibility
        val panel = access ?: SkydiveAccessView(context, switch).also {
            access = it
            it.gravity = Gravity.CENTER_VERTICAL
            addView(it, 1, LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
        }
        panel.show(signing, finishing, canResume, error)
    }

    fun show(live: Boolean, pending: Boolean, message: String, addWidget: (() -> Unit)? = null) {
        access?.let { removeView(it); access = null }
        listOf(hero, limit, notice).forEach { it.visibility = VISIBLE }
        val session = if (live) SkydiveForeground.active else null
        val mic = session?.voiceControls
        val paused = mic?.paused == true
        showActions(session)
        settings.visibility = if (live) GONE else VISIBLE
        val minutes = SessionLimit.read(context).minutes
        limitCaption.text = context.getString(R.string.limit_caption, minutes)
        val idle = !live && !pending
        limit.isEnabled = idle
        limit.alpha = if (idle) 1f else .6f
        limit.contentDescription = if (idle) context.getString(R.string.limit_action, minutes)
            else "Session limit, $minutes minutes"
        title.text = when {
            paused && mic.changing -> "Pausing sharing…"
            paused -> "Sharing paused"
            session?.guide == true -> "Guide mode"
            live -> "Sharing in progress"
            else -> "Voice session"
        }
        status.text = message.ifEmpty { if (live) "Microphone on" else if (pending) "Preparing…" else "Microphone off" }
        val dot = context.dp(7)
        status.setCompoundDrawablesRelative(GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (live && !paused) context.getColor(R.color.stop) else context.muted)
            setBounds(0, 0, dot, dot)
        }, null, null, null)
        val end = session?.endsAt
        if (live && end != null) {
            countdown.base = end
            countdown.visibility = VISIBLE
            countdown.start()
        } else {
            countdown.stop()
            countdown.visibility = GONE
        }
        stage.show(live, pending)
        notice.text = when {
            !live -> "Flick shares your screen and voice with OpenAI only during a session."
            paused && mic.muted -> "The timer keeps running. Your microphone will stay muted when you resume."
            paused -> "The timer keeps running. Resuming will share your screen and microphone again."
            mic?.muted == true -> "Your screen is still shared with OpenAI. Tap Stop to end sharing."
            session?.guide == true -> "Flick points and you tap. Your screen and voice are shared with OpenAI."
            else -> "Your screen and microphone are shared with OpenAI. Tap Stop to end sharing."
        }
        menu.visibility = if (idle) VISIBLE else INVISIBLE
        header.themeToggle.visibility = menu.visibility
        privacyAction.visibility = if (idle) VISIBLE else GONE
        divider.visibility = privacyAction.visibility
        offer.visibility = if (idle && addWidget != null && message.isEmpty()) VISIBLE else GONE
        offer.setOnClickListener { addWidget?.invoke() }
    }
}
