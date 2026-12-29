package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.SettingsNavigator
import com.phlox.tvwebbrowser.activity.main.SettingsNavigator.Category
import com.phlox.tvwebbrowser.activity.main.SettingsNavigator.Key
import com.phlox.tvwebbrowser.activity.main.SettingsNavigator.Row
import com.phlox.tvwebbrowser.activity.main.ThirdPartyNotices
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryScreenView
import com.phlox.tvwebbrowser.databinding.ViewSettingsScreenBinding
import com.phlox.tvwebbrowser.singleton.shortcuts.Shortcut
import kotlinx.coroutines.CoroutineScope

/**
 * The settings on TV, over the whole window: the categories on the left (the focused one is shown) and the
 * rows of the shown one on the right, drawn from a [SettingsNavigator]. A choice that is not segmented opens
 * its options in the popup menu of the shell. Back closes the screen; [onClosed] gives the focus back.
 */
class SettingsScreenView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LibraryScreenView(context, attrs) {
    private val vb = ViewSettingsScreenBinding.inflate(LayoutInflater.from(context), this)
    override val rail: RailView get() = vb.vRail
    private lateinit var navigator: SettingsNavigator
    private lateinit var popupMenu: PopupMenuView
    private var shownPage: Category? = null
    /** The editor of the bar and its menu, which opens over the screen (TV bar only) */
    var barLayoutEditor: BarLayoutEditorView? = null

    init {
        vb.btnRestart.setOnClickListener {
            vb.vRows.commitFields()
            navigator.restart()
        }
        vb.vRows.touch = false
    }

    fun attach(scope: CoroutineScope, popupMenu: PopupMenuView, callback: SettingsNavigator.ShellCallback, onClosed: () -> Unit) {
        this.popupMenu = popupMenu
        this.onClosed = onClosed
        vb.vRows.callback = rowsCallback
        navigator = SettingsNavigator(context, callback.store, scope, Host(callback), tvUi = true)
        val categories = navigator.categories
        rail.setEntries(categories.map { RailView.Entry(it.icon, it.color, it.title) },
            onFocus = { navigator.open(categories[it]) }) {
            navigator.open(categories[it])
            vb.vRows.firstFocusable()?.requestFocus()
        }
    }

    fun show(category: Category? = null) {
        if (isOpen) {
            if (category != null) rail.row(navigator.categories.indexOf(category))?.requestFocus()
            return
        }
        open()
        shownPage = null
        navigator.show(category)
        rail.row(navigator.categories.indexOf(navigator.page))?.requestFocus()
    }

    override fun onClosing() {
        vb.vRows.commitFields()
        popupMenu.hide()
        barLayoutEditor?.hide(giveFocusBack = false)
        navigator.onHidden()
    }

    override fun contentStart(from: View?): View? =
        vb.vRows.firstFocusable() ?: vb.btnRestart.takeIf { vb.llRestart.isVisible }

    private fun render(screen: SettingsNavigator.Screen) {
        val page = screen.page
        rail.mark(screen.categories.indexOfFirst { it.category == page })
        for ((i, item) in screen.categories.withIndex()) rail.setBadge(i, item.badge)
        vb.tvTitle.text = page?.let { context.getString(it.title) }
        vb.vRows.render(screen.sections)
        if (page != shownPage) {
            shownPage = page
            forgetContent()
            vb.svRows.scrollTo(0, 0)
        }
        vb.llRestart.isVisible = screen.restartPending
        //the last rows are not under the strip
        vb.svRows.updatePadding(bottom = resources.getDimensionPixelSize(
            if (screen.restartPending) R.dimen.look_restart_room else R.dimen.look_list_bottom))
    }

    private val rowsCallback = object : SettingsRowsView.Callback {
        override fun openChoice(row: Row.Choice, anchor: View) {
            val items = row.options.mapIndexed { i, option ->
                PopupMenuView.Item(R.drawable.ic_check, option, checked = i == row.selected) {
                    navigator.choose(row.key, i)
                }
            }
            popupMenu.show(anchor, items, alignEnd = true, width = R.dimen.ds_settings_menu_width,
                activateAnchor = true, focusIndex = row.selected)
        }

        override fun choose(key: Key, index: Int) = navigator.choose(key, index)
        override fun toggle(row: Row.Toggle) = navigator.toggle(row)
        override fun setSlider(key: Key, value: Int) = navigator.setSlider(key, value)
        override fun setText(key: Key, text: String) = navigator.setText(key, text)
        override fun act(row: Row) = navigator.act(row)
    }

    private inner class Host(private val callback: SettingsNavigator.ShellCallback) : SettingsNavigator.Host {
        override fun render(screen: SettingsNavigator.Screen) = this@SettingsScreenView.render(screen)
        override fun showMessage(icon: Int, message: String) = callback.showMessage(icon, message)
        override fun confirm(title: String?, message: String, positive: String, onResult: (Boolean) -> Unit) =
            callback.confirm(title, message, positive, onResult)
        override fun captureKey(shortcut: Shortcut, onDone: () -> Unit) = callback.captureKey(shortcut, onDone)

        override fun pickDownloadFolder(onDone: () -> Unit) = callback.pickDownloadFolder(onDone)

        override fun clearBrowsingData(onCleared: () -> Unit) = callback.clearBrowsingData(onCleared)

        override fun pickFromList(title: String, options: List<String>, checked: Int, onChosen: (Int) -> Unit) =
            callback.pickFromList(title, options, checked, onChosen)

        override fun open(url: String) {
            hide()
            callback.open(url)
        }

        override fun showNotice(notice: ThirdPartyNotices.Notice) = callback.showNotice(notice, ::open)

        override fun startUpdate() {
            hide()
            callback.startUpdate()
        }

        override fun restart() = callback.restart()

        override fun choosePin(onChosen: (String?) -> Unit) = callback.choosePin(onChosen)

        override fun openKidsProfile() {
            hide()
            callback.openKidsProfile()
        }

        override fun editBarLayout() {
            barLayoutEditor?.show { vb.vRows.focusRow(Key.BAR_LAYOUT.name) }
        }
    }

    private companion object {
        @get:ColorRes
        val Category.color: Int get() = when (this) {
            Category.SEARCH -> R.color.look_sky
            Category.SITES -> R.color.look_green
            Category.APPEARANCE -> R.color.look_lilac
            Category.REMOTE -> R.color.look_amber
            Category.KIDS -> R.color.look_pink
            Category.ADVANCED -> R.color.look_blue
            Category.ABOUT -> R.color.look_grey
        }
    }
}
