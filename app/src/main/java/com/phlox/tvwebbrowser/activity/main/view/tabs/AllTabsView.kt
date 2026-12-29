package com.phlox.tvwebbrowser.activity.main.view.tabs

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.FocusFinder
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.phlox.tvwebbrowser.AppContext
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.start.SiteIcons
import com.phlox.tvwebbrowser.activity.main.view.setSiteIcon
import com.phlox.tvwebbrowser.browser.BrowserController
import com.phlox.tvwebbrowser.browser.HomePageUrl
import com.phlox.tvwebbrowser.databinding.ViewAllTabsBinding
import com.phlox.tvwebbrowser.databinding.ViewAllTabsCardBinding
import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.utils.observable.ObservableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Все вкладки сеткой со снимками. Удержание ОК открывает меню вкладки, последняя карточка открывает новую */
class AllTabsView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    interface Callback {
        fun openTab(tab: BrowserTab)
        fun openNewTab()
        fun closeAllTabs()
        fun toggleIncognito()
        fun showTabMenu(tab: BrowserTab, view: View)
        fun onClosed()
    }

    private val vb = ViewAllTabsBinding.inflate(LayoutInflater.from(context), this)
    private lateinit var scope: CoroutineScope
    private lateinit var controller: BrowserController
    private lateinit var callback: Callback
    private val adapter = Cards()

    val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            hide()
            callback.onClosed()
        }
    }

    val isOpen: Boolean get() = isVisible

    private val tabsObserver: (ObservableList<BrowserTab>) -> Unit = { adapter.update() }

    init {
        visibility = GONE
        isClickable = true
        vb.rvCards.layoutManager = GridLayoutManager(context, COLUMNS)
        vb.rvCards.itemAnimator = null
        vb.rvCards.adapter = adapter
        val gap = (10 * resources.displayMetrics.density).toInt()
        vb.rvCards.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) =
                outRect.set(gap, gap, gap, gap)
        })
    }

    fun attach(scope: CoroutineScope, controller: BrowserController, incognitoAvailable: Boolean, callback: Callback) {
        this.scope = scope
        this.controller = controller
        this.callback = callback
        val incognito = AppContext.provideConfig().incognitoMode
        setBackgroundResource(if (incognito) R.drawable.aurora_incognito else R.drawable.aurora)
        vb.btnNew.setOnClickListener { leave(callback::openNewTab) }
        vb.btnCloseAll.setOnClickListener { leave(callback::closeAllTabs) }
        vb.btnRegular.isActivated = !incognito
        vb.btnIncognito.isActivated = incognito
        vb.llModes.isVisible = incognitoAvailable
        vb.btnRegular.setOnClickListener { if (incognito) leave(callback::toggleIncognito) }
        vb.btnIncognito.setOnClickListener { if (!incognito) leave(callback::toggleIncognito) }
    }

    fun show() {
        if (isOpen) return
        backCallback.isEnabled = true
        controller.tabsStates.subscribe(tabsObserver)
        adapter.update()
        visibility = VISIBLE
        alpha = 0f
        animate().alpha(1f).setDuration(FADE_MS).start()
        val current = controller.tabsStates.indexOf(controller.currentTab.value).coerceAtLeast(0)
        vb.rvCards.scrollToPosition(current)
        vb.rvCards.requestFocus()
        vb.rvCards.post { focusCard(current) }
    }

    fun hide() {
        if (!isOpen) return
        backCallback.isEnabled = false
        controller.tabsStates.unsubscribe(tabsObserver)
        animate().cancel()
        visibility = GONE
    }

    fun focusTab(tab: BrowserTab?) = focusCard(controller.tabsStates.indexOf(tab).coerceAtLeast(0))

    private fun focusCard(index: Int) {
        vb.rvCards.findViewHolderForAdapterPosition(index)?.itemView?.requestFocus()
    }

    private fun leave(action: () -> Unit) {
        hide()
        action()
    }

    /** Стрелки не выходят на экран под сеткой */
    override fun focusSearch(focused: View?, direction: Int): View? {
        if (!isOpen) return super.focusSearch(focused, direction)
        return FocusFinder.getInstance().findNextFocus(this, focused, direction) ?: focused
    }

    private inner class Cards : RecyclerView.Adapter<Card>() {
        private var tabs = emptyList<BrowserTab>()

        init {
            setHasStableIds(true)
        }

        fun update() {
            tabs = controller.tabsStates.toList()
            notifyDataSetChanged()
        }

        override fun getItemCount() = tabs.size + 1
        override fun getItemId(position: Int) = tabs.getOrNull(position)?.let { System.identityHashCode(it).toLong() } ?: NEW_TAB_ID
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Card(ViewAllTabsCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun onBindViewHolder(holder: Card, position: Int) = holder.bind(tabs.getOrNull(position))
    }

    private inner class Card(val vb: ViewAllTabsCardBinding) : RecyclerView.ViewHolder(vb.root) {
        private var loading: Job? = null

        init {
            vb.ivPicture.radius = 17 * resources.displayMetrics.density
        }

        fun bind(tab: BrowserTab?) {
            loading?.cancel()
            vb.llTab.isVisible = tab != null
            vb.llNew.isVisible = tab == null
            if (tab == null) {
                vb.root.setBackgroundResource(R.drawable.look_new_card_bg)
                vb.root.setOnClickListener { leave(callback::openNewTab) }
                vb.root.setOnLongClickListener(null)
                vb.root.setOnKeyListener(null)
                return
            }
            vb.root.setBackgroundResource(R.drawable.look_tile_bg)
            val home = HomePageUrl.isHomePage(tab.url, AppContext.provideConfig())
            vb.tvTitle.text = if (home) context.getString(R.string.start_tab) else TabTitles.short(tab.title, tab.url)
            vb.ivIcon.setImageResource(R.drawable.look_start_icon)
            vb.ivBigIcon.setImageResource(R.drawable.look_start_icon)
            vb.ivPicture.setImageDrawable(null)
            vb.flPicture.setBackgroundResource(R.drawable.look_picture_bg)
            vb.vCurrent.isVisible = tab == controller.currentTab.value
            loading = scope.launch {
                if (home) return@launch
                launch {
                    SiteIcons.get(context, tab.url)?.let {
                        vb.ivIcon.setSiteIcon(it)
                        vb.ivBigIcon.setImageBitmap(it)
                    }
                }
                controller.loadThumbnail(tab)?.let {
                    vb.ivPicture.setImageBitmap(it)
                    //иначе тёмное место под снимком видно по его углам
                    vb.flPicture.background = null
                }
            }
            vb.root.setOnClickListener { leave { callback.openTab(tab) } }
            vb.root.setOnLongClickListener {
                callback.showTabMenu(tab, vb.root)
                true
            }
            vb.root.setOnKeyListener { _, keyCode, event ->
                if (keyCode != KeyEvent.KEYCODE_MENU) return@setOnKeyListener false
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) callback.showTabMenu(tab, vb.root)
                true
            }
        }
    }

    private companion object {
        const val COLUMNS = 3
        const val NEW_TAB_ID = -1L
        const val FADE_MS = 160L
    }
}
