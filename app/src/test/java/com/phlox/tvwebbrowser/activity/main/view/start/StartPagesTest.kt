package com.phlox.tvwebbrowser.activity.main.view.start

import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.model.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StartPagesTest {
    private fun tab(url: String, shown: Long) = BrowserTab().also { it.url = url; it.title = url; it.lastShown = shown }
    private fun item(url: String, time: Long) = HistoryItem().also { it.url = url; it.title = url; it.time = time }
    private val home = "https://home/"

    @Test
    fun tabsGoFirstThenHistoryWithoutRepeats() {
        val current = tab(home, 5)
        val old = tab("https://a.com/1", 1)
        val recent = tab("https://b.com/1", 4)
        val pages = StartPages.choose(listOf(old, current, recent), current,
            listOf(item("https://a.com/1", 7), item("https://www.b.com/2", 6), item(home, 5), item("https://c.com/", 3),
                item("https://d.com/", 2))) { it == home }
        assertEquals(listOf("https://b.com/1", "https://a.com/1", "https://c.com/"), pages.map { it.url })
        assertSame(recent, pages[0].tab)
        assertEquals(7L, pages[1].time)
    }

    @Test
    fun nothingToReturnTo() {
        val current = tab(home, 5)
        assertTrue(StartPages.choose(listOf(current), current, emptyList()) { it == home }.isEmpty())
    }
}
