package dev.komix.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.komix.app.R
import dev.komix.core.model.ItemId
import dev.komix.core.model.RectPt
import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec
import dev.komix.core.model.ScaffoldStyle
import dev.komix.core.model.ScaffoldTransform
import dev.komix.render.ScaffoldPainter
import dev.komix.scaffold.ScaffoldEngine
import kotlin.math.hypot
import kotlin.math.min

private const val PREVIEW_PADDING_DP = 12
private const val PREVIEW_LINE_WIDTH_PT = 1.4f
private const val PREVIEW_OPACITY = 0.92f
private const val MIN_PREVIEW_SCALE = 0.05f

@Suppress("MagicNumber") // Preview paper and guide colours.
private val PreviewPaper = Color(0xFFF7F4EE)

@Suppress("MagicNumber") // Preview guide colour token.
private val PreviewGuideColor = Color(0xFF2B6CB0)

/** Live, renderer-parity preview of the scaffold currently being configured. */
@Composable
fun ScaffoldPreview(
    spec: ScaffoldSpec,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    rotationDegrees: Float = 0f,
    flipX: Boolean = false,
    flipY: Boolean = false,
    guideOpacity: Float = PREVIEW_OPACITY
) {
    val description = stringResource(R.string.scaffold_preview)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = description }
            .testTag(EditorTestTags.SCAFFOLD_PREVIEW)
    ) {
        drawRect(PreviewPaper)
        val native = drawContext.canvas.nativeCanvas
        val canonical = ScaffoldEngine.build(
            previewBlock(spec, ScaffoldTransform(xPt = 0f, yPt = 0f, scale = 1f))
        )
        val padding = PREVIEW_PADDING_DP.dp.toPx()
        val extent = hypot(canonical.bounds.width, canonical.bounds.height)
        val fitScale = min(
            (size.width - padding * 2f) / extent,
            (size.height - padding * 2f) / extent
        )
        if (!fitScale.isFinite() || fitScale <= 0f) return@Canvas
        val display = ScaffoldEngine.build(
            previewBlock(
                spec,
                ScaffoldTransform(
                    xPt = size.width / 2f,
                    yPt = size.height / 2f,
                    scale = fitScale * scale.coerceAtLeast(MIN_PREVIEW_SCALE),
                    rotationDegrees = rotationDegrees,
                    flipX = flipX,
                    flipY = flipY
                )
            )
        )
        ScaffoldPainter.draw(
            canvas = native,
            displayList = display,
            style = ScaffoldStyle(
                colorArgb = PreviewGuideColor.toArgb(),
                opacity = guideOpacity.coerceIn(0f, 1f),
                lineWidthPt = PREVIEW_LINE_WIDTH_PT
            )
        )
        drawCircle(
            color = PreviewGuideColor.copy(alpha = 0.25f),
            radius = 2.dp.toPx(),
            center = Offset(size.width / 2f, size.height / 2f)
        )
    }
}

private fun previewBlock(spec: ScaffoldSpec, transform: ScaffoldTransform): ScaffoldBlock = ScaffoldBlock(
    id = ItemId("preview"),
    z = 0,
    bounds = RectPt(0f, 0f, 1f, 1f),
    locked = false,
    spec = spec,
    transform = transform
)
