package com.roya.royawetter

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object WeatherRepository {
	private fun buildCurrentWeatherUrl(latitude: Double, longitude: Double): String {
		return "https://api.open-meteo.com/v1/forecast?latitude=${latitude}&longitude=${longitude}&current_weather=true"
	}

	private fun buildForecastUrl(latitude: Double, longitude: Double): String {
		return "https://api.open-meteo.com/v1/forecast?latitude=${latitude}&longitude=${longitude}&daily=temperature_2m_max,temperature_2m_min,weathercode&forecast_days=7&timezone=auto"
	}

	suspend fun fetchCurrentWeather(latitude: Double, longitude: Double): CurrentWeather? = withContext(Dispatchers.IO) {
		val urlString = buildCurrentWeatherUrl(latitude, longitude)
		val url = URL(urlString)
		try {
			val connection = (url.openConnection() as HttpURLConnection).apply {
				requestMethod = "GET"
				connectTimeout = 10000
				readTimeout = 10000
			}
			val code = connection.responseCode
			if (code != 200) return@withContext null
			var result: CurrentWeather? = null
			BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
				val response = buildString {
					var line: String?
					while (reader.readLine().also { line = it } != null) append(line)
				}
				val json = JSONObject(response)
				val current = json.optJSONObject("current_weather")
				if (current != null) {
					val temperature = current.optDouble("temperature", Double.NaN)
					val windspeed = current.optDouble("windspeed", Double.NaN)
					val codeWeather = current.optInt("weathercode", 0)
					val isDay = current.optInt("is_day", 1) == 1
					result = CurrentWeather(
						temperatureCelsius = temperature,
						windspeedKmh = windspeed,
						weatherCode = codeWeather,
						isDay = isDay
					)
				}
			}
			return@withContext result
		} catch (_: Exception) {
			return@withContext null
		}
	}

	suspend fun fetchDailyForecast(latitude: Double, longitude: Double): List<ForecastDay>? = withContext(Dispatchers.IO) {
		val urlString = buildForecastUrl(latitude, longitude)
		val url = URL(urlString)
		try {
			val connection = (url.openConnection() as HttpURLConnection).apply {
				requestMethod = "GET"
				connectTimeout = 10000
				readTimeout = 10000
			}
			val code = connection.responseCode
			if (code != 200) return@withContext null
			var result: List<ForecastDay>? = null
			BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
				val response = buildString {
					var line: String?
					while (reader.readLine().also { line = it } != null) append(line)
				}
				val json = JSONObject(response)
				val daily = json.optJSONObject("daily")
				if (daily != null) {
					val dates = daily.optJSONArray("time")
					val maxTemps = daily.optJSONArray("temperature_2m_max")
					val minTemps = daily.optJSONArray("temperature_2m_min")
					val weatherCodes = daily.optJSONArray("weathercode")
					
					if (dates != null && maxTemps != null && minTemps != null && weatherCodes != null) {
						val forecastList = mutableListOf<ForecastDay>()
						// Skip today (index 0) and get next 6 days (indices 1-6)
						val startIndex = 1
						val endIndex = minOf(7, dates.length())
						for (i in startIndex until endIndex) {
							val date = dates.optString(i, "")
							val maxTemp = maxTemps.optDouble(i, Double.NaN)
							val minTemp = minTemps.optDouble(i, Double.NaN)
							val code = weatherCodes.optInt(i, 0)
							if (date.isNotEmpty() && !maxTemp.isNaN() && !minTemp.isNaN()) {
								forecastList.add(ForecastDay(
									date = date,
									maxTemperature = maxTemp,
									minTemperature = minTemp,
									weatherCode = code
								))
							}
						}
						result = forecastList
					}
				}
			}
			return@withContext result
		} catch (_: Exception) {
			return@withContext null
		}
	}
}




