package cz.hasbend.odisradar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locateAndLoad()
    }
    private var onResult: ((String, List<Departure>) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RadarScreen() }
    }

    @Composable
    private fun RadarScreen() {
        var status by remember { mutableStateOf("Zjišťuji polohu…") }
        var stopName by remember { mutableStateOf("") }
        var departures by remember { mutableStateOf(emptyList<Departure>()) }
        var busy by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        fun refresh() {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                status = "Povolte přístup k poloze"
                return
            }
            busy = true
            status = "Hledám nejbližší zastávku…"
            val client = LocationServices.getFusedLocationProviderClient(this)
            client.lastLocation.addOnSuccessListener { location ->
                if (location == null) {
                    status = "Poloha není dostupná. Zapněte GPS."
                    busy = false
                    return@addOnSuccessListener
                }
                scope.launch {
                    val nearest = withContext(Dispatchers.IO) {
                        StopRepository.load(this@MainActivity)
                            .minByOrNull { it.distanceMeters(location.latitude, location.longitude) }
                    }
                    if (nearest == null) {
                        status = "Zatím chybí katalog zastávek."
                        stopName = "Bez dat zastávek"
                        departures = emptyList()
                    } else {
                        stopName = nearest.name
                        status = "Aktualizuji odjezdy…"
                        runCatching { withContext(Dispatchers.IO) { OdisApi.departures(nearest) } }
                            .onSuccess { departures = it; status = "Aktualizováno" }
                            .onFailure { status = "Chyba načítání: ${it.localizedMessage ?: "síť"}" }
                    }
                    busy = false
                }
            }.addOnFailureListener {
                status = "Nelze získat polohu"
                busy = false
            }
        }

        LaunchedEffect(Unit) { refresh() }
        MaterialTheme {
            Scaffold {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ODIS RADAR", style = MaterialTheme.typography.titleMedium)
                    Text(stopName.ifBlank { "Nejbližší zastávka" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    Text(status, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    if (busy) CircularProgressIndicator()
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(departures) { d ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(d.line, style = MaterialTheme.typography.titleMedium)
                                    Text(d.departure?.atZoneSameInstant(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "--:--")
                                }
                                Text(d.destination, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                val delay = d.delayMinutes
                                Text(if (delay == null) "" else if (delay > 0) "+${delay} min" else if (delay < 0) "${delay} min" else "Včas",
                                    style = MaterialTheme.typography.labelSmall)
                                HorizontalDivider()
                            }
                        }
                    }
                    Button(onClick = { refresh() }, enabled = !busy) { Text("Obnovit") }
                }
            }
        }
    }

    private fun locateAndLoad() { /* UI refreshes after permission result on next launch/tap. */ }
}
