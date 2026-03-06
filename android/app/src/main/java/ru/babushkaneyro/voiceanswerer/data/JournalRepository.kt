package ru.babushkaneyro.voiceanswerer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val MAX_ENTRIES = 100
private const val FILE_NAME = "request_journal.json"
private const val KEY_ENTRIES = "entries"

object JournalRepository {

    private fun file(context: Context): File =
        File(context.filesDir, FILE_NAME)

    fun add(context: Context, question: String, response: String) {
        val entry = JournalEntry(
            question = question,
            response = response,
            timestampMillis = System.currentTimeMillis()
        )
        val list = getEntries(context).toMutableList()
        list.add(0, entry)
        val trimmed = list.take(MAX_ENTRIES)
        save(context, trimmed)
    }

    fun getEntries(context: Context): List<JournalEntry> {
        val f = file(context)
        if (!f.exists()) return emptyList()
        return runCatching {
            val json = JSONObject(f.readText())
            val arr = json.optJSONArray(KEY_ENTRIES) ?: return@runCatching emptyList()
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                JournalEntry(
                    question = obj.optString("question", ""),
                    response = obj.optString("response", ""),
                    timestampMillis = obj.optLong("timestampMillis", 0L)
                )
            }
        }.getOrElse { emptyList() }
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    private fun save(context: Context, entries: List<JournalEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("question", e.question)
                put("response", e.response)
                put("timestampMillis", e.timestampMillis)
            })
        }
        val json = JSONObject().put(KEY_ENTRIES, arr)
        file(context).writeText(json.toString())
    }
}
