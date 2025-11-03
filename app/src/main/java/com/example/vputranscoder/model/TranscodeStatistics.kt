package com.example.vputranscoder.model

data class TranscodeStatistics(
    val fps: Double? = null,
    val speed: Double? = null,
    val bitrateKbps: Double? = null,
    val videoQuality: Double? = null,
    val frameNumber: Long? = null
) {
    val hasMetrics: Boolean
        get() = fps != null || speed != null || bitrateKbps != null || videoQuality != null || frameNumber != null

    companion object {
        val Empty = TranscodeStatistics()
    }
}
