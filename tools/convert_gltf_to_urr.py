#!/usr/bin/env python3
"""
Offline glTF 2.0 (.gltf / .glb) -> Unicorn Royal Racing (.urr v1) asset converter.

Zero third-party dependencies (Python 3 stdlib only).
Produces little-endian URR1 binary files strictly matching:
  app/src/main/java/com/example/game/asset/UrrAssetFormat.kt

Usage:
  python3 tools/convert_gltf_to_urr.py input.glb app/src/main/assets/models/unicorn.urr
"""

import json
import math
import struct
import sys
from pathlib import Path

MAGIC_GLB = 0x46546C67  # 'glTF'
CHUNK_JSON = 0x4E4F534A
CHUNK_BIN = 0x004E4942
URR_MAGIC = b"URR1"
URR_VERSION = 1
MAX_VERTICES_ES2 = 65535
MAX_BONES = 64

COMPONENT_FORMAT = {
    5120: ("b", 1),
    5121: ("B", 1),
    5122: ("h", 2),
    5123: ("H", 2),
    5125: ("I", 4),
    5126: ("f", 4),
}

TYPE_COUNT = {
    "SCALAR": 1,
    "VEC2": 2,
    "VEC3": 3,
    "VEC4": 4,
    "MAT4": 16,
}


def load_gltf(path: Path):
    raw = path.read_bytes()
    if path.suffix.lower() == ".glb" or (len(raw) >= 4 and struct.unpack_from("<I", raw, 0)[0] == MAGIC_GLB):
        magic, version, length = struct.unpack_from("<III", raw, 0)
        if magic != MAGIC_GLB or version != 2:
            raise ValueError(f"Unsupported GLB header: magic={magic:#x}, version={version}")
        offset = 12
        gltf_json = None
        bin_chunk = b""
        while offset < len(raw):
            chunk_len, chunk_type = struct.unpack_from("<II", raw, offset)
            offset += 8
            chunk_data = raw[offset : offset + chunk_len]
            offset += chunk_len
            if chunk_type == CHUNK_JSON:
                gltf_json = json.loads(chunk_data.decode("utf-8"))
            elif chunk_type == CHUNK_BIN:
                bin_chunk = chunk_data
        if gltf_json is None:
            raise ValueError("GLB missing JSON chunk")
        return gltf_json, [bin_chunk]

    gltf_json = json.loads(raw.decode("utf-8"))
    buffers = []
    for buf in gltf_json.get("buffers", []):
        uri = buf.get("uri", "")
        if uri.startswith("data:"):
            raise ValueError("Embedded base64 URIs not supported yet; export as .glb or external .bin")
        buffers.append((path.parent / uri).read_bytes())
    return gltf_json, buffers


def read_accessor(gltf, buffers, accessor_idx):
    acc = gltf["accessors"][accessor_idx]
    bv = gltf["bufferViews"][acc["bufferView"]]
    buf = buffers[bv["buffer"]]
    fmt_char, comp_size = COMPONENT_FORMAT[acc["componentType"]]
    num_comps = TYPE_COUNT[acc["type"]]
    count = acc["count"]
    base_offset = bv.get("byteOffset", 0) + acc.get("byteOffset", 0)
    stride = bv.get("byteStride", comp_size * num_comps)
    out = []
    elem_fmt = "<" + fmt_char * num_comps
    for i in range(count):
        out.append(struct.unpack_from(elem_fmt, buf, base_offset + i * stride))
    return out


def quat_to_euler_xyz_deg(q):
    qx, qy, qz, qw = q
    sinr_cosp = 2.0 * (qw * qx + qy * qz)
    cosr_cosp = 1.0 - 2.0 * (qx * qx + qy * qy)
    rx = math.atan2(sinr_cosp, cosr_cosp)

    sinp = 2.0 * (qw * qy - qz * qx)
    ry = math.copysign(math.pi / 2.0, sinp) if abs(sinp) >= 1.0 else math.asin(sinp)

    siny_cosp = 2.0 * (qw * qz + qx * qy)
    cosy_cosp = 1.0 - 2.0 * (qy * qy + qz * qz)
    rz = math.atan2(siny_cosp, cosy_cosp)
    return (math.degrees(rx), math.degrees(ry), math.degrees(rz))


def pack_string(s: str) -> bytes:
    data = s.encode("utf-8")
    return struct.pack("<H", len(data)) + data


def normalize4(w):
    total = sum(max(0.0, float(x)) for x in w)
    if total <= 1e-6:
        return (1.0, 0.0, 0.0, 0.0)
    return tuple(max(0.0, float(x)) / total for x in w)


