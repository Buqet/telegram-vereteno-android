package com.buqet.vereteno

object NativeBridge {
    private val loadError: String? = runCatching {
        System.loadLibrary("vereteno_android")
    }.exceptionOrNull()?.let { "Не удалось загрузить native-библиотеку: ${it.message}" }

    fun start(port: Int, secret: String): String = runCatching {
        loadError ?: nativeStart(port, secret)
    }.getOrElse { "ERROR: ${it.message ?: it.javaClass.simpleName}" }

    fun stop() = runCatching { if (loadError == null) nativeStop() }

    fun networkChanged() = runCatching { if (loadError == null) nativeNetworkChanged() }

    fun status(): Int = runCatching { if (loadError == null) nativeStatus() else 0 }.getOrDefault(0)

    fun activeConnections(): Long = runCatching {
        if (loadError == null) nativeActiveConnections() else 0
    }.getOrDefault(0)

    fun links(): String = runCatching {
        if (loadError == null) nativeLinks() else "ERROR: $loadError"
    }.getOrDefault("")

    private external fun nativeStart(port: Int, secret: String): String
    private external fun nativeStop()
    private external fun nativeNetworkChanged()
    private external fun nativeStatus(): Int
    private external fun nativeActiveConnections(): Long
    private external fun nativeLinks(): String
}
