package com.buqet.vereteno

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat

class ProxyService : Service() {
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Vereteno", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification("Прокси запускается"))
        Thread {
            try {
                val links = NativeBridge.start(intent?.getIntExtra("port", 1443) ?: 1443, intent?.getStringExtra("secret") ?: "")
                updateNotification(if (links.startsWith("ERROR:")) links else "Прокси работает")
            } catch (error: Throwable) {
                updateNotification("Ошибка запуска: ${error.message ?: error.javaClass.simpleName}")
                stopSelf()
            }
        }.start()
        return START_STICKY
    }

    override fun onDestroy() {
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

    companion object { private const val CHANNEL = "vereteno_proxy"; private const val NOTIFICATION_ID = 1001 }
}
