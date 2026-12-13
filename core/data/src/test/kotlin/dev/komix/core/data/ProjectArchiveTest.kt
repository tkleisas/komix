package dev.komix.core.data

import dev.komix.core.model.BrushSpec
import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
import dev.komix.core.model.InkStroke
import dev.komix.core.model.ItemId
import dev.komix.core.model.LayerId
import dev.komix.core.model.LayerKind
import dev.komix.core.model.PageId
import dev.komix.core.model.PageSpec
import dev.komix.core.model.Panel
import dev.komix.core.model.PanelId
import dev.komix.core.model.PanelScene
import dev.komix.core.model.ProjectId
import dev.komix.core.model.RectPt
import dev.komix.core.model.SceneLayer
import dev.komix.core.model.StrokePayload
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProjectArchiveTest {
    @Test
    fun `project archive round-trips`() {
        val project = sampleProject()
        val bytes = ProjectArchive.encode(project, appVersion = "0.1.1")

        assertEquals(project.normalized(), ProjectArchive.decode(bytes))
        assertEquals('P'.code, bytes[0].toInt() and 0xFF)
        assertEquals('K'.code, bytes[1].toInt() and 0xFF)
    }

    @Test
    fun `invalid archive is rejected`() {
        assertFailsWith<Exception> {
            ProjectArchive.decode("not a zip".toByteArray())
        }
    }

    private fun sampleProject(): ComicProject {
        val projectId = ProjectId("archive-project")
        val pageId = PageId("archive-page")
        val layer = SceneLayer(
            id = LayerId("ink"),
            name = "Ink",
            kind = LayerKind.INK,
            z = 0,
            items = listOf(
                InkStroke(
                    id = ItemId("stroke"),
                    z = 0,
                    bounds = RectPt(10f, 10f, 20f, 10f),
                    input = StrokePayload.of(byteArrayOf(1, 2, 3)),
                    brush = BrushSpec(),
                    createdAt = Instant.parse("2026-12-13T00:00:00Z")
                )
            )
        )
        val panel = Panel(
            id = PanelId("panel"),
            frame = RectPt(10f, 10f, 200f, 150f),
            z = 0,
            readingOrder = 0,
            scene = PanelScene(layers = listOf(layer))
        )
        val page = ComicPage(
            id = pageId,
            projectId = projectId,
            position = 0,
            spec = PageSpec.A4Portrait,
            panels = listOf(panel)
        )
        return ComicProject(
            id = projectId,
            title = "Archive fixture",
            pages = listOf(page)
        )
    }
}
