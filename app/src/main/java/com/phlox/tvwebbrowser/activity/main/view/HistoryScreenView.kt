package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.TVBro
import com.phlox.tvwebbrowser.activity.main.HistoryNavigator
import com.phlox.tvwebbrowser.activity.main.HistoryNavigator.Screen
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryPlace
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryScreenView
import com.phlox.tvwebbrowser.databinding.ViewDownloadsSectionBinding
import com.phlox.tvwebbrowser.databinding.ViewHistoryRowBinding
import com.phlox.tvwebbrowser.databinding.ViewHistoryScreenBinding
import com.phlox.tvwebbrowser.model.HistoryItem
import com.phlox.tvwebbrowser.profile.ProfilePolicy
import com.phlox.tvwebbrowser.singleton.FaviconsPool
import com.phlox.tvwebbrowser.widgets.RoomyLayoutManager
import com.phlox.tvwebbrowser.widgets.datedlist.DatedListAdapter
import com.phlox.tvwebbrowser.widgets.datedlist.DatedRow
import com.phlox.tvwebbrowser.widgets.datedlist.RowPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The history on TV, over the whole window: the pages by days. OK opens the page of the focused row, Right
 * reaches its options, a long OK starts the selection mode, where OK chooses rows and the header has Select
 * all and Delete. Find turns into the field of the search. Back leaves the selection mode, then the search,
 * then closes the screen; [onClosed] gives the focus back.
 */
class HistoryScreenView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LibraryScreenView(context, attrs) {
    private lateinit var scope: CoroutineScope
    private lateinit var menu: PopupMenuView
    private lateinit var navigator: HistoryNavigator
    private lateinit var callback: HistoryNavigator.ShellCallback
    private val vb = ViewHistoryScreenBinding.inflate(LayoutInflater.from(context), this)
    override val rail: RailView get() = vb.vRail
    private val adapter = Adapter()
    private val binder = HistoryRowBinder(context)
    private var screen: Screen? = null
    private var searchOpen = false

