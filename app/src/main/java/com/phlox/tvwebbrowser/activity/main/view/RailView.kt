package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.databinding.ViewRailRowBinding

/** Список разделов слева на больших экранах: цветной кружок и название, текущий раздел подсвечен */
class RailView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    class Entry(@DrawableRes val icon: Int, @ColorRes val color: Int, @StringRes val label: Int)

    private val rows = ArrayList<ViewRailRowBinding>()
    var current = -1
        private set

    init {
        orientation = VERTICAL
        clipChildren = false
        clipToPadding = false
    }

    /** [lineBefore] — перед каким разделом провести черту */
    fun setEntries(entries: List<Entry>, lineBefore: Int = -1, onFocus: ((Int) -> Unit)? = null, onClick: (Int) -> Unit) {
        removeAllViews()
        rows.clear()
        current = -1
        val inflater = LayoutInflater.from(context)
        for ((i, entry) in entries.withIndex()) {
            if (i == lineBefore) addLine()
            val row = ViewRailRowBinding.inflate(inflater, this, true)
            row.ivIcon.setImageResource(entry.icon)
            row.ivIcon.backgroundTintList = ContextCompat.getColorStateList(context, entry.color)
            row.tvLabel.setText(entry.label)
            row.root.setOnClickListener { onClick(i) }
            if (onFocus != null) row.root.setOnFocusChangeListener { _, focused -> if (focused) onFocus(i) }
            rows.add(row)
        }
    }

    fun mark(index: Int) {
        current = index
        for ((i, row) in rows.withIndex()) row.root.isActivated = i == index
    }

    fun setBadge(index: Int, text: String?) {
        val badge = rows.getOrNull(index)?.tvBadge ?: return
        badge.isVisible = text != null
        badge.text = text
    }

    fun row(index: Int): View? = rows.getOrNull(index)?.root

    fun currentRow(): View? = row(current)

    private fun addLine() {
        val side = resources.getDimensionPixelSize(R.dimen.look_rail_line_side)
        val gap = resources.getDimensionPixelSize(R.dimen.look_rail_line_gap)
        val line = View(context)
        line.setBackgroundResource(R.color.look_line)
        addView(line, LayoutParams(LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(R.dimen.ds_border_hairline)).apply {
            setMargins(side, gap, side, gap)
        })
    }
}
