package com.example.game.gl

import com.example.game.world.EnvironmentDefinition
import com.example.game.world.EnvironmentSeed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders an environment-specific 3-stop gradient sky dome (zenith -> mid -> horizon),
 * glowing solar/celestial disc, drifting layered clouds, and optional starfield halo
 * using lightweight ES 2.0 geometry with zero per-frame allocations.
 */
class SkyRenderer(val env: EnvironmentDefinition) {
  private val skyDome: Mesh3D = createThreeStopSkyDome(
    env.atmosphere.skyTopColor,
    env.atmosphere.skyMidColor,
    env.atmosphere.skyHorizonColor
  )
  private val cloudOffsets: FloatArray
  private val cloudHeights: FloatArray
  private val cloudScales: FloatArray
  private val starAngles: FloatArray
  private val starHeights: FloatArray

  init {
    val seed = EnvironmentSeed(EnvironmentSeed.seedForTrack(env.trackId) + 313L)
    val cloudCount = 10
    cloudOffsets = FloatArray(cloudCount) { i -> (i.toFloat() / cloudCount) * 360f + seed.range(-12f, 12f) }
    cloudHeights = FloatArray(cloudCount) { seed.range(72f, 152f) }
    cloudScales = FloatArray(cloudCount) { seed.range(11f, 22f) }

    val starCount = if (env.atmosphere.showStars) 18 else 0
    starAngles = FloatArray(starCount) { seed.range(0f, (PI * 2.0).toFloat()) }
    starHeights = FloatArray(starCount) { seed.range(135f, 260f) }
  }

  fun draw(
    rc: RenderContext,
    anchorX: Float,
    anchorY: Float,
    anchorZ: Float,
    time: Float,
    enableClouds: Boolean = true
  ) {
    val atm = env.atmosphere

    // 1. 3-stop sky dome centered around camera/player anchor
    rc.push()
    rc.translate(anchorX, anchorY, anchorZ)
    rc.draw(skyDome, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0.16f, material = MaterialKind.SKY)
    rc.pop()

    // 2. Solar disc + soft atmospheric halo
    val elevRad = atm.sunElevationDeg * (PI.toFloat() / 180f)
    val azimRad = atm.sunAzimuthDeg * (PI.toFloat() / 180f)
    val sunDist = 540f
    val sx = anchorX + sin(azimRad) * cos(elevRad) * sunDist
    val sy = anchorY + sin(elevRad) * sunDist
    val sz = anchorZ - cos(azimRad) * cos(elevRad) * sunDist

    rc.push()
    rc.translate(sx, sy, sz)
    rc.scale(atm.sunScale, atm.sunScale, 6f)
    rc.draw(SharedMeshes.unitSphere, env.lighting.sunColor, env.lighting.sunColor, 0.85f, material = MaterialKind.SKY)
    rc.pop()

    rc.push()
    rc.translate(sx, sy, sz + 4f)
    rc.scale(atm.sunScale * 1.55f, atm.sunScale * 1.55f, 4f)
    rc.draw(SharedMeshes.unitSphere, atm.skyHorizonColor, atm.skyHorizonColor, 0.42f, alpha = 0.28f, material = MaterialKind.SKY)
    rc.pop()

    // 3. Drifting layered clouds
    if (enableClouds) {
      val driftDeg = time * atm.cloudDriftSpeed * 2.2f
      for (i in cloudOffsets.indices) {
        val a = (cloudOffsets[i] + driftDeg) * (PI.toFloat() / 180f)
        val radius = 340f + (i % 3) * 58f
        val cx = anchorX + cos(a) * radius
        val cy = anchorY + cloudHeights[i]
        val cz = anchorZ - sin(a) * radius
        val sc = cloudScales[i]
        rc.push()
        rc.translate(cx, cy, cz)
        rc.rotateY(cloudOffsets[i] + 90f)
        rc.scale(sc, sc * 0.55f, sc * 0.65f)
        val col = if (i % 2 == 0) atm.cloudColor else atm.cloudTint
        rc.draw(EnvironmentAssetFactory.cloudFormation, col, col, 0.14f, alpha = 0.88f, material = MaterialKind.SKY)
        rc.pop()
      }
    }

    // 4. Optional celestial stars / shimmering ice-sky motes
    if (atm.showStars && starAngles.isNotEmpty()) {
      for (i in starAngles.indices) {
        val a = starAngles[i] + time * 0.015f * (if (i % 2 == 0) 1f else -1f)
        val r = 420f
        val pulse = 0.72f + 0.28f * sin(time * 2.6f + i * 1.3f)
        val stSize = 4.2f * pulse
        rc.push()
        rc.translate(anchorX + cos(a) * r, anchorY + starHeights[i], anchorZ - sin(a) * r)
        rc.scale(stSize, stSize, stSize)
        rc.draw(EnvironmentAssetFactory.starOrnament, atm.starColor, atm.starColor, 0.78f, material = MaterialKind.SKY)
        rc.pop()
      }
    }
  }

