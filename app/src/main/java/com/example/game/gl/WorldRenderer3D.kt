package com.example.game.gl

import com.example.game.model.GraphicsQuality
import com.example.game.model.TrackDef
import com.example.game.world.AnimatedEnvironmentObject
import com.example.game.world.EnvironmentCatalog
import com.example.game.world.EnvironmentDefinition
import com.example.game.world.EnvironmentLodManager
import com.example.game.world.EnvironmentObjectBatch
import com.example.game.world.GateStyle
import com.example.game.world.QualityWorldConfig
import com.example.game.world.TerrainMeshFactory
import com.example.game.world.TrackGeometryBuilder
import com.example.game.world.TrackSpline
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Coordinates the complete layered OpenGL ES 2.0 world rendering pass for any of the 10
 * fantasy racing environments:
 * 1. Sky dome + solar disc + drifting clouds + optional stars
 * 2. Distant horizon silhouette ring (parallax depth)
 * 3. Corridor-carved rolling terrain mesh
 * 4. Controlled animated water surface (where enabled)
 * 5. Multi-strip track surface with beveled curbs & embankment
 * 6. Material-batched static scenery (minimal draw calls)
 * 7. Biome-specific Start / Checkpoint / Finish gates
 * 8. Hero landmark beyond the finish line
 * 9. Translucent billboard light rays (ES 2.0 approximation, NOT true volumetric ray-marching)
 * 10. Distance-culled animated environment props
 * 11. Collectibles, boost pads/rings, and obstacles with contact shadows
 */
