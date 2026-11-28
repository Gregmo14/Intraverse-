package com.example.audio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.IntraverseSeedData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.intraverseDataStore: DataStore<Preferences> by preferencesDataStore(name = "intraverse_settings")

data class UserAudioPreferences(
    val activeUniverseId: String = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
    val eqPreset: String = "Flat",
    val eqBandsCsv: String = "0,0,0,0,0",
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val playbackSpeed: Float = 1.0f,
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_UNIVERSE_ID = stringPreferencesKey("active_universe_id")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val GAPLESS_ENABLED = booleanPreferencesKey("gapless_enabled")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    }

    val preferencesFlow: Flow<UserAudioPreferences> = context.intraverseDataStore.data.map { prefs ->
        UserAudioPreferences(
            activeUniverseId = prefs[Keys.ACTIVE_UNIVERSE_ID] ?: IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            eqPreset = prefs[Keys.EQ_PRESET] ?: "Flat",
            eqBandsCsv = prefs[Keys.EQ_BANDS_CSV] ?: "0,0,0,0,0",
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 0,
            gaplessEnabled = prefs[Keys.GAPLESS_ENABLED] ?: true,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        )
    }

    suspend fun setActiveUniverseId(id: String) {
        context.intraverseDataStore.edit { it[Keys.ACTIVE_UNIVERSE_ID] = id }
    }

    suspend fun setEqSettings(preset: String, bandLevelsMb: List<Int>) {
        context.intraverseDataStore.edit {
            it[Keys.EQ_PRESET] = preset
            it[Keys.EQ_BANDS_CSV] = bandLevelsMb.joinToString(",")
        }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.intraverseDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setGaplessEnabled(enabled: Boolean) {
        context.intraverseDataStore.edit { it[Keys.GAPLESS_ENABLED] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.intraverseDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }
}