  fun dispose() {
    skyDome.dispose()
  }

  companion object {
    private fun createThreeStopSkyDome(topColor: Int, midColor: Int, horizonColor: Int): Mesh3D {
      val topR = ((topColor shr 16) and 0xFF) / 255f
      val topG = ((topColor shr 8) and 0xFF) / 255f
      val topB = (topColor and 0xFF) / 255f
      val midR = ((midColor shr 16) and 0xFF) / 255f
      val midG = ((midColor shr 8) and 0xFF) / 255f
      val midB = (midColor and 0xFF) / 255f
      val horR = ((horizonColor shr 16) and 0xFF) / 255f
      val horG = ((horizonColor shr 8) and 0xFF) / 255f
      val horB = (horizonColor and 0xFF) / 255f

      fun sampleColor(t: Float): FloatArray {
        return if (t < 0.42f) {
          val k = (t / 0.42f).coerceIn(0f, 1f)
          floatArrayOf(topR + (midR - topR) * k, topG + (midG - topG) * k, topB + (midB - topB) * k)
        } else {
          val k = ((t - 0.42f) / 0.58f).coerceIn(0f, 1f)
          floatArrayOf(midR + (horR - midR) * k, midG + (horG - midG) * k, midB + (horB - midB) * k)
        }
      }

      val stacks = 12
      val slices = 22
      val radius = 840f
      val data = PrimitiveFloatList(stacks * slices * 6 * 9)

      for (i in 0 until stacks) {
        val phi1 = PI * i / stacks
        val phi2 = PI * (i + 1) / stacks
        val c1 = sampleColor((i.toFloat() / stacks).coerceIn(0f, 1f))
        val c2 = sampleColor(((i + 1).toFloat() / stacks).coerceIn(0f, 1f))
        for (j in 0 until slices) {
          val th1 = 2.0 * PI * j / slices
          val th2 = 2.0 * PI * (j + 1) / slices
          val x1 = (sin(phi1) * cos(th1) * radius).toFloat(); val y1 = (cos(phi1) * radius).toFloat(); val z1 = (sin(phi1) * sin(th1) * radius).toFloat()
          val x2 = (sin(phi2) * cos(th1) * radius).toFloat(); val y2 = (cos(phi2) * radius).toFloat(); val z2 = (sin(phi2) * sin(th1) * radius).toFloat()
          val x3 = (sin(phi2) * cos(th2) * radius).toFloat(); val y3 = (cos(phi2) * radius).toFloat(); val z3 = (sin(phi2) * sin(th2) * radius).toFloat()
          val x4 = (sin(phi1) * cos(th2) * radius).toFloat(); val y4 = (cos(phi1) * radius).toFloat(); val z4 = (sin(phi1) * sin(th2) * radius).toFloat()

          data.addVertex(x1, y1, z1, 0f, 1f, 0f, c1[0], c1[1], c1[2])
          data.addVertex(x3, y3, z3, 0f, 1f, 0f, c2[0], c2[1], c2[2])
          data.addVertex(x2, y2, z2, 0f, 1f, 0f, c2[0], c2[1], c2[2])

          data.addVertex(x1, y1, z1, 0f, 1f, 0f, c1[0], c1[1], c1[2])
          data.addVertex(x4, y4, z4, 0f, 1f, 0f, c1[0], c1[1], c1[2])
          data.addVertex(x3, y3, z3, 0f, 1f, 0f, c2[0], c2[1], c2[2])
        }
      }
      val verts = data.toFloatArray()
      return Mesh3D(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
    }
  }
}
