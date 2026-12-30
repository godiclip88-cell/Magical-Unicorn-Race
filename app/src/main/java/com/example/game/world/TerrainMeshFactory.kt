package com.example.game.world

import com.example.game.gl.Mesh3D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM factory producing:
 * 1. Corridor-carved rolling terrain mesh (follows track spline with depressed centerline
 *    to avoid clipping, rising into hills, dunes, ridges, cliffs, or cloud banks).
 * 2. Controlled animated water plane for aquatic/garden/sakura/ice biomes.
 * 3. Distant horizon silhouette ring framing foreground -> midground -> background depth.
 */
object TerrainMeshFactory {

  private fun r(hex: Int): Float = ((hex shr 16) and 0xFF) / 255f
  private fun g(hex: Int): Float = ((hex shr 8) and 0xFF) / 255f
  private fun b(hex: Int): Float = (hex and 0xFF) / 255f

  fun buildCorridorTerrain(
    spline: TrackSpline,
    segmentsAlong: Int,
    crossRingsPerSide: Int
  ): PureMeshData {
    val env = spline.env
    val surf = env.surface
    val halfSegs = crossRingsPerSide.coerceIn(3, 12)
    val cols = halfSegs * 2 + 1
    val safeAlong = segmentsAlong.coerceIn(24, (65535 / cols) - 1)
    val rows = safeAlong + 1
    val vertCount = rows * cols

    // Lateral distance curve from center outward (dense near road edge, wide toward horizon)
    val lateralOffsets = FloatArray(cols)
    val maxLateral = 260f
    for (s in 0 until cols) {
      val norm = (s - halfSegs).toFloat() / halfSegs // -1..+1
      val sign = if (norm < 0f) -1f else 1f
      val mag = abs(norm)
      lateralOffsets[s] = sign * (mag * mag * maxLateral)
    }

    val positions = FloatArray(vertCount * 3)
    val colors = FloatArray(vertCount * 3)
    val normals = FloatArray(vertCount * 3)

    val baseR = r(surf.groundColor); val baseG = g(surf.groundColor); val baseB = b(surf.groundColor)
    val secR = r(surf.groundSecondaryColor); val secG = g(surf.groundSecondaryColor); val secB = b(surf.groundSecondaryColor)
    val peakR = r(surf.groundPeakColor); val peakG = g(surf.groundPeakColor); val peakB = b(surf.groundPeakColor)

    val frame = MutableSplineFrame()
    val corridorClearance = surf.halfWidth + 4.8f
    val isArena = env.biome == EnvironmentBiome.ROYAL_GRAND_ARENA
    val isSky = env.biome == EnvironmentBiome.CLOUD_PALACE || env.biome == EnvironmentBiome.CELESTIAL_KINGDOM

    for (i in 0 until rows) {
      // Extend terrain slightly behind start (-120m) and beyond finish (+260m)
      val t = i.toFloat() / (rows - 1)
      val d = (-0.03f + t * 1.07f) * spline.length
      spline.sampleInto(d.coerceIn(0f, spline.length), frame)
      val extZ = if (d < 0f) -d else if (d > spline.length) spline.length - d else 0f

      for (j in 0 until cols) {
        val lat = lateralOffsets[j]
        val wx = frame.x + frame.rx * lat
        val wz = frame.z + frame.rz * lat + extZ
        val absLat = abs(lat)

        // Blend from depressed trackbed under road into rolling hills/dunes/ridges
        val ramp = ((absLat - corridorClearance) / 48f).coerceIn(0f, 1f)
        val smoothRamp = ramp * ramp * (3f - 2f * ramp)
        val waveA = sin(wx * surf.terrainFrequency + wz * surf.terrainFrequency * 0.72f)
        val waveB = cos(wz * surf.terrainFrequency * 1.35f - wx * surf.terrainFrequency * 0.45f)
        val noise = (waveA * 0.62f + waveB * 0.38f)

        val wy = if (isSky) {
          surf.groundBaseY + noise * surf.terrainAmplitude * 0.65f - smoothRamp * 4.5f
        } else if (isArena) {
          // Gently rising outer amphitheater bowl
          val bowl = ((absLat - corridorClearance - 8f).coerceAtLeast(0f) * 0.14f).coerceAtMost(28f)
          frame.y + surf.groundBaseY + noise * surf.terrainAmplitude * smoothRamp + bowl
        } else {
          val hillRise = smoothRamp * (absLat * 0.065f).coerceAtMost(26f)
          val baseUnder = frame.y + surf.groundBaseY
          val modulated = baseUnder + (noise * surf.terrainAmplitude + hillRise) * smoothRamp
          // Ensure terrain never pokes above the track surface near the corridor
          val ceiling = if (absLat < corridorClearance + 4f) frame.y - 1.8f else frame.y + 42f
          modulated.coerceAtMost(ceiling)
        }

        val vi = i * cols + j
        val v3 = vi * 3
        positions[v3] = wx
        positions[v3 + 1] = wy
        positions[v3 + 2] = wz

        val hFactor = ((noise * 0.5f + 0.5f) * 0.65f + smoothRamp * 0.35f).coerceIn(0f, 1f)
        val cr: Float; val cg: Float; val cb: Float
        if (hFactor < 0.55f) {
          val k = hFactor / 0.55f
          cr = baseR + (secR - baseR) * k
          cg = baseG + (secG - baseG) * k
          cb = baseB + (secB - baseB) * k
        } else {
          val k = (hFactor - 0.55f) / 0.45f
          cr = secR + (peakR - secR) * k
          cg = secG + (peakG - secG) * k
          cb = secB + (peakB - secB) * k
        }
        colors[v3] = cr.coerceIn(0f, 1f)
        colors[v3 + 1] = cg.coerceIn(0f, 1f)
        colors[v3 + 2] = cb.coerceIn(0f, 1f)
      }
    }

    val indices = ShortArray((rows - 1) * (cols - 1) * 6)
    var k = 0
    for (i in 0 until rows - 1) {
      val row0 = i * cols
      val row1 = (i + 1) * cols
      for (j in 0 until cols - 1) {
        val a = row0 + j
        val b = row0 + j + 1
        val c = row1 + j + 1
        val d = row1 + j
        indices[k++] = a.toShort()
        indices[k++] = b.toShort()
        indices[k++] = c.toShort()
        indices[k++] = a.toShort()
        indices[k++] = c.toShort()
        indices[k++] = d.toShort()
      }
    }

    // Area-weighted smooth vertex normals
    var tIdx = 0
    while (tIdx + 2 < indices.size) {
      val i0 = (indices[tIdx].toInt() and 0xFFFF) * 3
      val i1 = (indices[tIdx + 1].toInt() and 0xFFFF) * 3
      val i2 = (indices[tIdx + 2].toInt() and 0xFFFF) * 3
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
      tIdx += 3
    }

    val vertices = FloatArray(vertCount * Mesh3D.FLOATS_PER_VERTEX)
    for (v in 0 until vertCount) {
      val v3 = v * 3
      val o = v * 9
      var nx = normals[v3]; var ny = normals[v3 + 1]; var nz = normals[v3 + 2]
      val len = sqrt(nx * nx + ny * ny + nz * nz)
      if (len > 1e-5f) {
        nx /= len; ny /= len; nz /= len
      } else {
        nx = 0f; ny = 1f; nz = 0f
      }
      if (ny < 0f) {
        nx = -nx; ny = -ny; nz = -nz
      }
      vertices[o] = positions[v3]
      vertices[o + 1] = positions[v3 + 1]
      vertices[o + 2] = positions[v3 + 2]
      vertices[o + 3] = nx
      vertices[o + 4] = ny
      vertices[o + 5] = nz
      vertices[o + 6] = colors[v3]
      vertices[o + 7] = colors[v3 + 1]
      vertices[o + 8] = colors[v3 + 2]
    }

    return PureMeshData(vertices, vertCount, indices)
  }

