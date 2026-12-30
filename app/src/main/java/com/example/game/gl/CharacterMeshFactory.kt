package com.example.game.gl

import com.example.game.model.GraphicsQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM lofted cross-section ring specification used to sculpt organic anatomical
 * meshes (torso, arched neck, head/muzzle, limbs, hooves, wings, clothing, hair locks)
 * with smooth averaged vertex normals and ES 2.0 GL_UNSIGNED_SHORT indices.
 */
data class LoftRing(
  val cx: Float,
  val cy: Float,
  val cz: Float,
  val rx: Float,
  val ry: Float,
  val tiltXDeg: Float = 0f,
  val shade: Float = 1f,
  val twistZDeg: Float = 0f,
  val ridgeAmp: Float = 0f,
  val ridgeCount: Int = 0
)

/**
 * Pure-JVM indexed geometry container constructed without OpenGL calls so unit tests
 * can verify index bounds, normal lengths, and vertex integrity off-device.
 */
class SculptedMeshData(
  val vertices: FloatArray,
  val vertexCount: Int,
  val indices: ShortArray
) {
  fun toMesh3D(): Mesh3D = Mesh3D(vertices, vertexCount, indices)
}

/**
 * Quality-tiered cache of sculpted unicorn and rider Mesh3D assets.
 * Shared across all characters to minimize GPU memory footprint on ~3 GB RAM devices.
 */
class CharacterMeshSet(val tier: CharacterLodTier) {
  val unicornTorso: Mesh3D
  val unicornNeck: Mesh3D
  val unicornHead: Mesh3D
  val unicornMuzzleTip: Mesh3D
  val unicornEarOuter: Mesh3D
  val unicornEarInner: Mesh3D
  val unicornUpperLeg: Mesh3D
  val unicornLowerLeg: Mesh3D
  val unicornHoof: Mesh3D
  val unicornManeLock: Mesh3D
  val unicornTailPlume: Mesh3D

  val hornSpiral: Mesh3D
  val hornCrystal: Mesh3D
  val hornTwisted: Mesh3D
  val hornShort: Mesh3D

  val wingFeather: Mesh3D
  val wingButterflyUpper: Mesh3D
  val wingButterflyLower: Mesh3D
  val wingCrystalBlade: Mesh3D

  val saddlePad: Mesh3D
  val breastplate: Mesh3D

  val riderHead: Mesh3D
  val riderTorso: Mesh3D
  val riderSkirtGown: Mesh3D
  val riderSkirtTunic: Mesh3D
  val riderCape: Mesh3D
  val riderArm: Mesh3D
  val riderHand: Mesh3D
  val riderBoot: Mesh3D
  val riderHairCap: Mesh3D
  val riderHairLock: Mesh3D
  val riderPonytail: Mesh3D
  val riderCrown: Mesh3D
  val reinCurve: Mesh3D

  private val allMeshes: List<Mesh3D>

