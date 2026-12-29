package com.phlox.tvwebbrowser.widgets

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.phlox.tvwebbrowser.R

/**
 * Прокручивает список так, чтобы за строкой под пультом было видно и следующую.
 *
 * К строке, которая целиком за краем, прыгает сразу. Пока идёт плавная прокрутка, список успевает выбросить
 * такую строку, и пульт уходит на экран под ним.
 */
class RoomyLayoutManager(context: Context, spans: Int = 1) : GridLayoutManager(context, spans) {
    private val room = context.resources.getDimensionPixelSize(R.dimen.look_list_room)

    override fun requestChildRectangleOnScreen(parent: RecyclerView, child: View, rect: Rect,
                                               immediate: Boolean, focusedChildVisible: Boolean): Boolean {
        val roomy = Rect(rect).apply {
            top -= room
            bottom += room
        }
        val outOfView = child.bottom <= parent.paddingTop || child.top >= parent.height - parent.paddingBottom
        return super.requestChildRectangleOnScreen(parent, child, roomy, immediate || outOfView, focusedChildVisible)
    }
}
