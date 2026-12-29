package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.widgets.datedlist.RowPlace
import com.phlox.tvwebbrowser.databinding.ViewMoreBigBinding
import com.phlox.tvwebbrowser.databinding.ViewMoreMenuBinding
import com.phlox.tvwebbrowser.databinding.ViewMoreRowBinding

/** Меню ⋮: лист справа с большими кнопками, разделами и масштабом страницы */
class MoreMenuView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AnchoredOverlayView(context, attrs) {
    class Big(@DrawableRes val icon: Int, val label: String, val count: Int? = null, val action: () -> Unit)

    /** @param opens строка открывает экран или панель, а не делает дело сразу */
    class Row(@DrawableRes val icon: Int, @ColorRes val color: Int, val label: String, val value: String? = null,
              val opens: Boolean = false, val enabled: Boolean = true, val action: () -> Unit)

    class Section(val title: String?, val rows: List<Row>, val zoom: Zoom? = null)

    /** @param change меняет масштаб страницы: true крупнее */
    class Zoom(val percent: Int, val change: (Boolean) -> Unit)

    private val vb = ViewMoreMenuBinding.inflate(LayoutInflater.from(context), this)
    override val panel: View get() = vb.svMenu
    private val dp = resources.displayMetrics.density
    private var zoomRow: ViewMoreRowBinding? = null
    private var button: View? = null
    /** Часы на полосе вкладок: лист меню закрывает их не целиком, поэтому на время меню их нет */
    var clock: View? = null

    init {
        setBackgroundResource(R.color.look_dim)
        vb.svMenu.clipToOutline = true
    }

    fun show(anchor: View, big: List<Big>, sections: List<Section>) {
        clock?.visibility = INVISIBLE
        val inflater = LayoutInflater.from(context)
        vb.llBig.removeAllViews()
        vb.llRows.removeAllViews()
        zoomRow = null
        for ((i, item) in big.withIndex()) {
            val view = ViewMoreBigBinding.inflate(inflater, vb.llBig, true)
            if (i == 0) (view.root.layoutParams as MarginLayoutParams).marginStart = 0
            view.ivIcon.setImageResource(item.icon)
            view.ivIcon.isVisible = item.count == null
            view.tvCount.isVisible = item.count != null
            view.tvCount.text = item.count?.toString()
            view.tvLabel.text = item.label
            view.root.setOnClickListener { run(item.action) }
        }
        var first: View? = null
        for (section in sections) {
            val count = section.rows.size + if (section.zoom == null) 0 else 1
            if (count == 0) continue
            val title = section.title
            if (title != null) {
                inflater.inflate(R.layout.view_more_title, vb.llRows, false).let {
                    (it as android.widget.TextView).text = title
                    vb.llRows.addView(it)
                }
            }
            var place = 0
            section.zoom?.let { addZoom(inflater, it, place++, count) }
            for (row in section.rows) {
                val view = addRow(inflater, row, place, count, gapAbove = place == 0 && title == null)
                if (first == null) first = view
                place++
            }
        }
        button = anchor.also { it.isActivated = true }
        vb.svMenu.scrollTo(0, 0)
        showUnder(anchor, 0, first ?: vb.llBig.getChildAt(0) ?: return)
        val margin = resources.getDimensionPixelSize(R.dimen.look_edge)
        vb.svMenu.layoutParams = (vb.svMenu.layoutParams as LayoutParams).apply {
            gravity = Gravity.TOP or Gravity.END
            setMargins(0, margin, margin, margin)
        }
        alpha = 0f
        animate().alpha(1f).setDuration(MOVE_MS).start()
        vb.svMenu.translationX = 48 * dp
        vb.svMenu.animate().translationX(0f).setDuration(MOVE_MS).start()
    }

    private fun addRow(inflater: LayoutInflater, row: Row, place: Int, count: Int, gapAbove: Boolean): View {
        val view = rowView(inflater, row.icon, row.color, row.label, place, count, gapAbove)
        view.tvValue.text = row.value
        view.tvValue.isVisible = row.value != null
        view.ivArrow.isVisible = row.opens && row.value == null
        //строка, которой сейчас нечего делать, бледная, но остаётся на месте
        view.root.alpha = if (row.enabled) 1f else DISABLED_ALPHA
        view.root.setOnClickListener { if (row.enabled) run(row.action) }
        return view.root
    }

    private fun addZoom(inflater: LayoutInflater, zoom: Zoom, place: Int, count: Int) {
        val view = rowView(inflater, R.drawable.ic_zoom_in, R.color.look_lilac, context.getString(R.string.menu_zoom), place, count, false)
        zoomRow = view
        view.llZoom.isVisible = true
        setZoom(zoom.percent)
        view.ivLess.setOnClickListener { zoom.change(false) }
        view.ivMore.setOnClickListener { zoom.change(true) }
        view.root.setOnClickListener { zoom.change(true) }
        //на пульте масштаб крутят стрелками, не выходя из строки
        view.root.setOnKeyListener { _, keyCode, event ->
            val more = when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT -> true
                KeyEvent.KEYCODE_DPAD_LEFT -> false
                else -> return@setOnKeyListener false
            }
            if (event.action == KeyEvent.ACTION_DOWN) zoom.change(more)
            true
        }
    }

    fun setZoom(percent: Int) {
        zoomRow?.tvZoom?.text = context.getString(R.string.zoom_value, percent)
    }

    private fun rowView(inflater: LayoutInflater, icon: Int, color: Int, label: String, place: Int, count: Int,
                        gapAbove: Boolean): ViewMoreRowBinding {
        val view = ViewMoreRowBinding.inflate(inflater, vb.llRows, true)
        view.ivIcon.setImageResource(icon)
        view.ivIcon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, color))
        view.tvLabel.text = label
        view.root.setRowBackground(RowPlace.of(place == 0, place == count - 1).menu)
        (view.root.layoutParams as MarginLayoutParams).topMargin =
            if (gapAbove) (10 * dp).toInt() else if (place == 0) 0 else resources.getDimensionPixelSize(R.dimen.look_row_gap)
        return view
    }

    /** Меню закрывается первым: действие может увести пульт в другое место */
    private fun run(action: () -> Unit) {
        hide()
        action()
    }

    override fun onHidden() {
        clock?.visibility = VISIBLE
        button?.isActivated = false
        button = null
    }

    private companion object {
        const val DISABLED_ALPHA = 0.4f
        const val MOVE_MS = 170L
    }
}
