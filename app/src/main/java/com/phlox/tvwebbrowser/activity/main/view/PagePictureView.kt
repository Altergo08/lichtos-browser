package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Outline
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import androidx.appcompat.widget.AppCompatImageView

/** Снимок страницы: во всю ширину, лишнее снизу обрезано (верх страницы узнаётся лучше середины), углы скруглены */
class PagePictureView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {
    /** Радиус углов в пикселях */
    var radius = 14 * resources.displayMetrics.density
        set(value) {
            field = value
            invalidateOutline()
        }

    init {
        scaleType = ScaleType.MATRIX
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
        clipToOutline = true
    }

    override fun setImageBitmap(bm: Bitmap?) {
        super.setImageBitmap(bm)
        fitWidth()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        fitWidth()
    }

    private fun fitWidth() {
        val picture = drawable ?: return
        if (picture.intrinsicWidth <= 0 || width == 0) return
        val scale = width / picture.intrinsicWidth.toFloat()
        imageMatrix = Matrix().apply { setScale(scale, scale) }
    }
}
