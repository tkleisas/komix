"""Generate low-poly construction meshes with Blender and emit Kotlin data.

Run:
  blender -b --python scripts/blender/generate_scaffold_models.py -- \
      scaffold/src/main/kotlin/dev/komix/scaffold/GeneratedScaffoldModels.kt

The generated meshes are wireframe/shaded construction guides, not production art.
"""

from __future__ import annotations

import math
import sys
from pathlib import Path

import bpy
import bmesh
from mathutils import Vector


def clear_scene() -> None:
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    for datablocks in (
        bpy.data.meshes,
        bpy.data.curves,
        bpy.data.materials,
    ):
        for datablock in list(datablocks):
            if datablock.users == 0:
                datablocks.remove(datablock)


def sphere(name: str, location, scale, segments=14, rings=9) -> bpy.types.Object:
    bpy.ops.mesh.primitive_uv_sphere_add(
        segments=segments,
        ring_count=rings,
        radius=1.0,
        location=location,
    )
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    return obj


def cylinder(name: str, start, end, radius: float, vertices=10) -> bpy.types.Object:
    a = Vector(start)
    b = Vector(end)
    mid = (a + b) / 2.0
    delta = b - a
    length = delta.length
    bpy.ops.mesh.primitive_cylinder_add(
        vertices=vertices,
        radius=radius,
        depth=length,
        location=mid,
    )
    obj = bpy.context.object
    obj.name = name
    obj.rotation_mode = "QUATERNION"
    obj.rotation_quaternion = delta.to_track_quat("Z", "Y")
    bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)
    return obj


def cube(name: str, location, scale, bevel=0.0) -> bpy.types.Object:
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=location)
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    if bevel > 0:
        modifier = obj.modifiers.new("bevel", "BEVEL")
        modifier.width = bevel
        modifier.segments = 2
        bpy.context.view_layer.objects.active = obj
        bpy.ops.object.modifier_apply(modifier=modifier.name)
    return obj


def join(objects: list[bpy.types.Object], name: str) -> bpy.types.Object:
    bpy.ops.object.select_all(action="DESELECT")
    for obj in objects:
        obj.select_set(True)
    bpy.context.view_layer.objects.active = objects[0]
    bpy.ops.object.join()
    result = bpy.context.object
    result.name = name
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    bm = bmesh.new()
    bm.from_mesh(result.data)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=0.0005)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(result.data)
    bm.free()
    return result


def make_head() -> bpy.types.Object:
    skull = sphere("skull", (0, 0, 4.15), (0.78, 0.82, 0.95))
    # Narrow the jaw and push the face slightly forward.
    for vertex in skull.data.vertices:
        z = vertex.co.z
        if z < 0.0:
            factor = max(0.55, 1.0 + z * 0.38)
            vertex.co.x *= factor
            vertex.co.y *= factor
        if vertex.co.y < 0:
            vertex.co.y *= 0.9
    neck = cylinder("neck", (0, 0, 3.25), (0, 0, 3.75), 0.34)
    return join([skull, neck], "Head3D")


def apply_modifiers(obj: bpy.types.Object) -> None:
    bpy.context.view_layer.objects.active = obj
    for modifier in list(obj.modifiers):
        bpy.ops.object.modifier_apply(modifier=modifier.name)


def make_planar_head() -> bpy.types.Object:
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=1.0, location=(0, 0, 4.15))
    skull = bpy.context.object
    skull.name = "planar_skull"
    skull.scale = (0.78, 0.82, 0.95)
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    for vertex in skull.data.vertices:
        z = vertex.co.z
        if z < 0.0:
            factor = max(0.52, 1.0 + z * 0.42)
            vertex.co.x *= factor
            vertex.co.y *= factor
        if vertex.co.y < 0:
            vertex.co.y *= 0.9
    neck = cylinder("planar_neck", (0, 0, 3.25), (0, 0, 3.75), 0.34)
    joined = join([skull, neck], "PlanarHead3D")
    decimate = joined.modifiers.new("decimate", "DECIMATE")
    decimate.ratio = 0.42
    apply_modifiers(joined)
    return joined