  init {
    val segs = tier.radialSegments
    val fineSegs = tier.fineSegments
    val bladeSegs = tier.bladeSegments

    unicornTorso = CharacterMeshFactory.buildUnicornTorso(segs).toMesh3D()
    unicornNeck = CharacterMeshFactory.buildUnicornNeck(segs).toMesh3D()
    unicornHead = CharacterMeshFactory.buildUnicornHead(segs).toMesh3D()
    unicornMuzzleTip = CharacterMeshFactory.buildUnicornMuzzleTip(fineSegs).toMesh3D()
    unicornEarOuter = CharacterMeshFactory.buildEar(bladeSegs, 1.0f).toMesh3D()
    unicornEarInner = CharacterMeshFactory.buildEar(bladeSegs, 0.62f).toMesh3D()
    unicornUpperLeg = CharacterMeshFactory.buildUpperLeg(fineSegs).toMesh3D()
    unicornLowerLeg = CharacterMeshFactory.buildLowerLeg(fineSegs).toMesh3D()
    unicornHoof = CharacterMeshFactory.buildHoof(fineSegs).toMesh3D()
    unicornManeLock = CharacterMeshFactory.buildFlowingLock(bladeSegs, length = 0.56f, radius = 0.14f, wave = 0.08f).toMesh3D()
    unicornTailPlume = CharacterMeshFactory.buildTailPlume(segs).toMesh3D()

    hornSpiral = CharacterMeshFactory.buildHorn(HornShape.SPIRAL, fineSegs).toMesh3D()
    hornCrystal = CharacterMeshFactory.buildHorn(HornShape.CRYSTAL, 6).toMesh3D()
    hornTwisted = CharacterMeshFactory.buildHorn(HornShape.TWISTED, fineSegs).toMesh3D()
    hornShort = CharacterMeshFactory.buildHorn(HornShape.SHORT, bladeSegs).toMesh3D()

    wingFeather = CharacterMeshFactory.buildWingFeather(bladeSegs).toMesh3D()
    wingButterflyUpper = CharacterMeshFactory.buildButterflyWing(bladeSegs, upper = true).toMesh3D()
    wingButterflyLower = CharacterMeshFactory.buildButterflyWing(bladeSegs, upper = false).toMesh3D()
    wingCrystalBlade = CharacterMeshFactory.buildCrystalWingBlade().toMesh3D()

    saddlePad = CharacterMeshFactory.buildSaddlePad(fineSegs).toMesh3D()
    breastplate = CharacterMeshFactory.buildBreastplate(fineSegs).toMesh3D()

    riderHead = CharacterMeshFactory.buildRiderHead(segs).toMesh3D()
    riderTorso = CharacterMeshFactory.buildRiderTorso(fineSegs).toMesh3D()
    riderSkirtGown = CharacterMeshFactory.buildSkirt(segs, flare = 0.68f, height = 0.56f, pleats = 8).toMesh3D()
    riderSkirtTunic = CharacterMeshFactory.buildSkirt(fineSegs, flare = 0.38f, height = 0.38f, pleats = 0).toMesh3D()
    riderCape = CharacterMeshFactory.buildRiderCape(tier.capeSegments).toMesh3D()
    riderArm = CharacterMeshFactory.buildRiderArm(bladeSegs).toMesh3D()
    riderHand = MeshFactory.createSphere(0.055f, if (tier == CharacterLodTier.LOW) 4 else 6, bladeSegs)
    riderBoot = CharacterMeshFactory.buildRiderBoot(bladeSegs).toMesh3D()
    riderHairCap = CharacterMeshFactory.buildRiderHairCap(segs).toMesh3D()
    riderHairLock = CharacterMeshFactory.buildFlowingLock(bladeSegs, length = 0.42f, radius = 0.11f, wave = 0.06f).toMesh3D()
    riderPonytail = CharacterMeshFactory.buildFlowingLock(fineSegs, length = 0.50f, radius = 0.12f, wave = 0.10f).toMesh3D()
    riderCrown = CharacterMeshFactory.buildCrown(fineSegs).toMesh3D()
    reinCurve = CharacterMeshFactory.buildReinCurve(tier.reinSegments).toMesh3D()

    allMeshes = listOf(
      unicornTorso, unicornNeck, unicornHead, unicornMuzzleTip, unicornEarOuter, unicornEarInner,
      unicornUpperLeg, unicornLowerLeg, unicornHoof, unicornManeLock, unicornTailPlume,
      hornSpiral, hornCrystal, hornTwisted, hornShort,
      wingFeather, wingButterflyUpper, wingButterflyLower, wingCrystalBlade,
      saddlePad, breastplate,
      riderHead, riderTorso, riderSkirtGown, riderSkirtTunic, riderCape,
      riderArm, riderHand, riderBoot, riderHairCap, riderHairLock, riderPonytail,
      riderCrown, reinCurve
    )
  }

  fun dispose() {
    for (m in allMeshes) {
      m.dispose()
    }
  }
}

enum class CharacterLodTier(
  val radialSegments: Int,
  val fineSegments: Int,
  val bladeSegments: Int,
  val capeSegments: Int,
  val reinSegments: Int,
  val maneLocks: Int,
  val featherCount: Int,
  val secondaryFeatherCount: Int
) {
  LOW(
    radialSegments = 8,
    fineSegments = 6,
    bladeSegments = 6,
    capeSegments = 5,
    reinSegments = 5,
    maneLocks = 4,
    featherCount = 4,
    secondaryFeatherCount = 0
  ),
  MEDIUM(
    radialSegments = 12,
    fineSegments = 8,
    bladeSegments = 7,
    capeSegments = 7,
    reinSegments = 7,
    maneLocks = 6,
    featherCount = 6,
    secondaryFeatherCount = 3
  ),
  HIGH(
    radialSegments = 16,
    fineSegments = 12,
    bladeSegments = 8,
    capeSegments = 9,
    reinSegments = 9,
    maneLocks = 8,
    featherCount = 8,
    secondaryFeatherCount = 5
  );

  companion object {
    fun fromQuality(quality: GraphicsQuality): CharacterLodTier = when (quality) {
      GraphicsQuality.LOW -> LOW
      GraphicsQuality.MEDIUM -> MEDIUM
      GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> HIGH
    }
  }
}