    init {
        setUpPlaces(LibraryPlace.HISTORY)
        vb.rvItems.layoutManager = RoomyLayoutManager(context)
        vb.rvItems.itemAnimator = null
        vb.rvItems.adapter = adapter
        vb.llFind.setOnClickListener { openSearch() }
        vb.llErase.setOnClickListener { if (navigator.isSelecting) navigator.deleteSelected() else navigator.clearAll() }
        vb.llSelectAll.setOnClickListener { navigator.selectAll() }
        vb.ibClearSearch.setOnClickListener {
            vb.etSearch.setText("")
            vb.etSearch.requestFocus()
        }
        vb.ibVoice.setOnClickListener {
            hideKeyboard()
            callback.startVoiceSearch { text ->
                if (!isOpen || !searchOpen) return@startVoiceSearch
                vb.etSearch.setText(text)
                vb.etSearch.setSelection(vb.etSearch.length())
            }
        }
        vb.etSearch.doAfterTextChanged { text ->
            val query = text?.toString() ?: ""
            vb.ibClearSearch.isVisible = query.isNotEmpty()
            if (isOpen) navigator.search(query)
        }
        //the search key of the keyboard goes to the results
        vb.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            hideKeyboard()
            focusRow(null, 0)
            true
        }
    }

    fun attach(scope: CoroutineScope, menu: PopupMenuView, callback: HistoryNavigator.ShellCallback, onClosed: () -> Unit) {
        this.scope = scope
        this.menu = menu
        this.callback = callback
        this.onClosed = onClosed
        navigator = HistoryNavigator(context, TVBro.container.data.history, scope, object : HistoryNavigator.Host {
            override fun render(screen: Screen, focus: HistoryNavigator.Focus?) = this@HistoryScreenView.render(screen, focus)

            override fun open(url: String) {
                hide()
                callback.open(url)
            }

            override fun openInNewTab(url: String) {
                hide()
                callback.openInNewTab(url)
            }

            override fun copyLink(url: String) = copyLinkToClipboard(context, url)

            override fun showMessage(icon: Int, message: String) = callback.showMessage(icon, message)

            override fun confirm(message: String, action: () -> Unit) = callback.confirm(message, action)
        })
    }

    /** Opens the history, the latest page focused */
    fun show() {
        open()
        screen = null
        searchOpen = false
        vb.etSearch.setText("")
        adapter.submitItems(emptyList())
        renderHeader(null)
        navigator.start()
    }

    override fun onClosing() {
        menu.hide()
        navigator.stop()
    }

    override fun onBack(): Boolean {
        if (navigator.onBack()) return true
        if (!searchOpen) return false
        closeSearch()
        return true
    }

    private fun openSearch() {
        searchOpen = true
        vb.llSearch.isVisible = true
        vb.etSearch.requestFocus()
        renderHeader(screen)
        showKeyboard(vb.etSearch)
    }

    private fun closeSearch() {
        hideKeyboard()
        searchOpen = false
        vb.llFind.isVisible = true
        vb.llFind.requestFocus()
        vb.etSearch.setText("")
        renderHeader(screen)
    }

    private fun render(screen: Screen, focus: HistoryNavigator.Focus?) {
        this.screen = screen
        renderHeader(screen)
        vb.tvEmpty.isVisible = screen.loaded && screen.items.isEmpty()
        vb.tvEmpty.text = historyEmptyText(context, screen)
        adapter.submitItems(screen.items) {
            //the selection and the words searched change rows that stay the same items
            adapter.notifyItemRangeChanged(0, adapter.itemCount, PAYLOAD_STATE)
            if (!isOpen) return@submitItems
            if (focus != null) {
                focusRow(focus.key, focus.index)
            } else if (findFocus() == null) {
                //the focused button went with the mode it belonged to
                focusRow(null, 0)
            }
        }
    }

    private fun renderHeader(screen: Screen?) {
        val selecting = screen?.selecting == true
        val empty = screen == null || screen.items.isEmpty()
        vb.tvTitle.text = if (screen == null) context.getString(R.string.history) else historyTitle(context, screen)
        vb.llSearch.isVisible = searchOpen && !selecting
        vb.llFind.isVisible = !searchOpen && !selecting && !empty
        vb.tvFound.isVisible = !selecting && screen?.searching == true
        if (screen != null) vb.tvFound.text = resources.getQuantityString(R.plurals.history_found, screen.items.size, screen.items.size)
        vb.llSelectAll.isVisible = selecting
        vb.llErase.isVisible = ProfilePolicy.current.deleteHistory && (selecting || !searchOpen && !empty)
        vb.tvErase.setText(if (selecting) R.string.delete else R.string.history_erase)
    }

    private fun showRowMenu(item: HistoryItem, anchor: View) {
        if (navigator.isSelecting) return
        val items = navigator.actionsOf(item).map { action ->
            PopupMenuView.Item(action.icon, context.getString(action.label)) { navigator.perform(item, action) }
        }
        menu.show(anchor, items, alignEnd = true)
    }

    /** Focuses the row of the [key], else the row at [index] (the last one if there are fewer), else the header */
    private fun focusRow(key: String?, index: Int) {
        val items = adapter.items
        var itemIndex = items.indexOfFirst { HistoryNavigator.keyOf(it.id) == key }
        if (itemIndex == -1) itemIndex = minOf(index, items.size - 1)
        if (itemIndex < 0) {
            focusHeader()
            return
        }
        val id = items[itemIndex].id
        val position = (0 until adapter.itemCount).firstOrNull {
            (adapter.row(it) as? DatedRow.Item)?.value?.id == id
        } ?: return
        //the day of the first row is seen above it
        vb.rvItems.scrollToPosition(if (position == 1) 0 else position)
        requestRowFocus(position, ROW_FOCUS_ATTEMPTS)
    }

    private fun focusHeader() = when {
        vb.llSearch.isVisible -> vb.etSearch.requestFocus()
        vb.llFind.isVisible -> vb.llFind.requestFocus()
        else -> focusRail()
    }

    /** The row's view exists after the next layout of the list */
    private fun requestRowFocus(position: Int, attempts: Int) {
        vb.rvItems.post {
            if (!isOpen) return@post
            val holder = vb.rvItems.findViewHolderForAdapterPosition(position) as? Holder
            when {
                holder != null -> holder.vb.llMain.requestFocus()
                attempts > 0 -> requestRowFocus(position, attempts - 1)
                else -> focusHeader()
            }
        }
    }

    private inner class Adapter : DatedListAdapter<HistoryItem>(HistoryItemDiff) {
        override fun timeOf(item: HistoryItem) = item.time

        override fun headerTitle(day: Long): String = longSectionTitle(context, day)

        override fun createHeaderViewHolder(parent: ViewGroup): HeaderViewHolder {
            val vb = ViewDownloadsSectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return HeaderViewHolder(vb.root, vb.tvTitle, ::headerTitle)
        }

        override fun onCreateItemViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
            Holder(ViewHistoryRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindPlace(holder: RecyclerView.ViewHolder, place: RowPlace) =
            (holder as Holder).vb.llMain.setRowBackground(place.list)

        override fun onBindItem(holder: RecyclerView.ViewHolder, item: HistoryItem, payloads: List<Any>) =
            (holder as Holder).bind(item)
    }

    private inner class Holder(val vb: ViewHistoryRowBinding) : RecyclerView.ViewHolder(vb.root) {
        private var item: HistoryItem? = null
        private val views = HistoryRowViews(vb.llMain, vb.ivCheck, vb.tvTime, vb.ivIcon, vb.tvTitle, vb.tvCaption, vb.ibOptions)

        init {
            vb.llMain.setOnClickListener { item?.let { navigator.onRowClick(it) } }
            vb.llMain.setOnLongClickListener {
                item?.let { navigator.onRowLongClick(it) }
                true
            }
            vb.llMain.setOnFocusChangeListener { _, focused -> vb.ibOptions.isSelected = focused }
            //the Menu key opens the options from the row and from its button
            val menuKey = View.OnKeyListener { _, keyCode, event ->
                if (keyCode != KeyEvent.KEYCODE_MENU) return@OnKeyListener false
                if (event.action == KeyEvent.ACTION_UP) item?.let { showRowMenu(it, vb.ibOptions) }
                true
            }
            vb.llMain.setOnKeyListener(menuKey)
            vb.ibOptions.setOnKeyListener(menuKey)
            vb.ibOptions.setOnClickListener { item?.let { showRowMenu(it, vb.ibOptions) } }
        }

        fun bind(item: HistoryItem) {
            val screen = screen ?: return
            val newIcon = this.item?.id != item.id || this.item?.url != item.url
            this.item = item
            binder.bind(item, screen, views, newIcon) { url -> loadFavicon(item, url) }
        }

        private fun loadFavicon(item: HistoryItem, url: String) {
            scope.launch {
                val favicon = FaviconsPool.get(url) ?: return@launch
                //the holder may show another item by now
                if (this@Holder.item?.id == item.id) vb.ivIcon.setSiteIcon(favicon)
            }
        }
    }

    companion object {
        private const val ROW_FOCUS_ATTEMPTS = 3
        private const val PAYLOAD_STATE = "state"
    }
}
