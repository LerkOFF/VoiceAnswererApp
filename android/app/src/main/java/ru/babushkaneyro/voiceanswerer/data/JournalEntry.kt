package ru.babushkaneyro.voiceanswerer.data

data class JournalEntry(
    val question: String,
    val response: String,
    val timestampMillis: Long
)
