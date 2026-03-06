package ru.babushkaneyro.voiceanswerer.ui

/**
 * Состояния экрана голосового ответчика (MVP).
 * Переходы: IDLE -> LISTENING -> THINKING -> SPEAKING -> IDLE
 * При ошибке: * -> ERROR -> IDLE
 */
enum class AnswererState {
    IDLE,       // Ожидание нажатия "Слушать"
    LISTENING,  // Запись речи, ожидание фразы
    THINKING,   // Запрос обработан, ожидание ответа (локально или с сервера)
    SPEAKING,   // TTS озвучивает ответ
    ERROR       // Ошибка (озвучивается и вибрация длинная)
}
