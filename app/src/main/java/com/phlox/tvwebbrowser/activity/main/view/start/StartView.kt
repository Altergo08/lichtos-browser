package com.phlox.tvwebbrowser.activity.main.view.start

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Outline
import android.text.format.DateUtils
import android.util.AttributeSet
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.setSiteIcon
import com.phlox.tvwebbrowser.activity.main.view.tabs.TabTitles
import com.phlox.tvwebbrowser.databinding.ViewStartBinding
import com.phlox.tvwebbrowser.databinding.ViewStartPageBinding
import com.phlox.tvwebbrowser.databinding.ViewStartTileBinding
import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.model.HomePageLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Стартовая: поиск, плитки сайтов и страницы, к которым можно вернуться */
class StartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    interface Callback {
        fun startSearch()
        fun openLink(link: HomePageLink)
        fun showLinkMenu(link: HomePageLink, view: View)
        fun returnTo(page: StartPage)
        /** Пульт задержался на плитке с адресом [url] */
        fun prepareSite(url: String)
        suspend fun pages(): List<StartPage>
        suspend fun pictureOf(tab: BrowserTab): Bitmap?
    }

    private val vb = ViewStartBinding.inflate(LayoutInflater.from(context), this)
    private lateinit var scope: CoroutineScope
    private lateinit var callback: Callback
    private var pagesJob: Job? = null
    private var shownLinks: List<HomePageLink>? = null
    private val prepare = Runnable { pickedLink?.let { callback.prepareSite(it.url) } }

    fun attach(scope: CoroutineScope, links: StateFlow<List<HomePageLink>>, incognito: Boolean, callback: Callback) {
        this.scope = scope
        this.callback = callback
        if (incognito) {
            setBackgroundResource(R.drawable.aurora_incognito)
            vb.tvHello.setText(R.string.start_incognito)
            vb.tvIncognito.isVisible = true
        }
        vb.llSearch.setOnClickListener { callback.startSearch() }
        scope.launch { links.collect(::showLinks) }
    }

    fun open() {
        animate().cancel()
        alpha = 1f
        visibility = VISIBLE
    }

    /** Возвращается, когда плитки уже на экране. Без кадров (экран погас) долго не ждёт. */
    suspend fun awaitDrawn() {
        withTimeoutOrNull(DRAWN_TIMEOUT_MS) { repeat(2) { awaitFrame() } }
    }

    /** Плитка, на которой стоит пульт */
    val pickedLink: HomePageLink? get() = findFocus()?.tag as? HomePageLink

    /** Новая страница под стартовой готова: стартовая тает */
    fun close() {
        removeCallbacks(prepare)
        animate().alpha(0f).setDuration(FADE_MS).withEndAction { visibility = GONE }.start()
    }

    /** Пульт встаёт на первую плитку, без плиток на поиск */
    fun focusTiles() {
        val tile = vb.llTiles.getChildAt(0)
        if (tile == null || !tile.requestFocus()) vb.llSearch.requestFocus()
    }

    private fun showLinks(links: List<HomePageLink>) {
        val shown = links.take(MAX_TILES)
        if (shownLinks?.map { it.url to it.title } == shown.map { it.url to it.title }) return
        shownLinks = shown
        val focused = vb.llTiles.indexOfChild(vb.llTiles.focusedChild)
        vb.llTiles.removeAllViews()
        for (link in shown) vb.llTiles.addView(tileOf(link))
        //по этой строке меряется, сколько браузер открывается (speed/box.mjs)
        if (shown.isNotEmpty()) vb.llTiles.doOnPreDraw { Log.d(TAG, "Tiles are drawn") }
        if (focused >= 0) (vb.llTiles.getChildAt(focused.coerceAtMost(shown.size - 1)) ?: vb.llSearch).requestFocus()
    }

    private fun tileOf(link: HomePageLink): View {
        val tile = ViewStartTileBinding.inflate(LayoutInflater.from(context), vb.llTiles, false)
        val title = link.title.ifEmpty { TabTitles.host(link.url) }
        tile.root.tag = link
        tile.tvTitle.text = title
        tile.tvLetter.text = title.take(1).uppercase()
        tile.flIcon.outlineProvider = roundOutline(18)
        tile.flIcon.clipToOutline = true
        tile.root.setOnFocusChangeListener { _, focused ->
            tile.flPicture.animate().scaleX(if (focused) PICKED else 1f).scaleY(if (focused) PICKED else 1f)
                .setDuration(MOVE_MS).start()
            tile.vGlow.animate().alpha(if (focused) 1f else 0f).setDuration(MOVE_MS).start()
            removeCallbacks(prepare)
            if (focused) postDelayed(prepare, PREPARE_DELAY_MS)
        }
        tile.root.setOnClickListener { callback.openLink(link) }
        tile.root.setOnLongClickListener {
            callback.showLinkMenu(link, tile.root)
            true
        }
        tile.root.setOnKeyListener { _, keyCode, event ->
            if (keyCode != KeyEvent.KEYCODE_MENU) return@setOnKeyListener false
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) callback.showLinkMenu(link, tile.root)
            true
        }
        scope.launch {
            val icon = SiteIcons.ofLink(context, link) ?: return@launch
            //значок без своего фона не достаёт до краёв плитки
            val gap = if (hasOwnBackground(icon)) 0 else (8 * resources.displayMetrics.density).toInt()
            tile.ivIcon.setPadding(gap, gap, gap, gap)
            tile.ivIcon.setImageBitmap(icon)
            tile.tvLetter.isVisible = false
        }
        return tile.root
    }

    /** «Вернуться к странице»: открытым вкладкам нужны их снимки, поэтому только после загрузки вкладок */
    fun showPages() {
        pagesJob?.cancel()
        pagesJob = scope.launch {
            val pages = callback.pages()
            val hadFocus = vb.llPages.hasFocus()
            vb.llPages.removeAllViews()
            vb.tvReturn.isVisible = pages.isNotEmpty()
            for ((i, page) in pages.withIndex()) {
                val card = ViewStartPageBinding.inflate(LayoutInflater.from(context), vb.llPages, false)
                if (i == pages.size - 1) (card.root.layoutParams as MarginLayoutParams).marginEnd = 0
                card.tvTitle.text = TabTitles.short(page.title, page.url)
                card.tvCaption.text = page.time?.let { timeAgo(it) } ?: TabTitles.host(page.url)
                card.root.setOnClickListener { callback.returnTo(page) }
                vb.llPages.addView(card.root)
                scope.launch {
                    val picture = page.tab?.let { callback.pictureOf(it) }
                    if (picture != null) {
                        card.ivPicture.setImageBitmap(picture)
                        card.flPicture.background = null
                    } else {
                        SiteIcons.get(context, page.url)?.let { card.ivIcon.setSiteIcon(it) }
                    }
                }
            }
            //карточек меньше трёх: они той же ширины, а не растянуты
            vb.llPages.weightSum = StartPages.COUNT.toFloat()
            if (hadFocus) vb.llPages.getChildAt(0)?.requestFocus()
        }
    }

    private fun timeAgo(time: Long): String {
        val now = System.currentTimeMillis()
        if (now - time < DateUtils.MINUTE_IN_MILLIS) return context.getString(R.string.just_now)
        return DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS).toString()
            .replaceFirstChar { it.uppercase() }
    }

    private fun hasOwnBackground(icon: Bitmap): Boolean {
        val x = icon.width / 2
        return android.graphics.Color.alpha(icon.getPixel(x, icon.height / 24)) > 200 &&
            android.graphics.Color.alpha(icon.getPixel(icon.width / 24, icon.height / 2)) > 200
    }

    private fun roundOutline(radiusDp: Int) = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) =
            outline.setRoundRect(0, 0, view.width, view.height, radiusDp * resources.displayMetrics.density)
    }

    private companion object {
        private val TAG = StartView::class.java.simpleName
        const val MAX_TILES = 8
        const val PICKED = 1.14f
        const val MOVE_MS = 140L
        const val FADE_MS = 200L
        const val DRAWN_TIMEOUT_MS = 300L
        const val PREPARE_DELAY_MS = 250L
    }
}
