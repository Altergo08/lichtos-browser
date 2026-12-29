package com.phlox.tvwebbrowser.activity.main.view.tabs

import android.graphics.Outline
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.phlox.tvwebbrowser.AppContext
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.tabs.TabsAdapter.TabViewHolder
import com.phlox.tvwebbrowser.activity.main.view.start.SiteIcons
import com.phlox.tvwebbrowser.browser.BrowserController
import com.phlox.tvwebbrowser.browser.HomePageUrl
import com.phlox.tvwebbrowser.databinding.ViewHorizontalWebtabItemBinding
import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.utils.activity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class TabsAdapter(private val tabsView: TabsView) : RecyclerView.Adapter<TabViewHolder>() {
    companion object {
        /**
         * For changes of a tab's look: with a payload the item animator keeps the view of the tab,
         * so a focused tab keeps the focus
         */
        const val PAYLOAD_UPDATE = "update"
    }

    var controller: BrowserController? = null
        set(value) {
            field = value
            onTabListChanged()
        }
    private val tabsCopy =
        ArrayList<BrowserTab>().apply { addAll(controller?.tabsStates ?: emptyList()) }
    /**
     * The previewed tab: the focused one, the current one when the strip is not focused.
     * The tab and not its place, which changes when tabs are closed or moved.
     */
    var previewed: BrowserTab? = null
    var listener: Listener? = null

    interface Listener {
        /** The remote stands on the [tab], its [view] in the strip; null when it left the tabs */
        fun onTabFocused(tab: BrowserTab?, view: View?)
        fun onTitleSelected(index: Int)
        fun onAddNewTabSelected()
        fun onAllTabsSelected()
        fun closeTab(tab: BrowserTab)
        /** The Menu key or a long press of OK on the tab, its [view] in the strip */
        fun showTabMenu(tab: BrowserTab, view: View)
    }

    /** The color of the bar under the tabs: the current tab is one piece with it */
    var barColor = 0
        set(value) {
            if (field == value) return
            field = value
            holders.forEach { it.activeBackground.color = value }
        }
    private val holders = ArrayList<TabViewHolder>()

    init {
        //tabs keep their views when the list changes, so the focus stays on its tab
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = System.identityHashCode(tabsCopy[position]).toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.view_horizontal_webtab_item, parent, false)
        return TabViewHolder(view).also { holders += it }
    }

    override fun onBindViewHolder(holder: TabViewHolder, position: Int) {
        holder.bind(tabsCopy[position])
    }

    override fun getItemCount(): Int {
        return tabsCopy.size
    }

    fun onTabListChanged() {
        val tabsDiffUtilCallback =
            TabsDiffUtillCallback(tabsCopy, controller?.tabsStates ?: emptyList())
        val tabsDiffResult = DiffUtil.calculateDiff(tabsDiffUtilCallback)
        tabsCopy.apply { clear() }.addAll(controller?.tabsStates ?: emptyList())
        tabsDiffResult.dispatchUpdatesTo(this)
    }

    inner class TabViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val vb = ViewHorizontalWebtabItemBinding.bind(itemView)
        private val res = itemView.resources
        private val dp = res.displayMetrics.density
        val activeBackground = ActiveTabDrawable(19 * dp, 13 * dp, 3 * dp,
            ContextCompat.getColor(itemView.context, R.color.look_focus)).apply { color = barColor }
        private val plainBackground = itemView.background

        init {
            vb.ivFavicon.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.24f)
                }
            }
            vb.ivFavicon.clipToOutline = true
        }

        /** The current tab is taller, one piece with the bar and has its close button */
        private fun showCurrent(current: Boolean) {
            val root = vb.root
            root.isActivated = current
            root.background = if (current) activeBackground else plainBackground
            vb.ibCloseTab.visibility = if (current) View.VISIBLE else View.GONE
            root.nextFocusRightId = if (current) R.id.ibCloseTab else View.NO_ID
            vb.tvTitle.textSize = if (current) 15f else 14f
            val foot = if (current) 6 * dp else 0f
            root.setPaddingRelative((if (current) 13 * dp else 11 * dp).toInt(), 0,
                (if (current) 7 * dp else 13 * dp).toInt(), foot.toInt())
            root.layoutParams = (root.layoutParams as RecyclerView.LayoutParams).apply {
                height = if (current) ViewGroup.LayoutParams.MATCH_PARENT
                    else res.getDimensionPixelSize(R.dimen.ds_size_tab_height)
                marginStart = if (current) (8 * dp).toInt() else 0
                marginEnd = if (current) (13 * dp).toInt() else (5 * dp).toInt()
            }
        }

        fun bind(tabState: BrowserTab) {
            vb.root.tag = tabState

            val home = HomePageUrl.isHomePage(tabState.url, AppContext.provideConfig())
            vb.tvTitle.text = when {
                home && AppContext.provideConfig().incognitoMode -> itemView.context.getString(R.string.incognito_mode)
                home -> itemView.context.getString(R.string.start_tab)
                else -> TabTitles.short(tabState.title, tabState.url)
            }
            showCurrent(tabState == controller?.currentTab?.value)

            vb.ivFavicon.setImageResource(R.drawable.look_start_icon)

            val url = tabState.url
            if (!home) {
                val scope = (itemView.activity as AppCompatActivity).lifecycleScope
                scope.launch(Dispatchers.Main) {
                    val favicon = SiteIcons.get(itemView.context, url)
                    val ts = vb.root.tag as BrowserTab
                    if (url != ts.url) return@launch //url was changed while loading favicon
                    if (!itemView.isAttachedToWindow) return@launch
                    favicon?.let { vb.ivFavicon.setImageBitmap(it) }
                }
            }

            //the tab under the remote shows its picture under it
            vb.root.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) previewed = tabState
                listener?.onTabFocused(if (hasFocus) tabState else null, if (hasFocus) v else null)
            }

            //OK switches to it
            vb.root.setOnClickListener {
                previewed = tabState
                listener?.onTitleSelected(tabState.position)
            }

            vb.root.setOnLongClickListener {
                listener?.showTabMenu(tabState, vb.root)
                true
            }

            vb.ibCloseTab.setOnClickListener { listener?.closeTab(tabState) }

            vb.root.setOnKeyListener { _, keyCode, event ->
                if (keyCode != KeyEvent.KEYCODE_MENU) return@setOnKeyListener false
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    listener?.showTabMenu(tabState, vb.root)
                }
                true
            }
        }
    }
}
