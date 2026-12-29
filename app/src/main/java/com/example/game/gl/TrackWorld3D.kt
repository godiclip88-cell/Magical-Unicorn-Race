package com.example.game.gl

import com.example.game.model.TrackDef
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class SplineFrame(
  val x: Float,
  val y: Float,
  val z: Float,
  val tx: Float,
  val ty: Float,
  val tz: Float,
  val rx: Float,
  val rz: Float
)

data class TrackCoin(
  val distance: Float,
  val laneX: Float,
  val x: Float,
  val y: Float,
  val z: Float,
  var collected: Boolean = false
)

data class TrackBoostPad(
  val distance: Float,
  val laneX: Float,
  val x: Float,
  val y: Float,
  val z: Float,
  val yawDeg: Float,
  val isAerialRing: Boolean,
  var cooldown: Float = 0f
)

data class TrackObstacle(
  val distance: Float,
  val laneX: Float,
  val x: Float,
  val y: Float,
  val z: Float
)

private data class AnimatedLandmark(
  val type: Int, // 0=butterfly, 1=rainbowArch, 2=crystal, 3=cloud, 4=lantern, 5=floatingIsland
  val x: Float,
  val y: Float,
  val z: Float,
  val yawDeg: Float,
  val color: Int,
  val scale: Float,
  val phase: Float
)

/**
 * Generates any of the 10 extended 3x-length fantasy tracks with:
 * - Unique spline geometry, elevation, and biome palette
 * - GPU-batched instanced repeated props (trees, flowers, grass, rocks, pillars, stands)
 * - 2 mid-track checkpoint gates + Start & Finish royal arches
 * - Ambient volumetric light shafts & distant castles/palaces
 * - Scaled collectibles, boost pads, and forgiving obstacles across the full 3x length
 */
class TrackWorld3D(val trackDef: TrackDef, propDensity: Float) {
  val length = trackDef.length
  val halfWidth = 7.6f
  val checkpointFractions = floatArrayOf(0.33f, 0.66f)
  private val samples = 420
  private val samplePoints = Array(samples + 1) { FloatArray(3) }

  private val skyDome: Mesh3D = MeshFactory.createSkyDome(trackDef.skyTopColor, trackDef.skyHorizonColor)
  private val trackMesh: Mesh3D
  private val groundMesh: Mesh3D
  private val batchedStaticProps: Mesh3D?
  private val endFrame: SplineFrame

  val coins = ArrayList<TrackCoin>()
  val boostPads = ArrayList<TrackBoostPad>()
  val obstacles = ArrayList<TrackObstacle>()
  private val landmarks = ArrayList<AnimatedLandmark>()

