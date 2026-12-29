package com.phlox.tvwebbrowser.browser

import android.util.Log
import com.phlox.tvwebbrowser.Config
import com.phlox.tvwebbrowser.model.FavoriteItem
import com.phlox.tvwebbrowser.model.HomePageLink
import com.phlox.tvwebbrowser.data.FavoritesRepository
import com.phlox.tvwebbrowser.data.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Links shown on the built-in home page: bookmarks, latest or most visited history items.
 * The bookmarks are the ones right in the folder of [Config.homePageBookmarksFolder] (the Home page folder by
 * default, and when the chosen one is gone), in its order: a link's order is its place on the page, and the
 * page leaves out those it has no room for.
 */
class HomePageLinks(
    private val config: Config,
    private val history: HistoryRepository,
    private val favorites: FavoritesRepository
) {
    companion object {
        private const val TAG = "HomePageLinks"
    }

    private val _links = MutableStateFlow<List<HomePageLink>>(emptyList())
    /** Can be read from any thread (home page scripts ask for it on a background thread) */
    val links: StateFlow<List<HomePageLink>> = _links.asStateFlow()

    suspend fun load() {
        Log.d(TAG, "load")
        if (config.homePageMode != Config.HomePageMode.HOME_PAGE) return
        when (config.homePageLinksMode) {
            Config.HomePageLinksMode.MOST_VISITED -> {
                _links.value = history.mostVisited()
                    .map { HomePageLink.fromHistoryItem(it) }
            }
            Config.HomePageLinksMode.LATEST_HISTORY -> {
                _links.value = history.lastPages(8)
                    .map { HomePageLink.fromHistoryItem(it) }
            }
            Config.HomePageLinksMode.BOOKMARKS -> {
                val folder = favorites.existingFolder(config.homePageBookmarksFolder)
                val bookmarks = favorites.homePageLinkBookmarks(folder)
                //the first start fills the Home page folder only, a chosen folder stays as the user left it
                if (folder == FavoritesRepository.HOME_PAGE && bookmarks.isEmpty() &&
                    !config.initialBookmarksSuggestionsLoaded) {
                    val suggestions = initialBookmarksSuggestions() ?: return
                    for (s in suggestions) {
                        favorites.save(s)
                    }
                    config.initialBookmarksSuggestionsLoaded = true
                    _links.value = suggestions.mapIndexed { i, item -> HomePageLink.fromBookmarkItem(item, i) }
                } else {
                    _links.value = bookmarks.mapIndexed { i, item -> HomePageLink.fromBookmarkItem(item, i) }
                }
            }
        }
    }

    /** The links that follow the removed one move up a place */
    suspend fun remove(link: HomePageLink) {
        _links.update { it - link }
        link.favoriteId?.let {
            favorites.delete(it)
        }
        load()
    }

    /**
     * Saves the bookmark edited (or created, if its id is 0: it goes after the others of the folder the page
     * shows) by the user and updates the links.
     */
    suspend fun onBookmarkEdited(item: FavoriteItem) {
        if (item.id == 0L) {
            favorites.add(item, favorites.existingFolder(config.homePageBookmarksFolder), last = true)
        } else {
            favorites.save(item)
        }
        load()
    }

    private fun initialBookmarksSuggestions(): List<FavoriteItem>? {
        //There was loading of default bookmarks from app's home page (with affiliate links).
        // Now its just hardcoded. I left them as json array just for convenience to copy the same
        // data used in corresponding home html page where them useful for debug
        return try {
            val jsonArray = JSONArray("""[
        {"title": "Википедия", "description": "ru.wikipedia.org", "url": "https://ru.wikipedia.org/", "favicon": "https://ru.wikipedia.org/static/apple-touch/wikipedia.png"},
        {"title": "Погода", "description": "sinoptik.ua", "url": "https://sinoptik.ua/ru", "favicon": "https://sinoptik.ua/resources/icons/logo180-a26b.png"},
        {"title": "Новости", "description": "Google Новости", "url": "https://news.google.com/home?hl=ru&gl=UA&ceid=UA:ru", "favicon": "https://www.gstatic.com/gnews/logo/google_news_192.png"},
        {"title": "Карты", "description": "Google Карты", "url": "https://www.google.com/maps?hl=ru", "favicon": "https://www.gstatic.com/images/branding/productlogos/maps_2025/v1/web-96dp/logo_maps_2025_color_2x_web_96dp.png"},
        {"title": "Переводчик", "description": "Google Переводчик", "url": "https://translate.google.com/?hl=ru", "favicon": "https://www.gstatic.com/translate/favicon.ico"},
        {"title": "Радио", "description": "myTuner", "url": "https://mytuner-radio.com/ru/", "favicon": "https://static2.mytuner.mobi/static/icons/apple-touch-icon-144x144-precomposed.png"},
        {"title": "Rozetka", "description": "rozetka.com.ua", "url": "https://rozetka.com.ua/", "favicon": "https://xl-static.rozetka.com.ua/assets/icons/apple-touch-icon.png"},
        {"title": "OLX", "description": "olx.ua", "url": "https://www.olx.ua/", "favicon": "https://www.olx.ua/app/static/manifest/r/apple-touch-icon.png"}
    ]""")
            val result = mutableListOf<FavoriteItem>()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                val favorite = FavoriteItem()
                favorite.title = jsonObject.getString("title")
                favorite.url = jsonObject.getString("url")
                favorite.favicon = jsonObject.opt("favicon") as String?
                favorite.destUrl = jsonObject.opt("dest_url") as String?
                favorite.description = jsonObject.opt("description") as String?
                favorite.order = i
                favorite.homePageBookmark = true
                val validUntil = jsonObject.opt("valid_until") as String?
                if (validUntil != null) {
                    favorite.validUntil = dateFormat.parse(validUntil)
                }
                result.add(favorite)
            }
            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
