"""Generate low-poly MakeHuman-derived construction meshes and Kotlin data.

The figure aids are built from a neutral MakeHuman body through MPFB2 (Blender's
MakeHuman plugin) and embedded in the app as compact vertex/face lists. The
procedural mannequin rig stays separate so poses and IK remain interactive;
these meshes improve the anatomical detail of the head, planar head, hand, and
foot construction guides.

Run:
  blender -b --python scripts/blender/generate_scaffold_models.py -- \
      scaffold/src/main/kotlin/dev/komix/scaffold/GeneratedScaffoldModels.kt

Blender is only needed to regenerate the committed Kotlin data. The generated
meshes are construction guides, not production art. MakeHuman's system assets
are CC0.
"""

from __future__ import annotations

import math
import sys
from pathlib import Path

import addon_utils
import bmesh
import bpy
from mathutils import Matrix, Vector
from mathutils.bvhtree import BVHTree

TARGET_FACES = {
    "HEAD": 800,
    "HAND": 400,
    "FOOT": 450,
    "PLANAR_HEAD": 180,
}
NECK_CUT_Z = 1.400
ANKLE_CUT_Z = 0.100
HEAD_BOTTOM = 3.22
HEAD_HEIGHT = 1.88
HAND_BOTTOM = 3.35
HAND_HEIGHT = 1.70
FOOT_BOTTOM = 3.20
FOOT_LENGTH = 1.70
KOTLIN_DECIMALS = 4


def enable_mpfb() -> None:
    try:
        addon_utils.enable("bl_ext.blender_org.mpfb", default_set=True)
    except Exception as exc:  # pragma: no cover - environment failure path.
        raise RuntimeError(
            "MPFB2 is required to regenerate scaffold models. "
            "Install Blender 5.2 LTS and the MPFB extension first."
        ) from exc


def clear_scene() -> None:
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    for datablocks in (
        bpy.data.meshes,
        bpy.data.curves,
        bpy.data.materials,
        bpy.data.armatures,
    ):
        for datablock in list(datablocks):
            if datablock.users == 0:
                datablocks.remove(datablock)


def make_human() -> tuple[bpy.types.Object, bpy.types.Object]:
    """Create a balanced neutral adult with the game_engine skeleton weights."""
    from bl_ext.blender_org.mpfb.entities.objectproperties import HumanObjectProperties
    from bl_ext.blender_org.mpfb.services.humanservice import HumanService
    from bl_ext.blender_org.mpfb.services.targetservice import TargetService

    human = HumanService.create_human()
    for key, value in {
        "gender": 0.5,
        "age": 0.55,
        "weight": 0.5,
        "muscle": 0.45,
        "height": 0.5,
        "proportions": 0.5,
    }.items():
        HumanObjectProperties.set_value(key, value, entity_reference=human)
    TargetService.reapply_macro_details(human)
    rig = HumanService.add_builtin_rig(human, "game_engine")
    return human, rig


def group_indices(obj: bpy.types.Object, name: str, threshold: float = 0.2) -> set[int]:
    if name not in obj.vertex_groups:
        return set()
    group_index = obj.vertex_groups[name].index
    return {
        vertex.index
        for vertex in obj.data.vertices
        if any(entry.group == group_index and entry.weight > threshold for entry in vertex.groups)
    }


def group_center(obj: bpy.types.Object, name: str) -> Vector | None:
    indices = group_indices(obj, name, 0.1)
    points = [obj.matrix_world @ obj.data.vertices[index].co for index in indices]
    if not points:
        return None
    return sum(points, Vector()) / len(points)


def group_bounds(obj: bpy.types.Object, name: str) -> tuple[float, ...] | None:
    indices = group_indices(obj, name, 0.1)
    points = [obj.matrix_world @ obj.data.vertices[index].co for index in indices]
    if not points:
        return None
    return (
        min(point.x for point in points),
        max(point.x for point in points),
        min(point.y for point in points),
        max(point.y for point in points),
        min(point.z for point in points),
        max(point.z for point in points),
    )


