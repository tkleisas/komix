"""Generate low-poly construction meshes with Blender and emit Kotlin data.

Run:
  blender -b --python scripts/blender/generate_scaffold_models.py -- \
      scaffold/src/main/kotlin/dev/komix/scaffold/GeneratedScaffoldModels.kt

The generated meshes are wireframe/shaded construction guides, not production art.
"""

from __future__ import annotations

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


def make_hand() -> bpy.types.Object:
    palm = cube("palm", (0, 0, 4.0), (0.95, 0.35, 1.0), 0.12)
    parts = [palm]
    finger_specs = [
        (-0.52, 0.0, 4.0, 4.78, 0.13),
        (-0.17, 0.0, 4.05, 5.05, 0.135),
        (0.18, 0.0, 4.05, 5.0, 0.13),
        (0.50, 0.0, 3.95, 4.75, 0.12),
    ]
    for index, (x, y, start_z, end_z, radius) in enumerate(finger_specs):
        base = (x, y, start_z)
        mid = (x * 1.02, y, (start_z + end_z) / 2.0)
        tip = (x * 1.04, y - 0.06, end_z)
        parts.append(cylinder(f"finger_{index}_a", base, mid, radius))
        parts.append(cylinder(f"finger_{index}_b", mid, tip, radius * 0.82))
        parts.append(sphere(f"finger_{index}_tip", tip, (radius * 0.82, radius * 0.82, radius * 0.82), 8, 6))
    thumb_base = (-0.88, -0.12, 3.9)
    thumb_mid = (-1.28, -0.22, 4.22)
    thumb_tip = (-1.42, -0.30, 4.62)
    parts.append(cylinder("thumb_a", thumb_base, thumb_mid, 0.15))
    parts.append(cylinder("thumb_b", thumb_mid, thumb_tip, 0.12))
    parts.append(sphere("thumb_tip", thumb_tip, (0.12, 0.12, 0.12), 8, 6))
    return join(parts, "Hand3D")


def make_foot() -> bpy.types.Object:
    # A low-poly wedge, authored Z-up with the sole near z=3.15.
    verts = [
        (-0.48, 0.55, 3.15),
        (0.48, 0.55, 3.15),
        (0.38, -0.95, 3.15),
        (-0.38, -0.95, 3.15),
        (-0.40, 0.50, 4.05),
        (0.40, 0.50, 4.05),
        (0.30, -0.72, 3.72),
        (-0.30, -0.72, 3.72),
    ]
    faces = [
        (0, 1, 2, 3),
        (4, 7, 6, 5),
        (0, 4, 5, 1),
        (1, 5, 6, 2),
        (2, 6, 7, 3),
        (3, 7, 4, 0),
    ]
    mesh = bpy.data.meshes.new("foot_mesh")
    mesh.from_pydata(verts, [], faces)
    mesh.update()
    foot = bpy.data.objects.new("Foot3D", mesh)
    bpy.context.collection.objects.link(foot)
    parts = [foot]
    for index, x in enumerate((-0.30, -0.15, 0.0, 0.15, 0.30)):
        parts.append(
            sphere(
                f"toe_{index}",
                (x, -1.03, 3.24 + 0.02 * (2 - abs(index - 2))),
                (0.11, 0.18, 0.10),
                8,
                6,
            )
        )
    return join(parts, "Foot3D")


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
        "@file:Suppress(\"MagicNumber\", \"LargeClass\")",
        "",
        "package dev.komix.scaffold",
        "",
        "internal data class Mesh3DData(val vertices: List<Vec3>, val faces: List<List<Int>>)",
        "",
        "internal object GeneratedScaffoldModels {",
    ]
    for name, model in models.items():
        lines.append(f"    val {name}: Mesh3DData = Mesh3DData(")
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
