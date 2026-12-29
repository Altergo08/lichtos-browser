package com.phlox.tvwebbrowser.activity.main

/** Что делает короткое «Назад», когда поверх страницы ничего не открыто */
enum class BackStep {
    /** Убрать панель, страница остаётся */
    CLOSE_BAR,
    /** Прошлая страница этой вкладки */
    PREVIOUS_PAGE,
    /** Закрыть вкладку и показать ту, из которой её открыли */
    OPENER_TAB,
    /** Идти больше некуда: выйти из браузера */
    LEAVE;

    companion object {
        /**
         * На домашней странице панель открыта всегда, поэтому там она «Назад» не съедает: иначе из браузера
         * пришлось бы выходить двумя нажатиями.
         */
        fun of(barShown: Boolean, atHome: Boolean, hasHistory: Boolean, hasOpener: Boolean): BackStep = when {
            barShown && !atHome -> CLOSE_BAR
            hasHistory -> PREVIOUS_PAGE
            hasOpener -> OPENER_TAB
            else -> LEAVE
        }
    }
}
