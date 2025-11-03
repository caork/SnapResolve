package com.example.vputranscoder.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VideoLevel(val label: String, val ffmpegValue: String?) {
    Auto("Auto", null),
    L3_1("Level 3.1", "3.1"),
    L4("Level 4.0", "4.0"),
    L4_1("Level 4.1", "4.1"),
    L4_2("Level 4.2", "4.2"),
    L5("Level 5.0", "5.0"),
    L5_1("Level 5.1", "5.1");

    companion object {
        fun fromName(name: String?): VideoLevel =
            enumValues<VideoLevel>().firstOrNull { it.name == name } ?: Auto
    }
}

enum class VideoPreset(val label: String, val ffmpegValue: String?) {
    Auto("Auto", null),
    Performance("Performance", "performance"),
    Balanced("Balanced", "balanced"),
    Quality("Quality", "quality"),
    Slow("Slow", "slow");

    companion object {
        fun fromName(name: String?): VideoPreset =
            enumValues<VideoPreset>().firstOrNull { it.name == name } ?: Balanced
    }
}

enum class VideoTune(val label: String, val ffmpegValue: String?) {
    None("None", null),
    Film("Film", "film"),
    Animation("Animation", "animation"),
    Grain("Grain", "grain"),
    FastDecode("Fast decode", "fastdecode");

    companion object {
        fun fromName(name: String?): VideoTune =
            enumValues<VideoTune>().firstOrNull { it.name == name } ?: None
    }
}

enum class RateControlMode(val label: String) {
    Quality("Quality"),
    Quantizer("Quantizer"),
    Bitrate("Bitrate");

    companion object {
        fun fromName(name: String?): RateControlMode =
            enumValues<RateControlMode>().firstOrNull { it.name == name } ?: Quality
    }
}

enum class BitrateMode(val label: String) {
    Vbr("Variable"),
    Cbr("Constant");

    companion object {
        fun fromName(name: String?): BitrateMode =
            enumValues<BitrateMode>().firstOrNull { it.name == name } ?: Vbr
    }
}

enum class FrameRateOption(val label: String, val value: Float?) {
    MatchSource("Match source", null),
    F24("24 fps", 24f),
    F30("30 fps", 30f),
    F48("48 fps", 48f),
    F60("60 fps", 60f),
    F120("120 fps", 120f);

    companion object {
        fun fromName(name: String?): FrameRateOption =
            enumValues<FrameRateOption>().firstOrNull { it.name == name } ?: MatchSource
    }
}

enum class ResolutionPreset(val label: String, val width: Int?, val height: Int?) {
    Source("Match source", null, null),
    HD("1280 x 720", 1280, 720),
    FullHd("1920 x 1080", 1920, 1080),
    Qhd("2560 x 1440", 2560, 1440),
    UHD("3840 x 2160", 3840, 2160);

    companion object {
        fun fromName(name: String?): ResolutionPreset =
            enumValues<ResolutionPreset>().firstOrNull { it.name == name } ?: Source
    }
}

enum class AudioCodecOption(val label: String, val ffmpegCodec: String?) {
    Copy("Copy source", null),
    Aac("AAC (LC)", "aac"),
    EAc3("Dolby Digital Plus", "eac3"),
    Opus("Opus", "libopus"),
    Mp3("MP3", "libmp3lame");

    companion object {
        fun fromName(name: String?): AudioCodecOption =
            enumValues<AudioCodecOption>().firstOrNull { it.name == name } ?: Copy
    }
}

enum class AudioBitrateMode(val label: String) {
    Cbr("Constant"),
    Vbr("Variable");

    companion object {
        fun fromName(name: String?): AudioBitrateMode =
            enumValues<AudioBitrateMode>().firstOrNull { it.name == name } ?: Cbr
    }
}