class WorldRenderer3D(
  val trackDef: TrackDef,
  val quality: GraphicsQuality
) {
  val env: EnvironmentDefinition = EnvironmentCatalog.forTrack(trackDef)
  val config: QualityWorldConfig = EnvironmentLodManager.configFor(quality)
  val length: Float = trackDef.length
  val halfWidth: Float = env.surface.halfWidth
  val checkpointFractions: FloatArray = floatArrayOf(0.33f, 0.66f)

  val spline = TrackSpline(env, length, config.trackSamples)
  private val skyRenderer = SkyRenderer(env)
  private val trackMesh: Mesh3D = TrackGeometryBuilder.buildTrackSurface(spline, config.trackSamples).toMesh3D()
  private val terrainMesh: Mesh3D = TerrainMeshFactory.buildCorridorTerrain(spline, config.terrainSegmentsAlong, config.terrainCrossRings).toMesh3D()
  private val waterMesh: Mesh3D? = if (env.atmosphere.waterEnabled) TerrainMeshFactory.buildWaterSurface(env, length).toMesh3D() else null
  private val horizonRing: Mesh3D? = if (config.enableDistantHorizon) TerrainMeshFactory.buildHorizonRing(env).toMesh3D() else null
  private val batchedStaticGroups: List<Pair<MaterialKind, Mesh3D>>
  private val animatedObjects = ArrayList<AnimatedEnvironmentObject>()
  private val endFrame: SplineFrame = spline.getFrameAtDistance(length)

  val coins = ArrayList<TrackCoin>()
  val boostPads = ArrayList<TrackBoostPad>()
  val obstacles = ArrayList<TrackObstacle>()

  init {
    val batch = EnvironmentObjectBatch()
    EnvironmentSceneryBuilder.populate(env, spline, config, batch, animatedObjects)
    batchedStaticGroups = batch.buildAll()

    // Gameplay collectibles, boost pads & forgiving obstacles (exact coordinate compatibility preserved)
    val lanes = floatArrayOf(-4.4f, 0f, 4.4f)
    val coinCount = 90
    for (i in 0 until coinCount) {
      val d = (0.03f + (i.toFloat() / coinCount) * 0.94f) * length
      val lane = lanes[(i / 3) % 3]
      val f = spline.getFrameAtDistance(d)
      coins.add(TrackCoin(d, lane, f.x + f.rx * lane, f.y + 1.35f, f.z + f.rz * lane))
    }

    val padCount = 20
    for (i in 0 until padCount) {
      val d = (0.05f + (i.toFloat() / padCount) * 0.90f) * length
      val lane = lanes[(i * 2) % 3]
      val f = spline.getFrameAtDistance(d)
      val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
      val aerial = (trackDef.id == "cloud_palace" || trackDef.id == "celestial_kingdom") && i % 2 == 1
      boostPads.add(TrackBoostPad(d, lane, f.x + f.rx * lane, f.y + 0.1f, f.z + f.rz * lane, yaw, aerial))
    }

    val obsCount = when (trackDef.difficulty) {
      "Easy" -> 20
      "Medium" -> 24
      else -> 28
    }
    for (i in 0 until obsCount) {
      val d = (0.06f + (i.toFloat() / obsCount) * 0.88f) * length
      val lane = lanes[(i + 1) % 3]
      val f = spline.getFrameAtDistance(d)
      obstacles.add(TrackObstacle(d, lane, f.x + f.rx * lane, f.y + 0.65f, f.z + f.rz * lane))
    }
  }

  fun getFrameAtDistance(dist: Float): SplineFrame = spline.getFrameAtDistance(dist)

  fun update(dt: Float) {
    for (i in boostPads.indices) {
      val pad = boostPads[i]
      if (pad.cooldown > 0f) pad.cooldown = (pad.cooldown - dt).coerceAtLeast(0f)
    }
  }

  fun draw(rc: RenderContext, time: Float, playerDist: Float, enableVolumetrics: Boolean) {
    val pf = spline.getFrameAtDistance(playerDist)

    // 1. Sky dome, solar disc, drifting clouds, optional starfield
    skyRenderer.draw(rc, pf.x, pf.y * 0.3f, pf.z, time, enableClouds = quality != GraphicsQuality.LOW)

    // 2. Distant horizon silhouette ring centered around the player for parallax depth
    horizonRing?.let { ring ->
      rc.push()
      rc.translate(pf.x, 0f, pf.z)
      rc.draw(ring, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)
      rc.pop()
    }

    // 3. Corridor-carved rolling terrain
    rc.draw(terrainMesh, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)

    // 4. Controlled animated water surface (gentle ES 2.0 offset shimmer)
    waterMesh?.let { wm ->
      rc.push()
      if (config.enableWaterShimmer) {
        rc.translate(0f, sin(time * 1.1f) * 0.16f, sin(time * 0.7f) * 1.4f)
      }
      rc.draw(wm, 0xFFFFFFFF.toInt(), 0xFF8EF0E6.toInt(), 0.10f, alpha = 0.86f, material = MaterialKind.CRYSTAL)
      rc.pop()
    }

    // 5. Multi-strip track ribbon with curbs & embankment
    rc.draw(trackMesh, 0xFFFFFFFF.toInt(), material = MaterialKind.TERRAIN)

    // 6. Material-batched static scenery (1 draw call per active MaterialKind)
    for (i in batchedStaticGroups.indices) {
      val (mat, mesh) = batchedStaticGroups[i]
      rc.draw(mesh, 0xFFFFFFFF.toInt(), material = mat)
    }

    val minDist = (playerDist - config.visibleBehind).coerceAtLeast(0f)
    val maxDist = (playerDist + config.visibleAhead).coerceAtMost(length)

    // 7. Start, Checkpoints & Finish royal arches
    drawGate(rc, 0.01f * length, isFinish = false, isCheckpoint = false)
    for (cf in checkpointFractions) {
      val cd = cf * length
      if (cd in minDist..maxDist) drawGate(rc, cd, isFinish = false, isCheckpoint = true)
    }
    drawGate(rc, 0.992f * length, isFinish = true, isCheckpoint = false)

    // 8. Biome-distinct hero landmark beyond finish line
    EnvironmentSceneryBuilder.drawHeroLandmark(rc, env, endFrame.x + 10f, endFrame.y - 4f, endFrame.z - 98f)

    // 9. Lightweight additive light-ray billboard approximation
    if (enableVolumetrics && config.maxVolumetricShafts > 0) {
      for (k in 1..config.maxVolumetricShafts) {
        val bd = (playerDist + k * 68f).coerceAtMost(length)
        val bf = spline.getFrameAtDistance(bd)
        val offset = if (k % 2 == 0) 9.5f else -9.5f
        rc.drawVolumetricBeam(
          bf.x + offset, bf.y + 22f, bf.z,
          0f, -20f, 16f, 52f,
          env.atmosphere.shaftColor, env.atmosphere.shaftAlpha
        )
      }
    }

    // 10. Animated world props (distance-culled)
    EnvironmentAnimationSystem.draw(rc, animatedObjects, time, playerDist, config)

    // 11. Gameplay collectibles, boost pads & obstacles
    for (i in coins.indices) {
      val c = coins[i]
      if (c.collected || c.distance < minDist || c.distance > maxDist) continue
      rc.push()
      rc.translate(c.x, c.y + sin(time * 3.5f + c.distance * 0.1f) * 0.2f, c.z)
      rc.rotateY(time * 180f)
      rc.rotateX(90f)
      rc.draw(SharedMeshes.coin, 0xFFFFD740.toInt(), 0xFFFFD740.toInt(), 0.42f, material = MaterialKind.GOLD)
      rc.pop()
    }

    for (i in boostPads.indices) {
      val pad = boostPads[i]
      if (pad.distance < minDist || pad.distance > maxDist) continue
      rc.push()
      rc.translate(pad.x, pad.y, pad.z)
      rc.rotateY(pad.yawDeg)
      rc.scale(2.7f, 0.12f, 4.4f)
      rc.draw(SharedMeshes.unitBox, env.surface.accentColor, env.surface.accentColor, 0.48f, material = MaterialKind.CRYSTAL)
      rc.pop()

      rc.push()
      rc.translate(pad.x, pad.y + (if (pad.isAerialRing) 2.6f else 1.45f), pad.z)
      rc.rotateY(pad.yawDeg)
      rc.rotateZ(time * 95f)
      rc.scale(2.7f, 2.7f, 2.7f)
      rc.draw(SharedMeshes.torusFull, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.48f, material = MaterialKind.GOLD)
      rc.pop()
    }

    for (i in obstacles.indices) {
      val o = obstacles[i]
      if (o.distance < minDist || o.distance > maxDist) continue
      if (config.enableShadows) rc.drawShadowDisc(o.x, o.y - 0.62f, o.z, 2.8f, 2.2f, 0.36f)
      rc.push()
      rc.translate(o.x, o.y, o.z)
      rc.push(); rc.scale(2.1f, 1.3f, 1.7f); rc.draw(EnvironmentAssetFactory.rockBoulder, env.surface.accentColor, material = MaterialKind.TERRAIN); rc.pop()
      rc.push(); rc.translate(0f, 0.92f, 0f); rc.scale(0.65f, 0.65f, 0.65f)
      rc.draw(EnvironmentAssetFactory.crystalCluster, 0xFFFF80AB.toInt(), 0xFFFF80AB.toInt(), 0.28f, material = MaterialKind.CRYSTAL); rc.pop()
      rc.pop()
    }
  }

  private fun drawGate(rc: RenderContext, dist: Float, isFinish: Boolean, isCheckpoint: Boolean) {
    val f = spline.getFrameAtDistance(dist)
    val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
    val sc = env.scenery
    val bannerCol = if (isFinish) 0xFFF6D47C.toInt() else if (isCheckpoint) sc.secondaryAccentColor else sc.primaryAccentColor
    val pillarCol = when (sc.gateStyle) {
      GateStyle.TORII_GATE -> 0xFFD93B3B.toInt()
      GateStyle.ICE_ARCH -> 0xFFD9F7FF.toInt()
      GateStyle.DESERT_PYLON -> 0xFFE6B668.toInt()
      else -> sc.structureColor
    }

    rc.push()
    rc.translate(f.x, f.y, f.z)
    rc.rotateY(yaw)

    for (s in intArrayOf(-1, 1)) {
      rc.push(); rc.translate(s * (halfWidth + 0.65f), 4.2f, 0f); rc.scale(0.95f, 8.4f, 0.95f)
      rc.draw(SharedMeshes.cylinder, pillarCol, material = MaterialKind.TERRAIN); rc.pop()
      rc.push(); rc.translate(s * (halfWidth + 0.65f), 9.2f, 0f); rc.scale(1.45f, 1.85f, 1.45f)
      rc.draw(SharedMeshes.cone, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.30f, material = MaterialKind.GOLD); rc.pop()
    }

    if (sc.gateStyle == GateStyle.RAINBOW_ARCH || sc.gateStyle == GateStyle.ROSE_ARCH || sc.gateStyle == GateStyle.CORAL_ARCH) {
      rc.push(); rc.scale(halfWidth * 2.1f, 18.5f, 1.6f)
      rc.draw(SharedMeshes.torusHalf, bannerCol, bannerCol, 0.34f, material = MaterialKind.CRYSTAL); rc.pop()
    }
    rc.push(); rc.translate(0f, 7.8f, 0f); rc.scale(halfWidth * 2f + 1.8f, if (isCheckpoint) 0.95f else 1.55f, 0.72f)
    rc.draw(SharedMeshes.unitBox, bannerCol, bannerCol, 0.38f, material = MaterialKind.CRYSTAL); rc.pop()

    if (isFinish || isCheckpoint) {
      rc.push(); rc.translate(0f, 0.08f, 0f); rc.scale(halfWidth * 2f, 0.08f, if (isFinish) 2.6f else 1.15f)
      rc.draw(SharedMeshes.unitBox, bannerCol, bannerCol, 0.44f, material = MaterialKind.GOLD); rc.pop()
    }
    rc.pop()
  }

  fun dispose() {
    skyRenderer.dispose()
    trackMesh.dispose()
    terrainMesh.dispose()
    waterMesh?.dispose()
    horizonRing?.dispose()
    for (i in batchedStaticGroups.indices) {
      batchedStaticGroups[i].second.dispose()
    }
  }
}
