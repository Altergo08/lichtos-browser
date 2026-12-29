package com.phlox.tvwebbrowser.widgets

import android.content.Context
import android.util.AttributeSet
import androidx.core.widget.NestedScrollView
import com.phlox.tvwebbrowser.R

/** Прокрутка, которая оставляет место за строкой под пультом. Края при этом не затемняет. */
class RoomyScrollView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : NestedScrollView(context, attrs) {
    private val room = resources.getDimensionPixelSize(R.dimen.look_list_room)

    //по этой длине прокрутка решает, насколько близко к краю можно подпустить строку
    override fun getVerticalFadingEdgeLength() = room
}
