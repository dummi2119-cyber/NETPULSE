package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.ScannerSettings

class ScannerPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("netpulse_prefs", Context.MODE_PRIVATE)

    fun load(): ScannerSettings = ScannerSettings(
        timeoutMs = prefs.getInt(KEY_TIMEOUT_MS, 700).coerceIn(250, 3000),
        maxConcurrency = prefs.getInt(KEY_CONCURRENCY, 40).coerceIn(10, 100),
        grabBanners = prefs.getBoolean(KEY_BANNERS, true),
        inspectTls = prefs.getBoolean(KEY_TLS, true),
        darkMode = prefs.getBoolean(KEY_DARK_MODE, true),
        proMode = prefs.getBoolean(KEY_PRO_MODE, false)
    )

    fun save(settings: ScannerSettings) {
        prefs.edit()
            .putInt(KEY_TIMEOUT_MS, settings.timeoutMs)
            .putInt(KEY_CONCURRENCY, settings.maxConcurrency)
            .putBoolean(KEY_BANNERS, settings.grabBanners)
            .putBoolean(KEY_TLS, settings.inspectTls)
            .putBoolean(KEY_DARK_MODE, settings.darkMode)
            .putBoolean(KEY_PRO_MODE, settings.proMode)
            .apply()
    }

    private companion object {
        const val KEY_TIMEOUT_MS = "timeout_ms"
        const val KEY_CONCURRENCY = "concurrency"
        const val KEY_BANNERS = "grab_banners"
        const val KEY_TLS = "inspect_tls"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_PRO_MODE = "pro_mode"
    }
}
