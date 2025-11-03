package com.example.vputranscoder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.vputranscoder.model.AudioCodecOption
import com.example.vputranscoder.model.AudioSettings
import com.example.vputranscoder.model.BitrateMode
import com.example.vputranscoder.model.ProfileStore
import com.example.vputranscoder.model.RateControlMode
import com.example.vputranscoder.model.ResolutionPreset
import com.example.vputranscoder.model.TranscodeProfile
import com.example.vputranscoder.model.TranscodeSettings
import com.example.vputranscoder.model.VideoRateControl
import com.example.vputranscoder.model.parseProfiles
import com.example.vputranscoder.model.toJsonString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore(name = "transcode_profiles")

class ProfileRepository(private val context: Context) {

    private object Keys {
        val Profiles = stringPreferencesKey("profiles_json")
        val LastProfile = stringPreferencesKey("last_profile_id")
    }

    val store: Flow<ProfileStore> = context.profileDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val stored = parseProfiles(prefs[Keys.Profiles])
            val profiles = if (stored.isEmpty()) DEFAULT_PROFILES else stored
            ProfileStore(
                profiles = profiles,
                lastProfileId = prefs[Keys.LastProfile] ?: profiles.firstOrNull()?.id
            )
        }

    suspend fun upsertProfile(profile: TranscodeProfile) {
        context.profileDataStore.edit { prefs ->
            val profiles = parseProfiles(prefs[Keys.Profiles]).toMutableList()
            val index = profiles.indexOfFirst { it.id == profile.id }
            if (index >= 0) {
                profiles[index] = profile
            } else {
                profiles.add(profile)
            }
            prefs[Keys.Profiles] = profiles.toJsonString()
            prefs[Keys.LastProfile] = profile.id
        }
    }

    suspend fun insertProfile(profile: TranscodeProfile) {
        upsertProfile(profile)
    }

    suspend fun deleteProfile(id: String) {
        context.profileDataStore.edit { prefs ->
            val profiles = parseProfiles(prefs[Keys.Profiles]).toMutableList()
            val removed = profiles.removeAll { it.id == id }
            if (removed) {
                prefs[Keys.Profiles] = profiles.toJsonString()
                val currentLast = prefs[Keys.LastProfile]
                if (currentLast == id) {
                    prefs[Keys.LastProfile] = profiles.firstOrNull()?.id as String
                }
            }
        }
    }

    suspend fun setLastProfile(id: String?) {
        context.profileDataStore.edit { prefs ->
            if (id == null) {
                prefs.remove(Keys.LastProfile)
            } else {
                prefs[Keys.LastProfile] = id
            }
        }
    }

    companion object {
        private val DEFAULT_PROFILES: List<TranscodeProfile> = listOf(
            TranscodeProfile(
                name = "AVC Balanced 1080p",
                codecId = "avc",
                settings = TranscodeSettings(
                    resolution = ResolutionPreset.FullHd,
                    videoRateControl = VideoRateControl(
                        mode = RateControlMode.Quality,
                        quality = 22,
                        quantizer = 23,
                        bitrateKbps = 8000,
                        maxBitrateKbps = 12000
                    ),
                    bitrateMode = BitrateMode.Vbr,
                    audio = AudioSettings(
                        codec = AudioCodecOption.Aac,
                        bitrateKbps = 192
                    )
                )
            ),
            TranscodeProfile(
                name = "HEVC 4K Cinema",
                codecId = "hevc",
                settings = TranscodeSettings(
                    tenBit = true,
                    resolution = ResolutionPreset.UHD,
                    videoRateControl = VideoRateControl(
                        mode = RateControlMode.Quality,
                        quality = 18,
                        quantizer = 22,
                        bitrateKbps = 25000,
                        maxBitrateKbps = 38000
                    ),
                    bitrateMode = BitrateMode.Vbr,
                    audio = AudioSettings(
                        codec = AudioCodecOption.EAc3,
                        bitrateKbps = 384
                    )
                )
            ),
            TranscodeProfile(
                name = "AV1 Streaming 1440p",
                codecId = "av1",
                settings = TranscodeSettings(
                    resolution = ResolutionPreset.Qhd,
                    videoRateControl = VideoRateControl(
                        mode = RateControlMode.Bitrate,
                        quality = 26,
                        quantizer = 30,
                        bitrateKbps = 12000,
                        maxBitrateKbps = 16000
                    ),
                    bitrateMode = BitrateMode.Vbr,
                    audio = AudioSettings(
                        codec = AudioCodecOption.Opus,
                        bitrateKbps = 192
                    )
                )
            )
        )
    }
}
