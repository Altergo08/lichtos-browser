package com.phlox.tvwebbrowser.activity.main

import androidx.appcompat.app.AppCompatActivity
import androidx.room.Room
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.databinding.ActivityMainBinding
import com.phlox.tvwebbrowser.singleton.AppDatabase
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Главный экран со всеми панелями собирается и встаёт в окно: ошибки разметки видны без приставки */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ScreenLayoutTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        AppDatabase.setInstanceForTests(db)
    }

    @After
    fun tearDown() {
        AppDatabase.setInstanceForTests(null)
        db.close()
    }

    @Test
    fun theScreenIsBuilt() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java)
            .also { it.get().setTheme(R.style.AppTheme) }.setup().get()
        val vb = ActivityMainBinding.inflate(activity.layoutInflater)
        activity.setContentView(vb.root)
        assertTrue(vb.root.isAttachedToWindow)
    }
}
