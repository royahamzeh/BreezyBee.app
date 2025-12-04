package com.roya.royawetter

data class CurrentWeather(
	val temperatureCelsius: Double,
	val windspeedKmh: Double,
	val weatherCode: Int,
	val isDay: Boolean
)

data class ForecastDay(
	val date: String,
	val maxTemperature: Double,
	val minTemperature: Double,
	val weatherCode: Int
)




