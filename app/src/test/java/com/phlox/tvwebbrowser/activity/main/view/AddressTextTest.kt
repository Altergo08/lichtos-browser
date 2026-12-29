package com.phlox.tvwebbrowser.activity.main.view

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddressTextTest {
    @Test
    fun addressesAreShortAndReadable() {
        assertEquals("sinoptik.ua/харьков", AddressText.short("https://www.sinoptik.ua/%D1%85%D0%B0%D1%80%D1%8C%D0%BA%D0%BE%D0%B2"))
        assertEquals("example.com", AddressText.short("https://example.com/"))
        assertEquals("example.com/a/", AddressText.short("https://example.com/a/"))
    }

    /** Незащищённый сайт виден сразу */
    @Test
    fun httpStays() = assertEquals("http://example.com/", AddressText.short("http://example.com/"))

    /** Испорченная кодировка и невидимые знаки остаются процентами: ими подделывают адреса */
    @Test
    fun brokenEncodingStays() {
        assertEquals("example.com/%FF", AddressText.short("https://example.com/%FF"))
        assertEquals("example.com/%0Aevil", AddressText.short("https://example.com/%0Aevil"))
    }
}
