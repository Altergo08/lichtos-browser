package com.phlox.tvwebbrowser.activity.main.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.TVBro
import com.phlox.tvwebbrowser.activity.main.BookmarksNavigator
import com.phlox.tvwebbrowser.activity.main.BookmarksNavigator.Row
import com.phlox.tvwebbrowser.activity.main.BookmarksNavigator.Screen
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryPlace
import com.phlox.tvwebbrowser.activity.main.view.library.LibraryScreenView
import com.phlox.tvwebbrowser.databinding.ViewBookmarkFolderBinding
import com.phlox.tvwebbrowser.databinding.ViewBookmarkRowBinding
import com.phlox.tvwebbrowser.databinding.ViewBookmarksScreenBinding
import com.phlox.tvwebbrowser.databinding.ViewDownloadsSectionBinding
import com.phlox.tvwebbrowser.model.FavoriteItem
import com.phlox.tvwebbrowser.singleton.FaviconsPool
import com.phlox.tvwebbrowser.utils.themeColor
import com.phlox.tvwebbrowser.widgets.RoomyLayoutManager
import com.phlox.tvwebbrowser.widgets.datedlist.RowPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The bookmarks on TV, over the whole window: the screens of [BookmarksNavigator] (a folder: its folders as
 * cards, its bookmarks as rows; the form of a bookmark or folder, the choice of a folder, the search, the
 * import of a file). OK opens a bookmark in the current tab or a folder; a long OK and the button at the end
 * of a row open the options. Find, or typing letters in a folder, starts the search. Back goes back a screen,
 * and closes the bookmarks on the first one; [onClosed] gives the focus back.
 */
class BookmarksScreenView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LibraryScreenView(context, attrs) {
    private lateinit var scope: CoroutineScope
    private lateinit var menu: PopupMenuView
    private lateinit var navigator: BookmarksNavigator
    private lateinit var callback: BookmarksNavigator.ShellCallback
    private val vb = ViewBookmarksScreenBinding.inflate(LayoutInflater.from(context), this)
    override val rail: RailView get() = vb.vRail
    private val adapter = Adapter()
    private var screen: Screen? = null
    /** The search was started with the button: the remote has no letters, so the keyboard opens at once */
    private var keyboardWanted = false