  init {
    // 1. Unique smooth 3D spline centerline for all 10 tracks
    for (i in 0..samples) {
      val t = i.toFloat() / samples
      val z = -t * length
      val (x, y) = computeSplineXY(trackDef.id, t)
      samplePoints[i][0] = x
      samplePoints[i][1] = y
      samplePoints[i][2] = z
    }

    // 2. Build Track Ribbon Mesh
    val leftPts = ArrayList<FloatArray>(samples + 1)
    val rightPts = ArrayList<FloatArray>(samples + 1)
    val leftCols = ArrayList<FloatArray>(samples + 1)
    val rightCols = ArrayList<FloatArray>(samples + 1)

    val rainbowCols = arrayOf(
      floatArrayOf(1.0f, 0.62f, 0.77f),
      floatArrayOf(1.0f, 0.85f, 0.48f),
      floatArrayOf(0.64f, 0.95f, 0.72f),
      floatArrayOf(0.60f, 0.87f, 1.0f),
      floatArrayOf(0.78f, 0.65f, 1.0f)
    )
    val baseR = ((trackDef.trackBaseColor shr 16) and 0xFF) / 255f
    val baseG = ((trackDef.trackBaseColor shr 8) and 0xFF) / 255f
    val baseB = (trackDef.trackBaseColor and 0xFF) / 255f

    for (i in 0..samples) {
      val f = getFrameAtDistance((i.toFloat() / samples) * length)
      leftPts.add(floatArrayOf(f.x - f.rx * halfWidth, f.y, f.z - f.rz * halfWidth))
      rightPts.add(floatArrayOf(f.x + f.rx * halfWidth, f.y, f.z + f.rz * halfWidth))

      if (trackDef.id == "rainbow_kingdom") {
        leftCols.add(rainbowCols[i % rainbowCols.size])
        rightCols.add(rainbowCols[(i + 2) % rainbowCols.size])
      } else {
        val stripe = if (i % 6 < 3) 1.0f else 0.93f
        leftCols.add(floatArrayOf(baseR * stripe, baseG * stripe, baseB * stripe))
        rightCols.add(floatArrayOf(baseR * stripe, baseG * stripe, baseB * stripe))
      }
    }
    trackMesh = MeshFactory.createRibbon(leftPts, rightPts, leftCols, rightCols)

    // 3. Wide Ground / Cloud Sea / Ocean Mesh
    val groundY = if (trackDef.id == "cloud_palace" || trackDef.id == "celestial_kingdom") -18f else -6.5f
    val gR = ((trackDef.groundColor shr 16) and 0xFF) / 255f
    val gG = ((trackDef.groundColor shr 8) and 0xFF) / 255f
    val gB = (trackDef.groundColor and 0xFF) / 255f
    val gCol = floatArrayOf(gR, gG, gB)
    groundMesh = MeshFactory.createRibbon(
      listOf(floatArrayOf(-900f, groundY, 260f), floatArrayOf(-900f, groundY, -length - 500f)),
      listOf(floatArrayOf(900f, groundY, 260f), floatArrayOf(900f, groundY, -length - 500f)),
      listOf(gCol, gCol),
      listOf(gCol, gCol)
    )

    endFrame = getFrameAtDistance(length)

    // 4. GPU-Batched repeated environmental props + animated landmarks
    val batch = MeshBatchBuilder(48000)
    val steps = (140 * propDensity).toInt().coerceIn(55, 195)
    val flowerColors = intArrayOf(0xFFFF85B3.toInt(), 0xFFFFD1DC.toInt(), 0xFFFFE066.toInt(), 0xFFD4B8FF.toInt())
    val crystalColors = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFB347.toInt(), 0xFF7BE495.toInt(), 0xFF6EC6FF.toInt(), 0xFFA685E2.toInt())