enum class HornShape { SPIRAL, CRYSTAL, TWISTED, SHORT }

/**
 * Pure-JVM factory constructing sculpted organic indexed meshes for unicorns and riders.
 * Uses averaged smooth vertex normals across loft rings and caps so specular highlights
 * wrap naturally instead of exposing cylinder/sphere primitives.
 */
object CharacterMeshFactory {
  private val cachedSets = HashMap<CharacterLodTier, CharacterMeshSet>()

  fun getSet(quality: GraphicsQuality): CharacterMeshSet {
    val tier = CharacterLodTier.fromQuality(quality)
    return synchronized(cachedSets) {
      cachedSets.getOrPut(tier) { CharacterMeshSet(tier) }
    }
  }

  fun disposeAll() {
    synchronized(cachedSets) {
      for (set in cachedSets.values) {
        set.dispose()
      }
      cachedSets.clear()
    }
  }

  /**
   * Lofts a sequence of elliptical/ridged cross-section rings along an arbitrary curve
   * (with X-pitch tilt, Z-twist, and optional helical ridge modulation).
   * Automatically computes smooth averaged vertex normals and indexed triangles.
   */
  fun buildLoftedMesh(
    rings: List<LoftRing>,
    radialSegs: Int,
    closeStartCap: Boolean = true,
    closeEndCap: Boolean = true,
    axisAlongY: Boolean = false
  ): SculptedMeshData {
    require(rings.size >= 2) { "Lofted mesh requires at least 2 rings" }
    require(radialSegs >= 3) { "radialSegs must be >= 3" }

    val stride = radialSegs + 1
    val capStartIdx = if (closeStartCap) rings.size * stride else -1
    val capEndIdx = if (closeEndCap) (if (closeStartCap) capStartIdx + 1 else rings.size * stride) else -1
    val totalVerts = rings.size * stride + (if (closeStartCap) 1 else 0) + (if (closeEndCap) 1 else 0)

    val positions = FloatArray(totalVerts * 3)
    val normals = FloatArray(totalVerts * 3)
    val shades = FloatArray(totalVerts)

    for (ri in rings.indices) {
      val ring = rings[ri]
      val tiltRad = ring.tiltXDeg * (PI.toFloat() / 180f)
      val twistRad = ring.twistZDeg * (PI.toFloat() / 180f)
      val ct = cos(tiltRad)
      val st = sin(tiltRad)

      for (si in 0..radialSegs) {
        val u = si.toFloat() / radialSegs
        val angle = (u * 2.0 * PI).toFloat() + twistRad
        val ridge = if (ring.ridgeCount > 0 && ring.ridgeAmp != 0f) {
          1f + sin(angle * ring.ridgeCount) * ring.ridgeAmp
        } else {
          1f
        }
        val lx = cos(angle) * ring.rx * ridge
        val ly = sin(angle) * ring.ry * ridge

        val px: Float
        val py: Float
        val pz: Float
        if (axisAlongY) {
          // Ring lies in local XZ plane rotated around X
          val rx = lx
          val ry = -ly * st
          val rz = ly * ct
          px = ring.cx + rx
          py = ring.cy + ry
          pz = ring.cz + rz
        } else {
          // Ring lies in local XY plane pitched around X
          val ry = ly * ct
          val rz = ly * st
          px = ring.cx + lx
          py = ring.cy + ry
          pz = ring.cz + rz
        }

        val vi = ri * stride + si
        val v3 = vi * 3
        positions[v3] = px
        positions[v3 + 1] = py
        positions[v3 + 2] = pz
        shades[vi] = ring.shade
      }
    }

    if (closeStartCap) {
      val r0 = rings.first()
      val v3 = capStartIdx * 3
      positions[v3] = r0.cx; positions[v3 + 1] = r0.cy; positions[v3 + 2] = r0.cz
      shades[capStartIdx] = r0.shade
    }
    if (closeEndCap) {
      val rn = rings.last()
      val v3 = capEndIdx * 3
      positions[v3] = rn.cx; positions[v3 + 1] = rn.cy; positions[v3 + 2] = rn.cz
      shades[capEndIdx] = rn.shade
    }

    val idxList = PrimitiveShortList(rings.size * radialSegs * 6 + radialSegs * 6)
    fun addTri(a: Int, b: Int, c: Int) {
      idxList.add(a.toShort())
      idxList.add(b.toShort())
      idxList.add(c.toShort())
    }

    for (ri in 0 until rings.size - 1) {
      val row0 = ri * stride
      val row1 = (ri + 1) * stride
      for (si in 0 until radialSegs) {
        val a = row0 + si
        val b = row0 + si + 1
        val c = row1 + si + 1
        val d = row1 + si
        if (axisAlongY) {
          addTri(a, d, c)
          addTri(a, c, b)
        } else {
          addTri(a, b, c)
          addTri(a, c, d)
        }
      }
    }

    if (closeStartCap) {
      for (si in 0 until radialSegs) {
        val a = si
        val b = si + 1
        if (axisAlongY) addTri(capStartIdx, a, b) else addTri(capStartIdx, b, a)
      }
    }
    if (closeEndCap) {
      val lastRow = (rings.size - 1) * stride
      for (si in 0 until radialSegs) {
        val a = lastRow + si
        val b = lastRow + si + 1
        if (axisAlongY) addTri(capEndIdx, b, a) else addTri(capEndIdx, a, b)
      }
    }

    val indices = idxList.toShortArray()

    // Accumulate area-weighted face normals for smooth organic shading
    var k = 0
    while (k + 2 < indices.size) {
      val i0 = (indices[k].toInt() and 0xFFFF) * 3
      val i1 = (indices[k + 1].toInt() and 0xFFFF) * 3
      val i2 = (indices[k + 2].toInt() and 0xFFFF) * 3
      val ux = positions[i1] - positions[i0]
      val uy = positions[i1 + 1] - positions[i0 + 1]
      val uz = positions[i1 + 2] - positions[i0 + 2]
      val vx = positions[i2] - positions[i0]
      val vy = positions[i2 + 1] - positions[i0 + 1]
      val vz = positions[i2 + 2] - positions[i0 + 2]
      val fnx = uy * vz - uz * vy
      val fny = uz * vx - ux * vz
      val fnz = ux * vy - uy * vx
      normals[i0] += fnx; normals[i0 + 1] += fny; normals[i0 + 2] += fnz
      normals[i1] += fnx; normals[i1 + 1] += fny; normals[i1 + 2] += fnz
      normals[i2] += fnx; normals[i2 + 1] += fny; normals[i2 + 2] += fnz
      k += 3
    }

    // Weld seam normals (si == 0 and si == radialSegs)
    for (ri in rings.indices) {
      val a3 = (ri * stride) * 3
      val b3 = (ri * stride + radialSegs) * 3
      val sx = normals[a3] + normals[b3]
      val sy = normals[a3 + 1] + normals[b3 + 1]
      val sz = normals[a3 + 2] + normals[b3 + 2]
      normals[a3] = sx; normals[a3 + 1] = sy; normals[a3 + 2] = sz
      normals[b3] = sx; normals[b3 + 1] = sy; normals[b3 + 2] = sz
    }

    val interleaved = FloatArray(totalVerts * Mesh3D.FLOATS_PER_VERTEX)
    for (v in 0 until totalVerts) {
      val v3 = v * 3
      val o = v * 9
      var nx = normals[v3]; var ny = normals[v3 + 1]; var nz = normals[v3 + 2]
      val len = sqrt(nx * nx + ny * ny + nz * nz)
      if (len > 1e-5f) {
        nx /= len; ny /= len; nz /= len
      } else {
        nx = 0f; ny = 1f; nz = 0f
      }
      val s = shades[v]
      interleaved[o] = positions[v3]
      interleaved[o + 1] = positions[v3 + 1]
      interleaved[o + 2] = positions[v3 + 2]
      interleaved[o + 3] = nx
      interleaved[o + 4] = ny
      interleaved[o + 5] = nz
      interleaved[o + 6] = s
      interleaved[o + 7] = s
      interleaved[o + 8] = s
    }

    return SculptedMeshData(interleaved, totalVerts, indices)
  }

