package com.example.vputranscoder.transformer

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.TransformationRequest
import androidx.media3.transformer.Transformer
import com.example.vputranscoder.data.CodecSupport
import com.example.vputranscoder.model.AudioCodecOption
import com.example.vputranscoder.model.TranscodeSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object TransformerRunner {

    @androidx.annotation.OptIn(UnstableApi::class)
    @OptIn(UnstableApi::class)
    suspend fun run(
        context: Context,
        inputPath: String,
        outputPath: String,
        codec: CodecSupport,
        settings: TranscodeSettings,
        onLog: (String) -> Unit
    ): Unit = suspendCancellableCoroutine { continuation ->
        val transformer = Transformer.Builder(context)
            .setTransformationRequest(buildRequest(codec, settings))
            .build()

        transformer.addListener(
            object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (continuation.isCompleted) return
                    continuation.resume(Unit)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exception: ExportException
                ) {
                    if (continuation.isCompleted) return
                    continuation.resumeWithException(exception)
                }
            }
        )

        val mediaItem = MediaItem.fromUri(Uri.fromFile(File(inputPath)))
        val editedMediaItem = EditedMediaItem.Builder(mediaItem).build()

        onLog("Transformer starting with ${codec.encoderName} / ${codec.decoderName}")
        transformer.start(editedMediaItem, outputPath)

        continuation.invokeOnCancellation {
            transformer.cancel()
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    @OptIn(UnstableApi::class)
    private fun buildRequest(
        codec: CodecSupport,
        settings: TranscodeSettings
    ): TransformationRequest {
        val builder = TransformationRequest.Builder()
            .setVideoMimeType(codec.mime)

        settings.audio.codec.toMimeType()?.let { mime ->
            builder.setAudioMimeType(mime)
        }

        return builder.build()
    }

    private fun AudioCodecOption.toMimeType(): String? {
        return when (this) {
            AudioCodecOption.Copy -> null
            AudioCodecOption.Aac -> MimeTypes.AUDIO_AAC
            AudioCodecOption.EAc3 -> MimeTypes.AUDIO_E_AC3
            AudioCodecOption.Opus -> MimeTypes.AUDIO_OPUS
            AudioCodecOption.Mp3 -> MimeTypes.AUDIO_MPEG
        }
    }
}
