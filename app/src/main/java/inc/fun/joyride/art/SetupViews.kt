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
import kotlin.math.roundToInt

internal fun Context.dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
private val Context.ink get() = getColor(R.color.ink)
private val Context.muted get() = getColor(R.color.muted)
private val Context.accent get() = getColor(R.color.flick_accent)
private val coral = 0xffff895f.toInt()
private val cream = 0xfff7f6f1.toInt()
private val charcoal = 0xff191918.toInt()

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
    setTextColor(if (primary) charcoal else accent)
    background = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x28000000),
        shape(if (primary) coral else getColor(R.color.tonal), 40), null)
    setOnClickListener { tap() }
}

private fun LinearLayout.row(view: View, gap: Int = 0) {
    addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(gap) })
}

private fun LinearLayout.page() {
    orientation = LinearLayout.VERTICAL
    val pad = context.dp(20)
    setPadding(pad, context.dp(12), pad, context.dp(24))
}

private fun Context.header(menu: View? = null) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL
    addView(ImageView(context).apply { setImageResource(R.drawable.flick) }, dp(35), dp(35))
    addView(label("Flick", 28, ink, 700), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
    addView(ImageButton(context).apply {
        setImageResource(R.drawable.appearance)
        background = null
        contentDescription = "Appearance"
        setOnClickListener { (context as? MainActivity)?.appearance() }
    }, dp(48), dp(48))
    if (menu != null) addView(menu, dp(48), dp(48))
}

private fun Context.panel(dark: Boolean = false) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    val pad = dp(if (dark) 21 else 18)
    setPadding(pad, pad, pad, pad)
    background = if (dark) GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf(0xff373532.toInt(), 0xff21211f.toInt())).apply { cornerRadius = dp(29).toFloat() }
    else shape(if (getSharedPreferences("setup", Context.MODE_PRIVATE).getInt("theme", 0) == 3)
        0xff151514.toInt() else getColor(R.color.panel), 24)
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

private fun Context.preview(banner: String, caption: TextView, button: Button? = null) = panel(true).apply {
    row(LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(label(banner, 16, cream, 600), LayoutParams(0, WRAP_CONTENT, 1f))
        addView(caption)
    })
    val surface = FlickPreview(context, interactive = button == null)
    addView(surface, LinearLayout.LayoutParams(MATCH_PARENT, dp(122)).apply {
        topMargin = dp(9)
        bottomMargin = dp(9)
    })
    row(button ?: pill("Try the pointer offline") { surface.performClick() })
}

internal class WelcomeView(context: Context, next: () -> Unit) : LinearLayout(context) {
    init {
        page()
        row(context.header())
        row(context.preview("Pointer preview", context.label("On this device", 13, 0xffd4d0c8.toInt(), 500)), 12)
        row(context.title("Set up Flick"), 24)
        row(context.panel().apply {
            fact(R.drawable.account, "ChatGPT account", "Sign in with a workspace that has Skydive access.")
            fact(R.drawable.touch, "App controls", "Let Flick tap, swipe and type using Accessibility.")
            fact(R.drawable.mic, "Voice and screen", "OpenAI receives your voice and screen during a session.")
        }, 12)
        row(context.pill("Continue", tap = next).apply {
            background = context.shape(context.ink, 40)
            setTextColor(context.getColor(R.color.paper))
        }, 18)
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
            addView(ImageButton(context).apply {
                setImageResource(R.drawable.back)
                contentDescription = "Back"
                background = null
                setOnClickListener { back() }
            }, LayoutParams(context.dp(48), context.dp(48)).apply { marginStart = -context.dp(12) })
            addView(context.label(if (access) "App controls" else "Account", 25, context.ink, 700))
        })
        row(context.panel(true).apply {
            row(context.label(if (access) "Flick Controls" else "ChatGPT", 16, cream, 600))
            center.addView(FlickPreview(context), MATCH_PARENT, MATCH_PARENT)
            addView(center, LayoutParams(MATCH_PARENT, context.dp(133)))
            row(context.label(if (access) "Android Accessibility" else "Sign-in opens in your browser", 14, cream))
        }, 12)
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

