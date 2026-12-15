package dev.komix.scaffold

import dev.komix.core.model.ScaffoldBlock
import dev.komix.core.model.ScaffoldSpec

/** Resolves a parametric scaffold block into scene-space construction geometry. */
object ScaffoldEngine {
    @Suppress("CyclomaticComplexMethod") // One branch per scaffold kind.
    fun build(block: ScaffoldBlock): ScaffoldDisplayList = when (val spec = block.spec) {
        is ScaffoldSpec.LoomisHead -> LoomisHeadScaffold.build(spec)
        is ScaffoldSpec.FaceGrid -> FaceGridScaffold.build(spec)
        is ScaffoldSpec.BodyProportions -> BodyProportionsScaffold.build(spec)
        is ScaffoldSpec.Hand -> HandScaffold.build(spec)
        is ScaffoldSpec.Foot -> FootScaffold.build(spec)
        is ScaffoldSpec.LoomisHead3D -> Mesh3DScaffold.build(spec)
        is ScaffoldSpec.Hand3D -> Mesh3DScaffold.build(spec)
        is ScaffoldSpec.Foot3D -> Mesh3DScaffold.build(spec)
        is ScaffoldSpec.PlanarHead3D -> Mesh3DScaffold.build(spec)
        is ScaffoldSpec.Mannequin3D -> MannequinScaffold.build(spec)
        is ScaffoldSpec.PlanarHead -> PlanarHeadScaffold.build(spec)
    }.transformed(block.transform)
}
