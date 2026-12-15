package dev.komix.core.data

import kotlinx.serialization.Serializable

@Serializable
internal data class ProjectDto(
    val schemaVersion: Int = ProjectCodec.SCHEMA_VERSION,
    val id: String,
    val title: String,
    val settings: ProjectSettingsDto,
    val pages: List<PageDto>,
    val books: List<BookDto> = emptyList()
)

@Serializable
internal data class BookDto(
    val id: String,
    val title: String,
    val coverPageId: String? = null,
    val stories: List<StoryDto> = emptyList()
)

@Serializable
internal data class StoryDto(val id: String, val title: String, val pageIds: List<String> = emptyList())

@Serializable
internal data class ProjectSettingsDto(
    val defaultPageWidthPt: Float,
    val defaultPageHeightPt: Float,
    val paletteArgb: List<Int> = emptyList(),
    val fontIds: List<String> = emptyList(),
    val customPoseIds: List<String> = emptyList(),
    val customPoses: List<CustomPoseDto> = emptyList(),
    val cameraTour: CameraTourDto? = null
)

@Serializable
internal data class CustomPoseDto(
    val id: String,
    val name: String,
    val pose: String = "STANDING",
    val bodyType: String = "NEUTRAL",
    val heightHeadUnits: Float = 8f,
    val jointAdjustments: List<JointAdjustmentDto> = emptyList()
)

@Serializable
internal data class CameraTourDto(
    val keyframes: List<CameraKeyframeDto>,
    val fps: Int = 30,
    val widthPx: Int = 1920,
    val heightPx: Int = 1080
)

@Serializable
internal data class CameraKeyframeDto(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val travelMs: Int,
    val holdMs: Int,
    val easing: String = "SMOOTH",
    val pageIndex: Int = 0,
    val label: String = ""
)

@Serializable
internal data class PageDto(
    val id: String,
    val projectId: String,
    val position: Int,
    val widthPt: Float,
    val heightPt: Float,
    val background: PageBackgroundDto,
    val notes: String = "",
    val panels: List<PanelDto> = emptyList(),
    val pageLayers: List<LayerDto> = emptyList()
)

@Serializable
internal data class PageBackgroundDto(
    val type: String,
    val colorArgb: Int? = null,
    val texture: String = "NONE",
    val grainStrength: Float = 0f
)

@Serializable
internal data class PanelDto(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val z: Int,
    val readingOrder: Int,
    val border: BorderDto,
    val scene: SceneDto,
    val locked: Boolean = false
)

@Serializable
internal data class BorderDto(
    val style: String = "LINE",
    val widthPt: Float = 2.5f,
    val colorArgb: Int = 0xFF111111.toInt(),
    val insetPt: Float = 0f
)

@Serializable
internal data class SceneDto(
    val background: SceneBackgroundDto = SceneBackgroundDto(type = "WHITE"),
    val view: SceneViewDto = SceneViewDto(0f, 0f, 1f),
    val layers: List<LayerDto> = emptyList()
)

@Serializable
internal data class SceneBackgroundDto(val type: String, val colorArgb: Int? = null)

@Serializable
internal data class SceneViewDto(val originXpt: Float = 0f, val originYpt: Float = 0f, val scale: Float = 1f)

@Serializable
internal data class LayerDto(
    val id: String,
    val name: String,
    val kind: String,
    val z: Int,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    val blendMode: String = "NORMAL",
    val exportable: Boolean = true,
    val items: List<ItemDto> = emptyList()
)

@Serializable
internal data class ItemDto(
    val type: String,
    val id: String,
    val z: Int,
    val locked: Boolean = false,
    val bounds: RectDto,
    val brush: BrushDto? = null,
    val createdAtEpochMs: Long? = null,
    val inputBase64: String? = null,
    val scaffold: ScaffoldDto? = null,
    val fillShape: FillShapeDto? = null,
    val colorFill: ColorFillDto? = null,
    val toneFill: ToneFillDto? = null,
    val bubble: BubbleDto? = null,
    val referenceImage: ReferenceImageDto? = null
)

@Serializable
internal data class ReferenceImageDto(
    val encodedImage: String,
    val mimeType: String,
    val opacity: Float = 0.35f,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
)

