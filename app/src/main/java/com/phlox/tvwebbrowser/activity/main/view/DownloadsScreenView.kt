package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.DownloadRowText
import com.phlox.tvwebbrowser.activity.main.DownloadsNavigator
import com.phlox.tvwebbrowser.activity.main.DownloadsNavigator.Kind
import com.phlox.tvwebbrowser.activity.main.DownloadsNavigator.Screen
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryPlace
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryScreenView
import com.phlox.tvwebbrowser.browser.DownloadItem
import com.phlox.tvwebbrowser.databinding.ViewDownloadActiveRowBinding
import com.phlox.tvwebbrowser.databinding.ViewDownloadRowBinding
import com.phlox.tvwebbrowser.databinding.ViewDownloadsScreenBinding
import com.phlox.tvwebbrowser.databinding.ViewDownloadsSectionBinding
import com.phlox.tvwebbrowser.model.Download
import com.phlox.tvwebbrowser.profile.ProfilePolicy
import com.phlox.tvwebbrowser.widgets.RoomyLayoutManager
import com.phlox.tvwebbrowser.widgets.datedlist.DatedListAdapter
import com.phlox.tvwebbrowser.widgets.datedlist.DatedRow
import com.phlox.tvwebbrowser.widgets.datedlist.RowPlace
import kotlinx.coroutines.CoroutineScope

/**
 * The downloads on TV, over the whole window: the downloads in progress and paused first, as cards with their
 * progress and buttons, then the others by days; the filters by the kind of the file when there are several
 * kinds. The focused row tells what OK does; Right reaches its options. Back closes it; [onClosed] gives the
 * focus back.
 */
class DownloadsScreenView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LibraryScreenView(context, attrs) {
    private lateinit var menu: PopupMenuView
    private lateinit var navigator: DownloadsNavigator
    private val text = DownloadRowText(context)
    private val vb = ViewDownloadsScreenBinding.inflate(LayoutInflater.from(context), this)
    override val rail: RailView get() = vb.vRail
    private val adapter = Adapter()
    private var filters: List<Kind>? = null

    init {
        setUpPlaces(LibraryPlace.DOWNLOADS)
        vb.rvItems.layoutManager = RoomyLayoutManager(context)
        vb.rvItems.itemAnimator = null
        vb.rvItems.adapter = adapter
        vb.ibMore.setOnClickListener { showScreenMenu() }
    }

    fun attach(scope: CoroutineScope, menu: PopupMenuView, callback: DownloadsNavigator.ShellCallback, onClosed: () -> Unit) {
        this.menu = menu
        this.onClosed = onClosed
        navigator = DownloadsNavigator(context, callback.downloads, callback.downloadCommands, callback.downloadDevice,
            scope, object : DownloadsNavigator.Host {
                override fun render(screen: Screen, focus: DownloadsNavigator.Focus?) = this@DownloadsScreenView.render(screen, focus)

                override fun showMessage(icon: Int, message: String) = callback.showMessage(icon, message)

                override fun confirmClearAll(request: DownloadsNavigator.ClearAllRequest, onConfirm: (Boolean) -> Unit) =
                    callback.confirmClearAll(request, onConfirm)
            }, ProfilePolicy.current.deviceFiles)
    }

    /** Opens the downloads, the download [focusId] focused (else the first one) */
    fun show(focusId: Long? = null) {
        open()
        filters = null
        navigator.start(focusId)
    }

    override fun onClosing() {
        menu.hide()
        navigator.stop()
    }

    private fun render(screen: Screen, focus: DownloadsNavigator.Focus?) {
        renderFilters(screen)
        val freeSpace = screen.freeSpace
        vb.tvFreeSpace.isVisible = freeSpace != null
        if (freeSpace != null) vb.tvFreeSpace.text = context.getString(R.string.free_space, text.size(freeSpace))
        vb.tvEmpty.isVisible = screen.items.isEmpty()
        adapter.submitItems(screen.items) {
            if (focus == null || !isOpen) return@submitItems
            if (focus.key?.startsWith("filter:") == true) {
                vb.llFilters.findViewWithTag<View>(focus.key)?.requestFocus()
            } else {
                focusRow(focus.key, focus.index)
            }
        }
    }

