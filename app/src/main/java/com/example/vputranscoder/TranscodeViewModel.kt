package com.example.vputranscoder

import android.content.Context
import android.net.Uri
import android.os.PowerManager
import androidx.core.content.getSystemService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vputranscoder.data.CodecSupport
import com.example.vputranscoder.data.ProfileRepository
import com.example.vputranscoder.data.SafFileRepository
import com.example.vputranscoder.data.probeSupportedCodecs
import com.example.vputranscoder.media.MediaMetadataProbe
import com.example.vputranscoder.model.CodecOption
import com.example.vputranscoder.model.TranscodeProfile
import com.example.vputranscoder.model.TranscodeSettings
import com.example.vputranscoder.model.TranscodeStatistics
import com.example.vputranscoder.transformer.TransformerRunner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class TranscodeViewModel(
    private val appContext: Context,
    private val repository: SafFileRepository,
    private val codecProvider: suspend () -> List<CodecSupport>,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val powerManager: PowerManager? = appContext.getSystemService()
    private var wakeLock: PowerManager.WakeLock? = null

    private val _uiState = MutableStateFlow(TranscodeUiState())
    val uiState = _uiState.asStateFlow()

    private val codecMap = mutableMapOf<String, CodecSupport>()
    private var currentJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.Default) {
            loadSupportedCodecs()
        }
        viewModelScope.launch {
            observeProfiles()
        }
    }

    private suspend fun loadSupportedCodecs() {
        val supported = codecProvider()
        codecMap.clear()
        codecMap.putAll(supported.associateBy { it.id })
        val options = supported.map { codec ->
            val encoderTag = codec.encoderName.substringAfterLast('.')
            val hardwareTag = when {
                codec.encoderHardwareAccelerated && codec.decoderHardwareAccelerated -> "HW"
                codec.encoderHardwareAccelerated -> "HW enc"
                codec.decoderHardwareAccelerated -> "HW dec"
                else -> "SW"
            }
            CodecOption(
                id = codec.id,
                label = "${codec.label} ($encoderTag, $hardwareTag)",
                enabled = true
            )
        }

        _uiState.update { state ->
            val selectedCodec = state.selectedCodecId ?: options.firstOrNull()?.id
            val dirty = computeDirty(
                selectedCodec,
                state.settings,
                state.activeProfileId,
                state.profiles
            )
            state.copy(
                codecOptions = options,
                selectedCodecId = selectedCodec,
                isSettingsDirty = dirty
            )
        }
    }

    private suspend fun observeProfiles() {
        profileRepository.store.collectLatest { store ->
            _uiState.update { state ->
                val filteredProfiles = if (codecMap.isEmpty()) {
                    store.profiles
                } else {
                    store.profiles.filter { codecMap.containsKey(it.codecId) }
                }
                val preferredProfileId = when {
                    filteredProfiles.any { it.id == state.activeProfileId } -> state.activeProfileId
                    filteredProfiles.any { it.id == store.lastProfileId } -> store.lastProfileId
                    else -> filteredProfiles.firstOrNull()?.id
                }
                val selectedCodec = state.selectedCodecId
                    ?: preferredProfileId?.let { id -> filteredProfiles.firstOrNull { it.id == id }?.codecId }
                    ?: filteredProfiles.firstOrNull()?.codecId
                val settings = if (!state.isSettingsDirty) {
                    filteredProfiles.firstOrNull { it.id == preferredProfileId }?.settings ?: state.settings
                } else {
                    state.settings
                }
                val dirty = computeDirty(selectedCodec, settings, preferredProfileId, filteredProfiles)
                state.copy(
                    profiles = filteredProfiles,
                    activeProfileId = preferredProfileId,
                    selectedCodecId = selectedCodec,
                    settings = settings,
                    isSettingsDirty = dirty
                )
            }
        }
    }

    private fun computeDirty(
        selectedCodecId: String?,
        settings: TranscodeSettings,
        activeProfileId: String?,
        profiles: List<TranscodeProfile>
    ): Boolean {
        val profile = profiles.firstOrNull { it.id == activeProfileId } ?: return false
        return profile.codecId != selectedCodecId || profile.settings != settings
    }

    fun onInputPicked(uri: Uri) {
        _uiState.update {
            it.copy(
                inputUri = uri,
                stage = if (it.stage == TranscodeStage.Completed) TranscodeStage.Idle else it.stage
            )
        }
    }

    fun onOutputPicked(uri: Uri) {
        _uiState.update {
            it.copy(outputUri = uri)
        }
    }

    fun onCodecSelected(id: String) {
        _uiState.update { state ->
            val dirty = computeDirty(id, state.settings, state.activeProfileId, state.profiles)
            state.copy(selectedCodecId = id, isSettingsDirty = dirty)
        }
    }

    fun onSettingsChanged(settings: TranscodeSettings) {
        _uiState.update { state ->
            val dirty = computeDirty(state.selectedCodecId, settings, state.activeProfileId, state.profiles)
            state.copy(settings = settings, isSettingsDirty = dirty)
        }
    }

    fun onResetProfile() {
        _uiState.update { state ->
            val profile = state.activeProfile ?: return@update state
            state.copy(
                settings = profile.settings,
                selectedCodecId = profile.codecId,
                isSettingsDirty = false
            )
        }
    }

    fun onProfileSelected(profileId: String) {
        _uiState.update { state ->
            val profile = state.profiles.firstOrNull { it.id == profileId } ?: return@update state
            state.copy(
                activeProfileId = profileId,
                selectedCodecId = profile.codecId,
                settings = profile.settings,
                isSettingsDirty = false
            )
        }
        viewModelScope.launch {
            profileRepository.setLastProfile(profileId)
        }
    }

    fun saveActiveProfile(overwriteName: Boolean = false, newName: String? = null) {
        val snapshot = _uiState.value
        val codecId = snapshot.selectedCodecId ?: return
        val profileId = snapshot.activeProfileId ?: return
        val existing = snapshot.profiles.firstOrNull { it.id == profileId } ?: return
        val updatedProfile = existing.copy(
            name = when {
                overwriteName && !newName.isNullOrBlank() -> newName.trim()
                else -> existing.name
            },
            codecId = codecId,
            settings = snapshot.settings
        )
        viewModelScope.launch {
            profileRepository.upsertProfile(updatedProfile)
        }
        _uiState.update { it.copy(isSettingsDirty = false) }
    }

    fun saveProfileAs(name: String) {
        val trimmedName = name.trim().ifBlank { "Custom ${UUID.randomUUID().toString().take(4)}" }
        val snapshot = _uiState.value
        val codecId = snapshot.selectedCodecId ?: return
        val profile = TranscodeProfile(
            name = trimmedName,
            codecId = codecId,
            settings = snapshot.settings
        )
        viewModelScope.launch {
            profileRepository.insertProfile(profile)
            profileRepository.setLastProfile(profile.id)
        }
        _uiState.update {
            it.copy(
                activeProfileId = profile.id,
                isSettingsDirty = false
            )
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            profileRepository.deleteProfile(profileId)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun suggestOutputName(): String {
        val codecId = _uiState.value.selectedCodecId ?: "transcoded"
        val extension = when (codecId) {
            "vp9" -> "webm"
            "av1" -> "mkv"
            else -> "mp4"
        }
        return "transcoded_${codecId}.$extension"
    }

    fun startTranscode() {
        val snapshot = _uiState.value
        val codec = snapshot.selectedCodecId?.let(codecMap::get) ?: return
        val inputUri = snapshot.inputUri ?: return
        val outputUri = snapshot.outputUri ?: return

        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            var stagedInput: File? = null
            var stagedOutput: File? = null
            try {
                acquireWakeLock()
                _uiState.update {
                    it.copy(
                        stage = TranscodeStage.Running,
                        logLines = emptyList(),
                        errorMessage = null,
                        processedMs = 0L,
                        durationMs = null,
                        statistics = TranscodeStatistics.Empty,
                        progressFractionOverride = 0f
                    )
                }

                stagedInput = repository.stageInput(inputUri)
                val targetExtension = preferredExtension(codec.id)
                stagedOutput = repository.createTempOutput(targetExtension)

                val duration = MediaMetadataProbe.durationMillis(stagedInput)
                _uiState.update { state ->
                    val withDurationMessage = if (duration == null) {
                        state.logLines.appendLog("Source duration unavailable; progress will be approximate.")
                    } else {
                        state.logLines
                    }
                    state.copy(
                        durationMs = duration,
                        logLines = withDurationMessage.appendLog(
                            "Starting Media3 transformer using ${codec.encoderName} (decoder ${codec.decoderName})."
                        ),
                        progressFractionOverride = if (duration == null) 0f else null
                    )
                }

                TransformerRunner.run(
                    context = appContext,
                    inputPath = stagedInput.absolutePath,
                    outputPath = stagedOutput.absolutePath,
                    codec = codec,
                    settings = snapshot.settings,
                    onProgress = { fraction ->
                        _uiState.update { state ->
                            val clamped = fraction.coerceIn(0f, 1f)
                            val total = state.durationMs
                            if (total != null && total > 0) {
                                val processed = (total * clamped).toLong()
                                state.copy(
                                    processedMs = processed.coerceAtLeast(state.processedMs),
                                    progressFractionOverride = null
                                )
                            } else {
                                state.copy(progressFractionOverride = clamped)
                            }
                        }
                    },
                    onLog = { line ->
                        _uiState.update { state ->
                            state.copy(logLines = state.logLines.appendLog(line))
                        }
                    }
                )

                repository.persistOutput(stagedOutput, outputUri)

                _uiState.update {
                    it.copy(
                        stage = TranscodeStage.Completed,
                        processedMs = it.durationMs ?: it.processedMs,
                        statistics = TranscodeStatistics.Empty,
                        progressFractionOverride = null,
                        logLines = it.logLines.appendLog("Transcode completed successfully."),
                        isSettingsDirty = computeDirty(
                            it.selectedCodecId,
                            it.settings,
                            it.activeProfileId,
                            it.profiles
                        )
                    )
                }
            } catch (cancel: CancellationException) {
                _uiState.update {
                    it.copy(
                        stage = TranscodeStage.Idle,
                        logLines = it.logLines.appendLog("Transcode cancelled."),
                        statistics = TranscodeStatistics.Empty,
                        progressFractionOverride = null
                    )
                }
                throw cancel
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        stage = TranscodeStage.Failed,
                        errorMessage = error.message ?: "Unexpected error",
                        statistics = TranscodeStatistics.Empty,
                        progressFractionOverride = null
                    )
                }
            } finally {
                val files = listOfNotNull(stagedInput, stagedOutput).toTypedArray()
                if (files.isNotEmpty()) {
                    repository.cleanUp(*files)
                }
                releaseWakeLock()
                currentJob = null
            }
        }
    }

    fun cancelTranscode() {
        currentJob?.cancel()
        releaseWakeLock()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SnapResolve:Transcode")?.apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
    }

    private fun preferredExtension(codecId: String): String {
        return when (codecId) {
            "vp9" -> "webm"
            "av1" -> "mkv"
            else -> "mp4"
        }
    }

    private fun List<String>.appendLog(line: String, limit: Int = 120): List<String> {
        val updated = this + line
        return if (updated.size > limit) updated.takeLast(limit) else updated
    }

    companion object {
        fun factory(appContext: Context): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repository = SafFileRepository(appContext)
                    val profileRepository = ProfileRepository(appContext)
                    return TranscodeViewModel(
                        appContext = appContext,
                        repository = repository,
                        codecProvider = { probeSupportedCodecs() },
                        profileRepository = profileRepository
                    ) as T
                }
            }
        }
    }
}
