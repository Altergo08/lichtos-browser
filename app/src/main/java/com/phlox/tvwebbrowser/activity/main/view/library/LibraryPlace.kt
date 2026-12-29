package com.phlox.tvwebbrowser.activity.main.view.library

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.profile.ProfilePolicy

/** Большие экраны, между которыми ходят по списку слева */
enum class LibraryPlace(@DrawableRes val icon: Int, @ColorRes val color: Int, @StringRes val label: Int) {
    HISTORY(R.drawable.ic_history, R.color.look_sky, R.string.history),
    BOOKMARKS(R.drawable.ic_favorites, R.color.look_amber, R.string.bookmarks),
    DOWNLOADS(R.drawable.ic_downloads, R.color.look_green, R.string.downloads),
    SETTINGS(R.drawable.ic_settings, R.color.look_grey, R.string.settings);

    fun allowedBy(policy: ProfilePolicy): Boolean = when (this) {
        DOWNLOADS -> policy.downloads
        SETTINGS -> policy.settings
        else -> true
    }
}
