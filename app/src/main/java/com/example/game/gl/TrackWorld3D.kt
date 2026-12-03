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

private data class EnvProp(
  val type: Int, // 0=fence, 1=flower, 2=butterfly, 3=rainbowArch, 4=crystal, 5=waterfall, 6=cloud, 7=island
  val x: Float,
  val y: Float,
  val z: Float,
  val yawDeg: Float,
  val color: Int,
  val scale: Float,
  val phase: Float
)

class TrackWorld3D(val trackDef: TrackDef, qualityScale: Float) {
  val length = trackDef.length
  val halfWidth = 7.4f
  private val samples = 240
  private val samplePoints = Array(samples + 1) { FloatArray(3) }

  private val skyDome: Mesh3D = MeshFactory.createSkyDome(trackDef.skyTopColor, trackDef.skyHorizonColor)
  private val trackMesh: Mesh3D
  private val groundMesh: Mesh3D
  private val endFrame: SplineFrame

  val coins = ArrayList<TrackCoin>()
  val boostPads = ArrayList<TrackBoostPad>()
  val obstacles = ArrayList<TrackObstacle>()
  private val props = ArrayList<EnvProp>()

  init {
    // Generate smooth 3D spline centerline
    for (i in 0..samples) {
      val t = i.toFloat() / samples
      val z = -t * length
      val x: Float
      val y: Float
      when (trackDef.id) {
        "royal_garden" -> {
          x = sin(t * PI.toFloat() * 3.2f) * 38f
          y = sin(t * PI.toFloat() * 2.0f) * 3.5f
        }
        "rainbow_kingdom" -> {
          x = sin(t * PI.toFloat() * 4.0f) * 48f + cos(t * PI.toFloat() * 2f) * 14f
          y = sin(t * PI.toFloat() * 3.0f) * 6.5f
        }
        else -> {
          x = sin(t * PI.toFloat() * 3.8f) * 56f
          y = 12f + sin(t * PI.toFloat() * 4.0f) * 9.5f
        }
      }
      samplePoints[i][0] = x
      samplePoints[i][1] = y
      samplePoints[i][2] = z
    }

    // Build Track Ribbon Mesh with vibrant vertex colors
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
        val c1 = rainbowCols[i % rainbowCols.size]
        val c2 = rainbowCols[(i + 2) % rainbowCols.size]
        leftCols.add(c1)
        rightCols.add(c2)
      } else {
        val stripe = if (i % 4 < 2) 1.0f else 0.94f
        leftCols.add(floatArrayOf(baseR * stripe, baseG * stripe, baseB * stripe))
        rightCols.add(floatArrayOf(baseR * stripe, baseG * stripe, baseB * stripe))
      }
    }
    trackMesh = MeshFactory.createRibbon(leftPts, rightPts, leftCols, rightCols)

    // Ground / Cloud Sea Mesh
    val groundY = if (trackDef.id == "cloud_palace") -18f else -6.5f
    val gCol = when (trackDef.id) {
      "royal_garden" -> floatArrayOf(0.56f, 0.84f, 0.58f)
      "rainbow_kingdom" -> floatArrayOf(0.70f, 0.62f, 0.86f)
      else -> floatArrayOf(1.0f, 0.92f, 0.96f)
    }
    groundMesh = MeshFactory.createRibbon(
      listOf(floatArrayOf(-750f, groundY, 220f), floatArrayOf(-750f, groundY, -length - 450f)),
      listOf(floatArrayOf(750f, groundY, 220f), floatArrayOf(750f, groundY, -length - 450f)),
      listOf(gCol, gCol),
      listOf(gCol, gCol)
    )

    endFrame = getFrameAtDistance(length)

    // Populate Environment Props
    val propCount = (64 * qualityScale).toInt().coerceAtLeast(24)
    val flowerColors = intArrayOf(0xFFFF85B3.toInt(), 0xFFFFD1DC.toInt(), 0xFFFFE066.toInt(), 0xFFD4B8FF.toInt())
    val crystalColors = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFB347.toInt(), 0xFF7BE495.toInt(), 0xFF6EC6FF.toInt(), 0xFFA685E2.toInt())

    for (i in 0 until propCount) {
      val d = ((i + 0.4f) / propCount) * length
      val f = getFrameAtDistance(d)
      val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
      val side = if (i % 2 == 0) 1f else -1f

      when (trackDef.id) {
        "royal_garden" -> {
          // White fences on both sides + blossoms + butterflies
          for (s in floatArrayOf(-1f, 1f)) {
            props.add(EnvProp(0, f.x + f.rx * s * (halfWidth + 0.8f), f.y + 0.65f, f.z + f.rz * s * (halfWidth + 0.8f), yaw, 0xFFFFF8F0.toInt(), 1f, i.toFloat()))
            val flDist = halfWidth + 3.2f + (i % 5) * 2.5f
            props.add(EnvProp(1, f.x + f.rx * s * flDist, f.y - 0.3f, f.z + f.rz * s * flDist, 0f, flowerColors[i % flowerColors.size], 0.9f + (i % 3) * 0.3f, i.toFloat()))
          }
          if (i % 3 == 0) {
            val bx = f.x + ((i % 7) - 3) * 2.4f
            props.add(EnvProp(2, bx, f.y + 2.8f, f.z, yaw, if (i % 2 == 0) 0xFFFFD76A.toInt() else 0xFFFF80AB.toInt(), 1f, i.toFloat()))
          }
        }
        "rainbow_kingdom" -> {
          val cx = f.x + f.rx * side * (halfWidth + 4.5f + (i % 3) * 2.4f)
          val cz = f.z + f.rz * side * (halfWidth + 4.5f + (i % 3) * 2.4f)
          props.add(EnvProp(4, cx, f.y + 1.4f, cz, yaw, crystalColors[i % crystalColors.size], 1.4f + (i % 3) * 0.45f, i * 0.6f))
          if (i % 10 == 0) {
            props.add(EnvProp(3, f.x, f.y, f.z, yaw, 0xFFFFFFFF.toInt(), 1f, i.toFloat()))
          }
          if (i % 12 == 0) {
            props.add(EnvProp(5, cx + side * 10f, f.y - 4f, cz, yaw, 0xFFA8DDF5.toInt(), 1f, i.toFloat()))
          }
        }
        else -> {
          val cx = f.x + f.rx * side * (halfWidth + 7.5f + (i % 4) * 3.5f)
          val cz = f.z + f.rz * side * (halfWidth + 7.5f + (i % 4) * 3.5f)
          props.add(EnvProp(6, cx, f.y - 1.5f + ((i % 3) - 1) * 2.2f, cz, yaw, 0xFFFFFFFF.toInt(), 1f, i * 0.5f))
          if (i % 6 == 0) {
            props.add(EnvProp(7, cx + side * 7f, f.y + 1f, cz, yaw, 0xFFF4A4C7.toInt(), 1f, i.toFloat()))
          }
        }
      }
    }

    // Collectibles, Speed Pads & Forgiving Obstacles
    val lanes = floatArrayOf(-4.2f, 0f, 4.2f)
    for (i in 0 until 34) {
      val d = (0.05f + (i / 34f) * 0.90f) * length
      val lane = lanes[(i / 3) % 3]
      val f = getFrameAtDistance(d)
      coins.add(TrackCoin(d, lane, f.x + f.rx * lane, f.y + 1.35f, f.z + f.rz * lane))
    }

    for (i in 0 until 9) {
      val d = (0.09f + i * 0.10f) * length
      val lane = lanes[(i * 2) % 3]
      val f = getFrameAtDistance(d)
      val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
      boostPads.add(
        TrackBoostPad(
          d, lane,
          f.x + f.rx * lane, f.y + 0.1f, f.z + f.rz * lane,
          yaw,
          trackDef.id == "cloud_palace" && i % 2 == 1
        )
      )
    }

    val obsCount = if (trackDef.id == "royal_garden") 8 else 11
    for (i in 0 until obsCount) {
      val d = (0.11f + (i.toFloat() / obsCount) * 0.82f) * length
      val lane = lanes[(i + 1) % 3]
      val f = getFrameAtDistance(d)
      obstacles.add(TrackObstacle(d, lane, f.x + f.rx * lane, f.y + 0.65f, f.z + f.rz * lane))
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

    // Right = cross(tangent, up(0,1,0)) = (-tz, 0, tx) normalized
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

  fun draw(rc: RenderContext, time: Float, playerDist: Float) {
    // Sky dome & Sun
    rc.push()
    rc.translate(0f, 0f, -playerDist)
    rc.draw(skyDome, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0.12f)
    rc.pop()

    rc.push()
    rc.translate(80f, 145f, -playerDist - 500f)
    rc.scale(52f, 52f, 6f)
    rc.draw(SharedMeshes.unitSphere, 0xFFFFE49E.toInt(), 0xFFFFE49E.toInt(), 0.7f)
    rc.pop()

    // Ground & Track surface
    rc.draw(groundMesh, 0xFFFFFFFF.toInt())
    rc.push()
    rc.translate(0f, 0.02f, 0f)
    rc.draw(trackMesh, 0xFFFFFFFF.toInt())
    rc.pop()

    // Golden Border Rails (sampled segments along track near player)
    val minDist = (playerDist - 35f).coerceAtLeast(0f)
    val maxDist = (playerDist + 240f).coerceAtMost(length)

    // Start & Finish Gates
    drawGate(rc, 0.015f * length, false)
    drawGate(rc, 0.985f * length, true)

    // Distant Royal Golden Castle beyond finish line
    drawCastle(rc, endFrame.x + 12f, endFrame.y - 4f, endFrame.z - 90f)

    // Props culled to visible window
    val rainbowArchCols = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFB347.toInt(), 0xFFFFF375.toInt(), 0xFF7BE495.toInt(), 0xFF6EC6FF.toInt(), 0xFFA685E2.toInt())
    for (p in props) {
      val dz = -p.z - playerDist
      if (dz < -40f || dz > 280f) continue
      when (p.type) {
        0 -> { // Fence post
          rc.push(); rc.translate(p.x, p.y, p.z); rc.scale(0.28f, 1.3f, 0.28f)
          rc.draw(SharedMeshes.cylinder, p.color); rc.pop()
        }
        1 -> { // Meadow Flower
          rc.push(); rc.translate(p.x, p.y, p.z); rc.scale(p.scale, p.scale * 0.75f, p.scale)
          rc.draw(SharedMeshes.unitSphere, p.color); rc.pop()
        }
        2 -> { // Fluttering Butterfly
          val by = p.y + sin(time * 2.6f + p.phase) * 0.65f
          val flap = sin(time * 12f + p.phase) * 35f
          for (s in intArrayOf(-1, 1)) {
            rc.push(); rc.translate(p.x + s * 0.2f, by, p.z); rc.rotateZ(s * flap); rc.scale(0.45f, 0.05f, 0.55f)
            rc.draw(SharedMeshes.unitBox, p.color, p.color, 0.35f); rc.pop()
          }
        }
        3 -> { // Rainbow Arch
          rc.push(); rc.translate(p.x, p.y, p.z); rc.rotateY(p.yawDeg)
          rainbowArchCols.forEachIndexed { idx, col ->
            rc.push()
            val sc = 22f - idx * 1.1f
            rc.scale(sc, sc, 4f)
            rc.draw(SharedMeshes.torusHalf, col, col, 0.35f)
            rc.pop()
          }
          rc.pop()
        }
        4 -> { // Floating Crystal
          rc.push(); rc.translate(p.x, p.y + sin(time * 1.6f + p.phase) * 0.45f, p.z)
          rc.rotateY(time * 35f); rc.scale(0.9f, p.scale, 0.9f)
          rc.draw(SharedMeshes.crystal, p.color, p.color, 0.35f); rc.pop()
        }
        5 -> { // Waterfall
          rc.push(); rc.translate(p.x, p.y, p.z); rc.rotateY(p.yawDeg); rc.scale(7f, 24f, 0.5f)
          rc.draw(SharedMeshes.unitBox, p.color, p.color, 0.25f); rc.pop()
        }
        6 -> { // Fluffy Cloud
          val cy = p.y + sin(time * 1.4f + p.phase) * 0.4f
          for (c in -1..1) {
            rc.push(); rc.translate(p.x + c * 1.9f, cy + (if (c == 0) 0.5f else 0f), p.z)
            rc.scale(3.6f, 2.4f, 3.2f); rc.draw(SharedMeshes.unitSphere, p.color); rc.pop()
          }
        }
        7 -> { // Floating Island + Golden Spire
          rc.push(); rc.translate(p.x, p.y, p.z)
          rc.push(); rc.rotateX(180f); rc.scale(9f, 7f, 9f); rc.draw(SharedMeshes.cone, p.color); rc.pop()
          rc.push(); rc.translate(0f, 4.5f, 0f); rc.scale(2.4f, 9f, 2.4f); rc.draw(SharedMeshes.cylinder, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.2f); rc.pop()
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
      rc.draw(SharedMeshes.coin, 0xFFFFD740.toInt(), 0xFFFFD740.toInt(), 0.35f)
      rc.pop()
    }

    // Boost Pads & Rings
    for (pad in boostPads) {
      if (pad.distance < minDist || pad.distance > maxDist) continue
      rc.push()
      rc.translate(pad.x, pad.y, pad.z)
      rc.rotateY(pad.yawDeg)
      rc.scale(2.6f, 0.12f, 4.2f)
      rc.draw(SharedMeshes.unitBox, 0xFFF4A4C7.toInt(), 0xFFF4A4C7.toInt(), 0.45f)
      rc.pop()

      rc.push()
      rc.translate(pad.x, pad.y + (if (pad.isAerialRing) 2.5f else 1.4f), pad.z)
      rc.rotateY(pad.yawDeg)
      rc.rotateZ(time * 95f)
      rc.scale(2.6f, 2.6f, 2.6f)
      rc.draw(SharedMeshes.torusFull, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.45f)
      rc.pop()
    }

    // Obstacles
    val obsColor = when (trackDef.id) {
      "royal_garden" -> 0xFF6FCF97.toInt()
      "rainbow_kingdom" -> 0xFF9570D9.toInt()
      else -> 0xFFE3F2FD.toInt()
    }
    for (o in obstacles) {
      if (o.distance < minDist || o.distance > maxDist) continue
      rc.push()
      rc.translate(o.x, o.y, o.z)
      rc.push(); rc.scale(2.1f, 1.3f, 1.7f); rc.draw(SharedMeshes.unitSphere, obsColor); rc.pop()
      rc.push(); rc.translate(0f, 0.72f, 0f); rc.scale(0.85f, 0.85f, 0.85f)
      rc.draw(SharedMeshes.crystal, 0xFFFF80AB.toInt(), 0xFFFF80AB.toInt(), 0.25f); rc.pop()
      rc.pop()
    }
  }

  private fun drawGate(rc: RenderContext, dist: Float, isFinish: Boolean) {
    val f = getFrameAtDistance(dist)
    val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
    val bannerCol = if (isFinish) 0xFFF6D47C.toInt() else 0xFFF4A4C7.toInt()
    rc.push()
    rc.translate(f.x, f.y, f.z)
    rc.rotateY(yaw)

    for (s in intArrayOf(-1, 1)) {
      rc.push(); rc.translate(s * (halfWidth + 0.5f), 4.1f, 0f); rc.scale(0.95f, 8.2f, 0.95f)
      rc.draw(SharedMeshes.cylinder, 0xFFFFF8F0.toInt()); rc.pop()
      rc.push(); rc.translate(s * (halfWidth + 0.5f), 9.0f, 0f); rc.scale(1.4f, 1.8f, 1.4f)
      rc.draw(SharedMeshes.cone, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.25f); rc.pop()
    }
    rc.push(); rc.translate(0f, 7.6f, 0f); rc.scale(halfWidth * 2f + 1.5f, 1.4f, 0.7f)
    rc.draw(SharedMeshes.unitBox, bannerCol, bannerCol, 0.35f); rc.pop()

    if (isFinish) {
      rc.push(); rc.translate(0f, 0.08f, 0f); rc.scale(halfWidth * 2f, 0.08f, 2.2f)
      rc.draw(SharedMeshes.unitBox, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.4f); rc.pop()
    }
    rc.pop()
  }

  private fun drawCastle(rc: RenderContext, x: Float, y: Float, z: Float) {
    val roofCol = if (trackDef.id == "rainbow_kingdom") 0xFF9570D9.toInt() else 0xFFF4A4C7.toInt()
    rc.push()
    rc.translate(x, y, z)
    rc.scale(2.1f, 2.1f, 2.1f)

    rc.push(); rc.translate(0f, 10f, 0f); rc.scale(16f, 20f, 14f); rc.draw(SharedMeshes.unitBox, 0xFFFFF3E6.toInt()); rc.pop()
    rc.push(); rc.translate(0f, 18f, 0f); rc.scale(7.2f, 30f, 7.2f); rc.draw(SharedMeshes.cylinder, 0xFFFFF3E6.toInt()); rc.pop()
    rc.push(); rc.translate(0f, 38f, 0f); rc.scale(8.8f, 12f, 8.8f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.2f); rc.pop()
    rc.push(); rc.translate(0f, 45f, 0f); rc.scale(2.2f, 2.2f, 2.2f); rc.draw(SharedMeshes.crystal, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.5f); rc.pop()

    for (t in arrayOf(floatArrayOf(-9f, 6f, 22f), floatArrayOf(9f, 6f, 22f), floatArrayOf(-9f, -6f, 20f), floatArrayOf(9f, -6f, 20f))) {
      rc.push(); rc.translate(t[0], t[2] * 0.5f, t[1]); rc.scale(4.8f, t[2], 4.8f); rc.draw(SharedMeshes.cylinder, 0xFFFFF3E6.toInt()); rc.pop()
      rc.push(); rc.translate(t[0], t[2] + 4f, t[1]); rc.scale(6f, 8f, 6f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.2f); rc.pop()
    }
    rc.pop()
  }
}
