package com.example.game.gl

import com.example.game.world.PureMeshData
import com.example.game.world.SceneryKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared reusable library of sculpted procedural environment meshes (trees, sakura crowns,
 * palms, flowers, ferns, mushrooms, rocks, crystals, ice spires, rose arches, fences,
 * torii gates, pagodas, sandstone domes, obelisks, coral reefs, star ornaments, stadium
 * stands, banners, lamp posts, clouds, mountain peaks, and floating crags).
 *
 * Pure-JVM builders are exposed publicly so unit tests can verify ES 2.0 index bounds and
 * normal integrity without an OpenGL context.
 */
object EnvironmentAssetFactory {

  private fun appendTri(
    list: PrimitiveFloatList,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    shade1: Float = 1f, shade2: Float = 1f, shade3: Float = 1f
  ) {
    val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
    val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
    var nx = uy * vz - uz * vy
    var ny = uz * vx - ux * vz
    var nz = ux * vy - uy * vx
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
    nx /= len; ny /= len; nz /= len
    list.addVertex(x1, y1, z1, nx, ny, nz, shade1, shade1, shade1)
    list.addVertex(x2, y2, z2, nx, ny, nz, shade2, shade2, shade2)
    list.addVertex(x3, y3, z3, nx, ny, nz, shade3, shade3, shade3)
  }

  private fun appendLoftRing(
    data: PrimitiveFloatList,
    rings: Array<FloatArray>, // each: [cy, rx, rz, shade]
    slices: Int,
    twistPerRing: Float = 0f
  ) {
    for (ri in 0 until rings.size - 1) {
      val r0 = rings[ri]; val r1 = rings[ri + 1]
      val tw0 = ri * twistPerRing; val tw1 = (ri + 1) * twistPerRing
      for (si in 0 until slices) {
        val a0 = (si.toFloat() / slices * 2f * PI.toFloat())
        val a1 = ((si + 1).toFloat() / slices * 2f * PI.toFloat())
        val x00 = cos(a0 + tw0) * r0[1]; val z00 = sin(a0 + tw0) * r0[2]
        val x01 = cos(a1 + tw0) * r0[1]; val z01 = sin(a1 + tw0) * r0[2]
        val x10 = cos(a0 + tw1) * r1[1]; val z10 = sin(a0 + tw1) * r1[2]
        val x11 = cos(a1 + tw1) * r1[1]; val z11 = sin(a1 + tw1) * r1[2]
        appendTri(data, x00, r0[0], z00, x10, r1[0], z10, x11, r1[0], z11, r0[3], r1[3], r1[3])
        appendTri(data, x00, r0[0], z00, x11, r1[0], z11, x01, r0[0], z01, r0[3], r1[3], r0[3])
      }
    }
  }

