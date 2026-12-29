package com.phlox.tvwebbrowser.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import com.phlox.tvwebbrowser.TVBro

/**
 * Главный экран держит с ней связь, пока он открыт, и браузер готовится заранее: фильтр рекламы и движок сайтов уже
 * в памяти, когда по нему нажмут. Связь отпустили — система вправе выгрузить браузер, как любую другую программу.
 */
class WarmService : Service() {
    private val binder = Binder()

    override fun onBind(intent: Intent?): IBinder {
        TVBro.instance.warmUp()
        return binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        TVBro.instance.warmUp()
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
