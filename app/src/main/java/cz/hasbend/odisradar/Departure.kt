package cz.hasbend.odisradar

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime

data class Departure(
    val line: String,
    val destination: String,
    val platform: String?,
    val departure: OffsetDateTime?,
    val delayMinutes: Int?,
    val lowFloor: Boolean
)

object OdisApi {
    fun departures(stop: Stop): List<Departure> {
        val url = URL("https://mpvnet.cz/odis/x/${stop.id}/?t=true&pz=true&pocet=10")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ODIS-Radar-WearOS/0.1")
        }
        try {
            connection.inputStream.use { input ->
                val parser = Xml.newPullParser()
                parser.setInput(input, "UTF-8")
                val result = mutableListOf<Departure>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "o") {
                        val time = parser.getAttributeValue(null, "odj")
                        result += Departure(
                            line = parser.getAttributeValue(null, "alias")
                                ?: parser.getAttributeValue(null, "lin") ?: "?",
                            destination = parser.getAttributeValue(null, "smer") ?: "Neznámý směr",
                            platform = parser.getAttributeValue(null, "stan"),
                            departure = runCatching { time?.let(OffsetDateTime::parse) }.getOrNull(),
                            delayMinutes = parser.getAttributeValue(null, "zpoz")?.toIntOrNull(),
                            lowFloor = parser.getAttributeValue(null, "np") == "true"
                        )
                    }
                    event = parser.next()
                }
                return result
            }
        } finally {
            connection.disconnect()
        }
    }
}
