package com.phlox.tvwebbrowser.activity.main.view.library

import android.content.Context
import android.util.AttributeSet
import android.view.FocusFinder
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.activity.main.view.RailView
import com.phlox.tvwebbrowser.activity.main.view.isInside
import com.phlox.tvwebbrowser.profile.ProfilePolicy

/**
 * Экран во всё окно: слева список разделов, справа содержимое.
 *
 * Пульт ходит внутри экрана и не проваливается на страницу под ним. «Влево» от содержимого ведёт на текущий
 * раздел, «вправо» возвращает туда, где человек был.
 */
abstract class LibraryScreenView(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {
    /** Человек выбрал в списке другой экран */
    var onPlace: (LibraryPlace) -> Unit = {}
    protected var onClosed: () -> Unit = {}
    protected abstract val rail: RailView
    private var lastContent: View? = null

    val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (!onBack()) hide()
        }
    }

    val isOpen: Boolean get() = isVisible

    init {
        visibility = GONE
        //нажатия и курсор не доходят до страницы под экраном
        isClickable = true
        clipChildren = false
        setBackgroundResource(R.drawable.aurora)
    }

    /** Заполняет список слева экранами, доступными в этом профиле */
    protected fun setUpPlaces(place: LibraryPlace) {
        val policy = ProfilePolicy.current
        val places = LibraryPlace.entries.filter { it.allowedBy(policy) }
        rail.setEntries(places.map { RailView.Entry(it.icon, it.color, it.label) }, places.indexOf(LibraryPlace.SETTINGS)) {
            if (places[it] == place) onCurrentPlace() else onPlace(places[it])
        }
        rail.mark(places.indexOf(place))
    }

    protected fun open() {
        lastContent = null
        visibility = VISIBLE
        backCallback.isEnabled = true
    }

    fun hide() {
        if (close()) onClosed()
    }

    /** Закрывает экран, не возвращая пульт туда, откуда его открыли: вместо него уже открыт другой */
    fun close(): Boolean {
        if (!isOpen) return false
        hideKeyboard()
        onClosing()
        visibility = GONE
        backCallback.isEnabled = false
        return true
    }

    fun focusRail() {
        rail.currentRow()?.requestFocus()
    }

    /** Шаг назад внутри экрана. false — шагать некуда, экран закроется */
    protected open fun onBack() = false

    protected abstract fun onClosing()

    /** Нажали на раздел, который и так открыт */
    protected open fun onCurrentPlace() {
        contentFocus(rail.currentRow())?.requestFocus()
    }

    protected fun hideKeyboard() {
        val keyboard = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        keyboard.hideSoftInputFromWindow(windowToken, 0)
    }

    protected fun showKeyboard(field: View) {
        val keyboard = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        field.post { keyboard.showSoftInput(field, 0) }
    }

    override fun requestChildFocus(child: View?, focused: View?) {
        super.requestChildFocus(child, focused)
        if (focused != null && !focused.isInside(rail)) lastContent = focused
    }

    override fun focusSearch(focused: View?, direction: Int): View? {
        if (!isOpen || focused == null) return super.focusSearch(focused, direction)
        val toRail = if (layoutDirection == LAYOUT_DIRECTION_RTL) FOCUS_RIGHT else FOCUS_LEFT
        val fromRail = if (toRail == FOCUS_LEFT) FOCUS_RIGHT else FOCUS_LEFT
        val inRail = focused.isInside(rail)
        if (inRail && direction == fromRail) return contentFocus(focused) ?: focused
        val next = FocusFinder.getInstance().findNextFocus(this, focused, direction)
        if (next != null && next.isInside(rail) == inRail) return next
        return if (!inRail && direction == toRail) rail.currentRow() ?: focused else focused
    }

    /** Куда встать справа: где человек был, а если того места уже нет, то рядом с [from] */
    private fun contentFocus(from: View?): View? {
        lastContent?.let { if (it.isAttachedToWindow && it.isShown && it.isFocusable && it.isInside(this)) return it }
        return contentStart(from)
    }

    /** Куда встать справа, если человек там ещё не был */
    protected open fun contentStart(from: View?): View? {
        val direction = if (layoutDirection == LAYOUT_DIRECTION_RTL) FOCUS_LEFT else FOCUS_RIGHT
        return FocusFinder.getInstance().findNextFocus(this, from, direction)?.takeUnless { it.isInside(rail) }
    }

    /** Содержимое сменилось: прежнее место человека больше ничего не значит */
    protected fun forgetContent() {
        lastContent = null
    }
}
