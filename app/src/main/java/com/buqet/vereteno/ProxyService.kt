package com.buqet.vereteno

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.concurrent.Executors

class ProxyService : Service() {
    private var lastNetwork: Network? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var destroyed = false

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
        lifecycle.execute {
            // Повторная команда не должна запускать второй прокси.
            if (NativeBridge.status() == 1) {
                updateNotification("Прокси работает")
                return@execute
            }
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
        }
        return START_STICKY
    }

    override fun onDestroy() {
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(networkCallback)
        destroyed = true
        // Выполнится после незавершённого запуска и не займёт главный поток.
        lifecycle.execute { NativeBridge.stop() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notification(text: String): Notification = NotificationCompat.Builder(this, CHANNEL)
        .setContentTitle("Vereteno")
        .setContentText(text)
        .setSmallIcon(android.R.drawable.stat_sys_upload)
        .setOngoing(true)
        .build()

    private fun updateNotification(text: String) {
        // На главном потоке, чтобы не вернуть уведомление после остановки службы.
        mainHandler.post {
            if (!destroyed) getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, notification(text))
        }
    }

    companion object {
        /** Один поток на все экземпляры службы: запуски и остановки идут по очереди. */
        private val lifecycle = Executors.newSingleThreadExecutor()

        /** Ошибка последнего запуска, её читает экран. */
        @Volatile var lastError: String? = null
        private const val CHANNEL = "vereteno_proxy"
        private const val NOTIFICATION_ID = 1001
    }
}
