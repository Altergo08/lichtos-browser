package com.phlox.tvwebbrowser.webengine.webview

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import com.phlox.tvwebbrowser.Config
import com.phlox.tvwebbrowser.singleton.FaviconsPool
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLConnection

object HomePageHelper {
    private val TAG = HomePageHelper::class.java.simpleName

    fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        Log.d(TAG, "shouldInterceptRequest: " + request.url)
        //check is scheme is favicon
        if (request.url.scheme == "favicon") {
            val host = request.url.host ?: return null
            val favicon = runBlocking {
                FaviconsPool.get(host)
            }
            if (favicon != null) {
                Log.d(TAG, "shouldInterceptRequest: favicon found for $host")
                val bytes = ByteArrayOutputStream()
                favicon.compress(Bitmap.CompressFormat.PNG, 100, bytes)
                return WebResourceResponse("image/png",
                    "utf-8", bytes.toByteArray().inputStream())
            } else {
                return notFound()
            }
        }
        return null
    }

    fun notFound() = WebResourceResponse(null, null, 404, "Not Found", null, null)

    fun isHome(page: Uri?): Boolean = page != null && page.toString().startsWith(Config.HOME_PAGE_URL, ignoreCase = true)

    /** Файл домашней страницы внутри программы; null, если адрес не её */
    fun assetPath(url: String): String? {
        if (!url.startsWith(Config.HOME_PAGE_URL, ignoreCase = true)) return null
        val file = url.substring(Config.HOME_PAGE_URL.length).substringBefore('?').substringBefore('#').trim('/')
        return "pages/home/" + file.ifEmpty { "index.html" }
    }

    fun getWebResourceResponseFromAssets(context: Context, path: String): WebResourceResponse? {
        return try {
            val inputStream = context.assets.open(path)
            val mimeType = URLConnection.guessContentTypeFromName(path) ?: "application/octet-stream"
            WebResourceResponse(mimeType, "UTF-8", inputStream)
        } catch (e: IOException) {
            null
        }
    }
}