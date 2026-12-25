package com.buqet.vereteno

import android.content.Context
import java.security.SecureRandom

/** Настройки, общие для экрана и службы: так ссылка не меняется между запусками. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("vereteno", Context.MODE_PRIVATE)

    var port: Int
        get() = prefs.getInt("port", 1443)
        set(value) = prefs.edit().putInt("port", value).apply()

    var secret: String
        get() = prefs.getString("secret", null) ?: newSecret().also { secret = it }
        set(value) = prefs.edit().putString("secret", value).apply()

    var theme: AppTheme
        get() = AppTheme.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: AppTheme.Sakura
        set(value) = prefs.edit().putString("theme", value.name).apply()

    fun newSecret(): String = ByteArray(16)
        .also { SecureRandom().nextBytes(it) }
        .joinToString("") { "%02x".format(it) }
}
