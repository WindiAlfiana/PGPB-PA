
package com.example.jogjavista.data

data class OverpassResponse(
    val elements: List<OsmElement> = emptyList(),
    val remark: String? = null
)

data class OsmCenter(
    val lat: Double? = null,
    val lon: Double? = null
)

data class OsmElement(
    val type: String? = null,
    val id: Long = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OsmCenter? = null,
    val tags: Map<String, String> = emptyMap()
) {

    fun toTourismPlace(): TourismPlace? {

        val placeName = tags["name"]
            ?: return null

        val latitude = lat ?: center?.lat ?: return null

        val longitude = lon ?: center?.lon ?: return null

        val tourismType = tags["tourism"]
        val historicType = tags["historic"]

        val category = when {
            tourismType == "museum" -> "Museum"
            tourismType == "viewpoint" -> "Panorama Alam"
            tourismType == "gallery" -> "Galeri"
            tourismType == "zoo" -> "Kebun Binatang"
            tourismType == "theme_park" -> "Taman Rekreasi"
            tourismType != null -> "Wisata"
            historicType == "castle" -> "Bangunan Bersejarah"
            historicType != null -> "Wisata Sejarah"
            else -> "Destinasi Wisata"
        }

        val address = listOf(
            tags["addr:street"],
            tags["addr:suburb"],
            tags["addr:city"]
        )
            .filterNotNull()
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")

        return TourismPlace(
            id = "${type ?: "osm"}/$id",
            name = placeName,
            category = category,
            latitude = latitude,
            longitude = longitude,
            address = address.ifBlank {
                tags["addr:full"] ?: ""
            },
            website = tags["website"]
                ?: tags["contact:website"]
                ?: "",
            openingHours = tags["opening_hours"] ?: "",
            description = tags["description"] ?: ""
        )
    }
}