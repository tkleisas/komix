@file:Suppress("MagicNumber") // Page-template geometry constants.

package dev.komix.core.model

enum class PageLayoutPreset {
    GRID_2X2,
    GRID_3X2,
    SPLASH,
    TOP_SPLASH
}

/** Pure page-template geometry in page points. */
object PageLayoutPresets {
    fun frames(spec: PageSpec, preset: PageLayoutPreset, marginPt: Float = 36f, gutterPt: Float = 18f): List<RectPt> {
        require(marginPt.isFinite() && marginPt >= 0f) { "Margin must be finite and non-negative" }
        require(gutterPt.isFinite() && gutterPt >= 0f) { "Gutter must be finite and non-negative" }
        val width = spec.widthPt - marginPt * 2f
        val height = spec.heightPt - marginPt * 2f
        require(width > gutterPt && height > gutterPt) { "Margins and gutters leave no page area" }
        return when (preset) {
            PageLayoutPreset.GRID_2X2 -> grid(marginPt, marginPt, width, height, 2, 2, gutterPt)
            PageLayoutPreset.GRID_3X2 -> grid(marginPt, marginPt, width, height, 2, 3, gutterPt)
            PageLayoutPreset.SPLASH -> listOf(RectPt(marginPt, marginPt, width, height))
            PageLayoutPreset.TOP_SPLASH -> topSplash(marginPt, marginPt, width, height, gutterPt)
        }
    }

    @Suppress("LongParameterList")
    private fun grid(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        columns: Int,
        rows: Int,
        gutter: Float
    ): List<RectPt> {
        val panelWidth = (width - gutter * (columns - 1)) / columns
        val panelHeight = (height - gutter * (rows - 1)) / rows
        return buildList {
            repeat(rows) { row ->
                repeat(columns) { column ->
                    add(
                        RectPt(
                            x = left + column * (panelWidth + gutter),
                            y = top + row * (panelHeight + gutter),
                            width = panelWidth,
                            height = panelHeight
                        )
                    )
                }
            }
        }
    }

    private fun topSplash(left: Float, top: Float, width: Float, height: Float, gutter: Float): List<RectPt> {
        val splashHeight = (height - gutter) * 0.56f
        val bottomHeight = height - gutter - splashHeight
        val bottomWidth = (width - gutter) / 2f
        return listOf(
            RectPt(left, top, width, splashHeight),
            RectPt(left, top + splashHeight + gutter, bottomWidth, bottomHeight),
            RectPt(left + bottomWidth + gutter, top + splashHeight + gutter, bottomWidth, bottomHeight)
        )
    }
}
