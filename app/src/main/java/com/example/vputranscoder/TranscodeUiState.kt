package com.example.vputranscoder

import android.net.Uri
import com.example.vputranscoder.model.CodecOption
import com.example.vputranscoder.model.TranscodeProfile
import com.example.vputranscoder.model.TranscodeSettings
import com.example.vputranscoder.model.TranscodeStatistics

enum class TranscodeStage { Idle, Running, Completed, Failed }

data class TranscodeUiState(
    val codecOptions: List<CodecOption> = emptyList(),
    val selectedCodecId: String? = null,
    val inputUri: Uri? = null,
    val outputUri: Uri? = null,
    val settings: TranscodeSettings = TranscodeSettings(),
    val profiles: List<TranscodeProfile> = emptyList(),
    val activeProfileId: String? = null,
    val isSettingsDirty: Boolean = false,
    val stage: TranscodeStage = TranscodeStage.Idle,
    val durationMs: Long? = null,
    val processedMs: Long = 0L,
    val statistics: TranscodeStatistics = TranscodeStatistics.Empty,
    val logLines: List<String> = emptyList(),
    val errorMessage: String? = null,
    val progressFractionOverride: Float? = null
) {
    val availableCodecs: List<CodecOption> get() = codecOptions
    val targetCodecId: String? get() = selectedCodecId
    val hasInput: Boolean get() = inputUri != null
    val canStart: Boolean get() = hasInput && outputUri != null && selectedCodecId != null && stage != TranscodeStage.Running

    val inputLabel: String
        get() = inputUri?.lastPathSegment ?: "Pick input"

    val outputLabel: String
        get() = outputUri?.lastPathSegment ?: "Pick output"

    val inputSummary: String
        get() = inputUri?.toString()?.abbreviate() ?: "No file selected"

    val outputSummary: String
        get() = outputUri?.toString()?.abbreviate() ?: "No file selected"

    val progressFraction: Float
        get() = when {
            stage != TranscodeStage.Running -> 0f
            progressFractionOverride != null -> progressFractionOverride.coerceIn(0f, 1f)
            durationMs == null || durationMs == 0L -> 0f
            else -> (processedMs.coerceAtMost(durationMs).toFloat() / durationMs)
        }

    val progressMessage: String
        get() = when {
            stage != TranscodeStage.Running -> ""
            progressFractionOverride != null && (durationMs == null || durationMs == 0L) -> {
                val percent = ((progressFractionOverride ?: 0f) * 100).toInt().coerceIn(0, 100)
                "$percent% complete"
            }
            durationMs != null -> {
                val current = processedMs / 1000
                val total = durationMs / 1000
                "Encoded ${current}s of ${total}s"
            }

            else -> "Encoded ${processedMs / 1000}s"
        }

    val activeProfile: TranscodeProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId }

    val isProfileApplied: Boolean
        get() = !isSettingsDirty

    val profileName: String
        get() = activeProfile?.name ?: "Custom"
}

private fun String.abbreviate(max: Int = 32): String {
    return if (length <= max) this else "…" + takeLast(max - 1)
}
