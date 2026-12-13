package dev.komix.core.data

import dev.komix.core.model.ComicPage
import dev.komix.core.model.ComicProject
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
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.fail

class ProjectArchiveFuzzTest {
    @Test
    fun mutatedArchivesNeverEscapeAsErrors() {
        val valid = ProjectArchive.encode(sampleProject(), appVersion = "test")
        val random = Random(0x4B4F4D4958L)
        repeat(300) { seed ->
            val mutated = mutate(valid, random)
            try {
                ProjectArchive.decode(mutated)
            } catch (rejection: Exception) {
                if (rejection !is IllegalArgumentException && rejection !is java.io.IOException) {
                    fail("Unexpected rejection type ${rejection::class.simpleName}: ${rejection.message}")
                }
            } catch (error: Throwable) {
                fail("Archive fuzz seed $seed escaped as ${error::class.simpleName}: ${error.message}")
            }
        }
    }

    private fun mutate(source: ByteArray, random: Random): ByteArray {
        val copy = source.copyOf()
        when (random.nextInt(4)) {
            0 -> repeat(1 + random.nextInt(8)) {
                val index = random.nextInt(copy.size)
                copy[index] = (copy[index].toInt() xor (1 shl random.nextInt(8))).toByte()
            }

            1 -> return copy.copyOf(random.nextInt(copy.size + 1))

            2 -> {
                val index = random.nextInt(copy.size)
                val length = (1 + random.nextInt(12)).coerceAtMost(copy.size - index)
                for (offset in 0 until length) copy[index + offset] = 0
            }

            else -> {
                val index = random.nextInt(copy.size)
                val length = (1 + random.nextInt(8)).coerceAtMost(copy.size - index)
                for (offset in 0 until length) {
                    copy[index + offset] = random.nextInt(256).toByte()
                }
            }
        }
        return copy
    }

    private fun sampleProject(): ComicProject {
        val projectId = ProjectId("fuzz-project")
        val pageId = PageId("fuzz-page")
        val panel = Panel(
            id = PanelId("fuzz-panel"),
            frame = RectPt(0f, 0f, 100f, 100f),
            z = 0,
            readingOrder = 0,
            scene = PanelScene(
                layers = listOf(
                    SceneLayer(
                        id = LayerId("fuzz-ink"),
                        name = "Ink",
                        kind = LayerKind.INK,
                        z = 0
                    )
                )
            )
        )
        return ComicProject(
            id = projectId,
            title = "Fuzz",
            pages = listOf(
                ComicPage(
                    id = pageId,
                    projectId = projectId,
                    position = 0,
                    spec = PageSpec(100f, 100f),
                    panels = listOf(panel)
                )
            )
        )
    }
}
