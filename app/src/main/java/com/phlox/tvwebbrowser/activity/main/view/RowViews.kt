package com.phlox.tvwebbrowser.activity.main.view

import android.graphics.Bitmap
import android.view.View
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.widget.ImageViewCompat

/** Меняет подложку строки. У картинки со свечением свои отступы, и надписи от них съехали бы. */
fun View.setRowBackground(@DrawableRes background: Int) {
    val start = paddingStart
    val top = paddingTop
    val end = paddingEnd
    val bottom = paddingBottom
    setBackgroundResource(background)
    setPaddingRelative(start, top, end, bottom)
}

/** Значок сайта со скруглёнными углами */
fun ImageView.setSiteIcon(icon: Bitmap) {
    ImageViewCompat.setImageTintList(this, null)
    setImageDrawable(RoundedBitmapDrawableFactory.create(resources, icon).apply {
        setAntiAlias(true)
        //доля от самой картинки: ImageView сожмёт её вместе с углами
        cornerRadius = intrinsicWidth * SITE_ICON_CORNER
    })
}

fun View.isInside(other: View): Boolean {
    var current: View? = this
    while (current != null) {
        if (current === other) return true
        current = current.parent as? View
    }
    return false
}

private const val SITE_ICON_CORNER = 0.26f
