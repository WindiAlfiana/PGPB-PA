
package com.example.jogjavista

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.jogjavista.adapter.PlaceAdapter
import com.example.jogjavista.data.TourismPlace
import com.example.jogjavista.databinding.ActivityExploreBinding
import com.example.jogjavista.network.OfflineTourismRepository
import com.example.jogjavista.storage.FavoriteStorage
import com.google.gson.Gson
import java.util.concurrent.Executors

class ExploreActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExploreBinding
    private lateinit var adapter: PlaceAdapter

    private var isLoading = false

    private val searchExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityExploreBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupInitialView()
        setupSearchButton()
        setupSearchInput()
    }

    // Menyiapkan daftar destinasi
    private fun setupRecyclerView() {

        adapter = PlaceAdapter(

            onItemClick = { place ->
                openDetail(place)
            },

            onFavoriteClick = { place ->

                val saved = FavoriteStorage.toggleFavorite(
                    this,
                    place
                )

                adapter.notifyDataSetChanged()

                Toast.makeText(
                    this,
                    if (saved) {
                        "Destinasi disimpan ke favorit."
                    } else {
                        "Destinasi dihapus dari favorit."
                    },
                    Toast.LENGTH_SHORT
                ).show()
            },

            isFavorite = { id ->
                FavoriteStorage.isFavorite(this, id)
            }
        )

        binding.rvPlaces.layoutManager =
            LinearLayoutManager(this)

        binding.rvPlaces.adapter = adapter
    }

    // Tampilan awal
    private fun setupInitialView() {

        binding.layoutLoading.visibility = View.GONE
        binding.progressLoading.visibility = View.GONE

        binding.tvEmpty.visibility = View.VISIBLE
        binding.tvEmpty.text =
            "Masukkan nama destinasi dan tekan tombol Cari."

        binding.tvSearchHint.visibility = View.VISIBLE
    }

    // Mengatur tombol pencarian
    private fun setupSearchButton() {

        binding.btnSearch.setOnClickListener {
            searchPlaces()
        }
    }

    // Mengatur input pencarian
    private fun setupSearchInput() {

        binding.etSearch.addTextChangedListener {

            if (isLoading) {
                isLoading = false
                binding.layoutLoading.visibility = View.GONE
                binding.btnSearch.isEnabled = true
            }

            adapter.submitList(emptyList())

            val keyword = binding.etSearch.text
                .toString()
                .trim()

            binding.tvEmpty.visibility = View.VISIBLE

            if (keyword.length < 3) {

                binding.tvEmpty.text =
                    "Ketik minimal 3 karakter untuk mencari wisata."

            } else {

                binding.tvEmpty.text =
                    "Tekan tombol Cari untuk menemukan destinasi."
            }
        }

        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchPlaces()
                true
            } else {
                false
            }
        }
    }

    // Proses pencarian destinasi dari JSON lokal
    private fun searchPlaces() {

        val keyword = binding.etSearch.text
            .toString()
            .trim()

        if (keyword.length < 3) {

            binding.tvEmpty.text =
                "Masukkan minimal 3 karakter."

            binding.tvEmpty.visibility = View.VISIBLE

            Toast.makeText(
                this,
                "Kata kunci minimal 3 karakter.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (isLoading) return

        val inputManager = getSystemService(
            Context.INPUT_METHOD_SERVICE
        ) as InputMethodManager

        inputManager.hideSoftInputFromWindow(
            binding.etSearch.windowToken,
            0
        )

        isLoading = true

        binding.btnSearch.isEnabled = false
        binding.layoutLoading.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE
        binding.tvSearchHint.visibility = View.GONE

        adapter.submitList(emptyList())

        searchExecutor.execute {

            val result = runCatching {
                OfflineTourismRepository.searchPlaces(
                    applicationContext,
                    keyword
                )
            }

            runOnUiThread {

                if (isFinishing || isDestroyed) return@runOnUiThread

                isLoading = false

                binding.btnSearch.isEnabled = true
                binding.layoutLoading.visibility = View.GONE
                binding.tvSearchHint.visibility = View.VISIBLE

                result.onSuccess { places ->

                    adapter.submitList(places)

                    if (places.isEmpty()) {

                        binding.tvEmpty.text =
                            "Destinasi \"$keyword\" tidak ditemukan. Coba kata kunci lain."

                        binding.tvEmpty.visibility = View.VISIBLE

                    } else {

                        binding.tvEmpty.visibility = View.GONE

                        Toast.makeText(
                            this,
                            "${places.size} destinasi ditemukan.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                result.onFailure { error ->

                    binding.tvEmpty.text =
                        "Gagal membaca data wisata: ${error.message}"

                    binding.tvEmpty.visibility = View.VISIBLE

                    Toast.makeText(
                        this,
                        "Terjadi kesalahan saat membaca data destinasi.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Membuka detail destinasi
    private fun openDetail(place: TourismPlace) {

        val intent = android.content.Intent(
            this,
            DetailActivity::class.java
        )

        intent.putExtra(
            "place_json",
            Gson().toJson(place)
        )

        startActivity(intent)
    }

    override fun onDestroy() {
        searchExecutor.shutdownNow()
        super.onDestroy()
    }
}