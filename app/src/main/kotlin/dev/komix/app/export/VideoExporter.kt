@file:Suppress("MagicNumber")

package dev.komix.app.export

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.ProjectId
import dev.komix.render.PageRenderView
import dev.komix.render.PageRenderer
import kotlin.coroutines.coroutineContext
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.ensureActive

/**
 * Silent H.264 MP4 export through MediaCodec/MediaMuxer. Frames are rendered
 * with the shared page compositor and converted to YUV420 before encoding.
 */
private const val I_FRAME_INTERVAL_SECONDS = 1
private const val BIT_RATE_FACTOR = 4
private const val DEQUEUE_TIMEOUT_US = 10_000L
private const val VIDEO_BACKGROUND = 0xFF000000.toInt()

object VideoExporter {
    const val DEFAULT_WIDTH = 1920
    const val DEFAULT_HEIGHT = 1080
    const val DEFAULT_FPS = 30

    suspend fun writeMp4(
        resolver: ContentResolver,
        uri: Uri,
        page: ComicPage,
        tour: CameraTour = CameraTour.autoForPage(page),
        onProgress: (rendered: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        writeMp4(
            resolver,
            uri,
            ComicProject(ProjectId("single-page-export"), "Export", listOf(page)),
            tour,
            onProgress
        )
    }

    suspend fun writeMp4(
        resolver: ContentResolver,
        uri: Uri,
        project: ComicProject,
        tour: CameraTour,
        onProgress: (rendered: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        val descriptor = requireNotNull(resolver.openFileDescriptor(uri, "rw")) {
            "Could not open the MP4 destination"
        }
        descriptor.use {
            encode(it.fileDescriptor, project, tour, onProgress)
        }
    }

    suspend fun encode(
        fileDescriptor: java.io.FileDescriptor,
        page: ComicPage,
        tour: CameraTour,
        onProgress: (rendered: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        encode(
            fileDescriptor,
            ComicProject(ProjectId("single-page-export"), "Export", listOf(page)),
            tour,
            onProgress
        )
    }

    suspend fun encode(
        fileDescriptor: java.io.FileDescriptor,
        project: ComicProject,
        tour: CameraTour,
        onProgress: (rendered: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        require(project.pages.isNotEmpty()) { "Video export needs at least one page" }
        val session = EncodingSession(project, tour, fileDescriptor, onProgress)
        try {
            session.run()
        } finally {
            session.close()
        }
    }
}

private class EncodingSession(
    private val project: ComicProject,
    private val tour: CameraTour,
    private val fileDescriptor: java.io.FileDescriptor,
    private val onProgress: (Int, Int) -> Unit
) {
    private val width = tour.widthPx
    private val height = tour.heightPx
    private val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val pixels = IntArray(width * height)
    private val frameBytes = ByteArray(width * height * YUV_SIZE_FACTOR / 2)
    private val muxer = MediaMuxer(fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val codec: MediaCodec
    private val colorFormat: Int
    private val bufferInfo = MediaCodec.BufferInfo()
    private var trackIndex = -1
    private var muxerStarted = false
    private var endOfStream = false

    init {
        val setup = chooseEncoder()
        codec = setup.codec
        colorFormat = setup.colorFormat
    }

    suspend fun run() {
        codec.start()
        val totalFrames = (tour.durationMs * tour.fps / 1000.0).roundToInt().coerceAtLeast(1)
        var rendered = 0
        while (rendered < totalFrames && !endOfStream) {
            coroutineContext.ensureActive()
            val inputIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
            if (inputIndex >= 0) {
                renderFrame((rendered * 1000L / tour.fps).toInt())
                YuvConverter.convert(pixels, width, height, colorFormat, frameBytes)
                val input = requireNotNull(codec.getInputBuffer(inputIndex)) {
                    "Encoder returned a null input buffer"
                }
                input.clear()
                input.put(frameBytes)
                codec.queueInputBuffer(
                    inputIndex,
                    0,
                    frameBytes.size,
                    rendered * 1_000_000L / tour.fps,
                    0
                )
                rendered++
                onProgress(rendered, totalFrames)
            }
            drain()
        }
        while (!endOfStream) {
            val inputIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
            if (inputIndex >= 0) {
                codec.queueInputBuffer(
                    inputIndex,
                    0,
                    0,
                    rendered * 1_000_000L / tour.fps,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
                break
            }
            drain()
        }
        while (!endOfStream) {
            drain()
        }
    }

    fun close() {
        runCatching { codec.stop() }
        codec.release()
        runCatching {
            if (muxerStarted) muxer.stop()
        }
        muxer.release()
        bitmap.recycle()
    }

    private fun renderFrame(timeMs: Int) {
        canvas.drawColor(VIDEO_BACKGROUND)
        val frame = tour.frameAt(timeMs)
        val page = project.pages.getOrNull(frame.pageIndex) ?: project.pages.first()
        val focus = frame.focus
        val scale = min(width / focus.width, height / focus.height)
        val offsetX = (width - focus.width * scale) / 2f - focus.x * scale
        val offsetY = (height - focus.height * scale) / 2f - focus.y * scale
        PageRenderer.draw(
            canvas = canvas,
            page = page,
            view = PageRenderView(
                scale = scale,
                offsetX = offsetX,
                offsetY = offsetY,
                showGuides = false
            )
        )
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun drain() {
        while (true) {
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 0)
            if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) return
            if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                startMuxer()
            }
            if (outputIndex >= 0) {
                handleOutput(outputIndex)
            }
        }
    }

    private fun startMuxer() {
        trackIndex = muxer.addTrack(codec.outputFormat)
        muxer.start()
        muxerStarted = true
    }

    private fun handleOutput(outputIndex: Int) {
        writeOutput(outputIndex)
        endOfStream = endOfStream ||
            bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
    }

    private fun writeOutput(outputIndex: Int) {
        val output = codec.getOutputBuffer(outputIndex)
        if (output != null && bufferInfo.size > 0 && muxerStarted) {
            output.position(bufferInfo.offset)
            output.limit(bufferInfo.offset + bufferInfo.size)
            muxer.writeSampleData(trackIndex, output, bufferInfo)
        }
        codec.releaseOutputBuffer(outputIndex, false)
    }

    private fun chooseEncoder(): EncoderSetup {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height)
        val codecInfo = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
            info.isEncoder && info.supportedTypes.contains(MediaFormat.MIMETYPE_VIDEO_AVC) &&
                supportedColorFormat(info) != null
        } ?: error("No H.264 encoder with YUV420 support is available")
        val colorFormat = requireNotNull(supportedColorFormat(codecInfo))
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
        format.setInteger(MediaFormat.KEY_BIT_RATE, width * height * BIT_RATE_FACTOR)
        format.setInteger(MediaFormat.KEY_FRAME_RATE, tour.fps)
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL_SECONDS)
        val codec = MediaCodec.createByCodecName(codecInfo.name)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        return EncoderSetup(codec, colorFormat)
    }

    private fun supportedColorFormat(info: MediaCodecInfo): Int? = runCatching {
        val formats = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).colorFormats
        COLOR_FORMATS.firstOrNull { it in formats }
    }.getOrNull()

