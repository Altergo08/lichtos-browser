package com.phlox.tvwebbrowser.activity.main.view.tabs

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/**
 * Открытая вкладка: сверху скруглена, а снизу расходится в стороны и срастается с панелью под ней.
 * Под пультом внутри загорается светлая плашка, чтобы было видно и что вкладка открыта, и что она выбрана.
 */
class ActiveTabDrawable(private val radius: Float, private val foot: Float, private val inset: Float,
                        private val focusColor: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shape = Path()

    var color: Int = 0
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    private val focused get() = state.any { it == android.R.attr.state_focused || it == android.R.attr.state_hovered }
    private var wasFocused = false

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        val now = focused
        if (now == wasFocused) return false
        wasFocused = now
        invalidateSelf()
        return true
    }

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        val right = bounds.right.toFloat()
        val bottom = bounds.bottom.toFloat()
        shape.rewind()
        shape.moveTo(left - foot, bottom)
        shape.quadTo(left, bottom, left, bottom - foot)
        shape.lineTo(left, top + radius)
        shape.arcTo(left, top, left + 2 * radius, top + 2 * radius, 180f, 90f, false)
        shape.arcTo(right - 2 * radius, top, right, top + 2 * radius, 270f, 90f, false)
        shape.lineTo(right, bottom - foot)
        shape.quadTo(right, bottom, right + foot, bottom)
        shape.close()
    }

    override fun draw(canvas: Canvas) {
        paint.color = color
        canvas.drawPath(shape, paint)
        if (!wasFocused) return
        paint.color = focusColor
        val b = bounds
        val height = b.height() - 2 * inset - inset
        canvas.drawRoundRect(b.left + inset, b.top + inset, b.right - inset, b.top + inset + height,
            height / 2, height / 2, paint)
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
