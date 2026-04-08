package com.example.calculator.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.calculator.data.model.HistoryEntry
import com.example.calculator.data.model.ThemeConfig
import com.example.calculator.data.model.WeatherInfo
import com.example.calculator.data.repository.AuthRepository
import com.example.calculator.data.repository.CloudRepository
import com.example.calculator.data.repository.WeatherRepository
import com.example.calculator.domain.CalculatorEvaluator
import com.google.firebase.messaging.FirebaseMessaging
import java.text.DecimalFormat

class CalculatorViewModel : ViewModel() {
    private val evaluator = CalculatorEvaluator()
    private val authRepository = AuthRepository()
    private val cloudRepository = CloudRepository()
    private val weatherRepository = WeatherRepository()
    private val decimalFormat = DecimalFormat("0.##########")

    private val _expression = MutableLiveData("")
    val expression: LiveData<String> = _expression

    private val _result = MutableLiveData("0")
    val result: LiveData<String> = _result

    private val _history = MutableLiveData<List<HistoryEntry>>(emptyList())
    val history: LiveData<List<HistoryEntry>> = _history

    private val _themeConfig = MutableLiveData(ThemeConfig())
    val themeConfig: LiveData<ThemeConfig> = _themeConfig

    private val _weatherStatus = MutableLiveData("Weather API is ready.")
    val weatherStatus: LiveData<String> = _weatherStatus

    private val _weatherInfo = MutableLiveData(WeatherInfo())
    val weatherInfo: LiveData<WeatherInfo> = _weatherInfo

    private val _isUnlocked = MutableLiveData(false)
    val isUnlocked: LiveData<Boolean> = _isUnlocked

    private val _lastError = MutableLiveData<String?>(null)
    val lastError: LiveData<String?> = _lastError

    private var currentUid: String? = null

    fun connectCloud() {
        authRepository.ensureSignedIn { result ->
            result.onSuccess { uid ->
                currentUid = uid
                loadTheme()
                loadHistory()
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token -> cloudRepository.saveMessagingToken(uid, token) }
            }
        }
    }

    fun loadWeather(city: String) {
        val targetCity = city.ifBlank { "London" }
        _weatherStatus.postValue("Loading weather…")
        weatherRepository.loadWeather(targetCity) { result ->
            result.onSuccess {
                _weatherInfo.postValue(it)
                _weatherStatus.postValue("Weather loaded successfully")
            }.onFailure {
                _weatherStatus.postValue(it.message ?: "Weather request failed")
            }
        }
    }

    fun append(value: String) {
        _expression.value = (_expression.value ?: "") + value
    }

    fun clear() {
        _expression.value = ""
        _result.value = "0"
        _lastError.value = null
    }

    fun backspace() {
        val current = _expression.value.orEmpty()
        if (current.isNotEmpty()) _expression.value = current.dropLast(1)
    }

    fun evaluate() {
        val expr = _expression.value.orEmpty()
        if (expr.isBlank()) return
        try {
            val answer = evaluator.evaluate(expr)
            val formatted = decimalFormat.format(answer)
            _result.value = formatted
            _expression.value = formatted
            val entry = HistoryEntry(expr, formatted)
            val updated = listOf(entry) + (_history.value ?: emptyList())
            _history.value = updated.take(30)
            _lastError.value = null
            currentUid?.let { uid -> cloudRepository.addHistory(uid, entry) { } }
        } catch (t: Throwable) {
            _result.value = "Error"
            _lastError.value = t.message ?: "Error"
        }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    fun copyHistoryEntryToExpression(entry: HistoryEntry) {
        _expression.value = entry.expression
        _result.value = entry.result
    }

    fun setThemeColor(color: Int) {
        val config = ThemeConfig(primaryColor = color, darkMode = true)
        _themeConfig.value = config
        currentUid?.let { uid -> cloudRepository.saveTheme(uid, config) { } }
    }

    fun markUnlocked(value: Boolean) {
        _isUnlocked.value = value
    }

    private fun loadTheme() {
        val uid = currentUid ?: return
        cloudRepository.loadTheme(uid) { result -> result.onSuccess { _themeConfig.postValue(it) } }
    }

    private fun loadHistory() {
        val uid = currentUid ?: return
        cloudRepository.loadHistory(uid) { result -> result.onSuccess { _history.postValue(it) } }
    }
}
