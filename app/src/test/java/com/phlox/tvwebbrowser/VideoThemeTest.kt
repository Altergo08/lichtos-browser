package com.phlox.tvwebbrowser

import android.view.ContextThemeWrapper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.phlox.tvwebbrowser.activity.main.view.PlayerPanelView
import com.phlox.tvwebbrowser.activity.main.view.PlayerScreenView
import com.phlox.tvwebbrowser.activity.main.view.VideoOsdView
import com.phlox.tvwebbrowser.utils.themeColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The overlays of the players over a video take the dark tokens in both themes (ThemeOverlay.TVBro.Video) */
@RunWith(RobolectricTestRunner::class)
class VideoThemeTest {
    init {
        //браузер сам по себе тёмный, а здесь тему выбирает каждая проверка
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    private val activity: AppCompatActivity = Robolectric.buildActivity(AppCompatActivity::class.java)
        .also { it.get().setTheme(R.style.AppTheme) }
        .setup().get()
    private val video = ContextThemeWrapper(activity, R.style.ThemeOverlay_TVBro_Video)

    private fun color(id: Int) = ContextCompat.getColor(activity, id)

    @Test
    fun theLightThemeGetsTheDarkTokensOverVideo() {
        assertNotEquals(color(R.color.ds_dark_menu), activity.themeColor(R.attr.tbColorDsMenu))
        assertEquals(0xFF181428.toInt(), video.themeColor(R.attr.tbColorDsMenu))
        assertEquals(0xFF181428.toInt(), video.themeColor(R.attr.tbColorDsSurface))
        assertEquals(0x14FFFFFF, video.themeColor(R.attr.tbColorDsControl))
        assertEquals(0xFFE9E2FF.toInt(), video.themeColor(R.attr.tbColorDsControlFocused))
        assertEquals(0xFFFFFFFF.toInt(), video.themeColor(R.attr.tbColorDsInk))
        assertEquals(0xFF9AA3BD.toInt(), video.themeColor(R.attr.tbColorDsInkFaint))
        assertEquals(0xFFE9E4F6.toInt(), video.themeColor(R.attr.tbColorDsIcon))
        //the tokens that are the same in both themes come from the activity theme
        assertEquals(0xFF8F7BFF.toInt(), video.themeColor(R.attr.tbColorDsSelected))
        assertEquals(0xFFC9B8FF.toInt(), video.themeColor(R.attr.tbColorDsFocus))
    }

    @Test
    fun theViewsOverVideoAreMadeInTheOverlay() {
        //the context of a view with android:theme is a wrapper, not the activity
        val player = PlayerScreenView(video)
        assertEquals(View.GONE, player.visibility)
        val osd = VideoOsdView(video)
        osd.setInfo("Film", "TV Bro player · HLS · kino.example")
        val panel = PlayerPanelView(video)
        panel.open(PlayerPanelView.Page("Video settings", null, listOf(PlayerPanelView.Row(null, "Speed", value = "1×") {}), "Close"))
        assertEquals(View.VISIBLE, panel.visibility)
        panel.back()
        assertEquals(View.GONE, panel.visibility)
    }

    @Test
    @Config(qualifiers = "night")
    fun theNightThemeHasTheSameValues() {
        for (attr in listOf(R.attr.tbColorDsMenu, R.attr.tbColorDsSurface, R.attr.tbColorDsControl, R.attr.tbColorDsInk,
                R.attr.tbColorDsInkFaint, R.attr.tbColorDsIcon, R.attr.tbColorDsLine)) {
            assertEquals(activity.themeColor(attr), video.themeColor(attr))
        }
    }
}
