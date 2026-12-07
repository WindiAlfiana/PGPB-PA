package com.example.jogjavista.network

import android.content.Context
import com.example.jogjavista.data.OverpassResponse
import com.example.jogjavista.data.TourismPlace
import com.google.gson.Gson

object OfflineTourismRepository {

    // Cache seluruh data wisata di memori
    private var allPlaces: List<TourismPlace>? = null

    // Membaca seluruh data dari file JSON lokal
    @Synchronized
    fun getAllPlaces(context: Context): List<TourismPlace> {

        allPlaces?.let {
            return it
        }

        val json = context.applicationContext.assets
            .open("tourism_places.json")
            .bufferedReader()
            .use {
                it.readText()
            }

        // Mengubah JSON menjadi objek OverpassResponse
        val response = Gson().fromJson(
            json,
            OverpassResponse::class.java
        )

        // Mengubah objek OSM menjadi destinasi wisata
        val places = response.elements
            .mapNotNull {
                it.toTourismPlace()
            }
            .distinctBy {
                it.id
            }
            .sortedBy {
                it.name
            }

        allPlaces = places

        return places
    }

    // Mencari wisata berdasarkan nama atau kategori
    fun searchPlaces(
        context: Context,
        keyword: String
    ): List<TourismPlace> {

        val query = keyword.trim()

        if (query.length < 3) {
            return emptyList()
        }

        return getAllPlaces(context).filter { place ->

            place.name.contains(
                query,
                ignoreCase = true
            ) || place.category.contains(
                query,
                ignoreCase = true
            )
        }
    }

    // Menghapus cache ketika diperlukan
    fun clearCache() {
        allPlaces = null
    }
}