def side_bounds(obj: bpy.types.Object, name: str, sign: int) -> tuple[float, ...] | None:
    indices = group_indices(obj, name, 0.1)
    points = [obj.matrix_world @ obj.data.vertices[index].co for index in indices]
    points = [point for point in points if (point.x >= 0 if sign > 0 else point.x <= 0)]
    if not points:
        return None
    return (
        min(point.x for point in points),
        max(point.x for point in points),
        min(point.y for point in points),
        max(point.y for point in points),
        min(point.z for point in points),
        max(point.z for point in points),
    )


def make_clean_body(human: bpy.types.Object) -> bpy.types.Object:
    """Copy the visible body surface without MakeHuman helper geometry."""
    body_indices = group_indices(human, "body", 0.5)
    mesh = human.data
    faces = [
        tuple(polygon.vertices)
        for polygon in mesh.polygons
        if all(index in body_indices for index in polygon.vertices)
    ]
    used = sorted({index for face in faces for index in face})
    remap = {old: new for new, old in enumerate(used)}
    vertices = [human.matrix_world @ mesh.vertices[old].co for old in used]
    new_mesh = bpy.data.meshes.new("body_clean")
    new_mesh.from_pydata(
        [tuple(vertex) for vertex in vertices],
        [],
        [tuple(remap[index] for index in face) for face in faces],
    )
    new_mesh.update()
    obj = bpy.data.objects.new("body_clean", new_mesh)
    bpy.context.collection.objects.link(obj)
    return obj


def duplicate_object(obj: bpy.types.Object, name: str) -> bpy.types.Object:
    duplicate = obj.copy()
    duplicate.data = obj.data.copy()
    duplicate.name = name
    bpy.context.collection.objects.link(duplicate)
    return duplicate


def bounds(obj: bpy.types.Object) -> tuple[float, ...]:
    points = [vertex.co for vertex in obj.data.vertices]
    return (
        min(point.x for point in points),
        max(point.x for point in points),
        min(point.y for point in points),
        max(point.y for point in points),
        min(point.z for point in points),
        max(point.z for point in points),
    )


def bm_for(obj: bpy.types.Object) -> bmesh.types.BMesh:
    bm = bmesh.new()
    bm.from_mesh(obj.data)
    return bm


def write_bm(bm: bmesh.types.BMesh, obj: bpy.types.Object) -> None:
    bm.normal_update()
    bm.to_mesh(obj.data)
    obj.data.update()
    bm.free()


def bisect_cap(
    obj: bpy.types.Object,
    plane_co: tuple[float, float, float],
    plane_no: tuple[float, float, float],
    keep: str,
) -> None:
    """Cut a mesh on a plane and cap the opening on the kept side."""
    bm = bm_for(obj)
    geometry = list(bm.verts) + list(bm.edges) + list(bm.faces)
    result = bmesh.ops.bisect_plane(
        bm,
        geom=geometry,
        plane_co=plane_co,
        plane_no=plane_no,
        clear_inner=keep == "positive",
        clear_outer=keep == "negative",
    )
    cut_edges = [edge for edge in result["geom_cut"] if isinstance(edge, bmesh.types.BMEdge)]
    if cut_edges:
        bmesh.ops.holes_fill(bm, edges=cut_edges, sides=0)
    bmesh.ops.recalc_face_normals(bm, faces=list(bm.faces))
    write_bm(bm, obj)


def decimate(obj: bpy.types.Object, target_faces: int) -> None:
    # Collapse works on triangulated face counts; MakeHuman's base is mostly quads.
    triangle_count = sum(len(polygon.vertices) - 2 for polygon in obj.data.polygons)
    if triangle_count <= target_faces:
        return
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    modifier = obj.modifiers.new("decimate", "DECIMATE")
    modifier.decimate_type = "COLLAPSE"
    modifier.ratio = max(0.01, target_faces / triangle_count)
    modifier.use_collapse_triangulate = True
    bpy.ops.object.modifier_apply(modifier=modifier.name)
    obj.select_set(False)


