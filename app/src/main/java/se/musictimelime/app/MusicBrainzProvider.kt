package se.musictimelime.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.lock
import kotlinx.coroutines.sync.unlock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * MusicBrainz supplies music metadata, not audio recordings.
 *
 * The public web service is free for non-commercial use and limits clients to
 * one request per second. Keep requests serialized and identify this app with
 * a meaningful User-Agent.
 */
object MusicBrainzProvider : MusicProvider {
    override val providerId: String = "musicbrainz"
    override val displayName: String = "MusicBrainz"

    private const val BASE_URL = "https://musicbrainz.org/ws/2"
    private const val USER_AGENT =
        "MusicTimeline/0.2.0 (https://github.com/MattiasAkerlund/MusicTimeline)"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000

    private val requestMutex = Mutex()
    private var lastRequestAtMs = 0L

    override suspend fun search(query: String, limit: Int): List<MusicTrack> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.length < 2) return emptyList()

        val safeLimit = limit.coerceIn(1, 50)
        val encodedQuery = URLEncoder.encode(normalizedQuery, Charsets.UTF_8.name())
        val endpoint = "$BASE_URL/recording/?query=$encodedQuery&fmt=json&limit=$safeLimit"

        return performRateLimitedRequest {
            val root = getJson(endpoint)
            val recordings = root.optJSONArray("recordings") ?: return@performRateLimitedRequest emptyList()

            buildList {
                for (index in 0 until recordings.length()) {
                    val item = recordings.optJSONObject(index) ?: continue
                    parseRecording(item)?.let(::add)
                }
            }
        }
    }

    override suspend fun getTrack(trackId: String): MusicTrack? {
        val id = trackId.trim()
        if (!UUID_PATTERN.matches(id)) return null

        return performRateLimitedRequest {
            parseRecording(getJson("$BASE_URL/recording/$id?fmt=json"))
        }
    }

    private suspend fun <T> performRateLimitedRequest(block: suspend () -> T): T {
        requestMutex.lock()
        try {
            val elapsed = System.currentTimeMillis() - lastRequestAtMs
            if (lastRequestAtMs != 0L && elapsed < 1_000L) {
                delay(1_000L - elapsed)
            }
            lastRequestAtMs = System.currentTimeMillis()
            return block()
        } finally {
            requestMutex.unlock()
        }
    }

    private suspend fun getJson(endpoint: String): JSONObject = withContext(Dispatchers.IO) {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }

        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("MusicBrainz svarade med HTTP $status")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRecording(item: JSONObject): MusicTrack? {
        val id = item.optString("id").takeIf { UUID_PATTERN.matches(it) } ?: return null
        val title = item.optString("title").trim().takeIf(String::isNotEmpty) ?: return null
        val artist = parseArtistCredit(item).takeIf(String::isNotEmpty) ?: "Okänd artist"
        val date = item.optString("first-release-date")
        val year = date.take(4).toIntOrNull()?.takeIf { it in 1877..2100 }

        return MusicTrack(
            id = id,
            title = title,
            artist = artist,
            releaseYear = year
        )
    }

    private fun parseArtistCredit(item: JSONObject): String {
        val credits = item.optJSONArray("artist-credit") ?: return ""
        return buildString {
            for (index in 0 until credits.length()) {
                val credit = credits.optJSONObject(index) ?: continue
                val name = credit.optString("name").takeIf(String::isNotBlank)
                    ?: credit.optJSONObject("artist")?.optString("name").orEmpty()
                append(name)
                append(credit.optString("joinphrase"))
            }
        }.trim()
    }

    private val UUID_PATTERN = Regex(
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    )
}
