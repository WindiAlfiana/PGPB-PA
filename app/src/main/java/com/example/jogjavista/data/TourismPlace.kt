package com.example.jogjavista.data

data class TourismPlace(
    val id: String,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val address: String = "",
    val website: String = "",
    val openingHours: String = "",
    val description: String = ""
)