def make_hand() -> bpy.types.Object:
    verts = [
        (0.0, 0.0, 3.55),
        (0.0, 0.0, 3.85),
        (0.0, 0.0, 4.15),
        (0.0, 0.0, 4.38),
        (-0.40, -0.02, 4.36),
        (-0.13, -0.02, 4.38),
        (0.14, -0.02, 4.38),
        (0.40, -0.02, 4.36),
        (-0.41, -0.03, 4.64),
        (-0.135, -0.03, 4.72),
        (0.145, -0.03, 4.68),
        (0.41, -0.03, 4.54),
        (-0.42, -0.08, 4.88),
        (-0.14, -0.08, 5.04),
        (0.15, -0.08, 4.94),
        (0.42, -0.08, 4.72),
        (-0.48, 0.0, 3.94),
        (-0.80, -0.10, 4.02),
        (-1.04, -0.22, 4.30),
    ]
    edges = [
        (0, 1), (1, 2), (2, 3),
        (3, 4), (3, 5), (3, 6), (3, 7),
        (4, 8), (8, 12),
        (5, 9), (9, 13),
        (6, 10), (10, 14),
        (7, 11), (11, 15),
        (1, 16), (16, 17), (17, 18),
    ]
    radii = [
        (0.24, 0.20), (0.44, 0.18), (0.55, 0.17), (0.48, 0.16),
        (0.13, 0.13), (0.14, 0.14), (0.135, 0.135), (0.12, 0.12),
        (0.12, 0.12), (0.125, 0.125), (0.12, 0.12), (0.11, 0.11),
        (0.095, 0.095), (0.10, 0.10), (0.095, 0.095), (0.085, 0.085),
        (0.17, 0.16), (0.15, 0.14), (0.11, 0.10),
    ]
    mesh = bpy.data.meshes.new("hand_mesh")
    mesh.from_pydata(verts, edges, [])
    mesh.update()
    hand = bpy.data.objects.new("Hand3D", mesh)
    bpy.context.collection.objects.link(hand)
    bpy.context.view_layer.objects.active = hand
    hand.select_set(True)
    hand.modifiers.new("skin", "SKIN")
    skin_data = hand.data.skin_vertices[0].data
    for index, radius in enumerate(radii):
        skin_data[index].radius = radius
    subsurf = hand.modifiers.new("subsurf", "SUBSURF")
    subsurf.levels = 1
    subsurf.render_levels = 1
    decimate = hand.modifiers.new("decimate", "DECIMATE")
    decimate.ratio = 0.46
    apply_modifiers(hand)
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    bm = bmesh.new()
    bm.from_mesh(hand.data)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(hand.data)
    bm.free()
    return hand


def make_foot() -> bpy.types.Object:
    segments = 8
    rings = [
        (0.64, 3.50, 0.28, 0.36),
        (0.42, 3.55, 0.42, 0.48),
        (0.05, 3.58, 0.47, 0.50),
        (-0.35, 3.48, 0.54, 0.42),
        (-0.75, 3.38, 0.62, 0.32),
        (-1.02, 3.29, 0.58, 0.22),
    ]
    verts = []
    for y, center_z, width, height in rings:
        for index in range(segments):
            angle = index * 2.0 * 3.141592653589793 / segments
            verts.append((width * math.cos(angle), y, center_z + height * math.sin(angle)))
    faces = []
    for ring in range(len(rings) - 1):
        base = ring * segments
        next_base = (ring + 1) * segments
        for index in range(segments):
            nxt = (index + 1) % segments
            faces.append((base + index, base + nxt, next_base + nxt, next_base + index))
    faces.append(tuple(reversed(range(segments))))
    last = (len(rings) - 1) * segments
    faces.append(tuple(last + index for index in range(segments)))
    mesh = bpy.data.meshes.new("foot_mesh")
    mesh.from_pydata(verts, [], faces)
    mesh.update()
    foot = bpy.data.objects.new("Foot3D", mesh)
    bpy.context.collection.objects.link(foot)
    parts = [foot]
    for index, x in enumerate((-0.32, -0.16, 0.0, 0.16, 0.32)):
        parts.append(
            sphere(
                f"toe_{index}",
                (x, -1.06, 3.24 + 0.02 * (2 - abs(index - 2))),
                (0.115, 0.19, 0.105),
                8,
                6,
            )
        )
    joined = join(parts, "Foot3D")
    subsurf = joined.modifiers.new("subsurf", "SUBSURF")
    subsurf.levels = 1
    subsurf.render_levels = 1
    decimate = joined.modifiers.new("decimate", "DECIMATE")
    decimate.ratio = 0.5
    apply_modifiers(joined)
    return joined

def export_model(obj: bpy.types.Object) -> dict:
    mesh = obj.data
    vertices = [(v.co.x, v.co.z, -v.co.y) for v in mesh.vertices]
    faces = [list(poly.vertices) for poly in mesh.polygons if len(poly.vertices) >= 3]
    return {"vertices": vertices, "faces": faces}


def kotlin_float(value: float) -> str:
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return text if text else "0"


def emit_kotlin(models: dict[str, dict], path: Path) -> None:
    lines = [
        "// Generated by scripts/blender/generate_scaffold_models.py. Do not edit by hand.",
        "",
        "@file:Suppress(\"MagicNumber\", \"LargeClass\", \"LongMethod\")",
        "",
        "package dev.komix.scaffold",
        "",
        "internal data class Mesh3DData(val vertices: List<Vec3>, val faces: List<List<Int>>)",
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
        function = function_names[name]
        lines.append(f"    fun {function}(): Mesh3DData = Mesh3DData(")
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
    lines.append("}")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    clear_scene()
    models = {
        "HEAD": export_model(make_head()),
        "HAND": export_model(make_hand()),
        "FOOT": export_model(make_foot()),
        "PLANAR_HEAD": export_model(make_planar_head()),
    }
    args = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    if not args:
        print("Missing output Kotlin path")
        return 2
    emit_kotlin(models, Path(args[0]))
    print(f"Generated {', '.join(models)} meshes")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
