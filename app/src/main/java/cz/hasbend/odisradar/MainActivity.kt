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
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    private var refreshAfterPermission: (() -> Unit)? = null
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) refreshAfterPermission?.invoke()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RadarScreen() }
    }

    @Composable
    private fun RadarScreen() {
        var status by remember { mutableStateOf("Připraveno") }
        var stopName by remember { mutableStateOf("") }
        var stopPlatform by remember { mutableStateOf("") }
        var distance by remember { mutableStateOf<Double?>(null) }
        var departures by remember { mutableStateOf(emptyList<Departure>()) }
        var busy by remember { mutableStateOf(false) }
        var refreshKey by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()

        val refresh: () -> Unit = {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                status = "Povolte polohu"
                permission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            } else {
                busy = true
                status = "Zjišťuji polohu…"
                val client = LocationServices.getFusedLocationProviderClient(this)
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (location == null) {
                            status = "Poloha není dostupná. Zkuste znovu."
                            busy = false
                        } else {
                            scope.launch {
                                val nearest = withContext(Dispatchers.IO) {
                                    OdisMapApi.nearbyStops(location.latitude, location.longitude)
                                        .minByOrNull { it.distanceMeters(location.latitude, location.longitude) }
                                }
                                if (nearest == null) {
                                    status = "V okolí nebyly nalezeny zastávky."
                                    stopName = "Žádná zastávka v okolí"
                                    stopPlatform = ""
                                    departures = emptyList()
                                    distance = null
                                    busy = false
                                } else {
                                    stopName = nearest.name
                                    stopPlatform = "Stanoviště ${nearest.platform}"
                                    distance = nearest.distanceMeters(location.latitude, location.longitude)
                                    status = "Načítám odjezdy…"
                                    runCatching { withContext(Dispatchers.IO) { OdisApi.departures(nearest) } }
                                        .onSuccess { departures = it; status = "Aktuální data MPVnet" }
                                        .onFailure { status = "Odjezdy se nepodařilo načíst" }
                                    busy = false
                                }
                            }
                        }
                    }.addOnFailureListener {
                        status = "Nelze získat polohu"
                        busy = false
                    }
            }
        }
        refreshAfterPermission = refresh
        LaunchedEffect(Unit) { refresh() }

        MaterialTheme {
            Scaffold {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ODIS RADAR", style = MaterialTheme.typography.titleMedium)
                    Text(stopName.ifBlank { "Nejbližší zastávka" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    if (stopPlatform.isNotBlank()) Text(stopPlatform, style = MaterialTheme.typography.labelSmall)
                    distance?.let { Text("${it.toInt()} m od vás", style = MaterialTheme.typography.labelSmall) }
                    Text(status, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    if (busy) CircularProgressIndicator()
                    if (!busy && departures.isEmpty()) {
                        Text("Žádné odjezdy nebo nejsou dostupná data.", style = MaterialTheme.typography.bodySmall)
                    }
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(departures) { d ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(d.line, style = MaterialTheme.typography.titleMedium)
                                    Text(d.departure?.atZoneSameInstant(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "--:--")
                                }
                                Text(d.destination, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                d.platform?.let { Text("Stan. $it", style = MaterialTheme.typography.labelSmall) }
                                val delay = d.delayMinutes
                                if (delay != null) Text(
                                    if (delay > 0) "+${delay} min" else if (delay < 0) "${delay} min" else "Včas",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                    Button(onClick = { refreshKey++; refresh() }, enabled = !busy) { Text("Obnovit") }
                }
            }
        }
    }
}
