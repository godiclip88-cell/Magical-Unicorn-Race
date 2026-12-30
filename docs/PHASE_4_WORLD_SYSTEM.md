# Phase 4 — Immersive 3D World & Racing Environment System

## 1. Architecture Overview

Phase 4 replaces the single-class track builder with a modular, OpenGL ES 2.0-native environment pipeline integrated across every mode (Menu, Track Selection, Character Studio, Quick Race, Tournament, Elimination Championship, and Race Finish).

```
com.example.game.world (pure JVM, zero OpenGL imports — unit testable)
├── EnvironmentDefinition.kt   10 biome configs (lighting, atmosphere, surface, scenery, spline, showcase)
├── EnvironmentLodManager.kt   LOW/MEDIUM/HIGH/ULTRA budgets, LOD tiers, frustum check, deterministic seed
├── EnvironmentObject.kt       Scenery enums, animated prop descriptors, material-grouped batch wrapper
├── TrackGeometryBuilder.kt    PureMeshData (ES 2.0 uint16 validator), TrackSpline, multi-strip track mesh
└── TerrainMeshFactory.kt      Corridor-carved rolling terrain, water plane, 360° horizon silhouette ring

com.example.game.gl (OpenGL ES 2.0 renderer & asset layer)
├── EnvironmentAssetFactory.kt Pure-JVM sculpted geometry builders + lazy-cached shared Mesh3D library
├── EnvironmentLighting.kt     Applies hemisphere ambient, sun, rim, fog, warmth, and saturation uniforms
├── SkyRenderer.kt             3-stop gradient sky dome, sun disc + halo, drifting clouds, optional stars
├── EnvironmentAnimationSystem.kt Zero-alloc time-based updates (butterflies, arches, crystals, clouds, banners, stars)
├── EnvironmentSceneryBuilder.kt  Deterministic biome-specific scenery population + 10 hero landmarks
├── WorldRenderer3D.kt         11-layer race world pass + safe disposal
└── EnvironmentManager.kt      Track caching/reuse, themed showcase backdrop, EGL context recovery
```

`TrackWorld3D.kt` remains intact so its shared gameplay data classes (`SplineFrame`, `TrackCoin`, `TrackBoostPad`, `TrackObstacle`) retain 100% compatibility.

## 2. Ten Distinct Environment Definitions

| Track ID | Biome | Track Surface | Hero Landmark | Gate Style | Key Props & Atmosphere |
|---|---|---|---|---|---|
| `royal_garden` | `ROYAL_GARDEN` | Stone & petal lane | Royal Castle | Rose Arch | Broadleaf trees, grass tufts, flower beds, fences, bridges, butterflies |
| `rainbow_kingdom` | `RAINBOW_KINGDOM` | 5-lane rainbow prism | Prism Citadel | Rainbow Arch | Prismatic crystal spires, pastel towers, pulsing crystals, rainbow arches |
| `cloud_palace` | `CLOUD_PALACE` | Elevated marble skyway | Sky Palace | Cloud Arch | Layered cloud banks, floating islands, sunlit sky rays |
| `enchanted_forest` | `ENCHANTED_FOREST` | Mossy woodland path | Sanctuary Keep | Woodland Arch | Pine & broadleaf trees, glowing mushrooms, boulders, dappled canopy |
| `golden_desert` | `GOLDEN_DESERT` | Sandstone royal road | Sun Temple | Desert Pylon | Pyramids, oasis palms, domed pavilions, waving banners |
| `crystal_ice` | `CRYSTAL_ICE` | Glinted frost lane | Ice Citadel | Ice Arch | Ice spires, crystalline clusters, shimmering sky stars |
| `crystal_ocean` | `CRYSTAL_OCEAN` | Coastal aquamarine causeway | Coral Palace | Coral Arch | Animated translucent water plane, crags, coral arches, glowing crystals |
| `sakura_kingdom` | `SAKURA_KINGDOM` | Blossom stone road | Sakura Pagoda | Torii Gate | Cherry blossom canopies, vermilion torii gates, pagodas, drifting petals |
| `celestial_kingdom` | `CELESTIAL_KINGDOM` | Star bridge | Astral Observatory | Star Arch | Orbiting stars, floating islands, twilight sky dome with starfield |
| `royal_grand_arena` | `ROYAL_GRAND_ARENA` | Striped arena turf | Grand Colosseum | Arena Arch | Tiered spectator stands, royal awnings, banners, bowl terrain |

