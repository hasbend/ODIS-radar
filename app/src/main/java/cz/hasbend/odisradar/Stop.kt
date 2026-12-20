package cz.hasbend.odisradar

import android.content.Context
import kotlin.math.*

data class Stop(
    val id: String,
    val name: String,
    val platform: String,
    val latitude: Double,
    val longitude: Double
) {
    fun distanceMeters(lat: Double, lon: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(latitude - lat)
        val dLon = Math.toRadians(longitude - lon)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat)) * cos(Math.toRadians(latitude)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}

object StopRepository {
    // Pipe delimiter avoids ambiguity because ODIS stop names themselves contain commas.
    fun load(context: Context): List<Stop> =
        context.assets.open("stops.csv").bufferedReader().useLines { lines ->
            lines.drop(1).mapNotNull { line ->
                val p = line.split('|')
                if (p.size != 5) null else runCatching {
                    Stop(
                        id = p[0].trim(),
                        name = p[1].trim(),
                        platform = p[2].trim(),
                        latitude = p[3].trim().toDouble(),
                        longitude = p[4].trim().toDouble()
                    )
                }.getOrNull()
            }.toList()
        }
}