def triangulate_and_clean(obj: bpy.types.Object) -> None:
    bm = bm_for(obj)
    bmesh.ops.triangulate(bm, faces=list(bm.faces))
    bmesh.ops.dissolve_degenerate(bm, dist=1e-6, edges=list(bm.edges))
    bmesh.ops.remove_doubles(bm, verts=list(bm.verts), dist=1e-6)
    bmesh.ops.recalc_face_normals(bm, faces=list(bm.faces))
    write_bm(bm, obj)


def transform_mesh(obj: bpy.types.Object, transform) -> None:
    for vertex in obj.data.vertices:
        vertex.co = transform(vertex.co.copy())
    obj.data.update()


def normalize_part(
    obj: bpy.types.Object,
    *,
    height: float | None = None,
    length: float | None = None,
    bottom: float,
) -> Matrix:
    box = bounds(obj)
    if height is not None:
        scale = height / (box[5] - box[4])
    elif length is not None:
        scale = length / (box[3] - box[2])
    else:
        raise ValueError("Either height or length is required")
    center_x = (box[0] + box[1]) / 2
    center_y = (box[2] + box[3]) / 2
    min_z = box[4]
    transform_mesh(
        obj,
        lambda point: Vector(
            (
                (point.x - center_x) * scale,
                (point.y - center_y) * scale,
                (point.z - min_z) * scale + bottom,
            )
        ),
    )
    return (
        Matrix.Translation((0.0, 0.0, bottom))
        @ Matrix.Diagonal((scale, scale, scale, 1.0))
        @ Matrix.Translation((-center_x, -center_y, -min_z))
    )


def make_head(clean: bpy.types.Object) -> tuple[bpy.types.Object, Matrix]:
    head = duplicate_object(clean, "HEAD")
    bisect_cap(head, (0, 0, NECK_CUT_Z), (0, 0, 1), keep="positive")
    transform = normalize_part(head, height=HEAD_HEIGHT, bottom=HEAD_BOTTOM)
    decimate(head, TARGET_FACES["HEAD"])
    triangulate_and_clean(head)
    return head, transform


def make_planar_head(clean: bpy.types.Object) -> bpy.types.Object:
    planar = duplicate_object(clean, "PLANAR_HEAD")
    bisect_cap(planar, (0, 0, NECK_CUT_Z), (0, 0, 1), keep="positive")
    normalize_part(planar, height=HEAD_HEIGHT, bottom=HEAD_BOTTOM)
    decimate(planar, TARGET_FACES["PLANAR_HEAD"])
    triangulate_and_clean(planar)
    return planar


def make_hand(human: bpy.types.Object, rig: bpy.types.Object) -> bpy.types.Object:
    body_indices = group_indices(human, "body", 0.5)
    hand_names = ["hand_r"] + [
        f"{finger}_{index:02d}_r"
        for finger in ("thumb", "index", "middle", "ring", "pinky")
        for index in range(1, 4)
    ]
    region: set[int] = set()
    for name in hand_names:
        region |= group_indices(human, name, 0.05)
    wrist = rig.data.bones["hand_r"].head_local.copy()
    for index in group_indices(human, "lowerarm_r", 0.05):
        if (human.matrix_world @ human.data.vertices[index].co - wrist).length <= 0.045:
            region.add(index)
    region &= body_indices

    mesh = human.data
    faces = [
        tuple(polygon.vertices)
        for polygon in mesh.polygons
        if all(index in region for index in polygon.vertices)
    ]
    used = sorted({index for face in faces for index in face})
    remap = {old: new for new, old in enumerate(used)}
    vertices = [human.matrix_world @ mesh.vertices[old].co for old in used]
    new_mesh = bpy.data.meshes.new("hand_raw")
    new_mesh.from_pydata(
        [tuple(vertex) for vertex in vertices],
        [],
        [tuple(remap[index] for index in face) for face in faces],
    )
    new_mesh.update()
    hand = bpy.data.objects.new("HAND", new_mesh)
    bpy.context.collection.objects.link(hand)

    tip_groups = [f"{finger}_03_r" for finger in ("index", "middle", "ring", "pinky")]
    tips = [group_center(human, name) for name in tip_groups]
    tip_average = sum((tip for tip in tips if tip is not None), Vector()) / len(tip_groups)
    up = (tip_average - wrist).normalized()
    thumb = group_center(human, "thumb_03_r")
    pinky = group_center(human, "pinky_03_r")
    side = pinky - thumb
    side = (side - up * side.dot(up)).normalized()
    depth = up.cross(side).normalized()
    rotation = Matrix((side, depth, up)).transposed()
    transform_mesh(hand, lambda point: rotation @ (point - wrist))
    normalize_part(hand, height=HAND_HEIGHT, bottom=HAND_BOTTOM)
    decimate(hand, TARGET_FACES["HAND"])
    triangulate_and_clean(hand)
    return hand


