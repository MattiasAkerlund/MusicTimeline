package se.musictimelime.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Metadata for one playable round in Music Timeline.
 *
 * The app stores metadata and external links only. It must not copy, cache, or
 * stream copyrighted recordings unless the selected provider explicitly permits it.
 */
data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val releaseYear: Int?,
    val spotifyTrackId: String? = null,
    val artworkUrl: String? = null
) {
    init {
        require(id.isNotBlank()) { "Track id must not be blank" }
        require(title.isNotBlank()) { "Track title must not be blank" }
        require(artist.isNotBlank()) { "Track artist must not be blank" }
        require(releaseYear == null || releaseYear in 1877..2100) {
            "Release year is outside the supported range"
        }
    }

    /**
     * Opens the exact track when its Spotify ID is known; otherwise opens a
     * Spotify search for the title and artist. Search results must be checked
     * by the player before playback.
     */
    val spotifyUrl: String?
        get() {
            val validId = spotifyTrackId?.takeIf { SPOTIFY_ID.matches(it) }
            return if (validId != null) {
                "https://open.spotify.com/track/$validId"
            } else {
                "https://open.spotify.com/search/${Uri.encode("$artist $title")}"
            }
        }

    private companion object {
        val SPOTIFY_ID = Regex("[A-Za-z0-9]{22}")
    }
}

/**
 * Provider boundary between the game and a music catalogue.
 *
 * Implementations must only return tracks and playback options that their
 * source's terms and licences allow. Spotify links are for opening Spotify;
 * they are not a free in-app streaming API.
 */
interface MusicProvider {
    val providerId: String
    val displayName: String

    suspend fun search(query: String, limit: Int = 25): List<MusicTrack>

    suspend fun getTrack(trackId: String): MusicTrack?
}

/**
 * Opens a Spotify track externally, allowing Android to route it to the
 * Spotify app when installed or to a browser otherwise.
 */
object ExternalMusicLinks {
    fun openSpotifyTrack(context: Context, track: MusicTrack): Boolean {
        val url = track.spotifyUrl ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
