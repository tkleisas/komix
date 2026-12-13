package dev.komix.app.export

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicProject
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.render.VideoFrameRenderer
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoFrameGoldenTest {
    @Test
    fun encodedFirstFrameMatchesRenderedCameraFrame() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val page = SampleDocument.create()
        val project = ComicProject(ProjectId("golden"), "Golden", listOf(page))
        val tour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(
                    focus = RectPt(0f, 0f, page.spec.widthPt, page.spec.heightPt),
                    travelMs = 0,
                    holdMs = 100
                ),
                CameraKeyframe(
                    focus = page.panels.first().frame,
                    travelMs = 100,
                    holdMs = 100
                )
            ),
            fps = 10,
            widthPx = 480,
            heightPx = 270
        )
        val file = File(context.cacheDir, "golden-tour.mp4")
        file.delete()
        FileOutputStream(file).use { output ->
            VideoExporter.encode(output.fd, project, tour)
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val encoded = requireNotNull(
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            )
            val expected = VideoFrameRenderer.render(project, tour, 0)
            try {
                assertFramesClose(expected, encoded)
            } finally {
                expected.recycle()
                encoded.recycle()
            }
        } finally {
            retriever.release()
            file.delete()
        }
    }

    private fun assertFramesClose(expected: Bitmap, encoded: Bitmap) {
        val width = minOf(expected.width, encoded.width)
        val height = minOf(expected.height, encoded.height)
        var totalDifference = 0L
        var samples = 0
        var x = 0
        while (x < width) {
            var y = 0
            while (y < height) {
                val a = expected.getPixel(x, y)
                val b = encoded.getPixel(x, y)
                totalDifference += abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)).toLong()
                totalDifference += abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)).toLong()
                totalDifference += abs((a and 0xFF) - (b and 0xFF)).toLong()
                samples += 3
                y += 8
            }
            x += 8
        }
        val average = totalDifference.toDouble() / samples.coerceAtLeast(1)
        assertTrue("Average encoded/render difference was $average", average < 40.0)
    }
}
