package com.phlox.tvwebbrowser.activity.main.view

import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.annotation.ColorInt

/** Адрес, каким его читает человек: без https://, русские буквы буквами, всё после имени сайта бледнее */
object AddressText {
    fun pretty(url: String, @ColorInt soft: Int): CharSequence {
        val short = short(url)
        val end = short.indexOf('/').takeIf { it > 0 } ?: return short
        return SpannableString(short).apply {
            setSpan(ForegroundColorSpan(soft), end, short.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** Незащищённый http:// виден: это предупреждение */
    fun short(url: String): String {
        if (!url.startsWith("https://")) return url
        val plain = url.removePrefix("https://").removePrefix("www.")
        val bare = if (plain.count { it == '/' } == 1) plain.removeSuffix("/") else plain
        //испорченная кодировка читается хуже, чем проценты
        return Uri.decode(bare).takeIf { '\uFFFD' !in it && it.none(Char::isISOControl) } ?: bare
    }
}
