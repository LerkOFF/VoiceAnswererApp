package ru.babushkaneyro.voiceanswerer.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

private const val CONNECT_TIMEOUT = 15L
private const val READ_TIMEOUT = 15L
private const val CHECK_TIMEOUT = 10L

fun createApi(context: Context): AskApi =
    createApiWithBaseUrl(getServerBaseUrl(context))

/** API с произвольным base URL (для проверки по введённому в настройках адресу). */
fun createApiWithBaseUrl(baseUrl: String): AskApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
        .build()
    val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    return retrofit.create(AskApi::class.java)
}

/**
 * Преобразует введённый URL в origin (схема + хост + порт + /). Возвращает null если строка пустая или невалидная.
 */
fun buildOriginFromRaw(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val uri = Uri.parse(trimmed)
    val scheme = uri.scheme ?: return null
    val host = uri.host ?: return null
    val port = uri.port
    return if (port > 0 && port != 80 && port != 443) {
        "$scheme://$host:$port/"
    } else {
        "$scheme://$host/"
    }
}

/**
 * URL сервера (VPS) из настроек. Возвращает только origin (схема + хост + порт) с завершающим /,
 * чтобы запрос шёл на baseUrl + "ask", а не дублировал путь.
 */
fun getServerBaseUrl(context: Context): String {
    buildOriginFromRaw(ServerUrlPrefs.get(context))?.let { return it }
    return "http://localhost/"
}

/**
 * Проверяет доступность сервера по GET /health. Вызывать с Dispatchers.IO или из корутины.
 * @return сообщение об успехе или текст ошибки
 */
suspend fun checkServer(rawUrl: String): String = withContext(Dispatchers.IO) {
    val origin = buildOriginFromRaw(rawUrl)
    if (origin == null) return@withContext "Введите адрес сервера"
    val healthUrl = "${origin}health"
    val client = OkHttpClient.Builder()
        .connectTimeout(CHECK_TIMEOUT, TimeUnit.SECONDS)
        .readTimeout(CHECK_TIMEOUT, TimeUnit.SECONDS)
        .build()
    val request = Request.Builder().url(healthUrl).get().build()
    try {
        val response = client.newCall(request).execute()
        if (response.isSuccessful) {
            val body = response.body()?.string() ?: ""
            val keyOk = body.contains("\"llm_key_configured\": true", true) ||
                body.contains("\"llm_key_configured\":true", true)
            if (keyOk) "Сервер доступен. Ключ настроен."
            else "Сервер доступен, но ключ OpenAI НЕ настроен."
        } else {
            "Сервер ответил с кодом ${response.code()}"
        }
    } catch (e: Exception) {
        val msg = e.message ?: "Неизвестная ошибка"
        when {
            msg.contains("Unable to resolve host", true) -> "Не удаётся найти сервер. Проверьте адрес."
            msg.contains("Failed to connect", true) -> "Нет связи с сервером. Проверьте адрес и что сервер запущен."
            msg.contains("timeout", true) -> "Сервер не ответил вовремя."
            else -> "Ошибка: $msg"
        }
    }
}

/** Лёгкий вопрос для проверки ключа — короткий ответ, который можно озвучить. */
private const val CHECK_KEY_QUESTION = "Скажи одним словом: готов."

/**
 * Проверка ключа: отправляет лёгкий запрос на /ask и возвращает ответ сервера для озвучки.
 * Вызывать из корутины (IO не обязателен — Retrofit suspend сам переключит).
 */
suspend fun checkKey(rawUrl: String): String = withContext(Dispatchers.IO) {
    val origin = buildOriginFromRaw(rawUrl)
    if (origin == null) return@withContext "Введите адрес сервера."
    val api = createApiWithBaseUrl(origin)
    try {
        val response = api.ask(AskRequest(CHECK_KEY_QUESTION, "ru", null))
        if (response.isSuccessful) {
            response.body()?.answer_text?.takeIf { it.isNotBlank() }
                ?: "Сервер ответил пустым сообщением."
        } else {
            when (response.code()) {
                404 -> "Сервер не найден. Проверьте адрес."
                500 -> "Ошибка сервера. Возможно, ключ не настроен."
                else -> "Ошибка ${response.code()}."
            }
        }
    } catch (e: Exception) {
        val msg = e.message ?: ""
        when {
            msg.contains("Unable to resolve host", true) -> "Не удаётся найти сервер."
            msg.contains("Failed to connect", true) -> "Нет связи с сервером."
            msg.contains("timeout", true) -> "Сервер не ответил вовремя."
            else -> "Ошибка: $msg"
        }
    }
}
