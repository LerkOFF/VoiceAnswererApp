package ru.babushkaneyro.voiceanswerer.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** Один запрос — один ответ. Контекст (messages, history) не передаём и не храним (plan-button-only). */
interface AskApi {
    @POST("ask")
    suspend fun ask(@Body request: AskRequest): Response<AskResponse>
}

/** Только текущий вопрос. Не добавлять поля: messages, history, previous_questions, conversation_id. */
data class AskRequest(
    val text: String,
    val lang: String = "ru",
    val device_context: DeviceContext? = null
)

data class DeviceContext(
    val battery_percent: Int?,
    val is_charging: Boolean?
)

data class AskResponse(
    val answer_text: String,
    val mode: String? = null,
    val need_clarify: Boolean? = null
)
