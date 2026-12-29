package com.phlox.tvwebbrowser.activity.main

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.phlox.tvwebbrowser.activity.main.view.PageFrameView

/** Панель съезжает сверху, а страница уменьшается в рамку под ней: одно движение, чтобы они не расходились */
class BarMotion(private val bar: View, private val page: View, private val frame: PageFrameView) {
    private var animator: ValueAnimator? = null
    private var shown = 0f

    init {
        page.pivotX = 0f
        page.pivotY = 0f
    }

    /** Ставит на место сразу: 0 закрыта, 1 открыта */
    fun set(shown: Float) {
        cancel()
        apply(shown)
    }

    /** Окно поменяло размер: рамка и страница встают заново */
    fun refresh() = apply(shown)

    fun animateTo(target: Float, onEnd: () -> Unit) {
        cancel()
        if (shown == target) {
            apply(target)
            onEnd()
            return
        }
        animator = ValueAnimator.ofFloat(shown, target).apply {
            duration = DURATION_MS
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                val value = it.animatedValue as Float
                apply(value)
                if (value == target && animator != null) {
                    animator = null
                    onEnd()
                }
            }
            start()
        }
    }

    fun cancel() {
        val running = animator ?: return
        animator = null
        running.cancel()
    }

    private fun apply(value: Float) {
        shown = value
        bar.alpha = value
        bar.translationY = -bar.height * (1f - value)
        frame.progress = value
        page.translationX = frame.pageLeft(value)
        page.translationY = frame.pageTop(value)
        page.scaleX = frame.pageScale(value)
        page.scaleY = page.scaleX
    }

    private companion object {
        const val DURATION_MS = 260L
    }
}