    init {
        setUpPlaces(LibraryPlace.BOOKMARKS)
        vb.rvItems.layoutManager = RoomyLayoutManager(context, CARDS_IN_LINE).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) =
                    if (adapter.getItemViewType(position) == VIEW_TYPE_CARD) 1 else CARDS_IN_LINE
            }
        }
        vb.rvItems.addItemDecoration(CardGaps(resources.getDimensionPixelSize(R.dimen.look_card_gap)))
        vb.rvItems.itemAnimator = null
        vb.rvItems.adapter = adapter
        vb.ibMore.setOnClickListener { showScreenMenu() }
        vb.llNewFolder.setOnClickListener { navigator.createFolder() }
        vb.llFind.setOnClickListener {
            keyboardWanted = true
            navigator.startSearch()
        }
        vb.ibClearSearch.setOnClickListener {
            vb.etSearch.setText("")
            vb.etSearch.requestFocus()
        }
        vb.ibVoice.setOnClickListener {
            hideKeyboard()
            callback.startVoiceSearch { text ->
                if (screen !is Screen.Search) return@startVoiceSearch
                vb.etSearch.setText(text)
                vb.etSearch.setSelection(vb.etSearch.length())
            }
        }
        vb.etSearch.doAfterTextChanged { text ->
            vb.ibClearSearch.isVisible = !text.isNullOrEmpty()
            if (screen is Screen.Search) navigator.search(text?.toString() ?: "")
        }
        //the search key of the keyboard goes to the results
        vb.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            hideKeyboard()
            if (adapter.rows.isNotEmpty()) focusRow(null, 0)
            true
        }
        vb.llFolder.setOnClickListener { navigator.chooseFormFolder() }
        vb.btnSave.setOnClickListener { saveForm() }
        vb.btnCancel.setOnClickListener { if (!onBack()) hide() }
        vb.btnDelete.setOnClickListener { navigator.deleteFormItem() }
        val saveOnDone = TextView.OnEditorActionListener { view, actionId, _ ->
            val last = view == vb.etUrl || (screen as? Screen.Form)?.isFolder == true
            if (last && (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT)) {
                saveForm()
                true
            } else false
        }
        vb.etName.setOnEditorActionListener(saveOnDone)
        vb.etUrl.setOnEditorActionListener(saveOnDone)
    }

    fun attach(scope: CoroutineScope, menu: PopupMenuView, callback: BookmarksNavigator.ShellCallback, onClosed: () -> Unit) {
        this.scope = scope
        this.menu = menu
        this.callback = callback
        this.onClosed = onClosed
        navigator = BookmarksNavigator(context, TVBro.container.data.favorites, callback.bookmarkFiles, scope, object : BookmarksNavigator.Host {
            override fun currentPage() = callback.currentPage()

            override fun render(screen: Screen, focus: BookmarksNavigator.Focus) = this@BookmarksScreenView.render(screen, focus)

            override fun openBookmark(url: String) {
                hide()
                callback.openBookmark(url)
            }

            override fun openBookmarkInNewTab(url: String) {
                hide()
                callback.openBookmarkInNewTab(url)
            }

            override fun onBookmarksChanged() = callback.onBookmarksChanged()

            override fun showMessage(icon: Int, message: String) = callback.showMessage(icon, message)

            override fun confirm(message: String, action: () -> Unit) = callback.confirm(message, action)

            override fun close() = hide()
        })
    }

    /** Opens the top level of the bookmarks; the bookmark opened last is focused, else the first row */
    fun show() {
        begin()
        navigator.start()
    }

    /** Opens the form of the bookmark [item] of the current page; Back closes it */
    fun showForm(item: FavoriteItem) {
        begin()
        navigator.startWithForm(item)
    }

    /** Adds the current page to the top level of the bookmarks, without opening them (a toast tells it) */
    suspend fun addPage(info: BookmarksNavigator.PageInfo) = navigator.addPage(info)

    private fun begin() {
        open()
        screen = null
        adapter.show(emptyList())
        vb.tvTitle.setText(R.string.bookmarks)
        for (view in listOf(vb.llForm, vb.llSearch, vb.llFind, vb.llNewFolder, vb.ibMore, vb.tvEmpty)) view.isVisible = false
    }

    override fun onBack(): Boolean {
        hideKeyboard()
        return navigator.back()
    }

    override fun onClosing() {
        menu.hide()
        navigator.stop()
        screen = null
    }

    /** From inside a folder or a form, back to the top level */
    override fun onCurrentPlace() = if (screen?.canGoBack == true) navigator.start() else super.onCurrentPlace()

    private fun render(screen: Screen, focus: BookmarksNavigator.Focus) {
        //the results follow the typing: the keyboard stays open
        if (screen !is Screen.Search) hideKeyboard()
        this.screen = screen
        val folder = screen as? Screen.Folder
        vb.tvTitle.text = if (screen is Screen.Search) context.getString(R.string.bookmarks) else screen.title
        vb.llSearch.isVisible = screen is Screen.Search
        vb.llFind.isVisible = folder != null
        vb.llNewFolder.isVisible = folder?.canCreateFolder == true
        vb.ibMore.isVisible = folder != null
        vb.llForm.isVisible = screen is Screen.Form
        vb.rvItems.isVisible = screen !is Screen.Form
        vb.tvEmpty.isVisible = folder?.rows?.isEmpty() == true
        when (screen) {
            is Screen.Folder -> {
                val folders = screen.rows.filterIsInstance<Row.Folder>()
                adapter.show(section(R.string.bookmark_folders, folders.map { Entry.Card(it) }) +
                    section(R.string.bookmark_sites, lines(screen.rows - folders.toSet())))
            }
            is Screen.PickFolder -> showLines("", screen.rows)
            is Screen.Search -> {
                //set once: the field is not reset while it is typed in
                if (vb.etSearch.text.toString() != screen.query) {
                    vb.etSearch.setText(screen.query)
                    vb.etSearch.setSelection(vb.etSearch.length())
                }
                showLines(screen.status ?: "", screen.rows)
            }
            is Screen.ImportFiles -> showLines(screen.status, screen.rows)
            is Screen.ImportOptions -> showLines(screen.summary, screen.rows)
            is Screen.Form -> renderForm(screen)
        }
        when {
            screen is Screen.Form -> if (focus.key == BookmarksNavigator.FORM_FOLDER) {
                vb.llFolder.requestFocus()
            } else {
                vb.etName.requestFocus()
                vb.etName.setSelection(vb.etName.length())
            }
            focus.key == BookmarksNavigator.SEARCH_FIELD -> {
                if (!vb.etSearch.hasFocus()) vb.etSearch.requestFocus()
                if (keyboardWanted) showKeyboard(vb.etSearch)
                keyboardWanted = false
            }
            focus.key == BookmarksNavigator.SEARCH_BUTTON -> vb.llFind.requestFocus()
            focus.key == BookmarksNavigator.MENU_BUTTON -> vb.ibMore.requestFocus()
            else -> focusRow(focus.key, focus.index)
        }
    }

    private fun renderForm(screen: Screen.Form) {
        vb.etName.setText(screen.name)
        vb.etName.imeOptions = if (screen.isFolder) EditorInfo.IME_ACTION_DONE else EditorInfo.IME_ACTION_NEXT
        vb.etUrl.setText(screen.url)
        vb.tvUrlLabel.isVisible = !screen.isFolder
        vb.etUrl.isVisible = !screen.isFolder
        vb.tvFolderLabel.isVisible = !screen.isFolder
        vb.llFolder.isVisible = !screen.isFolder
        vb.tvFolder.text = screen.folderTitle
        vb.btnDelete.isVisible = screen.canDelete
    }

    private fun section(title: Int, entries: List<Entry>): List<Entry> =
        if (entries.isEmpty()) entries else listOf(Entry.Title(context.getString(title))) + entries

    private fun lines(rows: List<Row>): List<Entry> =
        rows.mapIndexed { i, row -> Entry.Line(row, RowPlace.of(i == 0, i == rows.lastIndex)) }

    private fun showLines(title: String, rows: List<Row>) = adapter.show(listOf(Entry.Title(title)) + lines(rows))

    /** Letters typed in a folder (on a remote with a keyboard) start the search with them */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isOpen && screen is Screen.Folder && event.action == KeyEvent.ACTION_DOWN && findFocus() !is EditText &&
            !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
            val char = event.unicodeChar.toChar()
            if (event.unicodeChar != 0 && char.isLetter()) {
                navigator.startSearch(char.toString())
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun saveForm() {
        when (navigator.saveForm(vb.etName.text.toString(), vb.etUrl.text.toString())) {
            BookmarksNavigator.Field.NAME -> vb.etName.requestFocus()
            BookmarksNavigator.Field.URL -> vb.etUrl.requestFocus()
            null -> hideKeyboard()
        }
    }

    /** What is not about one bookmark: the page that is open, import and export */
    private fun showScreenMenu() {
        val folder = screen as? Screen.Folder ?: return
        val items = ArrayList<PopupMenuView.Item>()
        folder.thisPage?.let { page ->
            items += PopupMenuView.Item(if (page.bookmarked) R.drawable.ic_edit else R.drawable.ic_favorites, page.title) {
                navigator.onThisPageClick()
            }
        }
        items += PopupMenuView.Item(R.drawable.ic_downloads, context.getString(R.string.import_bookmarks)) {
            navigator.startImport(pickDirectly = false)
        }
        items += PopupMenuView.Item(R.drawable.ic_export, context.getString(R.string.export_bookmarks)) { navigator.export() }
        menu.show(vb.ibMore, items, alignEnd = true)
    }

    private fun showRowMenu(row: Row, anchor: View) {
        val items = navigator.actionsOf(row).map { action ->
            PopupMenuView.Item(action.action.icon, context.getString(action.action.label), action.enabled) {
                navigator.perform(row, action.action)
            }
        }
        if (items.isNotEmpty()) menu.show(anchor, items, alignEnd = true)
    }

    /** What gets the focus when the list has no rows */
    private fun focusHeader() {
        val target = listOf(vb.etSearch, vb.llFind, vb.ibMore).firstOrNull { it.isShown }
        if (target != null) target.requestFocus() else focusRail()
    }

    /** Focuses the row of the [key], else the row at [index] (the last one if there are fewer) */
    private fun focusRow(key: String?, index: Int) {
        val rows = adapter.rows
        val row = rows.firstOrNull { it.key == key } ?: rows.getOrNull(minOf(index, rows.size - 1))
        val position = if (row == null) -1 else adapter.positionOf(row)
        if (position < 0) {
            focusHeader()
            return
        }
        //the title of the first group is seen above it
        vb.rvItems.scrollToPosition(if (position <= CARDS_IN_LINE) 0 else position)
        requestRowFocus(position, ROW_FOCUS_ATTEMPTS)
    }

    /** The row's view exists after the next layout of the list */
    private fun requestRowFocus(position: Int, attempts: Int) {
        vb.rvItems.post {
            if (!isOpen) return@post
            val holder = vb.rvItems.findViewHolderForAdapterPosition(position) as? CellHolder
            when {
                holder != null -> holder.main.requestFocus()
                attempts > 0 -> requestRowFocus(position, attempts - 1)
                else -> focusHeader()
            }
        }
    }

    private sealed class Entry {
        class Title(val text: String) : Entry()
        class Card(val row: Row.Folder) : Entry()
        class Line(val row: Row, val place: RowPlace) : Entry()
    }

    private inner class Adapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private var entries: List<Entry> = emptyList()
        /** The rows without the titles, in the order of the screen */
        var rows: List<Row> = emptyList()
            private set

        fun show(entries: List<Entry>) {
            this.entries = entries
            rows = entries.mapNotNull { rowOf(it) }
            notifyDataSetChanged()
        }

        fun positionOf(row: Row) = entries.indexOfFirst { rowOf(it) === row }

        private fun rowOf(entry: Entry): Row? = when (entry) {
            is Entry.Title -> null
            is Entry.Card -> entry.row
            is Entry.Line -> entry.row
        }

        override fun getItemCount() = entries.size

        override fun getItemViewType(position: Int) = when (entries[position]) {
            is Entry.Title -> VIEW_TYPE_TITLE
            is Entry.Card -> VIEW_TYPE_CARD
            is Entry.Line -> VIEW_TYPE_LINE
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                VIEW_TYPE_TITLE -> TitleHolder(ViewDownloadsSectionBinding.inflate(inflater, parent, false))
                VIEW_TYPE_CARD -> CardHolder(ViewBookmarkFolderBinding.inflate(inflater, parent, false))
                else -> LineHolder(ViewBookmarkRowBinding.inflate(inflater, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = when (val entry = entries[position]) {
            is Entry.Title -> (holder as TitleHolder).vb.tvTitle.text = entry.text
            is Entry.Card -> (holder as CardHolder).bind(entry.row)
            is Entry.Line -> (holder as LineHolder).bind(entry.row, entry.place)
        }
    }

    private class TitleHolder(val vb: ViewDownloadsSectionBinding) : RecyclerView.ViewHolder(vb.root)

    /** A row or a card: OK opens it, a long OK and the Menu key open its options */
    private abstract inner class CellHolder(root: View, val main: View) : RecyclerView.ViewHolder(root) {
        protected var row: Row? = null

        init {
            main.setOnClickListener { row?.let { navigator.onRowClick(it) } }
            main.setOnLongClickListener {
                row?.let { showRowMenu(it, menuAnchor()) }
                true
            }
        }

        protected open fun menuAnchor(): View = main

        protected val menuKey = View.OnKeyListener { _, keyCode, event ->
            if (keyCode != KeyEvent.KEYCODE_MENU) return@OnKeyListener false
            if (event.action == KeyEvent.ACTION_UP) row?.let { showRowMenu(it, menuAnchor()) }
            true
        }
    }

    private inner class CardHolder(private val vb: ViewBookmarkFolderBinding) : CellHolder(vb.root, vb.root) {
        init {
            main.setOnKeyListener(menuKey)
        }

        fun bind(folder: Row.Folder) {
            row = folder
            val home = folder.item == null
            vb.ivIcon.setImageResource(if (home) R.drawable.ic_home else R.drawable.ic_folder)
            vb.ivIcon.backgroundTintList = ContextCompat.getColorStateList(context, if (home) R.color.look_blue else colorOf(folder.id))
            vb.tvTitle.text = folder.title
            vb.tvCaption.text = resources.getQuantityString(R.plurals.bookmark_count, folder.count, folder.count)
        }
    }

    private inner class LineHolder(private val vb: ViewBookmarkRowBinding) : CellHolder(vb.root, vb.llMain) {
        private val iconTint = ColorStateList.valueOf(context.themeColor(R.attr.tbColorDsIcon))
        private val inset = vb.llMain.paddingStart
        private val indent = resources.getDimensionPixelSize(R.dimen.ds_bookmark_folder_indent)

        init {
            main.setOnKeyListener(menuKey)
            vb.ibOptions.setOnKeyListener(menuKey)
            vb.llMain.setOnFocusChangeListener { _, focused -> vb.ibOptions.isSelected = focused }
            vb.ibOptions.setOnClickListener { row?.let { showRowMenu(it, vb.ibOptions) } }
        }

        override fun menuAnchor(): View = if (vb.ibOptions.isVisible) vb.ibOptions else main

        fun bind(row: Row, place: RowPlace) {
            this.row = row
            val depth = (row as? Row.Target)?.depth ?: 0
            vb.llMain.setRowBackground(place.list)
            vb.llMain.setPaddingRelative(inset + depth * indent, vb.llMain.paddingTop, vb.llMain.paddingEnd, vb.llMain.paddingBottom)
            vb.llMain.isActivated = row is Row.Target && row.chosen
            //a site goes to the end of the line, an explanation under the name
            val aside = row is Row.Bookmark || row is Row.Folder
            val caption = if (aside) vb.tvCaption else vb.tvNote
            (if (aside) vb.tvNote else vb.tvCaption).isVisible = false
            bindBookmarkRow(row, BookmarkRowViews(vb.ivIcon, vb.tvTitle, caption, vb.ivEnd, vb.ibOptions), iconTint) { url ->
                loadFavicon(row, url)
            }
        }

        private fun loadFavicon(row: Row, url: String) {
            scope.launch {
                val favicon = FaviconsPool.get(url) ?: return@launch
                //the holder may show another row by now
                if (this@LineHolder.row?.key == row.key) vb.ivIcon.setSiteIcon(favicon)
            }
        }
    }

    /** The same gap between the cards, and none at the sides: they end in line with the rows */
    private class CardGaps(private val gap: Int) : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            val params = view.layoutParams as GridLayoutManager.LayoutParams
            if (params.spanSize == CARDS_IN_LINE) return
            val before = gap * params.spanIndex / CARDS_IN_LINE
            val after = gap - gap * (params.spanIndex + 1) / CARDS_IN_LINE
            val rtl = parent.layoutDirection == LAYOUT_DIRECTION_RTL
            outRect.set(if (rtl) after else before, 0, if (rtl) before else after, gap)
        }
    }

    companion object {
        private const val CARDS_IN_LINE = 3
        private const val ROW_FOCUS_ATTEMPTS = 3
        private const val VIEW_TYPE_TITLE = 0
        private const val VIEW_TYPE_CARD = 1
        private const val VIEW_TYPE_LINE = 2

        private val FOLDER_COLORS = intArrayOf(R.color.look_pink, R.color.look_amber, R.color.look_green, R.color.look_sky,
            R.color.look_lilac, R.color.look_orange)

        /** A folder keeps its colour whatever its place is */
        @ColorRes
        private fun colorOf(id: Long): Int = FOLDER_COLORS[Math.floorMod(id, FOLDER_COLORS.size.toLong()).toInt()]
    }
}
