package inc.`fun`.joyride.art

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import inc.`fun`.joyride.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Keep the waveform decorative. Only the central button can begin a session. */
internal class InkControl(context: Context, start: () -> Unit, options: () -> Unit) : FrameLayout(context) {
    private val ink = context.getColor(R.color.ink)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = resources.displayMetrics.density
        color = ink
    }
    private var live = false
    private var phase = 0f
    private val breath = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2300
        repeatCount = ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }
    private val button = Button(context).apply {
        isAllCaps = false
        textSize = 17f
        letterSpacing = -.01f
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
        includeFontPadding = false
        gravity = Gravity.CENTER
        compoundDrawablePadding = context.dp(8)
        filterTouchesWhenObscured = true
        stateListAnimator = null
        setPadding(0, 0, 0, 0)
        setOnClickListener { start() }
        setOnLongClickListener { options(); true }
    }

    init {
        setWillNotDraw(false)
        addView(button, LayoutParams(0, 0, Gravity.CENTER))
        show(false, false)
    }

    fun show(active: Boolean, pending: Boolean) {
        button.isEnabled = active || !pending
        button.isLongClickable = !active && !pending
        button.alpha = if (button.isEnabled) 1f else .58f
        if (live == active && button.text.isNotEmpty()) return
        live = active
        val face = if (active) context.getColor(R.color.stop) else ink
        val textColor = if (active) Color.WHITE else context.getColor(R.color.paper)
        val icon = requireNotNull(context.getDrawable(if (active) R.drawable.stop else R.drawable.mic)).mutate()
        val size = context.dp(36)
        icon.setBounds(0, 0, size, size)
        icon.setTint(textColor)
        button.setCompoundDrawables(null, icon, null, null)
        button.text = if (active) "Stop" else "Start"
        button.setTextColor(textColor)
        button.contentDescription = context.getString(if (active) R.string.stop_session else R.string.start_voice)
        button.background = RippleDrawable(ColorStateList.valueOf((textColor and 0xffffff) or 0x44000000),
            GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(face) }, null)
        animateRings(isShown && isAttachedToWindow)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = resolveSize(min(w, context.dp(334)), heightMeasureSpec)
        val diameter = (min(w, h) * .487f).roundToInt().coerceAtMost(context.dp(188))
        val exact = MeasureSpec.makeMeasureSpec(diameter, MeasureSpec.EXACTLY)
        // TextView anchors a compound drawable to its padding, even with centered text.
        val group = button.compoundDrawables[1].bounds.height() + button.compoundDrawablePadding + button.lineHeight
        val pad = ((diameter - group) / 2).coerceAtLeast(0)
        if (button.paddingTop != pad) button.setPadding(0, pad, 0, pad)
        button.measure(exact, exact)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val r = button.measuredWidth / 2f
        val d = resources.displayMetrics.density
        val cx = width / 2f
        val cy = height / 2f
        pen.strokeWidth = d
        pen.alpha = if (live) 62 else 30
        canvas.drawCircle(cx, cy, r * 1.105f, pen)
        // A quiet waveform around the microphone. No audio is sampled.
        pen.strokeWidth = 2.1f * d
        val t = phase * 2.0 * Math.PI
        val inner = r * 1.28f
        for (i in 0 until 120) {
            val angle = i * Math.PI / 60
            val x = cos(angle).toFloat()
            val y = sin(angle).toFloat()
            val envelope = .2f + .8f * x * x
            val sample = .5 + .23 * cos(12 * angle + t) + .16 * cos(22 * angle - t) + .11 * cos(38 * angle + t)
            val level = envelope * sample.toFloat()
            val length = r * (.045f + level * if (live) .58f else .405f)
            pen.alpha = (44 + 180 * level).roundToInt()
            canvas.drawLine(cx + inner * x, cy + inner * y,
                cx + (inner + length) * x, cy + (inner + length) * y, pen)
        }
    }

    private fun animateRings(visible: Boolean) {
        if (visible && live && ValueAnimator.areAnimatorsEnabled()) {
            if (!breath.isStarted) breath.start()
        } else {
            breath.cancel()
            phase = 0f
            invalidate()
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        animateRings(isVisible)
    }

    override fun onDetachedFromWindow() {
        breath.cancel()
        super.onDetachedFromWindow()
    }
}
