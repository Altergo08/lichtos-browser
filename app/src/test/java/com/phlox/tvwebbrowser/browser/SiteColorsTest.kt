package com.phlox.tvwebbrowser.browser

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Панель берёт у сайта оттенок, а не яркость: белые буквы на ней всегда читаются */
@RunWith(RobolectricTestRunner::class)
class SiteColorsTest {
    @Test
    fun brightColorsAreDarkened() {
        for (color in listOf("#ff0000", "#ffcc00", "#00a0ff", "#103018")) {
            val bar = SiteColors.barColor(color)
            assertNotNull(color, bar)
            assertTrue(color, Color.luminance(bar!!) < 0.12f)
        }
    }

    @Test
    fun graysAndGarbageHaveNoColor() {
        for (color in listOf(null, "", "null", "#ffffff", "#000000", "#808488", "rgba(0, 0, 0, 0)", "red")) {
            assertNull(color, SiteColors.barColor(color))
        }
    }

    @Test
    fun theColorIsKeptByHost() {
        SiteColors.remember("a.example", "#ff0000")
        assertEquals(SiteColors.barColor("#ff0000"), SiteColors.of("a.example"))
        assertNull(SiteColors.of("b.example"))
        SiteColors.remember("a.example", "")
        assertNull(SiteColors.of("a.example"))
    }
}
