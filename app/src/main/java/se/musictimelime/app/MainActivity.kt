package se.musictimelime.app

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class GamePhase { READY, PLAYING, REVEAL, CATALOG }
private data class TrackCard(val title: String, val artist: String, val year: Int)

class MainActivity : ComponentActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var onFaceDown: (() -> Unit)? = null
    private var onFaceUp: (() -> Unit)? = null
    private var lastFaceDown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        setContent {
            MaterialTheme {
                MusicTimelineApp(
                    setMotionCallbacks = { down, up ->
                        onFaceDown = down
                        onFaceUp = up
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        // Screen facing down: gravity points roughly toward the screen's back (-Z).
        val faceDown = event.values[2] < -7.5f
        val faceUp = event.values[2] > 7.5f
        if (faceDown && !lastFaceDown) onFaceDown?.invoke()
        if (faceUp && lastFaceDown) onFaceUp?.invoke()
        if (faceDown) lastFaceDown = true
        if (faceUp) lastFaceDown = false
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

@Composable
private fun MusicTimelineApp(setMotionCallbacks: ((() -> Unit), (() -> Unit)) -> Unit) {
    var category by remember { mutableStateOf("Pop & hits") }
    var phase by remember { mutableStateOf(GamePhase.READY) }
    var duration by remember { mutableStateOf(30f) }
    var score by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var playerMode by remember { mutableStateOf("Lag") }
    var selectedTrack by remember { mutableStateOf<MusicTrack?>(null) }
    val context = LocalContext.current

    // Clearly labelled fallback until a real catalogue result has been selected.
    val demoCard = TrackCard("Exempellåt", "Exempelartist", 2004)

    setMotionCallbacks(
        { if (phase == GamePhase.READY) phase = GamePhase.PLAYING },
        { if (phase == GamePhase.PLAYING) phase = GamePhase.REVEAL }
    )

    Surface(Modifier.fillMaxSize(), color = Color(0xFF171426)) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MUSIC TIMELINE", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("0.2.0", color = Color(0xFFBEB4D8), fontSize = 12.sp)
            }
            Text("Ett musikspel för hela familjen", color = Color(0xFFCEC5E5))
            if (phase == GamePhase.CATALOG) {
                MusicCatalogScreen(
                    onTrackSelected = { track ->
                        selectedTrack = track
                        phase = GamePhase.READY
                    },
                    onBack = { phase = GamePhase.READY }
                )
            } else if (phase == GamePhase.READY) {
                Text("Välj kategori", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                listOf("Pop & hits", "80-tal", "90-tal", "00-tal", "Rock", "Svenskt", "Barn 7–10", "Egna spellistor")
                    .chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEachIndexed { index, item ->
                                val colors = listOf(Color(0xFFE5A83B), Color(0xFFD95B83), Color(0xFF398D9A), Color(0xFF7956AD))
                                Box(
                                    Modifier.weight(1f).background(colors[(index + pair.size) % colors.size], RoundedCornerShape(14.dp))
                                        .clickable { category = item; phase = GamePhase.READY }
                                        .padding(14.dp)
                                ) { Text(item, color = Color.White, fontWeight = FontWeight.Bold) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                Text("Spelsätt", color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Individuellt", "Lag").forEach { mode ->
                        FilterChip(selected = playerMode == mode, onClick = { playerMode = mode }, label = { Text(mode) })
                    }
                }
                Button(onClick = { phase = GamePhase.PLAYING }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (selectedTrack == null) "Starta demospel" else "Starta spel")
                }
                OutlinedButton(onClick = { phase = GamePhase.CATALOG }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sök låtar i musikkatalogen")
                }
                OutlinedButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Inställningar")
                }
                Text(
                    selectedTrack?.let { "Vald låt: ${it.title} – ${it.artist}" } ?: "Ingen riktig låt vald ännu",
                    color = Color(0xFFBEB4D8)
                )
                Text("Vald kategori: $category", color = Color(0xFFBEB4D8))
            } else if (phase == GamePhase.PLAYING) {
                Spacer(Modifier.height(40.dp))
                Text("LYSSNA!", color = Color(0xFFEAB54F), fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text(
                    if (selectedTrack == null) {
                        "Välj en låt i katalogen först. Demokortet innehåller inget ljud."
                    } else {
                        "Öppna låten i Spotify och starta uppspelningen där. Kom sedan tillbaka hit."
                    },
                    color = Color.White
                )
                if (selectedTrack != null) {
                    Button(
                        onClick = { ExternalMusicLinks.openSpotifyTrack(context, selectedTrack!!) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Öppna låten i Spotify")
                    }
                }
                Text("Vänd telefonen uppåt när ni vill avslöja kortet.", color = Color(0xFFCEC5E5))
                Button(onClick = { phase = GamePhase.REVEAL }, modifier = Modifier.fillMaxWidth()) {
                    Text("Avslöja kort manuellt")
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF302846))) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MUSIKKORT", color = Color(0xFFEAB54F), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(24.dp))
                        Text(selectedTrack?.title ?: demoCard.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Text(selectedTrack?.artist ?: demoCard.artist, color = Color(0xFFEAB54F), fontSize = 19.sp)
                        Spacer(Modifier.height(20.dp))
                        Text(
                            selectedTrack?.releaseYear?.toString() ?: if (selectedTrack == null) demoCard.year.toString() else "Årtal saknas",
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (selectedTrack == null) {
                            Text("DEMO – INTE EN RIKTIG LÅT", color = Color(0xFFCEC5E5), fontSize = 10.sp)
                        } else {
                            Text("MUSIKBRAINZ-METADATA", color = Color(0xFFCEC5E5), fontSize = 10.sp)
                            OutlinedButton(onClick = { ExternalMusicLinks.openSpotifyTrack(context, selectedTrack!!) }) {
                                Text("Öppna i Spotify")
                            }
                        }
                    }
                }
                Text("Manuell poäng: $score", color = Color.White, fontSize = 20.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { score++ }) { Text("+ Poäng") }
                    OutlinedButton(onClick = { score = (score - 1).coerceAtLeast(0) }) { Text("− Poäng") }
                }
                Button(
                    onClick = {
                        selectedTrack = null
                        phase = GamePhase.READY
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Nästa omgång")
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Inställningar") },
            text = {
                Column {
                    Text("Låtlängd: ${duration.toInt()} sekunder")
                    Slider(value = duration, onValueChange = { duration = it }, valueRange = 15f..180f, steps = 10)
                    Text("I den färdiga versionen kopplas detta till den godkända musikkällan.")
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Klart") } }
        )
    }
}
