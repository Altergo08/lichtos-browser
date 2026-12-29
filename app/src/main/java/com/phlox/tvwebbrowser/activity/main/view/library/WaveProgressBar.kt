package com.phlox.tvwebbrowser.activity.main.view.library

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import com.phlox.tvwebbrowser.R

/** Сколько уже скачано: пройденное волной, остальное тонкой чертой */
class WaveProgressBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : ProgressBar(context, attrs, android.R.attr.progressBarStyleHorizontal) {
    private val unit = resources.displayMetrics.density
    private val wave = Path()
    private val done = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f * unit
        strokeCap = Paint.Cap.ROUND
    }
    private val head = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rest = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3f * unit
        strokeCap = Paint.Cap.ROUND
    }
    private var gradient: Shader? = null
    /** Родитель меняет состояние ещё до того, как созданы наши поля */
    private var ready = false

    init {
        ready = true
        progressDrawable = null
        indeterminateDrawable = null
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val middle = h / 2f
        val half = 11f * unit
        wave.reset()
        wave.moveTo(0f, middle)
        var x = 0f
        var up = true
        while (x < w) {
            wave.rQuadTo(half / 2, (if (up) -HEIGHT else HEIGHT) * unit, half, 0f)
            x += half
            up = !up
        }
        gradient = LinearGradient(0f, 0f, w.toFloat(), 0f, ContextCompat.getColor(context, R.color.look_lilac),
            ContextCompat.getColor(context, R.color.look_sky), Shader.TileMode.CLAMP)
        applyColors()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        applyColors()
    }

    /** На светлой карточке под пультом светлая волна не видна */
    private fun applyColors() {
        if (!ready) return
        val focused = drawableState.contains(android.R.attr.state_focused)
        done.shader = if (focused) null else gradient
        done.color = ContextCompat.getColor(context, R.color.look_accent)
        head.color = ContextCompat.getColor(context, if (focused) R.color.look_accent else R.color.look_sky)
        rest.color = ContextCompat.getColor(context, if (focused) R.color.look_wave_rest_focused else R.color.look_wave_rest)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val radius = 5f * unit
        val middle = height / 2f
        val end = width - radius
        val now = if (isIndeterminate || max == 0) end else radius + (end - radius) * progress / max
        if (now + 2 * radius < end) canvas.drawLine(now + 2 * radius, middle, end, middle, rest)
        canvas.save()
        canvas.clipRect(0f, 0f, now, height.toFloat())
        canvas.drawPath(wave, done)
        canvas.restore()
        if (!isIndeterminate) canvas.drawCircle(now, middle, radius, head)
    }

    private companion object {
        /** Насколько управляющая точка волны выше середины */
        const val HEIGHT = 7f
    }
}
