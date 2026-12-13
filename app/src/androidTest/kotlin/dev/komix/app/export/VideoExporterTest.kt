package dev.komix.app.export

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.komix.app.data.SampleDocument
import dev.komix.core.model.CameraKeyframe
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicProject
import dev.komix.core.model.PageId
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoExporterTest {
    @Test
    fun multiPageTourExportsBothPages() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val first = SampleDocument.create()
        val second = first.copy(id = PageId("page-2"), position = 1)
        val project = ComicProject(ProjectId("tour-project"), "Tour", listOf(first, second))
        val tour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(
                    focus = RectPt(0f, 0f, first.spec.widthPt, first.spec.heightPt),
                    travelMs = 0,
                    holdMs = 50,
                    pageIndex = 0
                ),
                CameraKeyframe(
                    focus = RectPt(0f, 0f, second.spec.widthPt, second.spec.heightPt),
                    travelMs = 100,
                    holdMs = 50,
                    pageIndex = 1
                )
            ),
            fps = 10,
            widthPx = 480,
            heightPx = 270
        )
        val file = File(context.cacheDir, "komix-multipage-tour.mp4")
        file.delete()

        FileOutputStream(file).use { output ->
            VideoExporter.encode(output.fd, project, tour)
        }

        assertTrue(file.length() > 1_000)
    }

    @Test
    fun silentMp4ExportWritesEncodedBytes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val page = SampleDocument.create()
        val panel = page.panels.first()
        val tour = CameraTour(
            keyframes = listOf(
                CameraKeyframe(
                    focus = RectPt(0f, 0f, page.spec.widthPt, page.spec.heightPt),
                    travelMs = 0,
                    holdMs = 100
                ),
                CameraKeyframe(focus = panel.frame, travelMs = 100, holdMs = 100)
            ),
            fps = 10,
            widthPx = 640,
            heightPx = 360
        )
        val file = File(context.cacheDir, "komix-tour-test.mp4")
        file.delete()

        FileOutputStream(file).use { output ->
            VideoExporter.encode(output.fd, page, tour)
        }

        assertTrue("Encoded video should contain data", file.length() > 1_000)
    }
}
