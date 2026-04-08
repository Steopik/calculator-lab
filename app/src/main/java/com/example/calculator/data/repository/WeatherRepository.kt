package com.example.calculator.data.repository

import com.example.calculator.data.model.WeatherInfo
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class WeatherRepository {

    fun loadWeather(city: String, onDone: (Result<WeatherInfo>) -> Unit) {
        Thread {
            runCatching {
                val encoded = URLEncoder.encode(city.trim(), Charsets.UTF_8.name())
                val geoUrl = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                val geoJson = requestJson(geoUrl)
                val results = geoJson.optJSONArray("results") ?: error("City not found")
                if (results.length() == 0) error("City not found")
                val first = results.getJSONObject(0)
                val lat = first.getDouble("latitude")
                val lon = first.getDouble("longitude")
                val resolvedName = buildString {
                    append(first.optString("name", city))
                    val country = first.optString("country", "")
                    if (country.isNotBlank()) {
                        append(", ")
                        append(country)
                    }
                }
                val forecastUrl = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,wind_speed_10m,weather_code&timezone=auto"
                )
                val weatherJson = requestJson(forecastUrl)
                val current = weatherJson.getJSONObject("current")
                WeatherInfo(
                    city = resolvedName,
                    temperatureText = "${current.optDouble("temperature_2m")}°C",
                    windText = "${current.optDouble("wind_speed_10m")} km/h",
                    conditionText = weatherCodeToText(current.optInt("weather_code")),
                    updatedText = current.optString("time", "Unknown time")
                )
            }.fold(onSuccess = { onDone(Result.success(it)) }, onFailure = { onDone(Result.failure(it)) })
        }.start()
    }

    private fun requestJson(url: URL): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        connection.inputStream.bufferedReader().use { return JSONObject(it.readText()) }
    }

    private fun weatherCodeToText(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Code $code"
    }
}