def make_foot(clean: bpy.types.Object) -> bpy.types.Object:
    foot = duplicate_object(clean, "FOOT")
    bisect_cap(foot, (0, 0, ANKLE_CUT_Z), (0, 0, 1), keep="negative")
    bm = bm_for(foot)
    bmesh.ops.delete(bm, geom=[vertex for vertex in bm.verts if vertex.co.x < 0.0], context="VERTS")
    boundary = [edge for edge in bm.edges if edge.is_boundary]
    if boundary:
        bmesh.ops.holes_fill(bm, edges=boundary, sides=0)
    bmesh.ops.recalc_face_normals(bm, faces=list(bm.faces))
    write_bm(bm, foot)
    normalize_part(foot, length=FOOT_LENGTH, bottom=FOOT_BOTTOM)
    decimate(foot, TARGET_FACES["FOOT"])
    triangulate_and_clean(foot)
    return foot


def bbox_center(box: tuple[float, ...]) -> Vector:
    return Vector(((box[0] + box[1]) / 2, (box[2] + box[3]) / 2, (box[4] + box[5]) / 2))


def build_head_features(
    head: bpy.types.Object,
    human: bpy.types.Object,
    transform: Matrix,
) -> list[dict]:
    """Emit Loomis curves that lie on the generated head surface."""
    bm = bm_for(head)
    bvh = BVHTree.FromBMesh(bm)

    def surface(x: float, z: float) -> Vector | None:
        location, _normal, _index, _distance = bvh.ray_cast(
            Vector((x, -10.0, z)), Vector((0.0, 1.0, 0.0)), 20.0
        )
        if location is None:
            return None
        return Vector((location.x, location.z, -location.y))

    def mapped(point: Vector) -> Vector:
        return transform @ point

    lines: list[dict] = []

    def add_curve(
        samples: list[tuple[float, float]],
        *,
        closed: bool = False,
        role: str = "LANDMARK",
    ) -> None:
        points: list[Vector] = []
        for x, z in samples:
            point = surface(x, z)
            if point is None:
                continue
            if not points or (point - points[-1]).length > 1e-3:
                points.append(point)
        if len(points) >= 2:
            lines.append(
                {
                    "points": [[round(value, KOTLIN_DECIMALS) for value in point] for point in points],
                    "closed": closed,
                    "role": role,
                }
            )

    eye_left = mapped(bbox_center(group_bounds(human, "helper-l-eye")))
    eye_right = mapped(bbox_center(group_bounds(human, "helper-r-eye")))
    lips_box = group_bounds(human, "lips")
    lip_corners = [
        mapped(Vector((lips_box[0], lips_box[2], lips_box[4]))),
        mapped(Vector((lips_box[1], lips_box[3], lips_box[5]))),
    ]
    ear_left_box = side_bounds(human, "ears", +1)
    ear_right_box = side_bounds(human, "ears", -1)

    eye_z = (eye_left.z + eye_right.z) / 2
    lip_min_z = min(point.z for point in lip_corners)
    lip_max_z = max(point.z for point in lip_corners)
    mouth_z = (lip_min_z + lip_max_z) / 2
    mouth_half = max(abs(lip_corners[0].x), abs(lip_corners[1].x)) * 1.15
    box = bounds(head)
    top_z = box[5]
    bottom_z = box[4]
    brow_z = eye_z + 0.12
    nose_base_z = lip_max_z + 0.10

    z = top_z - 0.16
    centerline = []
    while z > bottom_z + 0.16:
        centerline.append((0.0, z))
        z -= 0.055
    add_curve(centerline)

    for line_z, half_width in (
        (eye_z, 0.48),
        (brow_z, 0.44),
        (nose_base_z, 0.18),
        (mouth_z, mouth_half),
    ):
        add_curve(
            [(-half_width + 2 * half_width * index / 12, line_z) for index in range(13)]
        )

    for center_x in (eye_left.x, eye_right.x):
        for radius_x, radius_y, segments in (
            (0.165, 0.078, 16),
            (0.060, 0.060, 12),
        ):
            points = []
            for index in range(segments):
                angle = 2 * math.pi * index / segments
                point = surface(
                    center_x + radius_x * math.cos(angle),
                    eye_z + radius_y * math.sin(angle),
                )
                if point is not None:
                    points.append(point)
            if len(points) >= 3:
                lines.append(
                    {
                        "points": [
                            [round(value, KOTLIN_DECIMALS) for value in point]
                            for point in points
                        ],
                        "closed": True,
                        "role": "SILHOUETTE",
                    }
                )

    for sign, ear_box in ((+1, ear_left_box), (-1, ear_right_box)):
        if ear_box is None:
            continue
        corner_a = mapped(Vector((ear_box[0], ear_box[2], ear_box[4])))
        corner_b = mapped(Vector((ear_box[1], ear_box[3], ear_box[5])))
        depth_a, depth_b = -corner_a.y, -corner_b.y
        vertical_a, vertical_b = corner_a.z, corner_b.z
        depth_min = min(depth_a, depth_b)
        depth_max = max(depth_a, depth_b)
        vertical_min = min(vertical_a, vertical_b)
        vertical_max = max(vertical_a, vertical_b)
        center_depth = (depth_min + depth_max) / 2
        center_vertical = (vertical_min + vertical_max) / 2
        radius_depth = (depth_max - depth_min) / 2
        radius_vertical = (vertical_max - vertical_min) / 2
        for scale, role in ((1.0, "SILHOUETTE"), (0.58, "LANDMARK")):
            points = []
            for index in range(14):
                angle = 2 * math.pi * index / 14
                depth = center_depth + radius_depth * scale * math.sin(angle)
                vertical = center_vertical + radius_vertical * scale * math.cos(angle)
                location, _normal, _hit, _distance = bvh.ray_cast(
                    Vector((sign * 10.0, -depth, vertical)),
                    Vector((-sign, 0.0, 0.0)),
                    20.0,
                )
                if location is not None:
                    points.append(Vector((location.x, location.z, -location.y)))
            if len(points) >= 3:
                lines.append(
                    {
                        "points": [
                            [round(value, KOTLIN_DECIMALS) for value in point]
                            for point in points
                        ],
                        "closed": True,
                        "role": role,
                    }
                )

    for sign in (-1, 1):
        samples = []
        for step in range(7):
            fraction = step / 6
            samples.append(
                (
                    sign * (0.055 + 0.075 * fraction),
                    (brow_z - 0.03) + (nose_base_z - brow_z + 0.03) * fraction,
                )
            )
        add_curve(samples, role="SILHOUETTE")
    add_curve(
        [
            (
                -0.14 + 0.28 * index / 8,
                nose_base_z - 0.015 * math.sin(math.pi * index / 8),
            )
            for index in range(9)
        ],
        role="SILHOUETTE",
    )

    chin_z = bottom_z + 0.18
    jaw_z = mouth_z - 0.22
    for sign in (-1, 1):
        add_curve(
            [
                (sign * 0.44, eye_z - 0.04),
                (sign * 0.44, eye_z - 0.22),
                (sign * 0.37, jaw_z),
                (sign * 0.25, chin_z + 0.10),
                (sign * 0.10, chin_z + 0.01),
                (0.0, chin_z),
            ]
        )
    bm.free()
    return lines


