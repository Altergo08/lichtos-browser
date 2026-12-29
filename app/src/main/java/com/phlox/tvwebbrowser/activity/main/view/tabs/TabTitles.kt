package com.phlox.tvwebbrowser.activity.main.view.tabs

import androidx.core.net.toUri

/** Как назвать вкладку, чтобы имя влезло и не обрывалось на полуслове */
object TabTitles {
    private val SEPARATOR = Regex("""\s+[—–|·•-]\s+""")
    private const val SHORTEST = 3

    /** Сайты пишут название страницы первым, а своё имя после черты: оставляем первое */
    fun short(title: String, url: String): String {
        val whole = title.trim()
        //пока страница не назвалась, вместо имени приходит её адрес
        if (whole.isEmpty() || whole.contains("://")) return host(url)
        val first = whole.split(SEPARATOR, limit = 2).first().trim()
        return if (first.length >= SHORTEST) first else whole
    }

    /** Имя сайта из адреса; у страниц без сайта весь адрес */
    fun host(url: String): String = (runCatching { url.toUri().host }.getOrNull() ?: url).removePrefix("www.")
}
