package com.phlox.tvwebbrowser.webengine.webview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.WebViewOutcomeReceiver
import androidx.webkit.WebViewStartUpConfig
import androidx.webkit.WebViewStartUpResult
import androidx.webkit.WebViewStartupException
import java.util.concurrent.Executors

/** Делает заранее то, чего человек иначе ждёт: поднимает движок и соединяется с сайтом. */
object WebViewWarmer {
    private const val TAG = "WebViewWarmer"

    private var started = false

    /** Загружает движок и держит наготове один процесс для страницы. Звать с главного потока. */
    fun start(context: Context) {
        if (started) return
        started = true
        val background = Executors.newSingleThreadExecutor()
        val config = WebViewStartUpConfig.Builder(background).setShouldRunUiThreadStartUpTasks(true).build()
        WebViewCompat.startUpWebView(context.applicationContext, config,
            object : WebViewOutcomeReceiver<WebViewStartUpResult, WebViewStartupException> {
                override fun onResult(result: WebViewStartUpResult) {
                    Handler(Looper.getMainLooper()).post { prepareRenderer() }
                    background.shutdown()
                }

                override fun onError(error: WebViewStartupException) {
                    Log.w(TAG, "the engine stays cold", error)
                    background.shutdown()
                }
            })
    }

    private fun prepareRenderer() {
        if (!WebViewProfiles.isSupported || !WebViewFeature.isFeatureSupported(WebViewFeature.WARM_UP_RENDERER_PROCESS)) return
        try {
            ProfileStore.getInstance().getProfile(androidx.webkit.Profile.DEFAULT_PROFILE_NAME)?.warmUpRendererProcess()
        } catch (e: RuntimeException) {
            Log.w(TAG, "the page process stays cold", e)
        }
    }

    /** Соединяется с сайтом [url] в профиле вкладки [view], ничего с него не загружая */
    fun connect(view: WebView, url: String) {
        if (!url.startsWith("https://")) return
        if (!WebViewProfiles.isSupported || !WebViewFeature.isFeatureSupported(WebViewFeature.PRECONNECT)) return
        try {
            WebViewCompat.getProfile(view).preconnect(url)
        } catch (e: RuntimeException) {
            Log.w(TAG, "no early connection", e)
        }
    }
}
