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
import androidx.media3.transformer.ProgressHolder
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
        onProgress: (Float) -> Unit,
        onLog: (String) -> Unit
    ): Unit = suspendCancellableCoroutine { continuation ->
        val transformer = Transformer.Builder(context)
            .setTransformationRequest(buildRequest(codec, settings))
            .build()

        val progressHolder = ProgressHolder()
        @Volatile var finished = false

        transformer.addListener(
            object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (continuation.isCompleted) return
                    finished = true
                    continuation.resume(Unit)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exception: ExportException
                ) {
                    if (continuation.isCompleted) return
                    finished = true
                    continuation.resumeWithException(exception)
                }

                override fun onFallbackApplied(
                    composition: Composition,
                    exportResult: ExportResult,
                    fallbackDetails: ExportResult.FallbackDetails
                ) {
                    onLog("Fallback applied: $fallbackDetails")
                }
            }
        )

        val mediaItem = MediaItem.fromUri(Uri.fromFile(File(inputPath)))
        val editedMediaItem = EditedMediaItem.Builder(mediaItem).build()

        onLog("Transformer starting with ${codec.encoderName} / ${codec.decoderName}")

        val progressThread = Thread {
            try {
                while (!finished && !Thread.currentThread().isInterrupted) {
                    val state = transformer.getProgress(progressHolder)
                    if (state == ProgressHolder.PROGRESS_STATE_AVAILABLE &&
                        progressHolder.progress != ProgressHolder.PROGRESS_UNSET
                    ) {
                        val fraction = (progressHolder.progress / PROGRESS_SCALE).coerceIn(0f, 1f)
                        onProgress(fraction)
                    }
                    Thread.sleep(PROGRESS_POLL_INTERVAL_MS)
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }.apply { isDaemon = true }

        try {
            transformer.start(editedMediaItem, outputPath)
            progressThread.start()
        } catch (error: Exception) {
            finished = true
            progressThread.interrupt()
            if (!continuation.isCompleted) {
                continuation.resumeWithException(error)
            }
            return@suspendCancellableCoroutine
        }

        continuation.invokeOnCancellation {
            transformer.cancel()
            finished = true
            progressThread.interrupt()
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

    private const val PROGRESS_SCALE = 1000f
    private const val PROGRESS_POLL_INTERVAL_MS = 200L
}
