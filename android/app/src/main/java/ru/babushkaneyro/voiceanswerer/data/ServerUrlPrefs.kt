package ru.babushkaneyro.voiceanswerer.data

import android.content.Context
import android.content.SharedPreferences

private const val PREFS_NAME = "voice_answerer_prefs"
private const val KEY_SERVER_URL = "server_url"

object ServerUrlPrefs {

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(context: Context): String =
        prefs(context).getString(KEY_SERVER_URL, "")?.trim() ?: ""

    fun set(context: Context, url: String) {
        prefs(context).edit().putString(KEY_SERVER_URL, url.trim()).apply()
    }
}