  fun buildTreeTrunkData(): PureMeshData {
    val d = PrimitiveFloatList(512)
    appendLoftRing(
      d,
      arrayOf(
        floatArrayOf(0.0f, 0.72f, 0.72f, 0.78f),
        floatArrayOf(0.9f, 0.48f, 0.48f, 0.90f),
        floatArrayOf(2.6f, 0.36f, 0.36f, 1.00f),
        floatArrayOf(4.2f, 0.24f, 0.24f, 1.05f)
      ),
      slices = 7, twistPerRing = 0.14f
    )
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildBroadleafCanopyData(): PureMeshData {
    val d = PrimitiveFloatList(1024)
    val lobes = arrayOf(
      floatArrayOf(0f, 0.0f, 0f, 2.15f, 1.55f),
      floatArrayOf(-1.1f, -0.25f, 0.6f, 1.35f, 1.05f),
      floatArrayOf(1.1f, -0.20f, -0.5f, 1.40f, 1.05f),
      floatArrayOf(0.2f, 0.95f, 0.2f, 1.35f, 1.00f)
    )
    for (lb in lobes) {
      val cx = lb[0]; val cy = lb[1]; val cz = lb[2]; val rad = lb[3]; val h = lb[4]
      val rings = arrayOf(
        floatArrayOf(cy - h * 0.55f, rad * 0.35f, rad * 0.35f, 0.74f),
        floatArrayOf(cy - h * 0.12f, rad * 0.96f, rad * 0.92f, 0.92f),
        floatArrayOf(cy + h * 0.38f, rad * 0.80f, rad * 0.84f, 1.04f),
        floatArrayOf(cy + h * 0.78f, rad * 0.22f, rad * 0.22f, 1.12f)
      )
      val tmp = PrimitiveFloatList(256)
      appendLoftRing(tmp, rings, slices = 7, twistPerRing = 0.22f)
      val arr = tmp.toFloatArray()
      var i = 0
      while (i + 8 < arr.size) {
        d.addVertex(arr[i] + cx, arr[i + 1], arr[i + 2] + cz, arr[i + 3], arr[i + 4], arr[i + 5], arr[i + 6], arr[i + 7], arr[i + 8])
        i += 9
      }
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildPineCanopyData(): PureMeshData {
    val d = PrimitiveFloatList(1024)
    val tiers = arrayOf(
      floatArrayOf(0.0f, 2.7f, 2.8f),
      floatArrayOf(2.0f, 2.15f, 2.5f),
      floatArrayOf(3.8f, 1.48f, 2.2f)
    )
    for (t in tiers) {
      val by = t[0]; val r = t[1]; val h = t[2]
      appendLoftRing(
        d,
        arrayOf(
          floatArrayOf(by, r, r, 0.76f),
          floatArrayOf(by + h * 0.55f, r * 0.52f, r * 0.52f, 0.96f),
          floatArrayOf(by + h, 0.08f, 0.08f, 1.12f)
        ),
        slices = 7, twistPerRing = 0.18f
      )
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildSakuraCanopyData(): PureMeshData {
    val d = PrimitiveFloatList(1024)
    val clusters = arrayOf(
      floatArrayOf(0f, 0.2f, 0f, 2.8f, 1.1f),
      floatArrayOf(-1.6f, 0.0f, 0.5f, 1.9f, 0.9f),
      floatArrayOf(1.6f, 0.1f, -0.4f, 1.85f, 0.9f),
      floatArrayOf(0.1f, 0.9f, 0.2f, 1.6f, 0.85f)
    )
    for (c in clusters) {
      val tmp = PrimitiveFloatList(256)
      appendLoftRing(
        tmp,
        arrayOf(
          floatArrayOf(c[1] - c[4] * 0.45f, c[3] * 0.48f, c[3] * 0.42f, 0.88f),
          floatArrayOf(c[1], c[3], c[3] * 0.88f, 1.00f),
          floatArrayOf(c[1] + c[4] * 0.55f, c[3] * 0.62f, c[3] * 0.58f, 1.08f),
          floatArrayOf(c[1] + c[4] * 0.85f, 0.15f, 0.15f, 1.12f)
        ),
        slices = 7
      )
      val arr = tmp.toFloatArray()
      var i = 0
      while (i + 8 < arr.size) {
        d.addVertex(arr[i] + c[0], arr[i + 1], arr[i + 2] + c[2], arr[i + 3], arr[i + 4], arr[i + 5], arr[i + 6], arr[i + 7], arr[i + 8])
        i += 9
      }
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildPalmCrownData(): PureMeshData {
    val d = PrimitiveFloatList(512)
    val frondCount = 6
    for (i in 0 until frondCount) {
      val a = (i.toFloat() / frondCount) * 2f * PI.toFloat()
      val ca = cos(a); val sa = sin(a)
      val px = -sa * 0.45f; val pz = ca * 0.45f
      val mx = ca * 1.4f; val mz = sa * 1.4f
      val ex = ca * 2.9f; val ez = sa * 2.9f
      appendTri(d, 0f, 0.1f, 0f, mx + px, 0.65f, mz + pz, mx - px, 0.65f, mz - pz, 0.90f, 1.04f, 1.04f)
      appendTri(d, mx + px, 0.65f, mz + pz, ex, -0.55f, ez, mx - px, 0.65f, mz - pz, 1.04f, 0.82f, 1.04f)
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildCrystalClusterData(): PureMeshData {
    val d = PrimitiveFloatList(768)
    val spires = arrayOf(
      floatArrayOf(0f, 0f, 0.55f, 3.4f, 0f),
      floatArrayOf(-0.6f, 0.15f, 0.35f, 2.3f, 0.35f),
      floatArrayOf(0.58f, -0.18f, 0.38f, 2.6f, -0.28f)
    )
    for (sp in spires) {
      val ox = sp[0]; val oz = sp[1]; val r = sp[2]; val h = sp[3]; val tilt = sp[4]
      val tipX = ox + sin(tilt) * h
      val tipY = cos(tilt) * h
      val slices = 5
      for (i in 0 until slices) {
        val a0 = i.toFloat() / slices * 2f * PI.toFloat()
        val a1 = (i + 1).toFloat() / slices * 2f * PI.toFloat()
        val bx0 = ox + cos(a0) * r; val bz0 = oz + sin(a0) * r
        val bx1 = ox + cos(a1) * r; val bz1 = oz + sin(a1) * r
        appendTri(d, bx0, 0f, bz0, bx1, 0f, bz1, tipX, tipY, oz, 0.82f, 0.82f, 1.15f)
      }
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildRockBoulderData(): PureMeshData {
    val d = PrimitiveFloatList(512)
    appendLoftRing(
      d,
      arrayOf(
        floatArrayOf(-0.2f, 1.25f, 1.10f, 0.72f),
        floatArrayOf(0.55f, 1.40f, 1.18f, 0.94f),
        floatArrayOf(1.25f, 0.95f, 0.84f, 1.05f),
        floatArrayOf(1.65f, 0.25f, 0.22f, 1.10f)
      ),
      slices = 6, twistPerRing = 0.45f
    )
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildFlowerClusterData(): PureMeshData {
    val d = PrimitiveFloatList(512)
    val blossoms = arrayOf(
      floatArrayOf(0f, 0.35f, 0f, 0.48f),
      floatArrayOf(-0.55f, 0.25f, 0.32f, 0.40f),
      floatArrayOf(0.52f, 0.28f, -0.28f, 0.42f),
      floatArrayOf(0.08f, 0.22f, 0.56f, 0.36f)
    )
    for (bl in blossoms) {
      val cx = bl[0]; val cy = bl[1]; val cz = bl[2]; val r = bl[3]
      for (p in 0 until 5) {
        val a0 = p.toFloat() / 5f * 2f * PI.toFloat()
        val a1 = (p + 1).toFloat() / 5f * 2f * PI.toFloat()
        appendTri(d, cx, cy, cz, cx + cos(a0) * r, cy + 0.08f, cz + sin(a0) * r, cx + cos(a1) * r, cy + 0.08f, cz + sin(a1) * r, 1.1f, 0.96f, 0.96f)
      }
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildGrassTuftData(): PureMeshData {
    val d = PrimitiveFloatList(256)
    for (i in 0 until 5) {
      val a = i.toFloat() / 5f * 2f * PI.toFloat()
      val ca = cos(a); val sa = sin(a)
      val sx = -sa * 0.16f; val sz = ca * 0.16f
      appendTri(d, -sx, 0f, -sz, sx, 0f, sz, ca * 0.42f, 0.95f + (i % 2) * 0.25f, sa * 0.42f, 0.78f, 0.78f, 1.08f)
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildMushroomCapData(): PureMeshData {
    val d = PrimitiveFloatList(384)
    appendLoftRing(
      d,
      arrayOf(
        floatArrayOf(0.0f, 1.05f, 1.05f, 0.85f),
        floatArrayOf(0.45f, 0.92f, 0.92f, 1.00f),
        floatArrayOf(0.85f, 0.45f, 0.45f, 1.08f),
        floatArrayOf(0.98f, 0.08f, 0.08f, 1.12f)
      ),
      slices = 8
    )
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildDomeTempleData(): PureMeshData {
    val d = PrimitiveFloatList(768)
    appendLoftRing(
      d,
      arrayOf(
        floatArrayOf(0.0f, 3.6f, 3.6f, 0.82f),
        floatArrayOf(3.8f, 3.5f, 3.5f, 0.96f),
        floatArrayOf(4.2f, 3.8f, 3.8f, 1.02f),
        floatArrayOf(5.8f, 3.1f, 3.1f, 1.06f),
        floatArrayOf(7.2f, 1.7f, 1.7f, 1.10f),
        floatArrayOf(8.8f, 0.14f, 0.14f, 1.15f)
      ),
      slices = 8
    )
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildPagodaTierData(): PureMeshData {
    val d = PrimitiveFloatList(512)
    appendLoftRing(
      d,
      arrayOf(
        floatArrayOf(0.0f, 4.6f, 4.6f, 0.86f),
        floatArrayOf(0.7f, 3.2f, 3.2f, 1.00f),
        floatArrayOf(2.4f, 2.2f, 2.2f, 1.04f),
        floatArrayOf(3.0f, 3.6f, 3.6f, 0.94f),
        floatArrayOf(3.7f, 1.6f, 1.6f, 1.08f)
      ),
      slices = 4, twistPerRing = 0f
    )
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildCloudFormationData(): PureMeshData {
    val d = PrimitiveFloatList(768)
    val puffs = arrayOf(
      floatArrayOf(0f, 0f, 0f, 3.6f, 1.6f),
      floatArrayOf(-2.8f, -0.3f, 0.6f, 2.6f, 1.3f),
      floatArrayOf(2.8f, -0.2f, -0.5f, 2.7f, 1.35f),
      floatArrayOf(0.4f, 0.8f, -0.2f, 2.4f, 1.2f)
    )
    for (p in puffs) {
      val tmp = PrimitiveFloatList(256)
      appendLoftRing(
        tmp,
        arrayOf(
          floatArrayOf(p[1] - p[4] * 0.5f, p[3] * 0.65f, p[3] * 0.60f, 0.86f),
          floatArrayOf(p[1], p[3], p[3] * 0.86f, 1.00f),
          floatArrayOf(p[1] + p[4] * 0.62f, p[3] * 0.55f, p[3] * 0.50f, 1.08f),
          floatArrayOf(p[1] + p[4] * 0.92f, 0.18f, 0.18f, 1.12f)
        ),
        slices = 7
      )
      val arr = tmp.toFloatArray()
      var i = 0
      while (i + 8 < arr.size) {
        d.addVertex(arr[i] + p[0], arr[i + 1], arr[i + 2] + p[2], arr[i + 3], arr[i + 4], arr[i + 5], arr[i + 6], arr[i + 7], arr[i + 8])
        i += 9
      }
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildStarOrnamentData(): PureMeshData {
    val d = PrimitiveFloatList(256)
    val pts = 8
    for (i in 0 until pts) {
      val a0 = i.toFloat() / pts * 2f * PI.toFloat()
      val a1 = (i + 1).toFloat() / pts * 2f * PI.toFloat()
      val r0 = if (i % 2 == 0) 1.25f else 0.48f
      val r1 = if ((i + 1) % 2 == 0) 1.25f else 0.48f
      appendTri(d, 0f, 0f, 0.34f, cos(a0) * r0, sin(a0) * r0, 0f, cos(a1) * r1, sin(a1) * r1, 0f, 1.15f, 1.0f, 1.0f)
      appendTri(d, 0f, 0f, -0.34f, cos(a1) * r1, sin(a1) * r1, 0f, cos(a0) * r0, sin(a0) * r0, 0f, 0.9f, 0.95f, 0.95f)
    }
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  fun buildBannerFlagData(): PureMeshData {
    val d = PrimitiveFloatList(128)
    // Hanging pennant pointing along +Z
    appendTri(d, 0f, 0.65f, 0f, 0f, -0.65f, 0f, 0f, 0.1f, 2.2f, 1.05f, 0.92f, 1.0f)
    appendTri(d, 0f, -0.65f, 0f, 0f, 0.65f, 0f, 0f, 0.1f, 2.2f, 0.92f, 1.05f, 1.0f)
    val verts = d.toFloatArray()
    return PureMeshData(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }

  // Lazy cached GPU Mesh3Ds (reused safely across all 10 tracks; re-uploaded automatically on EGL context recreation)
  val treeTrunk: Mesh3D by lazy { buildTreeTrunkData().toMesh3D() }
  val broadleafCanopy: Mesh3D by lazy { buildBroadleafCanopyData().toMesh3D() }
  val pineCanopy: Mesh3D by lazy { buildPineCanopyData().toMesh3D() }
  val sakuraCanopy: Mesh3D by lazy { buildSakuraCanopyData().toMesh3D() }
  val palmCrown: Mesh3D by lazy { buildPalmCrownData().toMesh3D() }
  val crystalCluster: Mesh3D by lazy { buildCrystalClusterData().toMesh3D() }
  val rockBoulder: Mesh3D by lazy { buildRockBoulderData().toMesh3D() }
  val flowerCluster: Mesh3D by lazy { buildFlowerClusterData().toMesh3D() }
  val grassTuft: Mesh3D by lazy { buildGrassTuftData().toMesh3D() }
  val mushroomCap: Mesh3D by lazy { buildMushroomCapData().toMesh3D() }
  val domeTemple: Mesh3D by lazy { buildDomeTempleData().toMesh3D() }
  val pagodaTier: Mesh3D by lazy { buildPagodaTierData().toMesh3D() }
  val cloudFormation: Mesh3D by lazy { buildCloudFormationData().toMesh3D() }
  val starOrnament: Mesh3D by lazy { buildStarOrnamentData().toMesh3D() }
  val bannerFlag: Mesh3D by lazy { buildBannerFlagData().toMesh3D() }

  fun meshFor(kind: SceneryKind): Mesh3D = when (kind) {
    SceneryKind.TREE_TRUNK, SceneryKind.MUSHROOM_STEM -> treeTrunk
    SceneryKind.TREE_BROADLEAF, SceneryKind.BUSH -> broadleafCanopy
    SceneryKind.TREE_PINE -> pineCanopy
    SceneryKind.TREE_SAKURA -> sakuraCanopy
    SceneryKind.TREE_PALM, SceneryKind.FERN -> palmCrown
    SceneryKind.FLOWER_CLUSTER -> flowerCluster
    SceneryKind.MUSHROOM_CAP -> mushroomCap
    SceneryKind.ROCK, SceneryKind.ISLAND_CRAG -> rockBoulder
    SceneryKind.CRYSTAL_SPIRE, SceneryKind.ICE_SPIRE, SceneryKind.CORAL_REEF -> crystalCluster
    SceneryKind.GRASS_CLUSTER -> grassTuft
    SceneryKind.DOME_TEMPLE -> domeTemple
    SceneryKind.PAGODA_TIER -> pagodaTier
    SceneryKind.CLOUD_PUFF -> cloudFormation
    SceneryKind.STAR_PLATFORM -> starOrnament
    SceneryKind.FENCE_POST, SceneryKind.BANNER_POLE, SceneryKind.LIGHT_LAMP -> SharedMeshes.lowCylinder
    SceneryKind.FENCE_RAIL, SceneryKind.BRIDGE_ARCH, SceneryKind.SPECTATOR_STAND -> SharedMeshes.unitBox
    SceneryKind.ROSE_ARCH, SceneryKind.TORII_GATE -> SharedMeshes.torusHalf
    SceneryKind.OBELISK, SceneryKind.PYRAMID, SceneryKind.MOUNTAIN_PEAK -> SharedMeshes.lowCone
    SceneryKind.PALACE_TOWER -> SharedMeshes.cylinder
  }

  /**
   * Releases shared environment GPU buffers (call only when tearing down the GL renderer).
   */
  fun disposeAll() {
    treeTrunk.dispose()
    broadleafCanopy.dispose()
    pineCanopy.dispose()
    sakuraCanopy.dispose()
    palmCrown.dispose()
    crystalCluster.dispose()
    rockBoulder.dispose()
    flowerCluster.dispose()
    grassTuft.dispose()
    mushroomCap.dispose()
    domeTemple.dispose()
    pagodaTier.dispose()
    cloudFormation.dispose()
    starOrnament.dispose()
    bannerFlag.dispose()
  }
}
