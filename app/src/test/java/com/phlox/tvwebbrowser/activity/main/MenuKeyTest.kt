package com.phlox.tvwebbrowser.activity.main

import android.content.Context
import android.view.KeyEvent
import com.phlox.tvwebbrowser.AppContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MenuKeyTest {
    private val prefs = AppContext.get().getSharedPreferences("test_menu_key", Context.MODE_PRIVATE)
    private var opened = 0

    @Before
    fun setUp() {
        prefs.edit().clear().commit()
    }

    private fun MenuKey.send(action: Int, free: Boolean, repeat: Int = 0, flags: Int = 0) =
        onKey(KeyEvent(0L, 0L, action, KeyEvent.KEYCODE_MENU, repeat, 0, 0, 0, flags), free) { opened++ }

    @Test
    fun `над страницей открывает панель один раз, когда кнопку отпустили`() {
        val key = MenuKey(prefs)
        assertTrue(key.send(KeyEvent.ACTION_DOWN, free = true))
        assertTrue(key.send(KeyEvent.ACTION_DOWN, free = true, repeat = 1))
        assertEquals(0, opened)
        assertTrue(key.send(KeyEvent.ACTION_UP, free = true))
        assertEquals(1, opened)
    }

    @Test
    fun `пока что-то открыто, кнопка достаётся ему`() {
        val key = MenuKey(prefs)
        assertFalse(key.send(KeyEvent.ACTION_DOWN, free = false))
        //меню закрылось по нажатию, отпускание пришло уже к странице
        assertFalse(key.send(KeyEvent.ACTION_UP, free = true))
        assertEquals(0, opened)
    }

    @Test
    fun `прерванное нажатие ничего не открывает`() {
        val key = MenuKey(prefs)
        key.send(KeyEvent.ACTION_DOWN, free = true)
        assertTrue(key.send(KeyEvent.ACTION_UP, free = true, flags = KeyEvent.FLAG_CANCELED))
        assertEquals(0, opened)
    }

    @Test
    fun `подсказка раз за запуск и не больше трёх раз`() {
        repeat(MenuKey.MAX_HINTS) {
            val key = MenuKey(prefs)
            assertTrue(key.takeHint())
            assertFalse(key.takeHint())
        }
        assertFalse(MenuKey(prefs).takeHint())
    }

    @Test
    fun `кто нажал кнопку, тому подсказка не нужна`() {
        val key = MenuKey(prefs)
        key.send(KeyEvent.ACTION_DOWN, free = true)
        key.send(KeyEvent.ACTION_UP, free = true)
        assertFalse(MenuKey(prefs).takeHint())
    }
}
