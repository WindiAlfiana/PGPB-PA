
package com.example.jogjavista

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.jogjavista.data.TourismPlace
import com.example.jogjavista.network.TourismRepository
import com.example.jogjavista.storage.FavoriteStorage
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import java.util.Locale

class DetailActivity : AppCompatActivity() {

    private lateinit var place: TourismPlace
    private lateinit var btnFavorite: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val json = intent.getStringExtra("place_json")

        if (json.isNullOrBlank()) {
            finish()
            return
        }

        place = Gson().fromJson(
            json,
            TourismPlace::class.java
        )

        val tvName = findViewById<TextView>(R.id.tvDetailName)
        val tvCategory = findViewById<TextView>(R.id.tvDetailCategory)
        val tvDetailAddress = findViewById<TextView>(R.id.tvDetailAddress)
        val layoutDetailAddress =
            findViewById<View>(R.id.layoutDetailAddress)
        val tvCoordinate = findViewById<TextView>(R.id.tvDetailCoordinate)
        val tvDescription = findViewById<TextView>(R.id.tvDetailDescription)
        val tvHours = findViewById<TextView>(R.id.tvDetailHours)
        val tvWebsite = findViewById<TextView>(R.id.tvDetailWebsite)
        val tvAdditionalInfoTitle =
            findViewById<TextView>(R.id.tvAdditionalInfoTitle)

        btnFavorite = findViewById(R.id.btnDetailFavorite)

        val btnRoute = findViewById<MaterialButton>(R.id.btnDetailRoute)
        val btnShare =
            findViewById<MaterialButton>(R.id.btnShareDestination)

        // Mengisi informasi utama
        tvName.text = place.name
        tvCategory.text = place.category

        // Menampilkan alamat hanya jika tersedia
        val address = place.address.trim()

        if (address.isValidInfo()) {
            tvDetailAddress.text = address
            layoutDetailAddress.visibility = View.VISIBLE
        } else {
            tvDetailAddress.text = ""
            layoutDetailAddress.visibility = View.GONE
        }

        // Koordinat tetap ditampilkan
        tvCoordinate.text = String.format(
            Locale.US,
            "Latitude: %.6f\nLongitude: %.6f",
            place.latitude,
            place.longitude
        )

        // Mengatur informasi tambahan
        val description = place.description.trim()
        val hours = place.openingHours.trim()
        val website = place.website.trim()

        tvDescription.text = description
        tvHours.text = "Jam operasional: $hours"
        tvWebsite.text = "Website: $website"

        // Menyembunyikan informasi yang kosong atau tidak tersedia
        tvDescription.visibility =
            if (description.isValidInfo()) View.VISIBLE else View.GONE

        tvHours.visibility =
            if (hours.isValidInfo()) View.VISIBLE else View.GONE

        tvWebsite.visibility =
            if (website.isValidInfo()) View.VISIBLE else View.GONE

        // Menyembunyikan judul jika semua informasi tambahan kosong
        val hasAdditionalInfo =
            description.isValidInfo() ||
                    hours.isValidInfo() ||
                    website.isValidInfo()

        tvAdditionalInfoTitle.visibility =
            if (hasAdditionalInfo) View.VISIBLE else View.GONE

        updateFavoriteButton()

        // Menambah atau menghapus favorit
        btnFavorite.setOnClickListener {

            val saved = FavoriteStorage.toggleFavorite(
                this,
                place
            )

            updateFavoriteButton()

            Toast.makeText(
                this,
                if (saved) {
                    "Destinasi disimpan ke favorit"
                } else {
                    "Destinasi dihapus dari favorit"
                },
                Toast.LENGTH_SHORT
            ).show()
        }

        // Membuka peta sekaligus meminta rute
        btnRoute.setOnClickListener {

            if (
                place.latitude !in -90.0..90.0 ||
                place.longitude !in -180.0..180.0
            ) {
                Toast.makeText(
                    this,
                    "Koordinat destinasi tidak valid.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            openMap(showRoute = true)
        }

        // Membagikan informasi destinasi
        btnShare.setOnClickListener {
            shareDestination()
        }
    }

    // Memeriksa apakah informasi benar-benar tersedia
    private fun String.isValidInfo(): Boolean {

        val value = trim()

        return value.isNotBlank() &&
                !value.equals("Belum tersedia", ignoreCase = true) &&
                !value.equals("Tidak tersedia", ignoreCase = true) &&
                !value.equals("Alamat belum tersedia", ignoreCase = true) &&
                !value.equals("null", ignoreCase = true) &&
                !value.equals("unknown", ignoreCase = true)
    }

    // Membagikan informasi destinasi
    private fun shareDestination() {

        val information = mutableListOf<String>()

        information.add("DESTINASI WISATA JOGJAVISTA")
        information.add("")
        information.add(place.name)
        information.add("Kategori: ${place.category}")

        if (place.address.trim().isValidInfo()) {
            information.add("Alamat: ${place.address.trim()}")
        }

        information.add(
            String.format(
                Locale.US,
                "Koordinat: %.6f, %.6f",
                place.latitude,
                place.longitude
            )
        )

        if (place.description.trim().isValidInfo()) {
            information.add("Deskripsi: ${place.description.trim()}")
        }

        if (place.openingHours.trim().isValidInfo()) {
            information.add("Jam operasional: ${place.openingHours.trim()}")
        }

        if (place.website.trim().isValidInfo()) {
            information.add("Website: ${place.website.trim()}")
        }

        information.add("")
        information.add("Dibagikan melalui aplikasi JogjaVista.")

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Informasi Destinasi ${place.name}"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                information.joinToString("\n")
            )
        }

        startActivity(
            Intent.createChooser(
                shareIntent,
                "Bagikan informasi destinasi"
            )
        )
    }

    private fun openMap(showRoute: Boolean) {

        val places = TourismRepository.cachedPlaces
            .ifEmpty { listOf(place) }

        val mapIntent = Intent(
            this,
            MapActivity::class.java
        )

        mapIntent.putExtra(
            "places_json",
            Gson().toJson(places)
        )

        mapIntent.putExtra(
            "focus_id",
            place.id
        )

        mapIntent.putExtra(
            "show_route",
            showRoute
        )

        if (showRoute) {
            mapIntent.putExtra("route_lat", place.latitude)
            mapIntent.putExtra("route_lon", place.longitude)
            mapIntent.putExtra("route_name", place.name)
        }

        startActivity(mapIntent)
    }

    private fun updateFavoriteButton() {

        val favorite = FavoriteStorage.isFavorite(
            this,
            place.id
        )

        btnFavorite.text =
            if (favorite) {
                "♥ Hapus dari Favorit"
            } else {
                "♡ Simpan ke Favorit"
            }
    }
}
