package com.phlox.tvwebbrowser.activity.main.view.start

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import com.phlox.tvwebbrowser.model.HomePageLink
import com.phlox.tvwebbrowser.singleton.FaviconsPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Значки сайтов: из памяти, потом с диска, потом из сети */
object SiteIcons {
    private val TAG = SiteIcons::class.java.simpleName
    private const val MAX_BYTES = 512 * 1024
    private const val TIMEOUT_MS = 8000
    private val memory = LruCache<String, Bitmap>(24)

    /** Значок сайта, на котором лежит страница [url] */
    suspend fun get(context: Context, url: String): Bitmap? = FaviconsPool.get(url)

    /** Значок плитки. У Карт и Новостей одно имя сайта, а значки разные, поэтому плитка хранит адрес своего */
    suspend fun ofLink(context: Context, link: HomePageLink): Bitmap? {
        val address = link.favicon?.takeIf { it.startsWith("https://") } ?: return FaviconsPool.get(link.url)
        memory[address]?.let { return it }
        val own = withContext(Dispatchers.IO) {
            val file = File(File(context.cacheDir, "site-icons"), nameOf(address))
            val bytes = file.takeIf { it.isFile }?.readBytes() ?: download(address)
            val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            if (bitmap != null && !file.isFile) {
                file.parentFile?.mkdirs()
                file.writeBytes(bytes)
            }
            bitmap
        } ?: return FaviconsPool.get(link.url)
        memory.put(address, own)
        return own
    }

    private fun download(address: String): ByteArray? = try {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) null
            else connection.inputStream.use { it.readBytes() }.takeIf { it.size <= MAX_BYTES }
        } finally {
            connection.disconnect()
        }
    } catch (e: IOException) {
        Log.w(TAG, "no icon at $address", e)
        null
    }

    private fun nameOf(address: String) = MessageDigest.getInstance("SHA-1").digest(address.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