  /**
   * Builds a gentle undulating ES 2.0-friendly water surface strip flanking the course.
   */
  fun buildWaterSurface(env: EnvironmentDefinition, trackLength: Float, segsZ: Int = 28): PureMeshData {
    val atm = env.atmosphere
    val cols = 6
    val rows = segsZ + 1
    val vertCount = rows * cols
    val vertices = FloatArray(vertCount * Mesh3D.FLOATS_PER_VERTEX)
    val indices = ShortArray((rows - 1) * (cols - 1) * 6)

    val sr = r(atm.waterColor); val sg = g(atm.waterColor); val sb = b(atm.waterColor)
    val dr = r(atm.waterDeepColor); val dg = g(atm.waterDeepColor); val db = b(atm.waterDeepColor)
    val xs = floatArrayOf(-420f, -180f, -65f, 65f, 180f, 420f)

    var vCursor = 0
    for (i in 0 until rows) {
      val z = 220f - (i.toFloat() / (rows - 1)) * (trackLength + 620f)
      for (j in 0 until cols) {
        val x = xs[j]
        val wave = sin(x * 0.04f + z * 0.03f) * 0.35f
        val edge = (abs(x) / 420f).coerceIn(0f, 1f)
        val nx = cos(x * 0.04f + z * 0.03f) * 0.08f
        val ny = 0.99f
        val nz = sin(z * 0.045f) * 0.08f
        vertices[vCursor++] = x
        vertices[vCursor++] = atm.waterY + wave
        vertices[vCursor++] = z
        vertices[vCursor++] = nx
        vertices[vCursor++] = ny
        vertices[vCursor++] = nz
        vertices[vCursor++] = sr + (dr - sr) * edge
        vertices[vCursor++] = sg + (dg - sg) * edge
        vertices[vCursor++] = sb + (db - sb) * edge
      }
    }

    var k = 0
    for (i in 0 until rows - 1) {
      val r0 = i * cols; val r1 = (i + 1) * cols
      for (j in 0 until cols - 1) {
        val a = r0 + j; val b = r0 + j + 1; val c = r1 + j + 1; val d = r1 + j
        indices[k++] = a.toShort(); indices[k++] = b.toShort(); indices[k++] = c.toShort()
        indices[k++] = a.toShort(); indices[k++] = c.toShort(); indices[k++] = d.toShort()
      }
    }
    return PureMeshData(vertices, vertCount, indices)
  }

