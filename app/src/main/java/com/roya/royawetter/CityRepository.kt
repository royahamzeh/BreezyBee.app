package com.roya.royawetter

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object CityRepository {

    private fun buildGeocodingUrl(query: String, count: Int = 10): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=$count&language=en&format=json"
    }

    suspend fun searchCities(query: String, count: Int = 10): List<City> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        val urlString = buildGeocodingUrl(query.trim(), count)
        val url = URL(urlString)
        val results = mutableListOf<City>()

        try {
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
            }

            if (connection.responseCode != 200) {
                return@withContext emptyList()
            }

            BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                val response = buildString {
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        append(line)
                    }
                }

                val json = JSONObject(response)
                val items = json.optJSONArray("results") ?: return@withContext emptyList()

                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    val latitude = item.optDouble("latitude", Double.NaN)
                    val longitude = item.optDouble("longitude", Double.NaN)
                    val country = item.optString("country", "")
                    val admin1 = item.optString("admin1", "")

                    if (name.isNotBlank() && !latitude.isNaN() && !longitude.isNaN()) {
                        val displayName = buildString {
                            append(name)
                            if (admin1.isNotBlank()) {
                                append(", ")
                                append(admin1)
                            }
                            if (country.isNotBlank()) {
                                append(", ")
                                append(country)
                            }
                        }
                        results.add(
                            City(
                                name = displayName,
                                latitude = latitude,
                                longitude = longitude
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        return@withContext results
    }
}