data class VideoRateControl(
    val mode: RateControlMode = RateControlMode.Quality,
    val quality: Int = 22,
    val quantizer: Int = 23,
    val bitrateKbps: Int = 8000,
    val maxBitrateKbps: Int = 12000
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("mode", mode.name)
        put("quality", quality)
        put("quantizer", quantizer)
        put("bitrateKbps", bitrateKbps)
        put("maxBitrateKbps", maxBitrateKbps)
    }

    companion object {
        fun fromJson(obj: JSONObject?): VideoRateControl {
            obj ?: return VideoRateControl()
            return VideoRateControl(
                mode = RateControlMode.fromName(obj.optString("mode")),
                quality = obj.optInt("quality", 22),
                quantizer = obj.optInt("quantizer", 23),
                bitrateKbps = obj.optInt("bitrateKbps", 8000),
                maxBitrateKbps = obj.optInt("maxBitrateKbps", 12000)
            )
        }
    }
}

data class AudioSettings(
    val codec: AudioCodecOption = AudioCodecOption.Copy,
    val bitrateMode: AudioBitrateMode = AudioBitrateMode.Cbr,
    val bitrateKbps: Int = 192,
    val sampleRate: Int = 48000
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("codec", codec.name)
        put("bitrateMode", bitrateMode.name)
        put("bitrateKbps", bitrateKbps)
        put("sampleRate", sampleRate)
    }

    companion object {
        fun fromJson(obj: JSONObject?): AudioSettings {
            obj ?: return AudioSettings()
            return AudioSettings(
                codec = AudioCodecOption.fromName(obj.optString("codec")),
                bitrateMode = AudioBitrateMode.fromName(obj.optString("bitrateMode")),
                bitrateKbps = obj.optInt("bitrateKbps", 192),
                sampleRate = obj.optInt("sampleRate", 48000)
            )
        }
    }
}

data class TranscodeSettings(
    val level: VideoLevel = VideoLevel.Auto,
    val preset: VideoPreset = VideoPreset.Balanced,
    val tune: VideoTune = VideoTune.None,
    val tenBit: Boolean = false,
    val videoRateControl: VideoRateControl = VideoRateControl(),
    val bitrateMode: BitrateMode = BitrateMode.Vbr,
    val resolution: ResolutionPreset = ResolutionPreset.Source,
    val frameRate: FrameRateOption = FrameRateOption.MatchSource,
    val audio: AudioSettings = AudioSettings()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("level", level.name)
        put("preset", preset.name)
        put("tune", tune.name)
        put("tenBit", tenBit)
        put("videoRateControl", videoRateControl.toJson())
        put("bitrateMode", bitrateMode.name)
        put("resolution", resolution.name)
        put("frameRate", frameRate.name)
        put("audio", audio.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): TranscodeSettings {
            obj ?: return TranscodeSettings()
            return TranscodeSettings(
                level = VideoLevel.fromName(obj.optString("level")),
                preset = VideoPreset.fromName(obj.optString("preset")),
                tune = VideoTune.fromName(obj.optString("tune")),
                tenBit = obj.optBoolean("tenBit", false),
                videoRateControl = VideoRateControl.fromJson(obj.optJSONObject("videoRateControl")),
                bitrateMode = BitrateMode.fromName(obj.optString("bitrateMode")),
                resolution = ResolutionPreset.fromName(obj.optString("resolution")),
                frameRate = FrameRateOption.fromName(obj.optString("frameRate")),
                audio = AudioSettings.fromJson(obj.optJSONObject("audio"))
            )
        }
    }
}

data class TranscodeProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val codecId: String,
    val settings: TranscodeSettings
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("codecId", codecId)
        put("settings", settings.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): TranscodeProfile? {
            obj ?: return null
            val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
            val name = obj.optString("name").ifBlank { "Profile" }
            val codecId = obj.optString("codecId").ifBlank { return null }
            val settings = TranscodeSettings.fromJson(obj.optJSONObject("settings"))
            return TranscodeProfile(id = id, name = name, codecId = codecId, settings = settings)
        }
    }
}

data class ProfileStore(
    val profiles: List<TranscodeProfile>,
    val lastProfileId: String?
)

fun List<TranscodeProfile>.toJsonString(): String {
    val array = JSONArray()
    forEach { array.put(it.toJson()) }
    return array.toString()
}

fun parseProfiles(json: String?): List<TranscodeProfile> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(json)
        buildList {
            for (index in 0 until array.length()) {
                val profile = TranscodeProfile.fromJson(array.optJSONObject(index))
                if (profile != null) add(profile)
            }
        }
    } catch (ignored: Exception) {
        emptyList()
    }
}
