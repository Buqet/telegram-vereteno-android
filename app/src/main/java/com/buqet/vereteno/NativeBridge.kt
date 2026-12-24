package com.buqet.vereteno

object NativeBridge {
    init { System.loadLibrary("vereteno_android") }
    external fun start(port: Int, secret: String): String
    external fun stop()
    external fun status(): Int
    external fun activeConnections(): Long
}
