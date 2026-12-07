package com.example.jogjavista.storage

import android.content.Context
import com.example.jogjavista.data.TourismPlace
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object FavoriteStorage {

    private const val PREF_NAME = "JogjaVistaPrefs"
    private const val KEY_FAVORITES = "favorite_places"

    private val gson = Gson()

    fun getFavorites(context: Context): MutableList<TourismPlace> {

        val prefs = context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

        val json = prefs.getString(KEY_FAVORITES, "[]")

        val type = object : TypeToken<MutableList<TourismPlace>>() {}.type

        return gson.fromJson(json, type)
            ?: mutableListOf()
    }

    fun isFavorite(
        context: Context,
        id: String
    ): Boolean {

        return getFavorites(context).any {
            it.id == id
        }
    }

    fun toggleFavorite(
        context: Context,
        place: TourismPlace
    ): Boolean {

        val favorites = getFavorites(context)

        val existing = favorites.find {
            it.id == place.id
        }

        val isSaved: Boolean

        if (existing != null) {
            favorites.removeAll { it.id == place.id }
            isSaved = false
        } else {
            favorites.add(place)
            isSaved = true
        }

        val prefs = context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

        prefs.edit()
            .putString(KEY_FAVORITES, gson.toJson(favorites))
            .apply()

        return isSaved
    }
}