  // ---- Unicorn sculpted anatomical geometry (aligned to UnicornRig bone local frames) ----

  fun buildUnicornTorso(segs: Int): SculptedMeshData {
    // Runs along Z in PELVIS space from rounded hindquarters (-0.96) to deep muscular chest (+0.78)
    val rings = listOf(
      LoftRing(0f, 0.04f, -0.96f, 0.08f, 0.10f, shade = 0.90f),
      LoftRing(0f, 0.07f, -0.80f, 0.34f, 0.38f, shade = 0.95f),
      LoftRing(0f, 0.09f, -0.56f, 0.44f, 0.48f, shade = 1.00f),
      LoftRing(0f, 0.05f, -0.26f, 0.42f, 0.46f, shade = 0.98f),
      LoftRing(0f, 0.01f, 0.04f, 0.38f, 0.41f, shade = 0.96f),
      LoftRing(0f, 0.05f, 0.34f, 0.43f, 0.48f, shade = 1.00f),
      LoftRing(0f, 0.10f, 0.58f, 0.41f, 0.50f, shade = 1.02f),
      LoftRing(0f, 0.08f, 0.76f, 0.24f, 0.30f, shade = 0.96f),
      LoftRing(0f, 0.07f, 0.84f, 0.06f, 0.08f, shade = 0.92f)
    )
    return buildLoftedMesh(rings, segs)
  }

