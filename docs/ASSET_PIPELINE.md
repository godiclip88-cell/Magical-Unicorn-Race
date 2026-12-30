# Unicorn Royal Racing — Offline 3D Character Asset Pipeline (Phase 3)

> **Current Status:** No external binary `.glb` or `.urr` character models are currently bundled under `app/src/main/assets/models/`. At runtime, `CharacterAssetRepository` checks for optional `.urr` files and automatically falls back to the sculpted procedural character geometry (`CharacterMeshFactory` + `RiggedCharacterRenderer`) driven by the canonical 34-bone `UnicornRig`.

---

## 1. Pipeline Overview

```
Blender (Authoring & Rigging)
   │  Export glTF 2.0 Binary (.glb, triangulated, Y-up, +Z forward)
   ▼
tools/convert_gltf_to_urr.py  (Python 3 stdlib only, zero external deps)
   │  Validates ES 2.0 limits, topological bones, normalized weights
   ▼
app/src/main/assets/models/{unicorn,rider}.urr   (URR1 little-endian binary)
   │  Loaded & strictly validated at runtime by CharacterAssetRepository
   ▼
CpuSkinningBuffer + RenderContext.drawSkinned()  (OpenGL ES 2.0)
```

---

## 2. Canonical 34-Bone Hierarchy (`UnicornRig`)

All authored skins MUST export bones in **topological order** (`parentIndex < index`) using these exact lowercase names:

| Index | Bone Name | Parent | Purpose |
|---:|---|---|---|
| 0 | `root` | -1 | Ground origin |
| 1 | `pelvis` | `root` | Center of mass / torso root |
| 2 | `spine_mid` | `pelvis` | Saddle & rider attachment |
| 3 | `chest` | `spine_mid` | Front legs, wings, neck |
| 4 | `neck_base` | `chest` | Lower neck |
| 5 | `neck_mid` | `neck_base` | Upper neck & mane |
| 6 | `head` | `neck_mid` | Skull, muzzle, horn, bridle |
| 7–8 | `ear_l`, `ear_r` | `head` | Independent ear twitch |
| 9 | `mane_root` | `neck_mid` | Flowing mane secondary sway |
| 10–11 | `tail_base`, `tail_mid` | `pelvis` / `tail_base` | S-curve tail motion |
| 12–14 | `leg_fl_upper`, `leg_fl_lower`, `leg_fl_hoof` | chain from `chest` | Front left leg |
| 15–17 | `leg_fr_upper`, `leg_fr_lower`, `leg_fr_hoof` | chain from `chest` | Front right leg |
| 18–20 | `leg_bl_upper`, `leg_bl_lower`, `leg_bl_hoof` | chain from `pelvis` | Back left leg |
| 21–23 | `leg_br_upper`, `leg_br_lower`, `leg_br_hoof` | chain from `pelvis` | Back right leg |
| 24–25 | `wing_l_root`, `wing_l_tip` | `chest` / `wing_l_root` | Left wing articulation |
| 26–27 | `wing_r_root`, `wing_r_tip` | `chest` / `wing_r_root` | Right wing articulation |
| 28 | `rider_pelvis` | `spine_mid` | Rider seat / skirt / boots |
| 29 | `rider_torso` | `rider_pelvis` | Bodice lean |
| 30 | `rider_head` | `rider_torso` | Head stabilization & crown |
| 31–32 | `rider_arm_l`, `rider_arm_r` | `rider_torso` | Reins posture |
| 33 | `rider_cape` | `rider_torso` | Billowing cape |

---

## 3. OpenGL ES 2.0 & Memory Budgets (~3 GB RAM Target)

- **Index type:** `GL_UNSIGNED_SHORT` (strictly `<= 65,535` vertices per `.urr` mesh).
- **Recommended character triangle budget:**
  - `unicorn.urr`: 3,500–6,500 triangles (LOD0), ~2,000 triangles (LOD1 optional).
  - `rider.urr`: 2,000–4,000 triangles.
- **Bone influences per vertex:** Exactly 4 slots (`JOINTS_0`, `WEIGHTS_0`), normalized so weights sum to `1.0 ± 0.05`.
- **Max bones per skin:** 64 (`UnicornRig` uses 34).
- **Skinning path:** CPU linear-blend skinning (`CpuSkinningBuffer`) into an interleaved 9-float ES 2.0 buffer (`x, y, z, nx, ny, nz, r, g, b`) to guarantee driver safety across low-end ES 2.0 GPUs without vertex shader uniform-limit failures.
- **Materials & Customization:** Vertex colors and `UrrMaterial` entries work alongside `UnicornCustomization` / `RiderCustomization` tint overrides via `uTintColor`.

---

## 4. Converting an Exported Asset

```bash
python3 tools/convert_gltf_to_urr.py path/to/unicorn.glb app/src/main/assets/models/unicorn.urr
python3 tools/convert_gltf_to_urr.py path/to/rider.glb   app/src/main/assets/models/rider.urr
```

If either file is missing, truncated, uses an unsupported magic/version, violates ES 2.0 index limits, contains non-finite coordinates, or has unnormalized bone weights, `UrrAssetFormat.decode()` rejects it cleanly and `RiggedCharacterRenderer` automatically renders the sculpted procedural character fallback.

---

## 5. Binary Format Summary (`URR1`, Little-Endian)

1. Header: `magic[4]="URR1"`, `version(1)`, `vertexCount`, `indexCount`, `boneCount`, `materialCount`, `flags`.
2. Bounds: `minXYZ`, `maxXYZ` (6 floats).
3. Materials: `name (uint16 len + UTF-8)`, `baseColorHex`, `roughness`, `metalness`, `materialKindIndex`.
4. Bones: `index`, `name`, `parentIndex`, `tx/ty/tz`, `rx/ry/rz` (deg), `sx/sy/sz`.
5. Mesh Arrays: `positions (3f)`, `normals (3f)`, `colors (3f)`, `boneIndices (4x uint16)`, `boneWeights (4f)`, `indices (uint16)`.
