package ru.babushkaneyro.voiceanswerer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import ru.babushkaneyro.voiceanswerer.data.AskApi
import ru.babushkaneyro.voiceanswerer.data.AskRequest
import ru.babushkaneyro.voiceanswerer.data.DeviceContext
import ru.babushkaneyro.voiceanswerer.data.JournalRepository
import ru.babushkaneyro.voiceanswerer.data.ServerUrlPrefs
import ru.babushkaneyro.voiceanswerer.data.createApi
import ru.babushkaneyro.voiceanswerer.intents.IntentDispatcher
import ru.babushkaneyro.voiceanswerer.intents.LocalBatteryHandler
import ru.babushkaneyro.voiceanswerer.intents.LocalTimeHandler
import ru.babushkaneyro.voiceanswerer.speech.SpeechCapture
import ru.babushkaneyro.voiceanswerer.tts.TtsSpeaker
import ru.babushkaneyro.voiceanswerer.util.NetworkHelper
import ru.babushkaneyro.voiceanswerer.util.VibrationHelper
import ru.babushkaneyro.voiceanswerer.R

/**
 * Один вопрос — один ответ (plan-button-only).
 * Одно нажатие кнопки → один запуск STT → один запрос на сервер (только текущий text) → один ответ. История не передаётся.
 */
class AnswererViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext
    private val speechCapture = SpeechCapture(app)
    private val ttsSpeaker = TtsSpeaker(app)
    // API создаётся при каждом запросе (актуальный URL из настроек). В запрос передаём только текущий вопрос, без истории.

    private val _state = MutableStateFlow(AnswererState.IDLE)
    val state: StateFlow<AnswererState> = _state.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var listenTimeoutJob: Job? = null
    private val listenTimeoutMs = 10_000L

    /** Если в THINKING больше 3 секунд — озвучиваем «Подождите, я думаю». Отменяется при ответе/ошибке. */
    private var thinkingHintJob: Job? = null
    private val thinkingHintDelayMs = 3_000L

    /** True, если пользователь сам нажал «Стоп» — тогда не озвучиваем «не расслышала» и т.п. */
    private var userCancelledListening = false

    init {
        ttsSpeaker.init { }
    }

    fun onButtonClick() {
        when (_state.value) {
            AnswererState.IDLE -> startListening()
            AnswererState.LISTENING -> stopListening()
            AnswererState.SPEAKING -> stopSpeaking()
            AnswererState.THINKING -> { /* ожидание ответа сервера */ }
            AnswererState.ERROR -> _state.value = AnswererState.IDLE
        }
    }

    fun stopSpeaking() {
        if (_state.value == AnswererState.SPEAKING) {
            ttsSpeaker.stop()
            _state.value = AnswererState.IDLE
        }
    }

    /** Один вопрос за одно нажатие: STT один раз, после результата/таймаута — обработка, без ожидания следующих фраз. */
    private fun startListening() {
        userCancelledListening = false
        _state.value = AnswererState.LISTENING
        VibrationHelper.short(app)
        speechCapture.startListening(
            onResult = { text -> viewModelScope.launch { onSpeechResult(text) } },
            onError = { msg -> viewModelScope.launch { onSpeechError(msg) } },
            onReady = { listenTimeoutJob?.cancel(); startListenTimeout() }
        )
    }

    private fun startListenTimeout() {
        listenTimeoutJob = viewModelScope.launch {
            delay(listenTimeoutMs)
            if (_state.value == AnswererState.LISTENING) {
                speechCapture.stopListening()
                onSpeechError("Время вышло. Скажите ещё раз.")
            }
        }
    }

    private fun stopListening() {
        listenTimeoutJob?.cancel()
        listenTimeoutJob = null
        userCancelledListening = true
        speechCapture.stopListening()
        _state.value = AnswererState.IDLE
    }

    private suspend fun onSpeechResult(text: String) {
        listenTimeoutJob?.cancel()
        listenTimeoutJob = null
        if (_state.value != AnswererState.LISTENING) return
        if (userCancelledListening) {
            userCancelledListening = false
            return
        }
        if (text.isBlank()) {
            _state.value = AnswererState.IDLE
            return
        }
        userCancelledListening = false
        _state.value = AnswererState.THINKING
        VibrationHelper.doubleVibe(app)
        startThinkingHint()
        processQuery(text)
    }

    private fun startThinkingHint() {
        thinkingHintJob?.cancel()
        thinkingHintJob = viewModelScope.launch {
            delay(thinkingHintDelayMs)
            if (_state.value == AnswererState.THINKING) {
                val hint = app.getString(R.string.thinking_wait_tts)
                ttsSpeaker.speak(hint, onDone = {}, onError = {})
            }
            thinkingHintJob = null
        }
    }

    private fun cancelThinkingHint() {
        thinkingHintJob?.cancel()
        thinkingHintJob = null
    }

    private suspend fun onSpeechError(message: String) {
        listenTimeoutJob?.cancel()
        if (userCancelledListening) {
            userCancelledListening = false
            _state.value = AnswererState.IDLE
            return
        }
        setError(message)
    }

    private suspend fun processQuery(userText: String) {
        val route = IntentDispatcher.route(userText)
        val answer = when (route) {
            IntentDispatcher.Route.LOCAL_BATTERY -> LocalBatteryHandler.getBatteryAnswer(app)
            IntentDispatcher.Route.LOCAL_TIME -> LocalTimeHandler.getAnswer(userText)
            IntentDispatcher.Route.SERVER_ASK -> {
                if (!NetworkHelper.hasInternet(app)) {
                    "Отсутствует подключение к интернету."
                } else if (ServerUrlPrefs.get(app).isBlank()) {
                    "Укажите адрес сервера в настройках."
                } else withContext(Dispatchers.IO) {
                    try {
                        val (percent, isCharging) = LocalBatteryHandler.getBatteryContext(app)
                        val ctx = DeviceContext(percent, isCharging)
                        val api: AskApi = createApi(app)
                        val response = api.ask(AskRequest(userText, "ru", ctx))
                        if (response.isSuccessful) {
                            response.body()?.answer_text ?: "Нет ответа."
                        } else {
                            val code = response.code()
                            val body = response.errorBody()?.string()?.take(100) ?: ""
                            when (code) {
                                404 -> "Сервер не найден. Проверьте адрес в настройках: должен быть вид https://адрес:8000/"
                                500 -> "Ошибка сервера 500. Проверьте логи на сервере."
                                else -> "Ошибка сервера $code. $body"
                            }
                        }
                    } catch (e: Exception) {
                        val msg = e.message ?: ""
                        when {
                            msg.contains("Unable to resolve host", true) ->
                                "Не удаётся найти сервер. Проверьте адрес в настройках."
                            msg.contains("Failed to connect", true) ->
                                "Нет связи с сервером. Проверьте адрес и что сервер запущен."
                            msg.contains("timeout", true) ->
                                "Сервер не ответил вовремя. Проверьте интернет и адрес."
                            else ->
                                "Ошибка: $msg"
                        }
                    }
                }
            }
        }
        JournalRepository.add(app, userText, answer)
        speakAnswer(answer)
    }

    private fun speakAnswer(text: String) {
        cancelThinkingHint()
        _state.value = AnswererState.SPEAKING
        _statusMessage.value = null
        ttsSpeaker.speak(text,
            onDone = { _state.value = AnswererState.IDLE },
            onError = { setError("Ошибка озвучки") }
        )
    }

    private fun setError(message: String) {
        cancelThinkingHint()
        _state.value = AnswererState.ERROR
        _statusMessage.value = message
        VibrationHelper.long(app)
        viewModelScope.launch {
            ttsSpeaker.speak(message, onDone = { _state.value = AnswererState.IDLE }, onError = { _state.value = AnswererState.IDLE })
        }
    }

    override fun onCleared() {
        super.onCleared()
        listenTimeoutJob?.cancel()
        thinkingHintJob?.cancel()
        speechCapture.destroy()
        ttsSpeaker.shutdown()
    }
}
