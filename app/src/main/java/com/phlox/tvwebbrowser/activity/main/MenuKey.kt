package com.phlox.tvwebbrowser.activity.main

import android.content.SharedPreferences
import android.view.KeyEvent

/**
 * Кнопка «Меню» над страницей открывает панель: долгое «Назад» система может забрать себе и увести на главный экран.
 * Подсказка о кнопке показывается раз за запуск, пока её не нажали, но не больше [MAX_HINTS] раз.
 */
class MenuKey(private val prefs: SharedPreferences) {
    private var taken = false
    private var hinted = false

    /**
     * @param free над страницей ничего не открыто: иначе кнопка нужна тому, что открыто
     * @return нажатие наше, дальше его отдавать не надо
     */
    fun onKey(event: KeyEvent, free: Boolean, open: () -> Unit): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount == 0) taken = free
            return taken
        }
        //отпускание без нажатия осталось от меню, которое эта же кнопка только что закрыла
        if (!taken) return false
        taken = false
        if (!event.isCanceled) {
            prefs.edit().putInt(KEY_HINTS, MAX_HINTS).apply()
            open()
        }
        return true
    }

    /** @return пора ли показать подсказку; показ сразу засчитан */
    fun takeHint(): Boolean {
        val shown = prefs.getInt(KEY_HINTS, 0)
        if (hinted || shown >= MAX_HINTS) return false
        hinted = true
        prefs.edit().putInt(KEY_HINTS, shown + 1).apply()
        return true
    }

    companion object {
        const val MAX_HINTS = 3
        private const val KEY_HINTS = "menu_key_hints"
    }
}