  /**
   * Builds a closed 360-degree distant mountain/cloud/spire horizon silhouette ring centered
   * around the player to establish strong foreground-midground-background parallax depth.
   */
  fun buildHorizonRing(env: EnvironmentDefinition, segments: Int = 40): PureMeshData {
    val radius = 560f
    val baseY = -48f
    val colLow = env.lighting.fogColor
    val colHigh = env.surface.groundPeakColor
    val lr = r(colLow); val lg = g(colLow); val lb = b(colLow)
    val hr = r(colHigh); val hg = g(colHigh); val hb = b(colHigh)

    val heightScale = when (env.scenery.horizonStyle) {
      HorizonSilhouetteStyle.GLACIER_PEAKS, HorizonSilhouetteStyle.MISTY_PEAKS -> 125f
      HorizonSilhouetteStyle.CRYSTAL_SPIRES -> 118f
      HorizonSilhouetteStyle.SAND_MOUNTAINS -> 88f
      HorizonSilhouetteStyle.COASTAL_CLIFFS -> 74f
      HorizonSilhouetteStyle.CLOUD_BANKS -> 68f
      HorizonSilhouetteStyle.NEBULA_ISLANDS -> 92f
      HorizonSilhouetteStyle.STADIUM_TIER -> 62f
      HorizonSilhouetteStyle.DEEP_CANOPY -> 82f
      HorizonSilhouetteStyle.ROLLING_HILLS -> 72f
    }

    val vertCount = (segments + 1) * 2
    val vertices = FloatArray(vertCount * Mesh3D.FLOATS_PER_VERTEX)
    val indices = ShortArray(segments * 6)
    val seed = EnvironmentSeed(EnvironmentSeed.seedForTrack(env.trackId) + 77L)

    var vCursor = 0
    for (i in 0..segments) {
      val a = (i.toFloat() / segments) * (PI.toFloat() * 2f)
      val cx = cos(a) * radius
      val cz = sin(a) * radius
      val ridge = if (env.scenery.horizonStyle == HorizonSilhouetteStyle.CRYSTAL_SPIRES ||
        env.scenery.horizonStyle == HorizonSilhouetteStyle.GLACIER_PEAKS
      ) {
        if (i % 2 == 0) seed.range(0.58f, 1.0f) else seed.range(0.20f, 0.42f)
      } else if (env.scenery.horizonStyle == HorizonSilhouetteStyle.STADIUM_TIER) {
        0.55f + 0.14f * sin(a * 12f)
      } else {
        0.38f + 0.40f * abs(sin(a * 3f + 0.4f)) + seed.range(0f, 0.22f)
      }
      val peakY = baseY + 30f + ridge * heightScale
      val nx = -cos(a)
      val nz = -sin(a)

      // Bottom vertex (blended into atmospheric fog)
      vertices[vCursor++] = cx; vertices[vCursor++] = baseY; vertices[vCursor++] = cz
      vertices[vCursor++] = nx; vertices[vCursor++] = 0.2f; vertices[vCursor++] = nz
      vertices[vCursor++] = lr; vertices[vCursor++] = lg; vertices[vCursor++] = lb

      // Top ridge vertex
      vertices[vCursor++] = cx; vertices[vCursor++] = peakY; vertices[vCursor++] = cz
      vertices[vCursor++] = nx; vertices[vCursor++] = 0.45f; vertices[vCursor++] = nz
      vertices[vCursor++] = lr * 0.45f + hr * 0.55f
      vertices[vCursor++] = lg * 0.45f + hg * 0.55f
      vertices[vCursor++] = lb * 0.45f + hb * 0.55f
    }

    var k = 0
    for (i in 0 until segments) {
      val b0 = i * 2
      val t0 = b0 + 1
      val b1 = b0 + 2
      val t1 = b0 + 3
      indices[k++] = b0.toShort(); indices[k++] = b1.toShort(); indices[k++] = t1.toShort()
      indices[k++] = b0.toShort(); indices[k++] = t1.toShort(); indices[k++] = t0.toShort()
    }
    return PureMeshData(vertices, vertCount, indices)
  }
}
