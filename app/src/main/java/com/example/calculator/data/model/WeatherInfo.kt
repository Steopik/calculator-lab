package com.example.calculator.data.model

data class WeatherInfo(
    val city: String = "London",
    val temperatureText: String = "—",
    val windText: String = "—",
    val conditionText: String = "—",
    val updatedText: String = "Not loaded"
)
