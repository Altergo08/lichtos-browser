package com.phlox.tvwebbrowser.browser

import com.phlox.tvwebbrowser.browser.BrowserAction.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MoreMenuTest {
    @Test
    fun theDefaultMenu() {
        val menu = MoreMenu.sections(BarLayout.DEFAULT) { true }
        assertEquals(listOf(HISTORY, BOOKMARKS, DOWNLOADS, CLEAR_BROWSING_DATA), menu.browser)
        assertEquals(listOf(FIND_IN_PAGE, PAGE_VIDEOS), menu.page)
        assertEquals(listOf(SETTINGS, SWITCH_PROFILE), menu.other)
    }

    /** Что поставил сам человек, не пропадает и не повторяется */
    @Test
    fun everyRowIsShownOnce() {
        val layout = BarLayout.DEFAULT.copy(menu = BarLayout.DEFAULT.menu + listOf(SEND_TO_TV, REFRESH_PAGE, NEW_TAB, CLOSE_APP))
        val menu = MoreMenu.sections(layout) { true }
        val all = menu.browser + menu.page + menu.other
        assertEquals(all.toSet().size, all.size)
        //новая вкладка в меню большая кнопка
        assertEquals((layout.menu - NEW_TAB).toSet(), all.toSet() - HISTORY - DOWNLOADS)
    }

    @Test
    fun unavailableRowsAreNotShown() {
        val menu = MoreMenu.sections(BarLayout.DEFAULT) { it != DOWNLOADS && it != HISTORY }
        assertFalse(DOWNLOADS in menu.browser || HISTORY in menu.browser)
    }
}