    private data class EncoderSetup(val codec: MediaCodec, val colorFormat: Int)

    private companion object {
        const val YUV_SIZE_FACTOR = 3
        val COLOR_FORMATS = listOf(
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
        )
    }
}

/** Converts ARGB pixels to the YUV420 layout an encoder accepts. */
private object YuvConverter {
    private const val CHROMA_STEP = 2
    private const val BYTE_MASK = 0xFF
    private const val BYTE_MAX = 255
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8

    fun convert(pixels: IntArray, width: Int, height: Int, colorFormat: Int, output: ByteArray) {
        writeLuma(pixels, output)
        val ySize = width * height
        val semiPlanar =
            colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
        if (semiPlanar) {
            writeSemiPlanarChroma(pixels, width, height, output, ySize)
        } else {
            writePlanarChroma(pixels, width, height, output, ySize)
        }
    }

    private fun writeLuma(pixels: IntArray, output: ByteArray) {
        var index = 0
        while (index < pixels.size) {
            output[index] = luma(pixels[index])
            index++
        }
    }

    private fun writeSemiPlanarChroma(pixels: IntArray, width: Int, height: Int, output: ByteArray, ySize: Int) {
        var chromaIndex = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val color = pixels[y * width + x]
                output[ySize + chromaIndex * 2] = chromaU(color)
                output[ySize + chromaIndex * 2 + 1] = chromaV(color)
                chromaIndex++
                x += CHROMA_STEP
            }
            y += CHROMA_STEP
        }
    }

    private fun writePlanarChroma(pixels: IntArray, width: Int, height: Int, output: ByteArray, ySize: Int) {
        val vOffset = ySize + ySize / 4
        var chromaIndex = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val color = pixels[y * width + x]
                output[ySize + chromaIndex] = chromaU(color)
                output[vOffset + chromaIndex] = chromaV(color)
                chromaIndex++
                x += CHROMA_STEP
            }
            y += CHROMA_STEP
        }
    }

    private fun luma(color: Int): Byte {
        val red = (color shr RED_SHIFT) and BYTE_MASK
        val green = (color shr GREEN_SHIFT) and BYTE_MASK
        val blue = color and BYTE_MASK
        return (((66 * red + 129 * green + 25 * blue + 128) shr 8) + 16)
            .coerceIn(0, BYTE_MAX)
            .toByte()
    }

    private fun chromaU(color: Int): Byte {
        val red = (color shr RED_SHIFT) and BYTE_MASK
        val green = (color shr GREEN_SHIFT) and BYTE_MASK
        val blue = color and BYTE_MASK
        return (((-38 * red - 74 * green + 112 * blue + 128) shr 8) + 128)
            .coerceIn(0, BYTE_MAX)
            .toByte()
    }

    private fun chromaV(color: Int): Byte {
        val red = (color shr RED_SHIFT) and BYTE_MASK
        val green = (color shr GREEN_SHIFT) and BYTE_MASK
        val blue = color and BYTE_MASK
        return (((112 * red - 94 * green - 18 * blue + 128) shr 8) + 128)
            .coerceIn(0, BYTE_MAX)
            .toByte()
    }
}
