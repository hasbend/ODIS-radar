package cz.hasbend.odisradar

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.cos

object OdisMapApi {
    /**
     * Fetches stop platforms in a viewport around the user's GPS position.
     * The mapData endpoint is reverse-engineered and may change without notice.
     */
    fun nearbyStops(latitude: Double, longitude: Double, radiusMeters: Double = 1200.0): List<Stop> {
        val latDelta = radiusMeters / 111_320.0
        val lonDelta = radiusMeters / (111_320.0 * cos(Math.toRadians(latitude)).coerceAtLeast(0.01))
        val payload = JSONObject().apply {
            put("w", longitude - lonDelta)
            put("s", latitude - latDelta)
            put("e", longitude + lonDelta)
            put("n", latitude + latDelta)
            put("zoom", 17)
            put("showStops", true)
            put("mapFilterId", JSONObject.NULL)
        }
        val connection = (URL("https://mpvnet.cz/odis/map/mapData").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 10000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ODIS-Radar-WearOS/0.1")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (code !in 200..299) error("MPVnet mapData HTTP $code")
            val root = JSONObject(body)
            val array = root.optJSONArray("stops") ?: return emptyList()
            return buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("sn").takeIf { it.isNotBlank() && it != "null" } ?: continue
                    val name = item.optString("n", "Neznámá zastávka")
                    val platform = item.optString("s", "")
                    val lat = item.optDouble("x", Double.NaN)
                    val lon = item.optDouble("y", Double.NaN)
                    if (lat.isFinite() && lon.isFinite()) {
                        add(Stop(id, name, platform, lat, lon))
                    }
                }
            }.distinctBy { "${it.id}:${it.platform}:${it.latitude}:${it.longitude}" }
        } finally {
            connection.disconnect()
        }
    }
}
