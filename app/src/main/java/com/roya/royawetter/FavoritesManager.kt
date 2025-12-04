package com.roya.royawetter

import android.content.Context
import android.content.SharedPreferences

object FavoritesManager {
    private const val PREFS_NAME = "favorites_prefs"
    private const val KEY_FAVORITES = "favorite_cities"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getFavoriteCities(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
    }

    fun isFavorite(context: Context, cityName: String): Boolean {
        return getFavoriteCities(context).contains(cityName)
    }

    fun addFavorite(context: Context, cityName: String) {
        val favorites = getFavoriteCities(context).toMutableSet()
        favorites.add(cityName)
        getPrefs(context).edit().putStringSet(KEY_FAVORITES, favorites).apply()
    }

    fun removeFavorite(context: Context, cityName: String) {
        val favorites = getFavoriteCities(context).toMutableSet()
        favorites.remove(cityName)
        getPrefs(context).edit().putStringSet(KEY_FAVORITES, favorites).apply()
    }

    fun toggleFavorite(context: Context, cityName: String) {
        if (isFavorite(context, cityName)) {
            removeFavorite(context, cityName)
        } else {
            addFavorite(context, cityName)
        }
    }

    fun getFavoriteCityObjects(context: Context): List<City> {
        val favoriteNames = getFavoriteCities(context)
        return Cities.all.filter { favoriteNames.contains(it.name) }
    }
}

