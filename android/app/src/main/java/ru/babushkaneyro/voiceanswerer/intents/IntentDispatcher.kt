package ru.babushkaneyro.voiceanswerer.intents

/**
 * Диспетчер намерений: по тексту запроса решает, обрабатывать локально или отправлять на сервер.
 * Локальные команды (работают без интернета): время, заряд батареи.
 * - время: "сколько время", "сколько времени", "который час", "время" и т.п.
 * - батарея: "заряд батареи", "батарея", "сколько батареи" и т.п.
 * - иначе -> запрос на сервер /ask (нужен интернет)
 */
object IntentDispatcher {

    private val BATTERY_KEYWORDS = setOf(
        "заряд батареи", "батарея", "сколько батареи", "заряд", "уровень заряда"
    )
    private val TIME_KEYWORDS = setOf(
        "сколько время", "сколько времени", "который час", "время", "времени", "час", "дата", "число", "какой день"
    )

    enum class Route {
        LOCAL_BATTERY,
        LOCAL_TIME,
        SERVER_ASK
    }

    fun route(userText: String): Route {
        val normalized = userText.lowercase().trim()
        if (normalized.isBlank()) return Route.SERVER_ASK
        if (BATTERY_KEYWORDS.any { normalized == it || normalized.contains(it) }) return Route.LOCAL_BATTERY
        if (TIME_KEYWORDS.any { normalized == it || normalized.contains(it) }) return Route.LOCAL_TIME
        return Route.SERVER_ASK
    }
}