@Serializable
internal data class BubbleDto(
    val kind: String = "SPEECH",
    val text: String = "",
    val textSizePt: Float = 18f,
    val style: BubbleStyleDto = BubbleStyleDto(),
    val tail: BubbleTailDto? = null,
    val runs: List<TextRunDto> = emptyList()
)

@Serializable
internal data class TextRunDto(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val colorArgb: Int? = null
)

@Serializable
internal data class BubbleStyleDto(
    val fillArgb: Int = 0xFFFFFFFF.toInt(),
    val outlineArgb: Int = 0xFF111111.toInt(),
    val outlineWidthPt: Float = 2f,
    val textColorArgb: Int = 0xFF111111.toInt(),
    val dashedOutline: Boolean = false,
    val fontId: String = "comic-neue"
)

@Serializable
internal data class BubbleTailDto(
    val anchorX: Float,
    val anchorY: Float,
    val baseWidthPt: Float = 18f,
    val curve: Float = 0f,
    val style: String = "TRIANGLE"
)

@Serializable
internal data class FillShapeDto(
    val type: String,
    val points: List<PointDto> = emptyList(),
    val pngBase64: String? = null
)

@Serializable
internal data class PointDto(val x: Float, val y: Float)

@Serializable
internal data class ColorFillDto(
    val colorArgb: Int,
    val opacity: Float = 1f,
    val blendMode: String = "NORMAL",
    val expandPt: Float = 0f,
    val featherPt: Float = 0f
)

@Serializable
internal data class ToneFillDto(
    val tone: ToneSpecDto,
    val opacity: Float = 1f,
    val blendMode: String = "NORMAL",
    val expandPt: Float = 0f,
    val featherPt: Float = 0f
)

@Serializable
internal data class ToneSpecDto(
    val kind: String = "DOTS",
    val foregroundArgb: Int = 0xFF111111.toInt(),
    val backgroundArgb: Int? = null,
    val coverage: Float = 0.5f,
    val frequencyLpi: Float = 60f,
    val angleDegrees: Float = 45f,
    val dotGain: Float = 0f,
    val softness: Float = 0f,
    val minDotRatio: Float = 0.02f,
    val maxDotRatio: Float = 0.98f,
    val channel: String = "KEY",
    val gradient: ToneGradientDto? = null
)

@Serializable
internal data class ToneGradientDto(
    val start: Float,
    val end: Float,
    val angleDegrees: Float,
    val radial: Boolean = false
)

@Serializable
internal data class RectDto(val x: Float, val y: Float, val width: Float, val height: Float)

@Serializable
internal data class BrushDto(val colorArgb: Int, val sizePt: Float, val epsilonPt: Float, val family: String)

@Serializable
internal data class ScaffoldDto(
    val kind: String,
    val view: String? = null,
    val showFeatureLines: Boolean? = null,
    val showEyeColumns: Boolean? = null,
    val showEarLines: Boolean? = null,
    val headUnits: Int? = null,
    val handView: String? = null,
    val footView: String? = null,
    val side: String? = null,
    val showFingers: Boolean? = null,
    val showToes: Boolean? = null,
    val mannequinPose: String? = null,
    val bodyType: String? = null,
    val yawDegrees: Float? = null,
    val pitchDegrees: Float? = null,
    val rollDegrees: Float? = null,
    val heightHeadUnits: Float? = null,
    val showCrossContours: Boolean? = null,
    val showGroundGrid: Boolean? = null,
    val jointAdjustments: List<JointAdjustmentDto> = emptyList(),
    val showAnatomy: Boolean? = null,
    val showPerspectiveGrid: Boolean? = null,
    val planarView: String? = null,
    val showPlanes: Boolean? = null,
    val showFacets: Boolean? = null,
    val transform: ScaffoldTransformDto,
    val style: ScaffoldStyleDto
)

@Serializable
internal data class JointAdjustmentDto(val joint: String, val degrees: Float)

@Serializable
internal data class ScaffoldTransformDto(
    val xPt: Float,
    val yPt: Float,
    val scale: Float,
    val rotationDegrees: Float,
    val flipX: Boolean,
    val flipY: Boolean
)

@Serializable
internal data class ScaffoldStyleDto(
    val colorArgb: Int,
    val opacity: Float,
    val lineWidthPt: Float,
    val showLabels: Boolean
)
