package inc.`fun`.joyride.art

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import inc.`fun`.joyride.R
import kotlin.math.abs
import kotlin.math.min

/** Local animation only. No session, Accessibility service or gesture injection. */
internal class FlickPreview(context: Context, interactive: Boolean = false) : View(context) {
    private val arrow = requireNotNull(context.getDrawable(R.drawable.cursor)).apply { setBounds(-4, -4, 40, 40) }
    private val ink = context.getColor(R.color.ink)
    private val paper = context.getColor(R.color.paper)
    private val line = context.getColor(R.color.line)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val curve = Path().apply {
        moveTo(27f, 64f)
        cubicTo(90f, -27f, 132f, 115f, 203f, 52f)
        quadTo(235f, 23f, 272f, 28f)
    }
    private val path = PathMeasure(curve, false)
    private val trace = Path()
    private val xy = FloatArray(2)
    private val stops = floatArrayOf(0f, .49f, 1f)
    private var index = 2
    private var next = -1
    private var progress = 1f
    private var anim: ValueAnimator? = null
    private val zoom get() = min(width / 308f, height / 104f)

    init {
        if (interactive) {
            contentDescription = "Move the pointer between three targets. Offline preview."
            isFocusable = true
            setOnClickListener {
                index = if (next >= 0) next else (index + 1) % stops.size
                next = -1
                anim?.cancel()
                if (ValueAnimator.areAnimatorsEnabled()) {
                    anim = ValueAnimator.ofFloat(progress, stops[index]).apply {
                        duration = (220 + 420 * abs(progress - stops[index])).toLong()
                        interpolator = AccelerateDecelerateInterpolator()
                        addUpdateListener { progress = it.animatedValue as Float; invalidate() }
                        start()
                    }
                } else {
                    progress = stops[index]
                    invalidate()
                }
                stateDescription = "Target ${index + 1} of 3"
            }
        } else importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isClickable && event.actionMasked == MotionEvent.ACTION_UP) {
            val x = (event.x - width / 2f) / zoom + 154f
            next = stops.indices.minBy { path.getPosTan(stops[it] * path.length, xy, null); abs(x - xy[0]) }
        } else if (event.actionMasked == MotionEvent.ACTION_CANCEL) next = -1
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) = with(canvas) {
        save()
        translate((width - 308f * zoom) / 2, (height - 104f * zoom) / 2)
        scale(zoom, zoom)
        pen.style = Paint.Style.FILL
        pen.color = line
        for (x in 10..298 step 16) for (y in 12..92 step 16) drawCircle(x.toFloat(), y.toFloat(), .95f, pen)
        pen.style = Paint.Style.STROKE
        pen.strokeWidth = 2.6f
        pen.color = line
        drawPath(curve, pen)
        trace.rewind()
        path.getSegment(0f, path.length * progress, trace, true)
        pen.color = ink
        drawPath(trace, pen)
        for (stop in stops) {
            path.getPosTan(stop * path.length, xy, null)
            pen.style = Paint.Style.FILL
            pen.color = paper
            drawCircle(xy[0], xy[1], 8f, pen)
            pen.style = Paint.Style.STROKE
            pen.color = if (stop <= progress) ink else context.getColor(R.color.muted)
            drawCircle(xy[0], xy[1], 7f, pen)
        }
        path.getPosTan(path.length * progress, xy, null)
        translate(xy[0], xy[1])
        scale(.94f, .94f)
        arrow.draw(this)
        restore()
    }
}
