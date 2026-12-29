package com.phlox.tvwebbrowser.browser

import com.phlox.tvwebbrowser.browser.BrowserAction.*

/** Как строки меню ⋮ разложены по разделам */
object MoreMenu {
    class Sections(val browser: List<BrowserAction>, val page: List<BrowserAction>, val other: List<BrowserAction>)

    private val BROWSER = listOf(HISTORY, BOOKMARKS, DOWNLOADS, CLEAR_BROWSING_DATA)
    private val PAGE = listOf(FIND_IN_PAGE, PAGE_VIDEOS, BOOKMARK_PAGE, REFRESH_PAGE, NAVIGATE_BACK, NAVIGATE_FORWARD,
        DIRECT_NAVIGATION)
    /** Для них в меню есть большие кнопки */
    private val BIG = setOf(NEW_TAB, INCOGNITO)

    /** История, закладки и загрузки есть в меню всегда, даже если их кнопка уже стоит на панели: там их ищут */
    fun sections(layout: BarLayout, available: (BrowserAction) -> Boolean): Sections {
        val rows = layout.menu.filter { it !in BIG && available(it) }
        val onBar = (layout.start + layout.end).filter(available)
        return Sections(
            browser = BROWSER.filter { it in rows || it in onBar },
            page = PAGE.filter { it in rows },
            other = rows.filter { it !in BROWSER && it !in PAGE }
        )
    }
}
