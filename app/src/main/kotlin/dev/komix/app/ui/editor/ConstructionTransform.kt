package dev.komix.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.komix.app.editor.EditorStateHolder
import dev.komix.core.model.PageViewport
import dev.komix.core.model.Point
import dev.komix.core.model.RectPt
import kotlin.math.atan2
import kotlin.math.hypot

private const val HANDLE_RADIUS_PT = 16f
private const val MIN_RESIZE_DISTANCE_PT = 0.01f
private const val ROTATE_OFFSET_PT = 32f
private const val SELECTION_WIDTH_PT = 1.5f
private const val HANDLE_RADIUS_PX = 8f
private const val DASH_ON = 6f
private const val DASH_OFF = 4f

internal enum class GestureKind {
    MOVE,
    RESIZE,
    ROTATE
}

internal class ConstructionGesture(private val kind: GestureKind, private val center: Point, startPoint: Point) {
    private var previousPoint: Point = startPoint
    private var previousMetric: Float = distance(center, startPoint).coerceAtLeast(MIN_RESIZE_DISTANCE_PT)
    private var previousAngle: Float = angle(center, startPoint)

    val isMove: Boolean get() = kind == GestureKind.MOVE

    fun apply(editor: EditorStateHolder, scenePoint: Point) {
        when (kind) {
            GestureKind.MOVE -> {
                editor.moveSelectedConstruction(
                    scenePoint.x - previousPoint.x,
                    scenePoint.y - previousPoint.y
                )
            }

            GestureKind.RESIZE -> {
                val metric = distance(center, scenePoint)
                editor.resizeSelectedConstruction(
                    metric / previousMetric.coerceAtLeast(MIN_RESIZE_DISTANCE_PT)
                )
                previousMetric = metric.coerceAtLeast(MIN_RESIZE_DISTANCE_PT)
            }

            GestureKind.ROTATE -> {
                val currentAngle = angle(center, scenePoint)
                editor.rotateSelectedConstruction(currentAngle - previousAngle)
                previousAngle = currentAngle
            }
        }
        previousPoint = scenePoint
    }
}

internal fun constructionGesture(editor: EditorStateHolder, point: Point): ConstructionGesture? {
    val bounds = editor.constructionBounds
    val locked = editor.selectedReferenceItem()?.locked == true || editor.selectedScaffoldItem()?.locked == true
    if (bounds == null || locked) return null
    val rotateHandle = Point(bounds.centerX, bounds.y - ROTATE_OFFSET_PT)
    return when {
        distance(point, rotateHandle) <= HANDLE_RADIUS_PT ->
            ConstructionGesture(GestureKind.ROTATE, bounds.center, point)

        distance(point, Point(bounds.right, bounds.bottom)) <= HANDLE_RADIUS_PT ->
            ConstructionGesture(GestureKind.RESIZE, bounds.center, point)

        bounds.contains(point) -> ConstructionGesture(GestureKind.MOVE, bounds.center, point)

        else -> null
    }
}

internal fun DrawScope.drawConstructionSelection(
    editor: EditorStateHolder,
    viewport: PageViewport,
    previewDelta: Offset
) {
    val bounds = editor.constructionBounds ?: return
    val left = viewport.offsetX + bounds.x * viewport.scale + previewDelta.x
    val top = viewport.offsetY + bounds.y * viewport.scale + previewDelta.y
    val right = viewport.offsetX + bounds.right * viewport.scale + previewDelta.x
    val bottom = viewport.offsetY + bounds.bottom * viewport.scale + previewDelta.y
    val topLeft = Offset(left, top)
    val bottomRight = Offset(right, bottom)
    val size = androidx.compose.ui.geometry.Size(right - left, bottom - top)
    drawRect(
        color = ConstructionSelectionColor,
        topLeft = topLeft,
        size = size,
        style = Stroke(
            width = SELECTION_WIDTH_PT * density,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_ON * density, DASH_OFF * density))
        )
    )
    drawCircle(ConstructionSelectionColor, radius = HANDLE_RADIUS_PX * density, center = bottomRight)
    val rotateCenter = Offset(
        viewport.offsetX + bounds.centerX * viewport.scale + previewDelta.x,
        viewport.offsetY + (bounds.y - ROTATE_OFFSET_PT) * viewport.scale + previewDelta.y
    )
    drawLine(
        color = ConstructionSelectionColor,
        start = Offset(rotateCenter.x, top),
        end = rotateCenter,
        strokeWidth = SELECTION_WIDTH_PT * density
    )
    drawCircle(ConstructionSelectionColor, radius = HANDLE_RADIUS_PX * density, center = rotateCenter)
}

private fun distance(first: Point, second: Point): Float = hypot(first.x - second.x, first.y - second.y)

private fun angle(center: Point, point: Point): Float = Math.toDegrees(
    atan2(point.y - center.y, point.x - center.x).toDouble()
).toFloat()

@Suppress("MagicNumber") // Construction selection accent token.
private val ConstructionSelectionColor = Color(0xFF2B6CB0)
