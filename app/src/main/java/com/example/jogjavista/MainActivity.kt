package com.example.jogjavista

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.jogjavista.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Menghubungkan Activity dengan activity_main.xml
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. TOMBOL EKSPLORASI WISATA
        binding.btnExplore.setOnClickListener {

            val intent = Intent(
                this,
                ExploreActivity::class.java
            )

            startActivity(intent)
        }

        // 2. TOMBOL PETA PERSEBARAN WISATA
        binding.btnMap.setOnClickListener {

            // Langsung membuka MapActivity
            // tanpa menunggu proses API

            val intent = Intent(
                this,
                MapActivity::class.java
            )

            startActivity(intent)
        }

        // 3. TOMBOL DESTINASI FAVORIT
        binding.btnFavorite.setOnClickListener {

            val intent = Intent(
                this,
                FavoriteActivity::class.java
            )

            startActivity(intent)
        }
    }
}