## 3. Track Geometry & Gameplay Compatibility

- Playable width is strictly preserved at `halfWidth = 7.6f` (lanes `[-4.4, 0, 4.4]`).
- Orientation strictly follows `-Z`, starting at `z = 0` and ending at `z = -length`.
- Checkpoints remain at `[0.33, 0.66]`.
- `TrackGeometryBuilder` emits a 12-column indexed cross-section (`GL_UNSIGNED_SHORT`, strictly `<= 65535` vertices) with subtle center guidance striping, raised beveled curbs, and a solid underside embankment skirt.
- Arched gates and decorative spans scale vertically to clear flying unicorns comfortably.

## 4. Scenery Asset Pipeline

All environment meshes are generated procedurally via `EnvironmentAssetFactory` pure-JVM builders and cached as shared `Mesh3D` VBO/EBO resources.

> **Honest disclosure**: No external `.obj`/`.gltf`/`.urr` 3D environment models are currently bundled under `app/src/main/assets/`. External authored assets can be plugged into `EnvironmentAssetFactory` in a future phase without changing `WorldRenderer3D` or `EnvironmentManager`.

## 5. Performance Optimizations (~3 GB RAM Target)

- **Material-grouped batching**: Static scenery is merged into one VBO per `MaterialKind` via `EnvironmentObjectBatch`, collapsing hundreds of foreground/midground props into only a handful of draw calls.
- **Distance & track-window culling**: Animated landmarks, collectibles, boost pads, and obstacles only draw inside `[playerDist - visibleBehind, playerDist + visibleAhead]`.
- **Quality tiers** (`EnvironmentLodManager`):
  - `LOW` (30 FPS pacing): `batchSteps = 64`, `terrain = 48×6`, `trackSamples = 210`, `visibleAhead = 190m`, no shadows/volumetrics/water shimmer/post-FX.
  - `MEDIUM`: `batchSteps = 104`, `terrain = 72×8`, `trackSamples = 300`, `visibleAhead = 250m`, shadows + 2 volumetric beams.
  - `HIGH`: `batchSteps = 148`, `terrain = 96×10`, `trackSamples = 420`, `visibleAhead = 320m`, shadows + 3 beams + post-FX.
  - `ULTRA`: `batchSteps = 192`, `terrain = 128×12`, `trackSamples = 480`, `visibleAhead = 390m`, shadows + 4 beams + post-FX.
- **Zero-allocation hot paths**: `MutableSplineFrame` and cached arrays avoid GC churn during `onDrawFrame`.

## 6. Lifecycle & EGL Context Recovery

- `EnvironmentManager.loadRaceEnvironment(...)` reuses GPU buffers when replaying the same track at the same quality tier (resetting only coin/pad flags).
- Switching tracks disposes the previous `WorldRenderer3D` cleanly on the GL thread before allocating the new one.
- `onSurfaceCreated(...)` calls `Mesh3D.onContextRecreated()` and `EnvironmentManager.onContextRecreated()` so all shared and showcase meshes re-upload cleanly after backgrounding or EGL context loss.

## 7. Known Limitations

1. **Volumetric light shafts** use additive translucent billboard quads (`RenderContext.drawVolumetricBeam`), not true ray-marched volumetric lighting.
2. **Water shimmer** uses a gentle sinusoidal mesh offset with translucent crystal shading, not planar or screen-space reflections.
3. **No bundled external environment models**: Scenery uses stylized procedural geometry.
4. **No hardware GPU profiling**: Because this build environment has no Android emulator or physical device, frame timing, memory footprint, shader visual calibration, and thermal behavior must still be validated on target devices.

## 8. Device Testing Checklist

- Verify all 10 tracks launch, render sky/terrain/track/scenery/hero landmark cleanly, and transition without stalls or GL errors.
- Confirm flying unicorns clear all rose, coral, torii, and rainbow arches without visual clipping.
- Confirm showcase backdrop updates immediately on Track Selection and carries into Menu and Character Studio.
- Test backgrounding and resuming mid-race to verify EGL context recovery.
- Profile FPS and RAM on a ~3 GB RAM device across `LOW`, `MEDIUM`, `HIGH`, and `ULTRA`.
