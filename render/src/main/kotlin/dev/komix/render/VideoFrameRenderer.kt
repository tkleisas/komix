package dev.komix.render

import android.graphics.Bitmap
import android.graphics.Canvas
import dev.komix.core.model.CameraTour
import dev.komix.core.model.ComicProject
import kotlin.math.min

/** Renders one deterministic camera-tour frame with the shared page compositor. */
object VideoFrameRenderer {
    private const val BACKGROUND = 0xFF000000.toInt()

    fun draw(canvas: Canvas, project: ComicProject, tour: CameraTour, timeMs: Int) {
        canvas.drawColor(BACKGROUND)
        val frame = tour.frameAt(timeMs)
        val page = project.pages.getOrNull(frame.pageIndex) ?: project.pages.first()
        val focus = frame.focus
        val scale = min(tour.widthPx / focus.width, tour.heightPx / focus.height)
        val offsetX = (tour.widthPx - focus.width * scale) / 2f - focus.x * scale
        val offsetY = (tour.heightPx - focus.height * scale) / 2f - focus.y * scale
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
    }

    fun render(project: ComicProject, tour: CameraTour, timeMs: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(tour.widthPx, tour.heightPx, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), project, tour, timeMs)
        return bitmap
    }
}
