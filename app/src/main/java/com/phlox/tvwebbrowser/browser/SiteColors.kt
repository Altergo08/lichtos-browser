package com.phlox.tvwebbrowser.browser

import android.graphics.Color
import android.util.LruCache

/** Цвет панели под сайт: берём оттенок, который сайт просит сам, и затемняем, чтобы белые буквы читались */
object SiteColors {
    private const val MIN_SATURATION = 0.18f
    private val known = LruCache<String, Int>(200)

    fun of(host: String): Int? = if (host.isEmpty()) null else known[host]

    /** @param color "#rrggbb" со страницы; null или пусто, если сайт ничего не просит */
    fun remember(host: String, color: String?) {
        val bar = barColor(color)
        if (bar == null) known.remove(host) else known.put(host, bar)
    }

    /** null для белых, серых и чёрных: у них нет оттенка, панель остаётся своей */
    fun barColor(color: String?): Int? {
        if (color == null || !color.matches(Regex("#[0-9a-fA-F]{6}"))) return null
        val hsv = FloatArray(3)
        Color.colorToHSV(Color.parseColor(color), hsv)
        if (hsv[1] < MIN_SATURATION || hsv[2] < 0.12f) return null
        hsv[1] = hsv[1].coerceIn(0.45f, 0.72f)
        hsv[2] = 0.34f
        return Color.HSVToColor(hsv)
    }
}
