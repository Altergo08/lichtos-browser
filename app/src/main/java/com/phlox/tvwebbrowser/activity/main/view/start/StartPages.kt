package com.phlox.tvwebbrowser.activity.main.view.start

import com.phlox.tvwebbrowser.model.BrowserTab
import com.phlox.tvwebbrowser.model.HistoryItem

/** Страница, к которой можно вернуться со стартовой: открытая вкладка или запись истории */
class StartPage(val title: String, val url: String, val tab: BrowserTab?, val time: Long?)

object StartPages {
    const val COUNT = 3

    /**
     * Сначала вкладки (последняя открытая первой): у них есть снимок, и они не грузятся заново. Потом история без
     * страниц, которые уже есть. С одного сайта берём одну страницу, чтобы ряд не был из одинаковых
     */
    fun choose(tabs: List<BrowserTab>, current: BrowserTab?, history: List<HistoryItem>, isStart: (String) -> Boolean): List<StartPage> {
        val pages = tabs.filter { it !== current && it.url.isNotEmpty() && !isStart(it.url) }
            .sortedByDescending { it.lastShown }
            .map { tab -> StartPage(tab.title, tab.url, tab, history.find { it.url == tab.url }?.time) } +
            history.filter { !isStart(it.url) }.map { StartPage(it.title, it.url, null, it.time) }
        return pages.distinctBy { hostOf(it.url) }.take(COUNT)
    }

    private fun hostOf(url: String) = url.substringAfter("://").substringBefore('/').removePrefix("www.")
}
