package com.example.audio

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.model.EnergyLevel
import com.example.data.model.MetricSource
import com.example.data.model.TrackMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object LocalAudioScanner {

    fun stableTrackId(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray())
        return "trk_" + digest.take(10).joinToString("") { "%02x".format(it) }
    }

    suspend fun scanDeviceMediaStore(
        context: Context,
        userId: String,
        targetUniverseId: String,
    ): List<TrackMetadata> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TrackMetadata>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId,
                    )
                    val uriStr = contentUri.toString()
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                    val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Local Audio"
                    val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                    val folderPath = rawPath.substringBeforeLast('/', "")

                    results.add(
                        TrackMetadata(
                            id = stableTrackId(uriStr),
                            userId = userId,
                            universeId = targetUniverseId,
                            localUri = uriStr,
                            title = title.take(160),
                            artist = artist.take(120),
                            album = album.take(120),
                            genre = "",
                            durationMs = durationMs,
                            folderPath = folderPath.take(500),
                            favorite = false,
                            playCount = 0L,
                            energyLevel = EnergyLevel.UNANALYZED.name,
                            bpmSource = MetricSource.UNAVAILABLE.name,
                            keySource = MetricSource.UNAVAILABLE.name,
                            energySource = MetricSource.UNAVAILABLE.name,
                            bundledAsset = false,
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext results
        }
        results
    }

    suspend fun extractMetadataFromUri(
        context: Context,
        uri: Uri,
        userId: String,
        targetUniverseId: String,
    ): TrackMetadata? = withContext(Dispatchers.IO) {
        val uriStr = uri.toString()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val fallbackName = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "Imported Audio"
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackName.substringBeforeLast('.')
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Imported Files"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: ""
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

            TrackMetadata(
                id = stableTrackId(uriStr),
                userId = userId,
                universeId = targetUniverseId,
                localUri = uriStr,
                title = title.take(160),
                artist = artist.take(120),
                album = album.take(120),
                genre = genre.take(80),
                durationMs = durationMs,
                folderPath = "SAF Import",
                favorite = false,
                playCount = 0L,
                energyLevel = EnergyLevel.UNANALYZED.name,
                bpmSource = MetricSource.UNAVAILABLE.name,
                keySource = MetricSource.UNAVAILABLE.name,
                energySource = MetricSource.UNAVAILABLE.name,
                bundledAsset = false,
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