def convert(input_path: Path, output_path: Path):
    gltf, buffers = load_gltf(input_path)
    meshes = gltf.get("meshes", [])
    if not meshes:
        raise ValueError("glTF contains no meshes")
    prim = meshes[0]["primitives"][0]
    attrs = prim["attributes"]

    positions = read_accessor(gltf, buffers, attrs["POSITION"])
    normals = read_accessor(gltf, buffers, attrs["NORMAL"]) if "NORMAL" in attrs else [(0.0, 1.0, 0.0)] * len(positions)
    colors_raw = read_accessor(gltf, buffers, attrs["COLOR_0"]) if "COLOR_0" in attrs else None
    joints_raw = read_accessor(gltf, buffers, attrs["JOINTS_0"]) if "JOINTS_0" in attrs else None
    weights_raw = read_accessor(gltf, buffers, attrs["WEIGHTS_0"]) if "WEIGHTS_0" in attrs else None
    indices_raw = read_accessor(gltf, buffers, prim["indices"])

    vertex_count = len(positions)
    if vertex_count == 0 or vertex_count > MAX_VERTICES_ES2:
        raise ValueError(f"vertexCount={vertex_count} violates ES 2.0 uint16 limit (1..{MAX_VERTICES_ES2})")
    indices = [int(i[0]) for i in indices_raw]
    if len(indices) % 3 != 0:
        raise ValueError("Index count must be divisible by 3")
    if max(indices) >= vertex_count:
        raise ValueError("Index out of vertex range")

    # Skeleton extraction (topologically ordered from glTF skins[0] or fallback single root bone)
    nodes = gltf.get("nodes", [])
    parent_map = {}
    for ni, node in enumerate(nodes):
        for ci in node.get("children", []):
            parent_map[ci] = ni

    skins = gltf.get("skins", [])
    bones = []
    if skins:
        joint_nodes = skins[0]["joints"]
        if len(joint_nodes) > MAX_BONES:
            raise ValueError(f"Skin boneCount={len(joint_nodes)} exceeds MAX_BONES={MAX_BONES}")
        node_to_bone = {ni: bi for bi, ni in enumerate(joint_nodes)}
        # Build topological order ensuring parentIndex < index
        for bi, ni in enumerate(joint_nodes):
            node = nodes[ni]
            p_node = parent_map.get(ni, -1)
            p_bone = node_to_bone.get(p_node, -1)
            if p_bone >= bi:
                raise ValueError(f"Bone '{node.get('name', bi)}' parent index {p_bone} >= {bi}; reorder joints topologically in Blender")
            t = node.get("translation", [0.0, 0.0, 0.0])
            r = quat_to_euler_xyz_deg(node.get("rotation", [0.0, 0.0, 0.0, 1.0]))
            s = node.get("scale", [1.0, 1.0, 1.0])
            bones.append((bi, node.get("name", f"bone_{bi}"), p_bone, t[0], t[1], t[2], r[0], r[1], r[2], s[0], s[1], s[2]))
    else:
        bones.append((0, "root", -1, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0))

    min_x = min(p[0] for p in positions)
    min_y = min(p[1] for p in positions)
    min_z = min(p[2] for p in positions)
    max_x = max(p[0] for p in positions)
    max_y = max(p[1] for p in positions)
    max_z = max(p[2] for p in positions)

    # Materials
    materials = []
    for mat in gltf.get("materials", []):
        pbr = mat.get("pbrMetallicRoughness", {})
        bc = pbr.get("baseColorFactor", [1.0, 1.0, 1.0, 1.0])
        hex_col = (
            (0xFF << 24)
            | (int(max(0.0, min(1.0, bc[0])) * 255) << 16)
            | (int(max(0.0, min(1.0, bc[1])) * 255) << 8)
            | int(max(0.0, min(1.0, bc[2])) * 255)
        )
        materials.append((
            mat.get("name", f"mat_{len(materials)}"),
            hex_col,
            float(pbr.get("roughnessFactor", 0.5)),
            float(pbr.get("metallicFactor", 0.0)),
            0,
        ))

    buf = bytearray()
    buf += URR_MAGIC
    buf += struct.pack("<IIIIII", URR_VERSION, vertex_count, len(indices), len(bones), len(materials), 0)
    buf += struct.pack("<ffffff", min_x, min_y, min_z, max_x, max_y, max_z)

    for name, hex_col, rough, metal, kind_idx in materials:
        buf += pack_string(name)
        buf += struct.pack("<IffI", hex_col, rough, metal, kind_idx)

    for b in bones:
        buf += struct.pack("<i", b[0])
        buf += pack_string(b[1])
        buf += struct.pack("<i", b[2])
        buf += struct.pack("<fffffffff", *b[3:])

    for p in positions:
        buf += struct.pack("<fff", float(p[0]), float(p[1]), float(p[2]))
    for n in normals:
        buf += struct.pack("<fff", float(n[0]), float(n[1]), float(n[2]))
    if colors_raw:
        for c in colors_raw:
            buf += struct.pack("<fff", float(c[0]), float(c[1]), float(c[2]))
    else:
        for _ in range(vertex_count):
            buf += struct.pack("<fff", 1.0, 1.0, 1.0)

    for v in range(vertex_count):
        j = joints_raw[v] if joints_raw else (0, 0, 0, 0)
        buf += struct.pack("<HHHH", int(j[0]), int(j[1]), int(j[2]), int(j[3]))
    for v in range(vertex_count):
        w = normalize4(weights_raw[v]) if weights_raw else (1.0, 0.0, 0.0, 0.0)
        buf += struct.pack("<ffff", *w)
    for idx in indices:
        buf += struct.pack("<H", idx)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_bytes(buf)
    print(f"Wrote {output_path} ({len(buf)} bytes, {vertex_count} verts, {len(indices)//3} tris, {len(bones)} bones)")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("Usage: python3 tools/convert_gltf_to_urr.py <input.glb|.gltf> <output.urr>")
        sys.exit(1)
    convert(Path(sys.argv[1]), Path(sys.argv[2]))
