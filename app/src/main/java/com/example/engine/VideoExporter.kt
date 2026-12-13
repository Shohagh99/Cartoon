package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.AspectRatioOption
import com.example.data.CartoonScene
import com.example.data.ResolutionOption
import com.example.data.SfxType
import com.example.data.safeSfx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ExportResult(
    val uri: Uri,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
)

/**
 * Real on-device H.264/AAC MP4 video exporter powered by MediaCodec + MediaMuxer
 * and saved directly into Movies/AICartoonStudio via MediaStore (zero broad storage permissions on API 29+).
 */
class VideoExporter(
    private val context: Context,
    private val renderer: CartoonRenderer,
) {
    companion object {
        private const val TAG = "VideoExporter"
        private const val FPS = 20
        private const val AUDIO_SAMPLE_RATE = 44100

        fun supports4K(): Boolean {
            return runCatching {
                val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                codecs.any { info ->
                    info.isEncoder && info.supportedTypes.any { it.equals("video/avc", true) } &&
                        info.getCapabilitiesForType("video/avc").videoCapabilities?.isSizeSupported(3840, 2160) == true
                }
            }.getOrDefault(false)
        }

        fun resolveDimensions(aspect: AspectRatioOption, res: ResolutionOption): Pair<Int, Int> {
            val shortSide = if (res == ResolutionOption.UHD_4K && !supports4K()) {
                1080
            } else {
                res.shortSide
            }
            val (rawW, rawH) = when (aspect) {
                AspectRatioOption.LANDSCAPE_16_9 -> (shortSide * 16 / 9) to shortSide
                AspectRatioOption.PORTRAIT_9_16 -> shortSide to (shortSide * 16 / 9)
                AspectRatioOption.SQUARE_1_1 -> shortSide to shortSide
            }
            // Keep dimensions aligned to multiples of 16 for universal H.264 compatibility
            return (rawW - (rawW % 16)) to (rawH - (rawH % 16))
        }
    }

    suspend fun exportMp4(
        title: String,
        scenes: List<CartoonScene>,
        aspect: AspectRatioOption,
        resolution: ResolutionOption,
        showSubtitles: Boolean,
        bgmEnabled: Boolean,
        overlayText: String,
        onProgress: (stage: String, fraction: Float) -> Unit,
    ): Result<ExportResult> = withContext(Dispatchers.Default) {
        if (scenes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Add at least one scene before exporting."))
        }

        val (width, height) = resolveDimensions(aspect, resolution)
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').ifBlank { "cartoon" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        val tempFile = File(context.cacheDir, "exports/$fileName").apply { parentFile?.mkdirs() }

        val totalDurationSec = scenes.sumOf { (it.durationSec / it.speedMultiplier.coerceAtLeast(0.5f)).toDouble() }.toFloat()
        val totalFrames = (totalDurationSec * FPS).toInt().coerceAtLeast(FPS)
        val bitRate = when {
            width * height >= 1920 * 1000 -> 5_000_000
            width * height >= 1280 * 700 -> 2_800_000
            else -> 1_600_000
        }

        var videoCodec: MediaCodec? = null
        var audioCodec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var bitmap: Bitmap? = null
        var muxerStarted = false

        try {
            onProgress("Configuring ${width}×${height} H.264 encoder…", 0.04f)
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            // Optional AAC audio encoder for synthesized BGM + SFX track
            var audioEnabled = false
            try {
                val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, AUDIO_SAMPLE_RATE, 1).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                }
                audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                    configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    start()
                }
                audioEnabled = true
            } catch (e: Exception) {
                Log.w(TAG, "AAC encoder unavailable, exporting video-only MP4", e)
                audioCodec?.release()
                audioCodec = null
            }

            val activeMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            var videoTrackIndex = -1
            var audioTrackIndex = -1

            val videoBufferInfo = MediaCodec.BufferInfo()
            val audioBufferInfo = MediaCodec.BufferInfo()

            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val pixels = IntArray(width * height)

            // Pre-compute scene timeline ranges
            val sceneStarts = mutableListOf<Float>()
            var acc = 0f
            scenes.forEach { s ->
                sceneStarts.add(acc)
                acc += s.durationSec / s.speedMultiplier.coerceAtLeast(0.5f)
            }

            fun tryStartMuxer() {
                if (!muxerStarted && videoTrackIndex >= 0 && (!audioEnabled || audioTrackIndex >= 0)) {
                    activeMuxer.start()
                    muxerStarted = true
                }
            }

            fun drainVideo(eos: Boolean) {
                val codec = videoCodec ?: return
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(videoBufferInfo, if (eos) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIndex = activeMuxer.addTrack(codec.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && videoBufferInfo.size > 0 && muxerStarted) {
                                encoded.position(videoBufferInfo.offset)
                                encoded.limit(videoBufferInfo.offset + videoBufferInfo.size)
                                activeMuxer.writeSampleData(videoTrackIndex, encoded, videoBufferInfo)
                            }
                            val isEos = (videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec.releaseOutputBuffer(outIdx, false)
                            if (isEos) break
                        }
                        else -> break
                    }
                }
            }

            fun drainAudio(eos: Boolean) {
                val codec = audioCodec ?: return
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(audioBufferInfo, if (eos) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            audioTrackIndex = activeMuxer.addTrack(codec.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && audioBufferInfo.size > 0 && muxerStarted) {
                                encoded.position(audioBufferInfo.offset)
                                encoded.limit(audioBufferInfo.offset + audioBufferInfo.size)
                                activeMuxer.writeSampleData(audioTrackIndex, encoded, audioBufferInfo)
                            }
                            val isEos = (audioBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec.releaseOutputBuffer(outIdx, false)
                            if (isEos) break
                        }
                        else -> break
                    }
                }
            }

            // First encode & queue audio so both tracks register quickly before muxer starts
            if (audioEnabled && audioCodec != null) {
                onProgress("Mixing cartoon SFX & background music…", 0.08f)
                val totalSamples = (totalDurationSec * AUDIO_SAMPLE_RATE).toInt().coerceAtLeast(AUDIO_SAMPLE_RATE)
                val pcmChunkSamples = 1024
                val melody = floatArrayOf(261.63f, 329.63f, 392.00f, 329.63f, 293.66f, 349.23f, 440.00f, 392.00f)
                var sampleCursor = 0
                var bgmPhase = 0.0

                while (sampleCursor < totalSamples) {
                    val inIdx = audioCodec.dequeueInputBuffer(10_000)
                    if (inIdx < 0) {
                        drainAudio(false)
                        continue
                    }
                    val inputBuf = audioCodec.getInputBuffer(inIdx) ?: break
                    inputBuf.clear()
                    val count = minOf(pcmChunkSamples, totalSamples - sampleCursor, inputBuf.remaining() / 2)
                    for (i in 0 until count) {
                        val absSample = sampleCursor + i
                        val timeSec = absSample.toFloat() / AUDIO_SAMPLE_RATE
                        var mix = 0f

                        if (bgmEnabled) {
                            val beatIdx = (timeSec / 0.42f).toInt()
                            val noteT = (timeSec % 0.42f) / 0.42f
                            val freq = melody[beatIdx % melody.size]
                            val env = exp(-3.0 * noteT).toFloat()
                            mix += sin(bgmPhase).toFloat() * env * 0.14f
                            bgmPhase += 2.0 * PI * freq / AUDIO_SAMPLE_RATE
                        }

                        // Mix scene-start SFX
                        for (sIdx in scenes.indices) {
                            val dt = timeSec - sceneStarts[sIdx]
                            if (dt in 0f..0.4f) {
                                val sfx = safeSfx(scenes[sIdx].sfx)
                                mix += synthesizeSfxSample(sfx, dt)
                            }
                        }

                        val pcm = (mix * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        inputBuf.putShort(pcm)
                    }
                    val ptsUs = (sampleCursor * 1_000_000L) / AUDIO_SAMPLE_RATE
                    audioCodec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                    sampleCursor += count
                    drainAudio(false)
                }
                val eosIdx = audioCodec.dequeueInputBuffer(10_000)
                if (eosIdx >= 0) {
                    val ptsUs = (sampleCursor * 1_000_000L) / AUDIO_SAMPLE_RATE
                    audioCodec.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drainAudio(true)
            }

            // Now render & encode every video frame!
            for (frameIdx in 0 until totalFrames) {
                val timeSec = frameIdx.toFloat() / FPS
                val sceneIdx = sceneStarts.indexOfLast { it <= timeSec }.coerceAtLeast(0)
                val scene = scenes[sceneIdx]
                val elapsedInScene = (timeSec - sceneStarts[sceneIdx]).coerceAtLeast(0f) * scene.speedMultiplier.coerceAtLeast(0.5f)
                val talkLevel = (0.4f + 0.6f * kotlin.math.abs(sin(timeSec * 13f))).coerceIn(0f, 1f)

                renderer.renderFrame(
                    canvas = canvas,
                    width = width,
                    height = height,
                    scene = scene,
                    elapsedInSceneSec = elapsedInScene,
                    totalTimeSec = timeSec,
                    isPlaying = true,
                    talkLevel = talkLevel,
                    showSubtitles = showSubtitles,
                    overlayText = overlayText,
                )
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

                val inIdx = videoCodec.dequeueInputBuffer(20_000)
                if (inIdx >= 0) {
                    val img = videoCodec.getInputImage(inIdx)
                    if (img != null) {
                        fillYuvImageFromArgb(img, pixels, width, height)
                        val ptsUs = (frameIdx * 1_000_000L) / FPS
                        videoCodec.queueInputBuffer(inIdx, 0, width * height * 3 / 2, ptsUs, 0)
                    } else {
                        val buf = videoCodec.getInputBuffer(inIdx)
                        if (buf != null) {
                            fillNv12BufferFromArgb(buf, pixels, width, height)
                            val ptsUs = (frameIdx * 1_000_000L) / FPS
                            videoCodec.queueInputBuffer(inIdx, 0, width * height * 3 / 2, ptsUs, 0)
                        }
                    }
                }
                drainVideo(false)

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    val pct = 0.12f + 0.80f * (frameIdx + 1f) / totalFrames
                    onProgress("Rendering frame ${frameIdx + 1}/$totalFrames…", pct)
                }
            }

            // Signal video EOS
            val vEosIdx = videoCodec.dequeueInputBuffer(20_000)
            if (vEosIdx >= 0) {
                val ptsUs = (totalFrames * 1_000_000L) / FPS
                videoCodec.queueInputBuffer(vEosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            drainVideo(true)

            videoCodec.stop()
            videoCodec.release()
            videoCodec = null

            audioCodec?.stop()
            audioCodec?.release()
            audioCodec = null

            if (muxerStarted) {
                muxer.stop()
            }
            muxer.release()
            muxer = null

            onProgress("Saving MP4 to Movies…", 0.96f)
            val savedUri = saveToMediaStoreOrAppStorage(tempFile, fileName)
            val finalSize = tempFile.length()

            onProgress("Export complete!", 1.0f)
            Result.success(
                ExportResult(
                    uri = savedUri,
                    fileName = fileName,
                    durationMs = (totalDurationSec * 1000L).toLong(),
                    sizeBytes = finalSize,
                    width = width,
                    height = height,
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Video export failed", e)
            Result.failure(e)
        } finally {
            runCatching { videoCodec?.stop() }
            runCatching { videoCodec?.release() }
            runCatching { audioCodec?.stop() }
            runCatching { audioCodec?.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { bitmap?.recycle() }
        }
    }

    suspend fun saveFramePng(
        title: String,
        scene: CartoonScene,
        aspect: AspectRatioOption,
        showSubtitles: Boolean,
        overlayText: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val (w, h) = resolveDimensions(aspect, ResolutionOption.HD_720P)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            renderer.renderFrame(
                canvas = canvas,
                width = w,
                height = h,
                scene = scene,
                elapsedInSceneSec = 0f,
                totalTimeSec = 0f,
                isPlaying = false,
                talkLevel = 0f,
                showSubtitles = showSubtitles,
                overlayText = overlayText,
            )
            val fileName = "${title.replace(Regex("[^a-zA-Z0-9_-]+"), "_")}_${System.currentTimeMillis()}.png"
            val outUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AICartoonStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore image entry.")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "AICartoonStudio").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                Uri.fromFile(file)
            }
            bmp.recycle()
            outUri
        }
    }

    private fun saveToMediaStoreOrAppStorage(sourceFile: File, fileName: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AICartoonStudio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return Uri.fromFile(sourceFile)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            uri
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "AICartoonStudio").apply { mkdirs() }
            val dest = File(dir, fileName)
            sourceFile.copyTo(dest, overwrite = true)
            Uri.fromFile(dest)
        }
    }

    private fun synthesizeSfxSample(type: SfxType, dt: Float): Float {
        return when (type) {
            SfxType.POP -> if (dt < 0.18f) {
                val f = 340f + (820f - 340f) * (dt / 0.18f)
                sin(2.0 * PI * f * dt).toFloat() * exp(-8f * dt) * 0.25f
            } else 0f
            SfxType.BOING -> if (dt < 0.36f) {
                val f = 220f + 220f * sin(dt * 26f)
                sin(2.0 * PI * f * dt).toFloat() * exp(-5f * dt) * 0.25f
            } else 0f
            SfxType.WIN -> {
                val note = when {
                    dt < 0.09f -> 523.25f
                    dt < 0.18f -> 659.25f
                    dt < 0.27f -> 783.99f
                    else -> 1046.5f
                }
                sin(2.0 * PI * note * dt).toFloat() * exp(-4f * (dt % 0.09f)) * 0.22f
            }
            SfxType.WHOOSH -> {
                val f = 140f + 500f * (dt / 0.25f).coerceAtMost(1f)
                sin(2.0 * PI * f * dt).toFloat() * exp(-6f * dt) * 0.18f
            }
            SfxType.LAUGH -> sin(2.0 * PI * (480f + 80f * sin(dt * 38f)) * dt).toFloat() * exp(-5f * dt) * 0.18f
            SfxType.NONE -> 0f
        }
    }

    private fun fillYuvImageFromArgb(image: android.media.Image, pixels: IntArray, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                val c = pixels[rowOff + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(y * yRowStride + x * yPixStride, yVal.coerceIn(0, 255).toByte())

                if ((y and 1) == 0 && (x and 1) == 0) {
                    val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvY = y shr 1
                    val uvX = x shr 1
                    uBuf.put(uvY * uRowStride + uvX * uPixStride, uVal.coerceIn(0, 255).toByte())
                    vBuf.put(uvY * vRowStride + uvX * vPixStride, vVal.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun fillNv12BufferFromArgb(buf: ByteBuffer, pixels: IntArray, width: Int, height: Int) {
        buf.clear()
        val ySize = width * height
        var yIndex = 0
        var uvIndex = ySize
        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = pixels[y * width + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                buf.put(yIndex++, yVal.toByte())
                if ((y and 1) == 0 && (x and 1) == 0 && uvIndex + 1 < buf.capacity()) {
                    val uVal = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val vVal = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    buf.put(uvIndex++, uVal.toByte())
                    buf.put(uvIndex++, vVal.toByte())
                }
            }
        }
        buf.position(0)
    }
}