    /** All and the filters of the kinds there are files of, as segments of a group */
    private fun renderFilters(screen: Screen) {
        if (filters != screen.filters) {
            filters = screen.filters
            vb.llFilters.removeAllViews()
            val inflater = LayoutInflater.from(context)
            for (kind in listOf<Kind?>(null) + screen.filters) {
                val button = inflater.inflate(R.layout.view_download_filter, vb.llFilters, false) as TextView
                button.setText(filterLabel(kind))
                button.tag = DownloadsNavigator.filterKey(kind)
                button.setOnClickListener { navigator.setFilter(kind) }
                vb.llFilters.addView(button)
            }
            val shown = screen.filters.size > 1
            vb.llFilters.isVisible = shown
            vb.flList.updateLayoutParams<MarginLayoutParams> {
                topMargin = resources.getDimensionPixelSize(if (shown) R.dimen.look_list_top_filters else R.dimen.look_list_top)
            }
        }
        val chosen = DownloadsNavigator.filterKey(screen.filter)
        for (i in 0 until vb.llFilters.childCount) {
            val child = vb.llFilters.getChildAt(i)
            child.isActivated = child.tag == chosen
        }
    }

    private fun showScreenMenu() {
        val items = ArrayList<PopupMenuView.Item>()
        //the folder holds the files of the main profile too
        if (ProfilePolicy.current.deviceFiles) {
            items += PopupMenuView.Item(R.drawable.ic_folder, context.getString(R.string.open_downloads_folder)) { navigator.openFolder() }
        }
        items += PopupMenuView.Item(R.drawable.ic_clear_all, context.getString(R.string.clear_all),
            enabled = adapter.items.isNotEmpty()) { navigator.clearAll() }
        menu.show(vb.ibMore, items, alignEnd = true)
    }

    private fun showRowMenu(item: DownloadItem, anchor: View) {
        val items = navigator.actionsOf(item).map { action ->
            PopupMenuView.Item(action.icon, context.getString(action.label)) { navigator.perform(item, action) }
        }
        if (items.isNotEmpty()) menu.show(anchor, items, alignEnd = true)
    }

    /** Focuses the row of the [key], else the row at [index] of the downloads (the last one if there are fewer) */
    private fun focusRow(key: String?, index: Int) {
        val items = adapter.items
        var itemIndex = items.indexOfFirst { DownloadsNavigator.keyOf(it.id) == key }
        if (itemIndex == -1) itemIndex = minOf(index, items.size - 1)
        if (itemIndex < 0) {
            vb.ibMore.requestFocus()
            return
        }
        val id = items[itemIndex].id
        val position = (0 until adapter.itemCount).firstOrNull {
            (adapter.row(it) as? DatedRow.Item)?.value?.id == id
        } ?: return
        //the title of the first group is seen above it
        vb.rvItems.scrollToPosition(if (position == 1) 0 else position)
        requestRowFocus(position, ROW_FOCUS_ATTEMPTS)
    }

    /** The row's view exists after the next layout of the list */
    private fun requestRowFocus(position: Int, attempts: Int) {
        vb.rvItems.post {
            if (!isOpen) return@post
            val holder = vb.rvItems.findViewHolderForAdapterPosition(position) as? Holder
            when {
                holder != null -> holder.main.requestFocus()
                attempts > 0 -> requestRowFocus(position, attempts - 1)
                else -> vb.ibMore.requestFocus()
            }
        }
    }

