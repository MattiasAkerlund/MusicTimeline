package se.musictimelime.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun ColumnScope.MusicCatalogScreen(
    selectedTracks: List<MusicTrack>,
    onToggleTrack: (MusicTrack) -> Unit,
    onDone: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MUSIKKATALOG",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Black
            )
            OutlinedButton(onClick = onDone) { Text("Klar (${selectedTracks.size})") }
        }

        Text(
            text = "Sök efter låtar och lägg till flera i samma spel. Katalogen innehåller metadata, inte ljud.",
            color = Color(0xFFCEC5E5)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Låt eller artist") },
            singleLine = true
        )

        Button(
            onClick = {
                isLoading = true
                errorMessage = null
                scope.launch {
                    try {
                        results = MusicBrainzProvider.search(query)
                        if (results.isEmpty()) errorMessage = "Inga träffar. Prova en annan sökning."
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "Kunde inte hämta musikkatalogen."
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = query.trim().length >= 2 && !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Söker…" else "Sök")
        }

        if (isLoading) CircularProgressIndicator()
        errorMessage?.let { Text(it, color = Color(0xFFFFB4AB)) }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(results, key = { it.id }) { track ->
                val isSelected = selectedTracks.any { it.id == track.id }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleTrack(track) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF302846))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(track.artist, color = Color(0xFFEAB54F))
                        Text(
                            track.releaseYear?.toString() ?: "Utgivningsår saknas",
                            color = Color(0xFFCEC5E5),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            if (isSelected) "✓ Tillagd – tryck för att ta bort" else "+ Lägg till i spelet",
                            color = if (isSelected) Color(0xFF9ED9D2) else Color(0xFFCEC5E5),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
