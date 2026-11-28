package com.example.audio

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class MusicBrainzLookupResult(
    val recordingId: String,
    val title: String,
    val artist: String,
    val workId: String,
    val disambiguation: String,
    val isrc: String,
    val score: Int,
)

/**
 * Permitted Music Metadata API client querying MusicBrainz WS/2 recordings & works
 * to detect composer/work identities, ISRCs, and official release variants when online.
 * Gracefully degrades to null when offline or for unreleased personal demos.
 */
object MusicBrainzClient {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun lookupRecording(
        title: String,
        artist: String,
    ): MusicBrainzLookupResult? = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) return@withContext null

        val queryBuilder = StringBuilder("recording:\"")
            .append(cleanTitle.replace("\"", ""))
            .append("\"")
        val cleanArtist = artist.trim()
        if (cleanArtist.isNotBlank() &&
            !cleanArtist.equals("Unknown Artist", ignoreCase = true) &&
            !cleanArtist.equals("My Songs", ignoreCase = true)
        ) {
            queryBuilder.append(" AND artist:\"").append(cleanArtist.replace("\"", "")).append("\"")
        }

        val encodedQuery = URLEncoder.encode(queryBuilder.toString(), "UTF-8")
        val url = "https://musicbrainz.org/ws/2/recording/?query=$encodedQuery&limit=3&fmt=json"

        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "IntraverseStudio/1.0 (https://intraverse.studio)")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null

                val root = JSONObject(body)
                val recordings = root.optJSONArray("recordings") ?: return@withContext null
                if (recordings.length() == 0) return@withContext null

                val top = recordings.optJSONObject(0) ?: return@withContext null
                val score = top.optInt("score", 0)
                if (score < 70) return@withContext null

                val recId = top.optString("id", "")
                val recTitle = top.optString("title", cleanTitle)
                val disambig = top.optString("disambiguation", "")

                var matchedArtist = cleanArtist
                val artistCredit = top.optJSONArray("artist-credit")
                if (artistCredit != null && artistCredit.length() > 0) {
                    matchedArtist = artistCredit.optJSONObject(0)?.optString("name", cleanArtist) ?: cleanArtist
                }

                var isrc = ""
                val isrcs = top.optJSONArray("isrcs")
                if (isrcs != null && isrcs.length() > 0) {
                    isrc = isrcs.optString(0, "")
                }

                var workId = ""
                val relations = top.optJSONArray("relations")
                if (relations != null) {
                    for (i in 0 until relations.length()) {
                        val rel = relations.optJSONObject(i) ?: continue
                        val work = rel.optJSONObject("work")
                        if (work != null && work.optString("id").isNotBlank()) {
                            workId = work.optString("id")
                            break
                        }
                    }
                }

                MusicBrainzLookupResult(
                    recordingId = recId,
                    title = recTitle,
                    artist = matchedArtist,
                    workId = workId,
                    disambiguation = disambig,
                    isrc = isrc,
                    score = score,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