    private inner class Adapter : DatedListAdapter<DownloadItem>(DownloadItemDiff) {
        override fun timeOf(item: DownloadItem) = item.time

        override fun isPinned(item: DownloadItem) = item.isActive

        override fun viewTypeOf(item: DownloadItem) = if (item.isActive) VIEW_TYPE_ACTIVE else VIEW_TYPE_ITEM

        override fun headerTitle(day: Long): String = longSectionTitle(context, day)

        override fun createHeaderViewHolder(parent: ViewGroup): HeaderViewHolder {
            val vb = ViewDownloadsSectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return HeaderViewHolder(vb.root, vb.tvTitle, ::headerTitle)
        }

        override fun onCreateItemViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == VIEW_TYPE_ACTIVE) ActiveHolder(ViewDownloadActiveRowBinding.inflate(inflater, parent, false))
                else DoneHolder(ViewDownloadRowBinding.inflate(inflater, parent, false))
        }

        override fun onBindPlace(holder: RecyclerView.ViewHolder, place: RowPlace) {
            if (holder is DoneHolder) holder.main.setRowBackground(place.list)
        }

        override fun onBindItem(holder: RecyclerView.ViewHolder, item: DownloadItem, payloads: List<Any>) =
            (holder as Holder).bind(item)
    }

    private abstract inner class Holder(vb: ViewBinding, val main: View, private val views: DownloadRowViews) :
        RecyclerView.ViewHolder(vb.root) {
        protected var item: DownloadItem? = null

        init {
            main.setOnLongClickListener {
                item?.let { showRowMenu(it, menuAnchor()) }
                true
            }
            //the Menu key opens the options from the row and from its buttons
            val menuKey = View.OnKeyListener { _, keyCode, event ->
                if (keyCode != KeyEvent.KEYCODE_MENU) return@OnKeyListener false
                if (event.action == KeyEvent.ACTION_UP) item?.let { showRowMenu(it, menuAnchor()) }
                true
            }
            for (view in listOfNotNull(main, views.options) + views.buttons) view.setOnKeyListener(menuKey)
            main.setOnFocusChangeListener { _, focused -> onMainFocus(focused) }
        }

        protected abstract fun menuAnchor(): View
        protected abstract fun onMainFocus(focused: Boolean)

        open fun bind(item: DownloadItem) {
            this.item = item
            bindDownloadRow(item, navigator, text, views, withHost = true, withDay = false) { action ->
                navigator.perform(item, action)
            }
            val color = if (item.status == Download.Status.FAILED) R.color.look_orange else DownloadsNavigator.kindOf(item).color
            views.icon.backgroundTintList = ContextCompat.getColorStateList(context, color)
        }
    }

    private inner class DoneHolder(private val vb: ViewDownloadRowBinding) :
        Holder(vb, vb.llMain, DownloadRowViews(vb.ivIcon, vb.tvTitle, vb.tvCaption, null, emptyList(), vb.ibOptions)) {

        init {
            vb.llMain.setOnClickListener { item?.let { navigator.onRowClick(it) } }
            vb.ibOptions.setOnClickListener { item?.let { showRowMenu(it, vb.ibOptions) } }
        }

        override fun menuAnchor() = vb.ibOptions

        override fun onMainFocus(focused: Boolean) {
            vb.ibOptions.isSelected = focused
            updateHint()
        }

        override fun bind(item: DownloadItem) {
            super.bind(item)
            updateHint()
        }

        /** The focused row tells what OK does */
        private fun updateHint() {
            val action = item?.let { navigator.primaryAction(it) }
            vb.tvHint.isVisible = vb.llMain.hasFocus() && action != null
            if (action != null) vb.tvHint.setText(action.label)
        }
    }

    /** A download in progress has no action of its own: OK opens what can be done with it */
    private inner class ActiveHolder(private val vb: ViewDownloadActiveRowBinding) :
        Holder(vb, vb.llMain, DownloadRowViews(vb.ivIcon, vb.tvTitle, vb.tvCaption, vb.pbProgress,
            listOf(vb.ibFirst, vb.ibSecond), null)) {

        init {
            vb.llMain.setOnClickListener { item?.let { showRowMenu(it, menuAnchor()) } }
        }

        override fun menuAnchor() = if (vb.ibSecond.isVisible) vb.ibSecond else vb.ibFirst

        override fun onMainFocus(focused: Boolean) {
            vb.ibFirst.isSelected = focused
            vb.ibSecond.isSelected = focused
        }
    }

    companion object {
        private const val ROW_FOCUS_ATTEMPTS = 3
        private const val VIEW_TYPE_ACTIVE = 2
    }
}
