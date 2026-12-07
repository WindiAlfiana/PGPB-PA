package com.example.jogjavista

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.jogjavista.adapter.PlaceAdapter
import com.example.jogjavista.data.TourismPlace
import com.example.jogjavista.storage.FavoriteStorage
import com.google.gson.Gson

class FavoriteActivity : AppCompatActivity() {

    private lateinit var adapter: PlaceAdapter
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorite)

        tvEmpty = findViewById(
            R.id.tvFavoriteEmpty
        )

        val recyclerView = findViewById<RecyclerView>(
            R.id.rvFavorites
        )

        adapter = PlaceAdapter(

            onItemClick = { place ->

                val intent = Intent(
                    this,
                    DetailActivity::class.java
                )

                intent.putExtra(
                    "place_json",
                    Gson().toJson(place)
                )

                startActivity(intent)
            },

            onFavoriteClick = { place ->

                FavoriteStorage.toggleFavorite(
                    this,
                    place
                )

                loadFavorites()
            },

            isFavorite = { id ->
                FavoriteStorage.isFavorite(this, id)
            }
        )

        recyclerView.layoutManager =
            LinearLayoutManager(this)

        recyclerView.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadFavorites()
    }

    private fun loadFavorites() {

        val favorites: List<TourismPlace> =
            FavoriteStorage.getFavorites(this)

        adapter.submitList(favorites)

        tvEmpty.visibility =
            if (favorites.isEmpty()) View.VISIBLE
            else View.GONE
    }
}