    for (i in 0 until steps) {
      val d = ((i + 0.35f) / steps) * length
      val f = getFrameAtDistance(d)
      val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
      val side = if (i % 2 == 0) 1f else -1f

      // Side rails/posts on EVERY track for crisp boundaries
      for (s in floatArrayOf(-1f, 1f)) {
        val bx = f.x + f.rx * s * (halfWidth + 0.85f)
        val bz = f.z + f.rz * s * (halfWidth + 0.85f)
        batch.addInstance(SharedMeshes.lowCylinder, bx, f.y + 0.65f, bz, yaw, 0.30f, 1.35f, 0.30f, trackDef.borderColor)
      }

      when (trackDef.id) {
        "royal_garden" -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val flDist = halfWidth + 3.0f + (i % 5) * 2.4f
            batch.addInstance(SharedMeshes.lowSphere, f.x + f.rx * s * flDist, f.y - 0.1f, f.z + f.rz * s * flDist, 0f, 1.0f + (i % 3) * 0.25f, 0.72f, 1.0f, flowerColors[i % flowerColors.size])
          }
          if (i % 3 == 0) {
            val tx = f.x + f.rx * side * (halfWidth + 9.5f + (i % 3) * 3.5f)
            val tz = f.z + f.rz * side * (halfWidth + 9.5f + (i % 3) * 3.5f)
            batch.addInstance(SharedMeshes.lowCylinder, tx, f.y + 2.2f, tz, 0f, 0.9f, 5.2f, 0.9f, 0xFF8C6148.toInt())
            batch.addInstance(SharedMeshes.lowSphere, tx, f.y + 5.8f, tz, 0f, 4.6f, 4.0f, 4.6f, if (i % 2 == 0) 0xFF6BC97A.toInt() else 0xFFFFB5D0.toInt())
          }
          if (i % 5 == 0) landmarks.add(AnimatedLandmark(0, f.x + ((i % 7) - 3) * 2.3f, f.y + 2.8f, f.z, yaw, if (i % 2 == 0) 0xFFFFD76A.toInt() else 0xFFFF80AB.toInt(), 1f, i.toFloat()))
        }
        "rainbow_kingdom" -> {
          val cx = f.x + f.rx * side * (halfWidth + 5f + (i % 3) * 2.6f)
          val cz = f.z + f.rz * side * (halfWidth + 5f + (i % 3) * 2.6f)
          if (i % 2 == 0) landmarks.add(AnimatedLandmark(2, cx, f.y + 1.8f, cz, yaw, crystalColors[i % crystalColors.size], 1.7f, i * 0.6f))
          if (i % 16 == 0) landmarks.add(AnimatedLandmark(1, f.x, f.y, f.z, yaw, 0xFFFFFFFF.toInt(), 1f, i.toFloat()))
        }
        "cloud_palace" -> {
          val cx = f.x + f.rx * side * (halfWidth + 7.5f + (i % 4) * 3.2f)
          val cz = f.z + f.rz * side * (halfWidth + 7.5f + (i % 4) * 3.2f)
          batch.addInstance(SharedMeshes.lowSphere, cx, f.y - 1.5f + ((i % 3) - 1) * 1.8f, cz, 0f, 7.2f, 3.8f, 6.2f, 0xFFFFFFFF.toInt())
          if (i % 9 == 0) landmarks.add(AnimatedLandmark(5, cx + side * 6f, f.y + 1f, cz, yaw, 0xFFF4A4C7.toInt(), 1f, i.toFloat()))
        }
        "enchanted_forest" -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val tx = f.x + f.rx * s * (halfWidth + 5.5f + (i % 4) * 3.0f)
            val tz = f.z + f.rz * s * (halfWidth + 5.5f + (i % 4) * 3.0f)
            batch.addInstance(SharedMeshes.lowCylinder, tx, f.y + 4.0f, tz, 0f, 1.3f, 9.0f, 1.3f, 0xFF5D4037.toInt())
            batch.addInstance(SharedMeshes.lowCone, tx, f.y + 10.5f, tz, 0f, 5.2f, 9.0f, 5.2f, if (i % 3 == 0) 0xFF7B68EE.toInt() else 0xFF3E9C67.toInt())
          }
          if (i % 6 == 0) landmarks.add(AnimatedLandmark(4, f.x + f.rx * side * (halfWidth + 2.8f), f.y + 3.6f, f.z + f.rz * side * (halfWidth + 2.8f), yaw, 0xFF66FFE0.toInt(), 0.7f, i.toFloat()))
        }
        "golden_desert" -> {
          val tx = f.x + f.rx * side * (halfWidth + 7.5f + (i % 4) * 4.5f)
          val tz = f.z + f.rz * side * (halfWidth + 7.5f + (i % 4) * 4.5f)
          if (i % 3 == 0) {
            // Golden obelisk / pyramid spire
            batch.addInstance(SharedMeshes.lowCone, tx, f.y + 5.5f, tz, 45f, 8.2f, 11.5f, 8.2f, 0xFFE6B668.toInt())
          } else {
            // Sand dune mound + golden palm
            batch.addInstance(SharedMeshes.lowSphere, tx, f.y - 2.2f, tz, 0f, 16f, 5.5f, 14f, 0xFFEED29A.toInt())
          }
        }
        "crystal_ice" -> {
          val tx = f.x + f.rx * side * (halfWidth + 5.5f + (i % 3) * 3.5f)
          val tz = f.z + f.rz * side * (halfWidth + 5.5f + (i % 3) * 3.5f)
          batch.addInstance(SharedMeshes.lowCone, tx, f.y + 4.8f, tz, i * 17f, 3.6f, 10.5f, 3.6f, if (i % 2 == 0) 0xFF9EE6FF.toInt() else 0xFFD9F7FF.toInt())
          if (i % 4 == 0) landmarks.add(AnimatedLandmark(2, tx, f.y + 2.6f, tz, yaw, 0xFFB3E5FC.toInt(), 1.8f, i * 0.4f))
        }
        "crystal_ocean" -> {
          val tx = f.x + f.rx * side * (halfWidth + 5.0f + (i % 4) * 3.2f)
          val tz = f.z + f.rz * side * (halfWidth + 5.0f + (i % 4) * 3.2f)
          batch.addInstance(SharedMeshes.lowSphere, tx, f.y + 0.6f, tz, 0f, 3.2f, 4.2f, 3.2f, if (i % 2 == 0) 0xFFFF8A80.toInt() else 0xFF26C6DA.toInt())
          if (i % 7 == 0) landmarks.add(AnimatedLandmark(2, tx, f.y + 2.4f, tz, yaw, 0xFF4DD0E1.toInt(), 1.6f, i.toFloat()))
        }
        "sakura_kingdom" -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val tx = f.x + f.rx * s * (halfWidth + 6.0f + (i % 3) * 3.2f)
            val tz = f.z + f.rz * s * (halfWidth + 6.0f + (i % 3) * 3.2f)
            batch.addInstance(SharedMeshes.lowCylinder, tx, f.y + 2.8f, tz, 0f, 0.9f, 5.8f, 0.9f, 0xFF6B4249.toInt())
            batch.addInstance(SharedMeshes.lowSphere, tx, f.y + 6.4f, tz, 0f, 5.8f, 4.2f, 5.8f, if (i % 2 == 0) 0xFFFFB7C5.toInt() else 0xFFFFD6E0.toInt())
          }
          if (i % 10 == 0) landmarks.add(AnimatedLandmark(4, f.x + f.rx * side * (halfWidth + 2.2f), f.y + 2.4f, f.z + f.rz * side * (halfWidth + 2.2f), yaw, 0xFFFF7043.toInt(), 0.7f, i.toFloat()))
        }
        "celestial_kingdom" -> {
          val tx = f.x + f.rx * side * (halfWidth + 7.5f + (i % 4) * 4.0f)
          val tz = f.z + f.rz * side * (halfWidth + 7.5f + (i % 4) * 4.0f)
          if (i % 2 == 0) landmarks.add(AnimatedLandmark(2, tx, f.y + 2.5f + (i % 3), tz, yaw, if (i % 4 == 0) 0xFFF6D47C.toInt() else 0xFFD1B3FF.toInt(), 1.9f, i * 0.5f))
          if (i % 10 == 0) landmarks.add(AnimatedLandmark(5, tx + side * 6f, f.y + 2f, tz, yaw, 0xFF9570D9.toInt(), 1.1f, i.toFloat()))
        }
        else -> { // royal_grand_arena
          for (s in floatArrayOf(-1f, 1f)) {
            val sx = f.x + f.rx * s * (halfWidth + 5.5f)
            val sz = f.z + f.rz * s * (halfWidth + 5.5f)
            // Tiered royal stadium stands + flags
            batch.addInstance(SharedMeshes.unitBox, sx, f.y + 1.8f, sz, yaw, 5.2f, 4.2f, 8.5f, 0xFFFFF4E6.toInt())
            batch.addInstance(SharedMeshes.unitBox, sx, f.y + 4.2f, sz, yaw, 5.4f, 0.7f, 8.7f, if (i % 2 == 0) 0xFFF4A4C7.toInt() else 0xFF9570D9.toInt())
            if (i % 4 == 0) {
              batch.addInstance(SharedMeshes.lowCylinder, sx, f.y + 7.2f, sz, yaw, 0.35f, 6.2f, 0.35f, 0xFFF6D47C.toInt())
              landmarks.add(AnimatedLandmark(4, sx, f.y + 10.5f, sz, yaw, 0xFFFFD76A.toInt(), 0.9f, i.toFloat()))
            }
          }
        }
      }
    }
    batchedStaticProps = batch.build()

    // 5. Scaled Collectibles (90 coins), Boost Pads (20), Forgiving Obstacles (22-28)
    val lanes = floatArrayOf(-4.4f, 0f, 4.4f)
    val coinCount = 90
    for (i in 0 until coinCount) {
      val d = (0.03f + (i.toFloat() / coinCount) * 0.94f) * length
      val lane = lanes[(i / 3) % 3]
      val f = getFrameAtDistance(d)
      coins.add(TrackCoin(d, lane, f.x + f.rx * lane, f.y + 1.35f, f.z + f.rz * lane))
    }

    val padCount = 20
    for (i in 0 until padCount) {
      val d = (0.05f + (i.toFloat() / padCount) * 0.90f) * length
      val lane = lanes[(i * 2) % 3]
      val f = getFrameAtDistance(d)
      val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
      val aerial = (trackDef.id == "cloud_palace" || trackDef.id == "celestial_kingdom") && i % 2 == 1
      boostPads.add(TrackBoostPad(d, lane, f.x + f.rx * lane, f.y + 0.1f, f.z + f.rz * lane, yaw, aerial))
    }

    val obsCount = if (trackDef.difficulty == "Easy") 20 else if (trackDef.difficulty == "Medium") 24 else 28
    for (i in 0 until obsCount) {
      val d = (0.06f + (i.toFloat() / obsCount) * 0.88f) * length
      val lane = lanes[(i + 1) % 3]
      val f = getFrameAtDistance(d)
      obstacles.add(TrackObstacle(d, lane, f.x + f.rx * lane, f.y + 0.65f, f.z + f.rz * lane))
    }
  }

  private fun computeSplineXY(id: String, t: Float): Pair<Float, Float> {
    val pi = PI.toFloat()
    return when (id) {
      "royal_garden" -> Pair(sin(t * pi * 5.0f) * 44f, sin(t * pi * 3.0f) * 4.0f)
      "rainbow_kingdom" -> Pair(sin(t * pi * 6.0f) * 54f + cos(t * pi * 3.0f) * 18f, sin(t * pi * 4.0f) * 7.5f)
      "cloud_palace" -> Pair(sin(t * pi * 5.8f) * 62f, 12f + sin(t * pi * 6.0f) * 10.5f)
      "enchanted_forest" -> Pair(sin(t * pi * 7.0f) * 52f + sin(t * pi * 2.0f) * 20f, sin(t * pi * 5.0f) * 5.5f)
      "golden_desert" -> Pair(sin(t * pi * 4.5f) * 64f, sin(t * pi * 7.0f) * 6.2f)
      "crystal_ice" -> Pair(sin(t * pi * 6.5f) * 58f + cos(t * pi * 4.0f) * 14f, sin(t * pi * 4.5f) * 8.0f)
      "crystal_ocean" -> Pair(sin(t * pi * 5.4f) * 60f, sin(t * pi * 5.0f) * 4.8f)
      "sakura_kingdom" -> Pair(sin(t * pi * 6.2f) * 48f, sin(t * pi * 4.0f) * 5.0f)
      "celestial_kingdom" -> Pair(sin(t * pi * 7.4f) * 66f + cos(t * pi * 3.0f) * 18f, 14f + sin(t * pi * 5.5f) * 11.5f)
      else -> Pair(sin(t * pi * 8.0f) * 58f, sin(t * pi * 4.0f) * 4.2f) // royal_grand_arena
    }
  }

  fun getFrameAtDistance(dist: Float): SplineFrame {
    val u = (dist / length).coerceIn(0f, 1f)
    val fIdx = u * samples
    val i0 = fIdx.toInt().coerceIn(0, samples - 1)
    val i1 = (i0 + 1).coerceAtMost(samples)
    val frac = fIdx - i0

    val x = samplePoints[i0][0] + (samplePoints[i1][0] - samplePoints[i0][0]) * frac
    val y = samplePoints[i0][1] + (samplePoints[i1][1] - samplePoints[i0][1]) * frac
    val z = samplePoints[i0][2] + (samplePoints[i1][2] - samplePoints[i0][2]) * frac

    val j0 = (i0 - 1).coerceAtLeast(0)
    val j1 = (i0 + 2).coerceAtMost(samples)
    var tx = samplePoints[j1][0] - samplePoints[j0][0]
    var ty = samplePoints[j1][1] - samplePoints[j0][1]
    var tz = samplePoints[j1][2] - samplePoints[j0][2]
    val len = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.001f)
    tx /= len; ty /= len; tz /= len

    var rx = -tz
    var rz = tx
    val rLen = sqrt(rx * rx + rz * rz).coerceAtLeast(0.001f)
    rx /= rLen; rz /= rLen

    return SplineFrame(x, y, z, tx, ty, tz, rx, rz)
  }

  fun update(dt: Float) {
    for (pad in boostPads) {
      if (pad.cooldown > 0f) pad.cooldown = (pad.cooldown - dt).coerceAtLeast(0f)
    }
  }

  fun draw(rc: RenderContext, time: Float, playerDist: Float, enableVolumetrics: Boolean) {
    // Sky dome & Sun
    rc.push()
    rc.translate(0f, 0f, -playerDist)
    rc.draw(skyDome, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0.14f, material = MaterialKind.SKY)
    rc.pop()

    rc.push()
    rc.translate(90f, 155f, -playerDist - 540f)
    rc.scale(56f, 56f, 6f)
    rc.draw(SharedMeshes.unitSphere, trackDef.sunColor, trackDef.sunColor, 0.78f, material = MaterialKind.SKY)
    rc.pop()

    // Ground & Track surface with procedural terrain normal/roughness
    rc.draw(groundMesh, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)
    rc.push()
    rc.translate(0f, 0.02f, 0f)
    rc.draw(trackMesh, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)
    rc.pop()

    // Draw GPU-batched repeated environment props in ONE draw call!
    batchedStaticProps?.let {
      rc.draw(it, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)
    }

    val minDist = (playerDist - 40f).coerceAtLeast(0f)
    val maxDist = (playerDist + 270f).coerceAtMost(length)

    // Start, Checkpoint 1, Checkpoint 2 & Finish Gates
    drawGate(rc, 0.01f * length, isFinish = false, isCheckpoint = false)
    for (cf in checkpointFractions) {
      val cd = cf * length
      if (cd in minDist..maxDist) drawGate(rc, cd, isFinish = false, isCheckpoint = true)
    }
    drawGate(rc, 0.992f * length, isFinish = true, isCheckpoint = false)

    // Distant Royal Castle / Landmark beyond finish line
    drawCastle(rc, endFrame.x + 12f, endFrame.y - 4f, endFrame.z - 95f)

    // Volumetric sun shafts ahead on the track
    if (enableVolumetrics) {
      for (k in 1..3) {
        val bd = (playerDist + k * 72f).coerceAtMost(length)
        val bf = getFrameAtDistance(bd)
        val offset = if (k % 2 == 0) 9f else -9f
        rc.drawVolumetricBeam(bf.x + offset, bf.y + 22f, bf.z, 0f, -20f, 16f, 52f, trackDef.sunColor, 0.14f)
      }
    }

    // Animated landmarks culled to visible window
    val rainbowArchCols = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFB347.toInt(), 0xFFFFF375.toInt(), 0xFF7BE495.toInt(), 0xFF6EC6FF.toInt(), 0xFFA685E2.toInt())
    for (p in landmarks) {
      val dz = -p.z - playerDist
      if (dz < -40f || dz > 290f) continue
      when (p.type) {
        0 -> {
          val by = p.y + sin(time * 2.6f + p.phase) * 0.65f
          val flap = sin(time * 12f + p.phase) * 35f
          for (s in intArrayOf(-1, 1)) {
            rc.push(); rc.translate(p.x + s * 0.2f, by, p.z); rc.rotateZ(s * flap); rc.scale(0.45f, 0.05f, 0.55f)
            rc.draw(SharedMeshes.unitBox, p.color, p.color, 0.35f, material = MaterialKind.CRYSTAL); rc.pop()
          }
        }
        1 -> {
          rc.push(); rc.translate(p.x, p.y, p.z); rc.rotateY(p.yawDeg)
          rainbowArchCols.forEachIndexed { idx, col ->
            rc.push(); val sc = 22f - idx * 1.1f; rc.scale(sc, sc, 4f)
            rc.draw(SharedMeshes.torusHalf, col, col, 0.35f, material = MaterialKind.CRYSTAL); rc.pop()
          }
          rc.pop()
        }
        2 -> {
          rc.push(); rc.translate(p.x, p.y + sin(time * 1.6f + p.phase) * 0.45f, p.z)
          rc.rotateY(time * 35f); rc.scale(0.95f, p.scale, 0.95f)
          rc.draw(SharedMeshes.crystal, p.color, p.color, 0.38f, material = MaterialKind.CRYSTAL); rc.pop()
        }
        4 -> {
          rc.push(); rc.translate(p.x, p.y + sin(time * 2f + p.phase) * 0.25f, p.z)
          rc.scale(p.scale, p.scale * 1.1f, p.scale)
          rc.draw(SharedMeshes.unitSphere, p.color, p.color, 0.6f, material = MaterialKind.CRYSTAL); rc.pop()
        }
        5 -> {
          rc.push(); rc.translate(p.x, p.y, p.z)
          rc.push(); rc.rotateX(180f); rc.scale(9f, 7f, 9f); rc.draw(SharedMeshes.cone, p.color, material = MaterialKind.TERRAIN); rc.pop()
          rc.push(); rc.translate(0f, 4.5f, 0f); rc.scale(2.4f, 9f, 2.4f); rc.draw(SharedMeshes.cylinder, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.22f, material = MaterialKind.GOLD); rc.pop()
          rc.pop()
        }
      }
    }

    // Collectibles (Coins)
    for (c in coins) {
      if (c.collected || c.distance < minDist || c.distance > maxDist) continue
      rc.push()
      rc.translate(c.x, c.y + sin(time * 3.5f + c.distance * 0.1f) * 0.2f, c.z)
      rc.rotateY(time * 180f)
      rc.rotateX(90f)
      rc.draw(SharedMeshes.coin, 0xFFFFD740.toInt(), 0xFFFFD740.toInt(), 0.42f, material = MaterialKind.GOLD)
      rc.pop()
    }

    // Boost Pads & Rings
    for (pad in boostPads) {
      if (pad.distance < minDist || pad.distance > maxDist) continue
      rc.push()
      rc.translate(pad.x, pad.y, pad.z)
      rc.rotateY(pad.yawDeg)
      rc.scale(2.7f, 0.12f, 4.4f)
      rc.draw(SharedMeshes.unitBox, trackDef.accentColor, trackDef.accentColor, 0.48f, material = MaterialKind.CRYSTAL)
      rc.pop()

      rc.push()
      rc.translate(pad.x, pad.y + (if (pad.isAerialRing) 2.6f else 1.45f), pad.z)
      rc.rotateY(pad.yawDeg)
      rc.rotateZ(time * 95f)
      rc.scale(2.7f, 2.7f, 2.7f)
      rc.draw(SharedMeshes.torusFull, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.48f, material = MaterialKind.GOLD)
      rc.pop()
    }

    // Obstacles with contact shadow discs
    for (o in obstacles) {
      if (o.distance < minDist || o.distance > maxDist) continue
      rc.drawShadowDisc(o.x, o.y - 0.62f, o.z, 2.8f, 2.2f, 0.36f)
      rc.push()
      rc.translate(o.x, o.y, o.z)
      rc.push(); rc.scale(2.1f, 1.3f, 1.7f); rc.draw(SharedMeshes.unitSphere, trackDef.accentColor, material = MaterialKind.TERRAIN); rc.pop()
      rc.push(); rc.translate(0f, 0.72f, 0f); rc.scale(0.85f, 0.85f, 0.85f)
      rc.draw(SharedMeshes.crystal, 0xFFFF80AB.toInt(), 0xFFFF80AB.toInt(), 0.28f, material = MaterialKind.CRYSTAL); rc.pop()
      rc.pop()
    }
  }

  private fun drawGate(rc: RenderContext, dist: Float, isFinish: Boolean, isCheckpoint: Boolean) {
    val f = getFrameAtDistance(dist)
    val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
    val bannerCol = if (isFinish) 0xFFF6D47C.toInt() else if (isCheckpoint) 0xFF9570D9.toInt() else 0xFFF4A4C7.toInt()
    rc.push()
    rc.translate(f.x, f.y, f.z)
    rc.rotateY(yaw)

    for (s in intArrayOf(-1, 1)) {
      rc.push(); rc.translate(s * (halfWidth + 0.55f), 4.1f, 0f); rc.scale(0.95f, 8.2f, 0.95f)
      rc.draw(SharedMeshes.cylinder, 0xFFFFF8F0.toInt(), material = MaterialKind.TERRAIN); rc.pop()
      rc.push(); rc.translate(s * (halfWidth + 0.55f), 9.0f, 0f); rc.scale(1.4f, 1.8f, 1.4f)
      rc.draw(SharedMeshes.cone, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.28f, material = MaterialKind.GOLD); rc.pop()
    }
    rc.push(); rc.translate(0f, 7.6f, 0f); rc.scale(halfWidth * 2f + 1.5f, if (isCheckpoint) 0.95f else 1.45f, 0.7f)
    rc.draw(SharedMeshes.unitBox, bannerCol, bannerCol, 0.36f, material = MaterialKind.CRYSTAL); rc.pop()

    if (isFinish || isCheckpoint) {
      rc.push(); rc.translate(0f, 0.08f, 0f); rc.scale(halfWidth * 2f, 0.08f, if (isFinish) 2.4f else 1.1f)
      rc.draw(SharedMeshes.unitBox, bannerCol, bannerCol, 0.42f, material = MaterialKind.GOLD); rc.pop()
    }
    rc.pop()
  }

  private fun drawCastle(rc: RenderContext, x: Float, y: Float, z: Float) {
    val roofCol = trackDef.accentColor
    rc.push()
    rc.translate(x, y, z)
    rc.scale(2.2f, 2.2f, 2.2f)
    rc.push(); rc.translate(0f, 10f, 0f); rc.scale(16f, 20f, 14f); rc.draw(SharedMeshes.unitBox, 0xFFFFF3E6.toInt(), material = MaterialKind.TERRAIN); rc.pop()
    rc.push(); rc.translate(0f, 18f, 0f); rc.scale(7.2f, 30f, 7.2f); rc.draw(SharedMeshes.cylinder, 0xFFFFF3E6.toInt(), material = MaterialKind.TERRAIN); rc.pop()
    rc.push(); rc.translate(0f, 38f, 0f); rc.scale(8.8f, 12f, 8.8f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.22f, material = MaterialKind.CRYSTAL); rc.pop()
    rc.push(); rc.translate(0f, 45f, 0f); rc.scale(2.2f, 2.2f, 2.2f); rc.draw(SharedMeshes.crystal, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.55f, material = MaterialKind.GOLD); rc.pop()

    for (t in arrayOf(floatArrayOf(-9f, 6f, 22f), floatArrayOf(9f, 6f, 22f), floatArrayOf(-9f, -6f, 20f), floatArrayOf(9f, -6f, 20f))) {
      rc.push(); rc.translate(t[0], t[2] * 0.5f, t[1]); rc.scale(4.8f, t[2], 4.8f); rc.draw(SharedMeshes.cylinder, 0xFFFFF3E6.toInt(), material = MaterialKind.TERRAIN); rc.pop()
      rc.push(); rc.translate(t[0], t[2] + 4f, t[1]); rc.scale(6f, 8f, 6f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.22f, material = MaterialKind.CRYSTAL); rc.pop()
    }
    rc.pop()
  }

  /**
   * Releases GPU buffers allocated for this track's static meshes.
   * Must be called on the GL thread when switching tracks or leaving race mode.
   */
  fun dispose() {
    skyDome.dispose()
    trackMesh.dispose()
    groundMesh.dispose()
    batchedStaticProps?.dispose()
  }
}
