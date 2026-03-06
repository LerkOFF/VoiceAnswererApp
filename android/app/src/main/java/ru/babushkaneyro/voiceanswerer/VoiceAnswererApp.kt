package ru.babushkaneyro.voiceanswerer

import android.app.Application
import android.content.res.Configuration
import java.util.Locale

class VoiceAnswererApp : Application() {

    override fun onCreate() {
        super.onCreate()
        forceRussianLocale()
    }

    /** Принудительно выставляем русскую локаль — STT и TTS используют её как fallback. */
    private fun forceRussianLocale() {
        val russian = Locale("ru", "RU")
        Locale.setDefault(russian)
        val config = Configuration(resources.configuration).apply {
            setLocale(russian)
        }
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
