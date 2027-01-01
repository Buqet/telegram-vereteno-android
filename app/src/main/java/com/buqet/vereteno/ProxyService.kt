package com.buqet.vereteno

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.IBinder
import androidx.core.app.NotificationCompat

class ProxyService : Service() {
    private var lastNetwork: Network? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            // Первый вызов сразу после регистрации сообщает о текущей сети.
            val previous = lastNetwork
            lastNetwork = network
            if (previous != null && previous != network) NativeBridge.networkChanged()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Vereteno", NotificationManager.IMPORTANCE_LOW))
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(networkCallback)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastError = null
        startForeground(NOTIFICATION_ID, notification("Прокси запускается"))
        Thread {
            try {
                val settings = Settings(this)
                val links = NativeBridge.start(settings.port, settings.secret)
                if (links.startsWith("ERROR:")) lastError = links
                updateNotification(if (links.startsWith("ERROR:")) links else "Прокси работает")
            } catch (error: Throwable) {
                lastError = "ERROR: ${error.message ?: error.javaClass.simpleName}"
                updateNotification("Ошибка запуска: ${error.message ?: error.javaClass.simpleName}")
                stopSelf()
            }
        }.start()
        return START_STICKY
    }

    override fun onDestroy() {
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(networkCallback)
        NativeBridge.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notification(text: String): Notification = NotificationCompat.Builder(this, CHANNEL)
        .setContentTitle("Vereteno")
        .setContentText(text)
        .setSmallIcon(android.R.drawable.stat_sys_upload)
        .setOngoing(true)
        .build()

    private fun updateNotification(text: String) = getSystemService(NotificationManager::class.java)
        .notify(NOTIFICATION_ID, notification(text))

    companion object {
        /** Ошибка последнего запуска, её читает экран. */
        @Volatile var lastError: String? = null
        private const val CHANNEL = "vereteno_proxy"
        private const val NOTIFICATION_ID = 1001
    }
}
