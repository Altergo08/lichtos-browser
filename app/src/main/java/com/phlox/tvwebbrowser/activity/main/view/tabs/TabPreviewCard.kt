package com.phlox.tvwebbrowser.activity.main.view.tabs

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.databinding.ViewTabPreviewBinding
import com.phlox.tvwebbrowser.model.BrowserTab

/** Карточка под вкладкой, на которой стоит пульт: снимок страницы, название, сайт и что делают кнопки */
class TabPreviewCard @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    private val vb = ViewTabPreviewBinding.inflate(LayoutInflater.from(context), this)
    private var tab: BrowserTab? = null

    init {
        setBackgroundResource(R.drawable.ds_menu_bg)
        vb.ivPicture.radius = 18 * resources.displayMetrics.density
    }

    /** Показывает карточку [tab] под [anchor]; снимок приходит позже через [setPicture] */
    fun show(tab: BrowserTab, anchor: View) {
        this.tab = tab
        vb.tvTitle.text = tab.title.ifEmpty { TabTitles.host(tab.url) }
        vb.tvHost.text = TabTitles.host(tab.url)
        vb.ivPicture.setImageDrawable(null)
        vb.ivPicture.isVisible = false
        val parent = parent as View
        val at = IntArray(2).also { anchor.getLocationInWindow(it) }
        val from = IntArray(2).also { parent.getLocationInWindow(it) }
        val edge = resources.getDimension(R.dimen.look_edge)
        val width = layoutParams.width
        translationX = (at[0] - from[0] + anchor.width / 2f - width / 2f).coerceIn(edge, parent.width - width - edge)
        translationY = at[1] - from[1] + anchor.height + 8 * resources.displayMetrics.density
        if (!isVisible) {
            alpha = 0f
            visibility = VISIBLE
        }
        animate().alpha(1f).setDuration(120).start()
    }

    fun setPicture(tab: BrowserTab, picture: Bitmap?) {
        if (tab !== this.tab || picture == null) return
        vb.ivPicture.setImageBitmap(picture)
        vb.ivPicture.isVisible = true
    }

    fun hide() {
        tab = null
        animate().cancel()
        visibility = GONE
        vb.ivPicture.setImageDrawable(null)
    }
}
