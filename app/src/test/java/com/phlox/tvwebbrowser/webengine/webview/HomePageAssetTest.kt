package com.phlox.tvwebbrowser.webengine.webview

import com.phlox.tvwebbrowser.Config
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePageAssetTest {
    private val home = Config.HOME_PAGE_URL

    @Test
    fun homePageComesFromTheProgram() {
        assertEquals("pages/home/index.html", HomePageHelper.assetPath(home))
        assertEquals("pages/home/index.html", HomePageHelper.assetPath("$home?a=1#top"))
        assertEquals("pages/home/index.js", HomePageHelper.assetPath(home + "index.js"))
        assertEquals("pages/home/index.js", HomePageHelper.assetPath(home + "index.js?v=2"))
    }

    @Test
    fun sitesAreNotTaken() {
        assertNull(HomePageHelper.assetPath("https://ru.wikipedia.org/"))
        assertNull(HomePageHelper.assetPath("https://example.com/?from=$home"))
    }

    /** Такое имя никто не может купить, значит чужой страницы на месте домашней не будет */
    @Test
    fun noServerCanAnswerForTheHomePage() {
        assertTrue(java.net.URI(home).host.endsWith(".invalid"))
    }
}
