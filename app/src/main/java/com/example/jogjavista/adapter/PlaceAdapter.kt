package com.example.jogjavista.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.jogjavista.R
import com.example.jogjavista.data.TourismPlace

class PlaceAdapter(
    private val onItemClick: (TourismPlace) -> Unit,
    private val onFavoriteClick: (TourismPlace) -> Unit,
    private val isFavorite: (String) -> Boolean
) : RecyclerView.Adapter<PlaceAdapter.PlaceViewHolder>() {

    private var places = mutableListOf<TourismPlace>()

    fun submitList(data: List<TourismPlace>) {
        places = data.toMutableList()
        notifyDataSetChanged()
    }

    inner class PlaceViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val name: TextView =
            itemView.findViewById(R.id.tvPlaceName)

        private val category: TextView =
            itemView.findViewById(R.id.tvPlaceCategory)

        private val address: TextView =
            itemView.findViewById(R.id.tvPlaceAddress)

        private val favoriteButton: ImageButton =
            itemView.findViewById(R.id.btnPlaceFavorite)

        fun bind(place: TourismPlace) {

            name.text = place.name
            category.text = place.category
            address.text = place.address

            updateFavoriteIcon(place)

            itemView.setOnClickListener {
                onItemClick(place)
            }

            favoriteButton.setOnClickListener {

                val position = bindingAdapterPosition

                if (position != RecyclerView.NO_POSITION) {

                    onFavoriteClick(place)

                    updateFavoriteIcon(place)
                }
            }
        }

        private fun updateFavoriteIcon(place: TourismPlace) {

            val saved = isFavorite(place.id)

            favoriteButton.imageTintList = null

            favoriteButton.setImageResource(
                if (saved) {
                    R.drawable.ic_favorite
                } else {
                    R.drawable.ic_favorite_border
                }
            )

            favoriteButton.contentDescription =
                if (saved) {
                    "Hapus dari favorit"
                } else {
                    "Tambah ke favorit"
                }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PlaceViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_place, parent, false)

        return PlaceViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: PlaceViewHolder,
        position: Int
    ) {
        holder.bind(places[position])
    }

    override fun getItemCount(): Int = places.size
}