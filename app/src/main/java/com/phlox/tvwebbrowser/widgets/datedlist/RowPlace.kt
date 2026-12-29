package com.phlox.tvwebbrowser.widgets.datedlist

import androidx.annotation.DrawableRes
import com.phlox.tvwebbrowser.R

/** Место строки в её группе: у крайних строк скруглены внешние углы */
enum class RowPlace(@DrawableRes val menu: Int, @DrawableRes val list: Int) {
    ONLY(R.drawable.ds_menu_row_bg_only, R.drawable.look_list_row_only),
    FIRST(R.drawable.ds_menu_row_bg_first, R.drawable.look_list_row_first),
    MIDDLE(R.drawable.ds_menu_row_bg, R.drawable.look_list_row),
    LAST(R.drawable.ds_menu_row_bg_last, R.drawable.look_list_row_last);

    companion object {
        fun of(first: Boolean, last: Boolean): RowPlace = when {
            first && last -> ONLY
            first -> FIRST
            last -> LAST
            else -> MIDDLE
        }
    }
}