  fun buildUnicornNeck(segs: Int): SculptedMeshData {
    // Arched muscular neck rooted at NECK_BASE (0,0,0) reaching smoothly to HEAD base
    val rings = listOf(
      LoftRing(0f, -0.06f, -0.04f, 0.29f, 0.32f, tiltXDeg = -20f, shade = 0.96f),
      LoftRing(0f, 0.14f, 0.06f, 0.26f, 0.29f, tiltXDeg = -24f, shade = 1.00f),
      LoftRing(0f, 0.36f, 0.16f, 0.23f, 0.25f, tiltXDeg = -28f, shade = 1.01f),
      LoftRing(0f, 0.58f, 0.28f, 0.19f, 0.21f, tiltXDeg = -32f, shade = 1.00f),
      LoftRing(0f, 0.78f, 0.39f, 0.16f, 0.18f, tiltXDeg = -36f, shade = 0.97f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildUnicornHead(segs: Int): SculptedMeshData {
    // Continuous equine head: rounded cranium -> cheekbones -> tapered nasal bridge -> soft muzzle
    val rings = listOf(
      LoftRing(0f, 0.06f, -0.26f, 0.08f, 0.08f, shade = 0.94f),
      LoftRing(0f, 0.06f, -0.14f, 0.21f, 0.22f, shade = 0.99f),
      LoftRing(0f, 0.04f, 0.04f, 0.23f, 0.25f, shade = 1.02f),
      LoftRing(0f, -0.01f, 0.20f, 0.17f, 0.20f, shade = 1.00f),
      LoftRing(0f, -0.07f, 0.36f, 0.135f, 0.145f, shade = 0.99f),
      LoftRing(0f, -0.11f, 0.48f, 0.115f, 0.115f, shade = 0.96f),
      LoftRing(0f, -0.12f, 0.54f, 0.055f, 0.05f, shade = 0.94f)
    )
    return buildLoftedMesh(rings, segs)
  }

  fun buildUnicornMuzzleTip(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, -0.10f, 0.41f, 0.12f, 0.11f, shade = 0.98f),
      LoftRing(0f, -0.12f, 0.50f, 0.115f, 0.11f, shade = 1.00f),
      LoftRing(0f, -0.125f, 0.56f, 0.065f, 0.06f, shade = 0.95f)
    )
    return buildLoftedMesh(rings, segs)
  }

  fun buildEar(segs: Int, scale: Float): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.0f, 0f, 0.07f * scale, 0.045f * scale, shade = 0.95f),
      LoftRing(0f, 0.10f * scale, 0.01f, 0.068f * scale, 0.036f * scale, shade = 1.00f),
      LoftRing(0f, 0.20f * scale, 0.02f, 0.042f * scale, 0.024f * scale, shade = 1.02f),
      LoftRing(0f, 0.26f * scale, 0.025f, 0.012f * scale, 0.010f * scale, shade = 1.03f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildUpperLeg(segs: Int): SculptedMeshData {
    // Extends from hip/shoulder (y=0) down to knee/hock (y=-0.52) with subtle muscular taper
    val rings = listOf(
      LoftRing(0f, 0.08f, 0f, 0.145f, 0.175f, shade = 0.98f),
      LoftRing(0f, -0.10f, 0.01f, 0.132f, 0.155f, shade = 1.00f),
      LoftRing(0f, -0.34f, 0.0f, 0.092f, 0.100f, shade = 0.97f),
      LoftRing(0f, -0.50f, 0.0f, 0.084f, 0.088f, shade = 0.95f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildLowerLeg(segs: Int): SculptedMeshData {
    // Cannon bone + subtle fetlock joint flare from knee (y=0) to hoof (y=-0.44)
    val rings = listOf(
      LoftRing(0f, 0.02f, 0f, 0.082f, 0.086f, shade = 0.98f),
      LoftRing(0f, -0.14f, 0f, 0.064f, 0.068f, shade = 0.99f),
      LoftRing(0f, -0.30f, -0.01f, 0.062f, 0.068f, shade = 0.98f),
      LoftRing(0f, -0.39f, 0.01f, 0.078f, 0.082f, shade = 0.96f),
      LoftRing(0f, -0.45f, 0.02f, 0.068f, 0.072f, shade = 0.94f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildHoof(segs: Int): SculptedMeshData {
    // Flared sloped golden hoof resting cleanly at y = -0.22 (meeting ground plane y = 0)
    val rings = listOf(
      LoftRing(0f, 0.02f, -0.01f, 0.066f, 0.070f, shade = 0.94f),
      LoftRing(0f, -0.09f, 0.015f, 0.082f, 0.092f, shade = 1.00f),
      LoftRing(0f, -0.21f, 0.03f, 0.098f, 0.112f, shade = 1.04f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildFlowingLock(segs: Int, length: Float, radius: Float, wave: Float): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0f, 0f, radius * 0.85f, radius * 0.65f, shade = 0.94f),
      LoftRing(0f, -length * 0.25f, -wave * 0.5f, radius * 1.05f, radius * 0.72f, shade = 1.00f),
      LoftRing(0f, -length * 0.58f, -wave * 1.4f, radius * 0.84f, radius * 0.56f, shade = 1.02f),
      LoftRing(0f, -length * 0.84f, -wave * 0.8f, radius * 0.48f, radius * 0.34f, shade = 0.98f),
      LoftRing(0f, -length, -wave * 1.8f, 0.018f, 0.014f, shade = 1.05f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildTailPlume(segs: Int): SculptedMeshData {
    // Lush sweeping S-curved tail plume anchored at TAIL_BASE / TAIL_MID
    val rings = listOf(
      LoftRing(0f, 0.02f, 0.0f, 0.11f, 0.11f, shade = 0.92f),
      LoftRing(0f, -0.14f, -0.12f, 0.22f, 0.19f, tiltXDeg = 22f, shade = 0.99f),
      LoftRing(0f, -0.34f, -0.26f, 0.28f, 0.22f, tiltXDeg = 32f, shade = 1.02f),
      LoftRing(0f, -0.58f, -0.36f, 0.22f, 0.18f, tiltXDeg = 18f, shade = 1.00f),
      LoftRing(0f, -0.82f, -0.46f, 0.12f, 0.10f, tiltXDeg = 24f, shade = 0.96f),
      LoftRing(0f, -0.98f, -0.58f, 0.025f, 0.025f, tiltXDeg = 30f, shade = 1.04f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildHorn(shape: HornShape, segs: Int): SculptedMeshData {
    val rings = when (shape) {
      HornShape.SPIRAL -> listOf(
        LoftRing(0f, 0.00f, 0f, 0.072f, 0.072f, twistZDeg = 0f, ridgeAmp = 0.16f, ridgeCount = 2, shade = 0.92f),
        LoftRing(0f, 0.14f, 0f, 0.058f, 0.058f, twistZDeg = 110f, ridgeAmp = 0.18f, ridgeCount = 2, shade = 0.98f),
        LoftRing(0f, 0.30f, 0f, 0.044f, 0.044f, twistZDeg = 220f, ridgeAmp = 0.18f, ridgeCount = 2, shade = 1.02f),
        LoftRing(0f, 0.46f, 0f, 0.028f, 0.028f, twistZDeg = 340f, ridgeAmp = 0.14f, ridgeCount = 2, shade = 1.05f),
        LoftRing(0f, 0.60f, 0f, 0.008f, 0.008f, twistZDeg = 460f, ridgeAmp = 0.0f, ridgeCount = 0, shade = 1.08f)
      )
      HornShape.CRYSTAL -> listOf(
        LoftRing(0f, 0.00f, 0f, 0.075f, 0.075f, shade = 0.95f),
        LoftRing(0f, 0.22f, 0f, 0.068f, 0.068f, shade = 1.05f),
        LoftRing(0f, 0.46f, 0f, 0.036f, 0.036f, shade = 1.08f),
        LoftRing(0f, 0.62f, 0f, 0.006f, 0.006f, shade = 1.12f)
      )
      HornShape.TWISTED -> listOf(
        LoftRing(0f, 0.00f, 0f, 0.080f, 0.080f, twistZDeg = 0f, ridgeAmp = 0.26f, ridgeCount = 3, shade = 0.92f),
        LoftRing(0f, 0.18f, 0f, 0.062f, 0.062f, twistZDeg = 140f, ridgeAmp = 0.28f, ridgeCount = 3, shade = 0.99f),
        LoftRing(0f, 0.36f, 0f, 0.042f, 0.042f, twistZDeg = 280f, ridgeAmp = 0.24f, ridgeCount = 3, shade = 1.04f),
        LoftRing(0f, 0.56f, 0f, 0.008f, 0.008f, twistZDeg = 420f, ridgeAmp = 0.0f, ridgeCount = 0, shade = 1.08f)
      )
      HornShape.SHORT -> listOf(
        LoftRing(0f, 0.00f, 0f, 0.068f, 0.068f, shade = 0.96f),
        LoftRing(0f, 0.16f, 0f, 0.044f, 0.044f, shade = 1.02f),
        LoftRing(0f, 0.32f, 0f, 0.008f, 0.008f, shade = 1.06f)
      )
    }
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildWingFeather(segs: Int): SculptedMeshData {
    // Contoured curved feather blade extending along +X (mirror scaled for left wing)
    val rings = listOf(
      LoftRing(0.00f, 0.00f, 0.00f, 0.032f, 0.022f, shade = 0.94f),
      LoftRing(0.00f, 0.18f, 0.01f, 0.095f, 0.020f, shade = 1.00f),
      LoftRing(0.00f, 0.42f, -0.02f, 0.118f, 0.018f, shade = 1.02f),
      LoftRing(0.00f, 0.68f, -0.06f, 0.082f, 0.014f, shade = 1.04f),
      LoftRing(0.00f, 0.86f, -0.10f, 0.024f, 0.009f, shade = 1.06f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildButterflyWing(segs: Int, upper: Boolean): SculptedMeshData {
    val span = if (upper) 1.05f else 0.72f
    val width = if (upper) 0.46f else 0.34f
    val rings = listOf(
      LoftRing(0f, 0.00f, 0.00f, 0.08f, 0.016f, shade = 0.96f),
      LoftRing(0f, span * 0.32f, 0.02f, width * 0.78f, 0.014f, shade = 1.02f),
      LoftRing(0f, span * 0.72f, -0.03f, width, 0.012f, shade = 1.05f),
      LoftRing(0f, span, -0.06f, width * 0.42f, 0.008f, shade = 1.08f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildCrystalWingBlade(): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.00f, 0f, 0.065f, 0.018f, shade = 0.96f),
      LoftRing(0f, 0.35f, 0f, 0.140f, 0.024f, shade = 1.06f),
      LoftRing(0f, 0.78f, -0.03f, 0.088f, 0.016f, shade = 1.10f),
      LoftRing(0f, 1.02f, -0.05f, 0.012f, 0.006f, shade = 1.14f)
    )
    return buildLoftedMesh(rings, 4, axisAlongY = true)
  }

  fun buildSaddlePad(segs: Int): SculptedMeshData {
    // Curved royal saddle hugging the spine_mid dorsal contour
    val rings = listOf(
      LoftRing(0f, 0.22f, -0.36f, 0.34f, 0.24f, shade = 0.95f),
      LoftRing(0f, 0.26f, -0.14f, 0.45f, 0.27f, shade = 1.00f),
      LoftRing(0f, 0.25f, 0.12f, 0.44f, 0.26f, shade = 1.00f),
      LoftRing(0f, 0.23f, 0.30f, 0.32f, 0.22f, shade = 0.96f)
    )
    return buildLoftedMesh(rings, segs)
  }

  fun buildBreastplate(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(-0.34f, 0.14f, 0.00f, 0.045f, 0.045f, shade = 0.96f),
      LoftRing(-0.22f, -0.04f, 0.24f, 0.052f, 0.052f, shade = 1.02f),
      LoftRing(0.00f, -0.14f, 0.34f, 0.068f, 0.056f, shade = 1.06f),
      LoftRing(0.22f, -0.04f, 0.24f, 0.052f, 0.052f, shade = 1.02f),
      LoftRing(0.34f, 0.14f, 0.00f, 0.045f, 0.045f, shade = 0.96f)
    )
    return buildLoftedMesh(rings, segs)
  }

  // ---- Stylized Child Rider sculpted meshes ----

  fun buildRiderHead(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, -0.17f, 0.01f, 0.055f, 0.05f, shade = 0.94f),
      LoftRing(0f, -0.11f, 0.01f, 0.140f, 0.138f, shade = 0.99f),
      LoftRing(0f, 0.00f, 0.00f, 0.175f, 0.175f, shade = 1.02f),
      LoftRing(0f, 0.11f, -0.01f, 0.155f, 0.155f, shade = 1.00f),
      LoftRing(0f, 0.18f, -0.01f, 0.070f, 0.070f, shade = 0.97f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildRiderTorso(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.00f, 0f, 0.130f, 0.110f, shade = 0.96f),
      LoftRing(0f, 0.14f, 0.01f, 0.145f, 0.125f, shade = 1.00f),
      LoftRing(0f, 0.30f, 0.01f, 0.185f, 0.145f, shade = 1.02f),
      LoftRing(0f, 0.38f, 0f, 0.115f, 0.095f, shade = 0.98f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildSkirt(segs: Int, flare: Float, height: Float, pleats: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, height * 0.56f, 0f, 0.145f, 0.130f, shade = 0.98f),
      LoftRing(0f, height * 0.25f, -0.02f, flare * 0.52f, flare * 0.56f, ridgeAmp = if (pleats > 0) 0.07f else 0f, ridgeCount = pleats, shade = 1.00f),
      LoftRing(0f, -height * 0.08f, -0.05f, flare * 0.84f, flare * 0.94f, ridgeAmp = if (pleats > 0) 0.10f else 0f, ridgeCount = pleats, shade = 1.03f),
      LoftRing(0f, -height * 0.24f, -0.08f, flare * 0.94f, flare * 1.04f, ridgeAmp = if (pleats > 0) 0.12f else 0f, ridgeCount = pleats, shade = 0.96f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildRiderCape(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.00f, 0.00f, 0.16f, 0.018f, shade = 0.96f),
      LoftRing(0f, -0.22f, -0.06f, 0.28f, 0.018f, shade = 1.00f),
      LoftRing(0f, -0.52f, -0.10f, 0.36f, 0.016f, shade = 1.04f),
      LoftRing(0f, -0.82f, -0.14f, 0.38f, 0.014f, shade = 0.98f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildRiderArm(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.02f, 0f, 0.065f, 0.065f, shade = 0.98f),
      LoftRing(0f, -0.12f, 0f, 0.052f, 0.052f, shade = 1.00f),
      LoftRing(0f, -0.26f, 0.02f, 0.044f, 0.044f, shade = 0.99f),
      LoftRing(0f, -0.34f, 0.03f, 0.040f, 0.040f, shade = 0.97f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildRiderBoot(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, 0.14f, 0f, 0.062f, 0.068f, shade = 0.98f),
      LoftRing(0f, -0.04f, 0.01f, 0.056f, 0.064f, shade = 1.00f),
      LoftRing(0f, -0.14f, 0.05f, 0.054f, 0.088f, shade = 0.96f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildRiderHairCap(segs: Int): SculptedMeshData {
    val rings = listOf(
      LoftRing(0f, -0.02f, -0.04f, 0.185f, 0.180f, shade = 0.96f),
      LoftRing(0f, 0.08f, -0.03f, 0.192f, 0.190f, shade = 1.01f),
      LoftRing(0f, 0.17f, -0.02f, 0.145f, 0.145f, shade = 1.04f),
      LoftRing(0f, 0.21f, -0.02f, 0.048f, 0.048f, shade = 1.02f)
    )
    return buildLoftedMesh(rings, segs, axisAlongY = true)
  }

  fun buildCrown(segs: Int): SculptedMeshData {
    // Multi-point royal diadem using 5 gentle scalloped peaks
    val rings = listOf(
      LoftRing(0f, 0.00f, 0f, 0.135f, 0.135f, ridgeAmp = 0.04f, ridgeCount = 5, shade = 0.98f),
      LoftRing(0f, 0.06f, 0f, 0.148f, 0.148f, ridgeAmp = 0.14f, ridgeCount = 5, shade = 1.06f),
      LoftRing(0f, 0.10f, 0f, 0.142f, 0.142f, ridgeAmp = 0.22f, ridgeCount = 5, shade = 1.10f)
    )
    return buildLoftedMesh(rings, segs, closeStartCap = false, closeEndCap = false, axisAlongY = true)
  }

  fun buildReinCurve(segs: Int): SculptedMeshData {
    // Gentle catenary curve extending from bridle forward/up (+Z) back toward gloved hands (-Z)
    val rings = listOf(
      LoftRing(0f, 0.00f, 0.00f, 0.015f, 0.015f, shade = 1.0f),
      LoftRing(0f, -0.06f, 0.18f, 0.015f, 0.015f, shade = 1.0f),
      LoftRing(0f, -0.04f, 0.36f, 0.015f, 0.015f, shade = 1.0f),
      LoftRing(0f, 0.06f, 0.56f, 0.015f, 0.015f, shade = 1.0f),
      LoftRing(0f, 0.22f, 0.72f, 0.015f, 0.015f, shade = 1.0f)
    )
    return buildLoftedMesh(rings, segs)
  }
}
