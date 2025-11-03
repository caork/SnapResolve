package com.example.vputranscoder.data

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build

data class CodecSupport(
    val id: String,
    val label: String,
    val mime: String,
    val encoderName: String,
    val decoderName: String,
    val encoderHardwareAccelerated: Boolean,
    val decoderHardwareAccelerated: Boolean
)

fun probeSupportedCodecs(): List<CodecSupport> {
    val codecInfos = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos

    fun hasCodec(mime: String, encoder: Boolean): MediaCodecInfo? {
        return codecInfos
            .asSequence()
            .filter { info ->
                info.isEncoder == encoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
            .sortedWith(
                compareByDescending<MediaCodecInfo> { it.isHardwareLike() }
                    .thenBy { it.name }
            )
            .firstOrNull()
    }

    return sequenceOf(
        Triple("avc", "H.264 / AVC", "video/avc"),
        Triple("hevc", "H.265 / HEVC", "video/hevc"),
        Triple("vp9", "Google VP9", "video/x-vnd.on2.vp9"),
        Triple("av1", "AOM AV1", "video/av01")
    ).mapNotNull { (id, label, mime) ->
        val encoder = hasCodec(mime, true)
        val decoder = hasCodec(mime, false)
        if (encoder == null || decoder == null) {
            return@mapNotNull null
        }

        CodecSupport(
            id = id,
            label = label,
            mime = mime,
            encoderName = encoder.name,
            decoderName = decoder.name,
            encoderHardwareAccelerated = encoder.isHardwareLike(),
            decoderHardwareAccelerated = decoder.isHardwareLike()
        )
    }.toList()
}

private fun MediaCodecInfo.isHardwareLike(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        isHardwareAccelerated && !isSoftwareOnly
    } else {
        val lowercase = name.lowercase()
        !(lowercase.startsWith("omx.google") || lowercase.startsWith("c2.android"))
    }
}