def export_model(obj: bpy.types.Object) -> dict:
    mesh = obj.data
    vertices = [(vertex.co.x, vertex.co.z, -vertex.co.y) for vertex in mesh.vertices]
    faces = [list(polygon.vertices) for polygon in mesh.polygons if len(polygon.vertices) >= 3]
    return {"vertices": vertices, "faces": faces}


def kotlin_float(value: float) -> str:
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return text if text and text != "-0" else "0"


def emit_feature(lines: list[str], feature: dict) -> None:
    lines.append("        GeneratedFeatureLine(")
    lines.append("            points = listOf(")
    for x, y, z in feature["points"]:
        lines.append(
            f"                Vec3({kotlin_float(x)}f, {kotlin_float(y)}f, {kotlin_float(z)}f),"
        )
    lines.append("            ),")
    lines.append(f"            closed = {str(feature['closed']).lower()},")
    lines.append(f"            role = GuideRole.{feature['role']},")
    lines.append("        ),")


def emit_kotlin(models: dict[str, dict], features: list[dict], path: Path) -> None:
    lines = [
        "// Generated by scripts/blender/generate_scaffold_models.py. Do not edit by hand.",
        "",
        "@file:Suppress(\"MagicNumber\", \"LargeClass\", \"LongMethod\")",
        "",
        "package dev.komix.scaffold",
        "",
        "internal data class Mesh3DData(val vertices: List<Vec3>, val faces: List<List<Int>>)",
        "",
        "internal data class GeneratedFeatureLine(",
        "    val points: List<Vec3>,",
        "    val closed: Boolean,",
        "    val role: GuideRole",
        ")",
        "",
        "internal object GeneratedScaffoldModels {",
    ]
    function_names = {
        "HEAD": "head",
        "HAND": "hand",
        "FOOT": "foot",
        "PLANAR_HEAD": "planarHead",
    }
    for name, model in models.items():
        lines.append(f"    fun {function_names[name]}(): Mesh3DData = Mesh3DData(")
        lines.append("        vertices = listOf(")
        for x, y, z in model["vertices"]:
            lines.append(
                f"            Vec3({kotlin_float(x)}f, {kotlin_float(y)}f, {kotlin_float(z)}f),"
            )
        lines.append("        ),")
        lines.append("        faces = listOf(")
        for face in model["faces"]:
            indices = ", ".join(str(int(index)) for index in face)
            lines.append(f"            listOf({indices}),")
        lines.append("        )")
        lines.append("    )")
        lines.append("")
    lines.append("    fun headFeatures(): List<GeneratedFeatureLine> = listOf(")
    for feature in features:
        emit_feature(lines, feature)
    lines.append("    )")
    lines.append("}")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    args = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    if not args:
        print("Missing output Kotlin path")
        return 2
    clear_scene()
    enable_mpfb()
    human, rig = make_human()
    clean = make_clean_body(human)
    head, head_transform = make_head(clean)
    planar = make_planar_head(clean)
    hand = make_hand(human, rig)
    foot = make_foot(clean)
    models = {
        "HEAD": export_model(head),
        "HAND": export_model(hand),
        "FOOT": export_model(foot),
        "PLANAR_HEAD": export_model(planar),
    }
    features = build_head_features(head, human, head_transform)
    emit_kotlin(models, features, Path(args[0]))
    counts = ", ".join(f"{name}={len(model['faces'])}" for name, model in models.items())
    print(f"Generated MakeHuman-derived scaffold meshes: {counts}, features={len(features)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
