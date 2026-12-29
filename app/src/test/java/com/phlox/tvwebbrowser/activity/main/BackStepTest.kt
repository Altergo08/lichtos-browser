package com.phlox.tvwebbrowser.activity.main

import org.junit.Assert.assertEquals
import org.junit.Test

class BackStepTest {
    private fun step(bar: Boolean = false, home: Boolean = false, history: Boolean = false, opener: Boolean = false) =
        BackStep.of(barShown = bar, atHome = home, hasHistory = history, hasOpener = opener)

    @Test
    fun `на странице возвращает на прошлую`() {
        assertEquals(BackStep.PREVIOUS_PAGE, step(history = true))
        assertEquals(BackStep.PREVIOUS_PAGE, step(history = true, opener = true))
    }

    @Test
    fun `открытую панель сначала закрывает`() {
        assertEquals(BackStep.CLOSE_BAR, step(bar = true, history = true))
        assertEquals(BackStep.CLOSE_BAR, step(bar = true))
    }

    @Test
    fun `вкладка без прошлых страниц закрывается, если её открыла другая`() {
        assertEquals(BackStep.OPENER_TAB, step(opener = true))
    }

    @Test
    fun `на домашней странице панель не мешает выйти`() {
        assertEquals(BackStep.LEAVE, step(bar = true, home = true))
        assertEquals(BackStep.PREVIOUS_PAGE, step(bar = true, home = true, history = true))
    }

    @Test
    fun `идти некуда, значит выход`() {
        assertEquals(BackStep.LEAVE, step())
    }
}
