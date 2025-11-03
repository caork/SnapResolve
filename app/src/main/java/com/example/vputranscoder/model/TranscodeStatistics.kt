package com.example.vputranscoder.model

data class TranscodeStatistics(
    val fps: Double? = null,
    val speed: Double? = null,
    val bitrateKbps: Double? = null,
    val videoQuality: Double? = null,
    val frameNumber: Long? = null
) {
    companion object {
        val Empty = TranscodeStatistics()
    }
}
