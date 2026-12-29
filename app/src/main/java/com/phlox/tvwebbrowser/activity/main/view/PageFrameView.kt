package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import com.phlox.tvwebbrowser.R

/**
 * Рамка со светом поверх страницы, пока открыта панель. Рисует только то, что вокруг страницы: сама страница
 * не обрезается и не перерисовывается лишний раз, слабой видеокарте так легче.
 */
class PageFrameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val dp = resources.displayMetrics.density
    private val edge = resources.getDimension(R.dimen.look_edge)
    private val top = resources.getDimension(R.dimen.ds_space_screen_top) + resources.getDimension(R.dimen.look_strip_height) +
        resources.getDimension(R.dimen.look_toolbar_height) + resources.getDimension(R.dimen.look_page_gap)
    private val corner = resources.getDimension(R.dimen.look_radius_page)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var picture: Bitmap? = null
    private val outer = RectF()
    private val hole = RectF()

    /** 0: страница во весь экран, 1: страница в рамке под панелью */
    var progress = 0f
        set(value) {
            if (field == value) return
            field = value
            visibility = if (value > 0f) VISIBLE else INVISIBLE
            invalidate()
        }

    init {
        visibility = INVISIBLE
    }

    /** Место страницы в рамке при этом [progress] */
    fun pageLeft(progress: Float) = edge * progress
    fun pageTop(progress: Float) = top * progress
    fun pageScale(progress: Float) = if (width == 0) 1f else 1f - 2 * edge * progress / width

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val bitmap = picture ?: BitmapFactory.decodeResource(resources, R.drawable.aurora).also { picture = it } ?: return
        paint.shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(w / bitmap.width.toFloat(), h / bitmap.height.toFloat()) })
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        outer.set(0f, 0f, w, h)
        hole.set(pageLeft(progress), pageTop(progress), w - pageLeft(progress), h - edge * progress)
        canvas.drawRect(0f, 0f, w, hole.top, paint)
        canvas.drawRect(0f, hole.bottom, w, h, paint)
        canvas.drawRect(0f, hole.top, hole.left, hole.bottom, paint)
        canvas.drawRect(hole.right, hole.top, w, hole.bottom, paint)
        val radius = corner * progress
        if (radius < dp || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        drawCorners(canvas, hole.top, hole.top + radius, radius)
        drawCorners(canvas, hole.bottom - radius, hole.bottom, radius)
    }

    private fun drawCorners(canvas: Canvas, from: Float, to: Float, radius: Float) {
        val count = canvas.save()
        canvas.clipRect(hole.left, from, hole.right, to)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            canvas.drawDoubleRoundRect(outer, 0f, 0f, hole, radius, radius, paint)
        }
        canvas.restoreToCount(count)
    }
}
