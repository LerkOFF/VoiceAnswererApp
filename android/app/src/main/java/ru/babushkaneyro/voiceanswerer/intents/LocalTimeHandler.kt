package ru.babushkaneyro.voiceanswerer.intents

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LocalTimeHandler {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale("ru"))
    private val dateFormat = SimpleDateFormat("d MMMM yyyy, EEEE", Locale("ru"))

    fun getTimeAnswer(): String {
        val now = Date()
        return "Сейчас ${timeFormat.format(now)}."
    }

    fun getDateAnswer(): String {
        val now = Date()
        return "Сегодня ${dateFormat.format(now)}."
    }

    fun getAnswer(userText: String): String {
        val lower = userText.lowercase()
        return when {
            lower.contains("дата") || lower.contains("число") || lower.contains("день") || lower.contains("какой день") ->
                getDateAnswer()
            else -> getTimeAnswer()
        }
    }
}