internal class HomeView(context: Context, start: () -> Unit, options: (View) -> Unit, privacy: () -> Unit) :
    LinearLayout(context) {
    private val menu = ImageButton(context).apply {
        setImageResource(R.drawable.more)
        background = null
        contentDescription = context.getString(R.string.more_options)
        filterTouchesWhenObscured = true
        setOnClickListener { options(it) }
    }
    private val header = context.header(menu)
    private val status = context.label("").apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private val session = context.title("Session details")
    private val control = context.pill("Start", tap = start).apply {
        setOnLongClickListener { options(menu); true }
    }
    private val limitCaption = context.label("", 14, coral, 600).apply {
        minimumHeight = context.dp(48)
        gravity = Gravity.CENTER
        filterTouchesWhenObscured = true
        isFocusable = true
        setOnClickListener { (context as? MainActivity)?.chooseSessionLimit() }
    }
    private val stage = context.preview("Voice session", limitCaption, control)
    private val privacyAction = context.label("Privacy and controls", 16, context.accent, 600).apply {
        minimumHeight = context.dp(54)
        gravity = Gravity.CENTER
        background = context.shape(context.getColor(R.color.tonal), 36)
        filterTouchesWhenObscured = true
        setOnClickListener { privacy() }
        isFocusable = true
    }
    private val notice = context.label("", 15).apply {
        val pad = context.dp(19)
        setPadding(pad, pad, pad, pad)
        background = context.shape(context.getColor(R.color.panel), 24)
    }
    private var access: SkydiveAccessView? = null

    init {
        page()
        row(header)
        row(stage, 12)
        row(status, 12)
        row(session, 20)
        row(notice, 12)
        row(privacyAction, 16)
        row(context.label(context.getText(R.string.home_credit), 13).apply { gravity = Gravity.CENTER }, 16)
    }

    fun showAccount(signing: Boolean, finishing: Boolean, canResume: Boolean, error: String?, switch: () -> Unit) {
        listOf(stage, session, notice, status).forEach { it.visibility = GONE }
        privacyAction.visibility = if (signing) INVISIBLE else VISIBLE
        header.getChildAt(2).visibility = privacyAction.visibility
        menu.visibility = if (signing) INVISIBLE else VISIBLE
        val panel = access ?: SkydiveAccessView(context, switch).also {
            access = it
            it.gravity = Gravity.START
            addView(it, 1, LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
        }
        panel.show(signing, finishing, canResume, error)
    }

    fun show(live: Boolean, pending: Boolean, message: String, addWidget: (() -> Unit)? = null) {
        access?.let { removeView(it); access = null }
        listOf(stage, session, notice).forEach { it.visibility = VISIBLE }
        val minutes = SessionLimit.read(context).minutes
        limitCaption.text = context.getString(R.string.limit_caption, minutes)
        limitCaption.isEnabled = !live && !pending
        limitCaption.setTextColor(if (limitCaption.isEnabled) coral else cream)
        limitCaption.contentDescription = if (limitCaption.isEnabled)
            context.getString(R.string.limit_action, minutes) else limitCaption.text
        session.text = if (live) "Sharing in progress" else "Session details"
        notice.text = if (live) "Your screen and microphone are shared with OpenAI. Tap Stop to end this session."
            else "Flick can tap, swipe and type while OpenAI sees your screen and hears your voice. Close sensitive apps first."
        control.text = if (live) "Stop" else "Start"
        control.contentDescription = context.getString(if (live) R.string.stop_session else R.string.start_voice)
        control.backgroundTintList = android.content.res.ColorStateList.valueOf(if (live) 0xffffa49b.toInt() else coral)
        control.isEnabled = live || !pending
        control.isLongClickable = !live && !pending
        menu.visibility = if (live || pending) INVISIBLE else VISIBLE
        privacyAction.visibility = menu.visibility
        header.getChildAt(2).visibility = menu.visibility
        val offer = addWidget != null && !live && !pending && message.isEmpty()
        status.setOnClickListener(if (offer) OnClickListener { addWidget() } else null)
        status.isClickable = offer
        status.isFocusable = offer
        status.minimumHeight = if (offer) context.dp(48) else 0
        status.setTextColor(if (offer) context.accent else context.muted)
        status.text = if (offer) context.getString(R.string.add_widget) else message
        status.visibility = if (status.text.isEmpty()) GONE else VISIBLE
    }
}
