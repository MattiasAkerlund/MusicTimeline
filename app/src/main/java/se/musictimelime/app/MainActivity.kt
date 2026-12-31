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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

private enum class GamePhase { READY, PLAYING, GUESS, REVEAL, FINISHED, CATALOG }

class MainActivity : ComponentActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var onFaceUp: (() -> Unit)? = null
    private var lastFaceDown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        setContent {
            MaterialTheme {
                MusicTimelineApp { faceUp -> onFaceUp = faceUp }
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
        val faceDown = event.values[2] < -7.5f
        val faceUp = event.values[2] > 7.5f
        if (faceUp && lastFaceDown) onFaceUp?.invoke()
        if (faceDown) lastFaceDown = true
        if (faceUp) lastFaceDown = false
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

@Composable
private fun MusicTimelineApp(setMotionCallback: ((() -> Unit)) -> Unit) {
    var category by remember { mutableStateOf("Pop & hits") }
    var phase by remember { mutableStateOf(GamePhase.READY) }
    var duration by remember { mutableFloatStateOf(30f) }
    var score by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var playerMode by remember { mutableStateOf("Lag") }
    var deck by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var currentTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var roundIndex by remember { mutableIntStateOf(1) }
    var lastGuessCorrect by remember { mutableStateOf<Boolean?>(null) }
    var lastGuessHadYear by remember { mutableStateOf(true) }
    val selectedTracks = remember { mutableStateListOf<MusicTrack>() }
    val timeline = remember { mutableStateListOf<MusicTrack>() }
    val context = LocalContext.current

    setMotionCallback {
        if (phase == GamePhase.PLAYING) phase = GamePhase.GUESS
    }

    fun startGame() {
        val shuffled = selectedTracks.shuffled()
        if (shuffled.size < 2) return
        deck = shuffled
        timeline.clear()
        timeline.add(shuffled.first())
        score = 0
        roundIndex = 1
        currentTrack = shuffled.getOrNull(roundIndex)
        lastGuessCorrect = null
        phase = if (currentTrack == null) GamePhase.FINISHED else GamePhase.PLAYING
    }

    fun submitGuess(insertionIndex: Int) {
        val track = currentTrack ?: return
        val year = track.releaseYear
        lastGuessHadYear = year != null
        if (year == null) {
            lastGuessCorrect = false
        } else {
            val correctIndex = timeline.indexOfFirst { existing ->
                (existing.releaseYear ?: Int.MAX_VALUE) > year
            }.let { if (it == -1) timeline.size else it }
            val correct = insertionIndex == correctIndex
            lastGuessCorrect = correct
            if (correct) {
                timeline.add(insertionIndex, track)
                score++
            }
        }
        phase = GamePhase.REVEAL
    }

    fun nextRound() {
        roundIndex++
        currentTrack = deck.getOrNull(roundIndex)
        lastGuessCorrect = null
        phase = if (currentTrack == null) GamePhase.FINISHED else GamePhase.PLAYING
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF171426)) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MUSIC TIMELINE", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("0.3.0", color = Color(0xFFBEB4D8), fontSize = 12.sp)
            }
            Text("Placera låtarna i rätt kronologisk ordning.", color = Color(0xFFCEC5E5))

            when (phase) {
                GamePhase.CATALOG -> {
                    MusicCatalogScreen(
                        selectedTracks = selectedTracks.toList(),
                        onToggleTrack = { track ->
                            if (selectedTracks.any { it.id == track.id }) {
                                selectedTracks.removeAll { it.id == track.id }
                            } else {
                                selectedTracks.add(track)
                            }
                        },
                        onDone = { phase = GamePhase.READY }
                    )
                }

                GamePhase.READY -> {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Välj kategori", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        listOf("Pop & hits", "80-tal", "90-tal", "00-tal", "Rock", "Svenskt", "Barn 7–10", "Egna spellistor")
                            .chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEachIndexed { index, item ->
                                        val colors = listOf(Color(0xFFE5A83B), Color(0xFFD95B83), Color(0xFF398D9A), Color(0xFF7956AD))
                                        Box(
                                            Modifier.weight(1f)
                                                .background(colors[(index + pair.size) % colors.size], RoundedCornerShape(14.dp))
                                                .clickable { category = item }
                                                .padding(14.dp)
                                        ) { Text(item, color = Color.White, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        Text("Spelsätt", color = Color.White, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Individuellt", "Lag").forEach { mode ->
                                FilterChip(selected = playerMode == mode, onClick = { playerMode = mode }, label = { Text(mode) })
                            }
                        }
                        Text("Låtar i spelet: ${selectedTracks.size}", color = Color.White, fontWeight = FontWeight.Bold)
                        selectedTracks.forEach { track ->
                            Row(
                                Modifier.fillMaxWidth().background(Color(0xFF302846), RoundedCornerShape(10.dp)).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(track.artist, color = Color(0xFFEAB54F))
                                }
                                TextButton(onClick = { selectedTracks.remove(track) }) { Text("Ta bort") }
                            }
                        }
                        Button(onClick = { phase = GamePhase.CATALOG }, modifier = Modifier.fillMaxWidth()) {
                            Text("Lägg till låtar från musikkatalogen")
                        }
                        Button(
                            onClick = { startGame() },
                            enabled = selectedTracks.size >= 2,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Starta spel (${selectedTracks.size} låtar)") }
                        Text(
                            "Välj minst två låtar. De blandas automatiskt när spelet startar.",
                            color = Color(0xFFBEB4D8)
                        )
                        Text("Vald kategori: $category", color = Color(0xFFBEB4D8))
                        OutlinedButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Inställningar")
                        }
                    }
                }

                GamePhase.PLAYING -> {
                    val track = currentTrack
                    Text("LÅT ${roundIndex + 1} AV ${deck.size}", color = Color(0xFFEAB54F), fontWeight = FontWeight.Bold)
                    Text("LYSSNA!", color = Color(0xFFEAB54F), fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Öppna låten i Spotify och starta uppspelningen. Låttiteln visas inte förrän du har gjort din gissning.",
                        color = Color.White
                    )
                    if (track != null) {
                        Button(
                            onClick = { ExternalMusicLinks.openSpotifyTrack(context, track) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Öppna låten i Spotify") }
                    }
                    Text("Vänd telefonen uppåt eller tryck när ni är redo att placera låten.", color = Color(0xFFCEC5E5))
                    Button(onClick = { phase = GamePhase.GUESS }, modifier = Modifier.fillMaxWidth()) {
                        Text("Jag har hört låten – placera den")
                    }
                }

                GamePhase.GUESS -> {
                    Text("VAR I TIDSLINJEN PASSAR LÅTEN?", color = Color(0xFFEAB54F), fontWeight = FontWeight.Black)
                    Text("Välj platsen där låten hör hemma kronologiskt.", color = Color.White)
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timeline.forEachIndexed { index, track ->
                            OutlinedButton(
                                onClick = { submitGuess(index) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Före: ${track.title}") }
                            Text(
                                "${track.title} – ${track.artist} (${track.releaseYear ?: "år saknas"})",
                                color = Color(0xFFCEC5E5),
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { submitGuess(timeline.size) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Efter sista låten") }
                    }
                    Text("Poäng: $score", color = Color.White, fontWeight = FontWeight.Bold)
                }

                GamePhase.REVEAL -> {
                    val track = currentTrack
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF302846))) {
                        Column(
                            Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("FACIT", color = Color(0xFFEAB54F), fontWeight = FontWeight.Bold)
                            Text(track?.title ?: "Okänd låt", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text(track?.artist ?: "", color = Color(0xFFEAB54F), fontSize = 18.sp)
                            Text(track?.releaseYear?.toString() ?: "Utgivningsår saknas", color = Color.White, fontSize = 38.sp)
                            Text(
                                when {
                                    !lastGuessHadYear -> "Årtal saknas i katalogen – låten kunde inte placeras."
                                    lastGuessCorrect == true -> "RÄTT PLACERAT! +1 POÄNG"
                                    else -> "Inte riktigt – låten läggs inte till i tidslinjen."
                                },
                                color = if (lastGuessCorrect == true) Color(0xFF9ED9D2) else Color(0xFFFFB4AB),
                                fontWeight = FontWeight.Bold
                            )
                            if (track != null) {
                                OutlinedButton(onClick = { ExternalMusicLinks.openSpotifyTrack(context, track) }) {
                                    Text("Öppna i Spotify")
                                }
                            }
                        }
                    }
                    Text("Poäng: $score", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Din tidslinje", color = Color.White, fontWeight = FontWeight.Bold)
                    timeline.forEach { track ->
                        Text(
                            "${track.releaseYear ?: "?"} – ${track.title} – ${track.artist}",
                            color = Color(0xFFCEC5E5)
                        )
                    }
                    Button(onClick = { nextRound() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Nästa låt")
                    }
                }

                GamePhase.FINISHED -> {
                    Spacer(Modifier.height(20.dp))
                    Text("SPELET ÄR KLART!", color = Color(0xFFEAB54F), fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text("Slutresultat: $score av ${(deck.size - 1).coerceAtLeast(0)} poäng", color = Color.White, fontSize = 22.sp)
                    Text("Sluttidslinje", color = Color.White, fontWeight = FontWeight.Bold)
                    timeline.forEach { track ->
                        Text(
                            "${track.releaseYear ?: "?"} – ${track.title} – ${track.artist}",
                            color = Color(0xFFCEC5E5)
                        )
                    }
                    Button(
                        onClick = { phase = GamePhase.READY; currentTrack = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Tillbaka till start") }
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
                    Text("Längd är en spelinställning; uppspelningen hanteras av Spotify.")
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Klart") } }
        )
    }
}
