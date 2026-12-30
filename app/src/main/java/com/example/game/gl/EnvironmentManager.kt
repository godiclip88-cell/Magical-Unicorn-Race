package com.example.game.gl

import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.TrackDef
import com.example.game.world.EnvironmentCatalog
import com.example.game.world.EnvironmentDefinition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Manages active race & showcase environments safely across track switches and quality
 * changes. Reuses shared GPU meshes ([EnvironmentAssetFactory], [SharedMeshes]) and disposes
 * only per-environment GPU resources cleanly on the GL thread.
 */
class EnvironmentManager {
  var activeWorld: WorldRenderer3D? = null
    private set

  private var showcaseTrackId: String = GameCatalog.tracks.first().id
  private var showcaseEnv: EnvironmentDefinition = EnvironmentCatalog.forTrackId(showcaseTrackId)
  private var showcaseSky: SkyRenderer? = null

  fun loadRaceEnvironment(track: TrackDef, quality: GraphicsQuality): WorldRenderer3D {
    val existing = activeWorld
    if (existing != null && existing.trackDef.id == track.id && existing.quality == quality) {
      // Reset collectible/pad state safely without rebuilding GPU buffers
      for (i in existing.coins.indices) existing.coins[i].collected = false
      for (i in existing.boostPads.indices) existing.boostPads[i].cooldown = 0f
      return existing
    }
    existing?.dispose()
    val created = WorldRenderer3D(track, quality)
    activeWorld = created
    return created
  }

  fun releaseRaceEnvironment() {
    activeWorld?.dispose()
    activeWorld = null
  }

  fun selectShowcaseEnvironment(trackId: String): EnvironmentDefinition {
    if (showcaseTrackId != trackId) {
      showcaseTrackId = trackId
      showcaseEnv = EnvironmentCatalog.forTrackId(trackId)
      showcaseSky?.dispose()
      showcaseSky = null
    }
    return showcaseEnv
  }

  fun currentShowcaseEnvironment(): EnvironmentDefinition = showcaseEnv

  /**
   * Renders the active track's themed sky, meadow podium, and subtle flora ring behind
   * Menu, Track Selection, and Character Studio views without altering character framing.
   */
  fun drawShowcaseBackdrop(
    rc: RenderContext,
    elapsedTime: Float,
    quality: GraphicsQuality
  ) {
    val env = showcaseEnv
    val stage = env.showcase
    val sky = showcaseSky ?: SkyRenderer(env).also { showcaseSky = it }

    sky.draw(rc, 0f, 0f, 0f, elapsedTime, enableClouds = quality != GraphicsQuality.LOW)

    // Wide themed ground plane
    rc.push(); rc.translate(0f, -0.25f, 0f); rc.scale(62f, 0.5f, 62f)
    rc.draw(SharedMeshes.cylinder, stage.meadowColor, material = MaterialKind.TERRAIN); rc.pop()

    // Marble/royal podium & golden rim
    rc.push(); rc.translate(0f, 0.18f, 0f); rc.scale(5.5f, 0.35f, 5.5f)
    rc.draw(SharedMeshes.cylinder, stage.podiumTopColor, material = MaterialKind.TERRAIN); rc.pop()

    rc.push(); rc.translate(0f, 0.36f, 0f); rc.rotateX(90f); rc.scale(5.4f, 5.4f, 1.5f)
    rc.draw(SharedMeshes.torusFull, stage.podiumRimColor, stage.podiumRimColor, 0.25f, material = MaterialKind.GOLD); rc.pop()

    // Biome-matching decorative ring props around the podium (never blocking camera)
    val propCount = if (quality == GraphicsQuality.LOW) 8 else 14
    for (i in 0 until propCount) {
      val a = (i.toFloat() / propCount) * (PI.toFloat() * 2f)
      val dist = 3.9f + (i % 3) * 1.45f
      val px = cos(a) * dist
      val pz = sin(a) * dist
      val col = if (i % 2 == 0) stage.propColorA else stage.propColorB
      rc.push()
      rc.translate(px, 0.05f, pz)
      if (i % 3 == 0 && (env.trackId == "crystal_ice" || env.trackId == "rainbow_kingdom" || env.trackId == "celestial_kingdom" || env.trackId == "crystal_ocean")) {
        rc.scale(0.45f, 0.65f, 0.45f)
        rc.draw(EnvironmentAssetFactory.crystalCluster, col, col, 0.22f, material = MaterialKind.CRYSTAL)
      } else {
        rc.scale(0.95f, 0.85f, 0.95f)
        rc.draw(EnvironmentAssetFactory.flowerCluster, col, material = MaterialKind.COAT)
      }
      rc.pop()
    }

    // Subtle distant backdrop silhouette for studio/track selection depth
    if (quality != GraphicsQuality.LOW) {
      val ringDist = 22f
      for (i in 0 until 6) {
        val a = (i.toFloat() / 6f) * (PI.toFloat() * 2f) + 0.4f
        val bx = cos(a) * ringDist
        val bz = sin(a) * ringDist
        rc.push()
        rc.translate(bx, -0.3f, bz)
        rc.scale(1.6f, 1.5f, 1.6f)
        when (env.trackId) {
          "sakura_kingdom" -> rc.draw(EnvironmentAssetFactory.sakuraCanopy, 0xFFFFB7C5.toInt(), material = MaterialKind.MANE)
          "enchanted_forest" -> rc.draw(EnvironmentAssetFactory.pineCanopy, 0xFF3E9C67.toInt(), material = MaterialKind.TERRAIN)
          "cloud_palace" -> rc.draw(EnvironmentAssetFactory.cloudFormation, 0xFFFFFFFF.toInt(), material = MaterialKind.SKY)
          "crystal_ice", "rainbow_kingdom", "crystal_ocean" -> rc.draw(EnvironmentAssetFactory.crystalCluster, stage.propColorA, stage.propColorA, 0.20f, material = MaterialKind.CRYSTAL)
          "golden_desert" -> rc.draw(SharedMeshes.lowCone, 0xFFE3B266.toInt(), material = MaterialKind.TERRAIN)
          "celestial_kingdom" -> rc.draw(EnvironmentAssetFactory.starOrnament, 0xFFFFE066.toInt(), 0xFFFFE066.toInt(), 0.42f, material = MaterialKind.GOLD)
          else -> rc.draw(EnvironmentAssetFactory.broadleafCanopy, stage.meadowColor, material = MaterialKind.TERRAIN)
        }
        rc.pop()
      }
    }

    if (quality.enableVolumetrics) {
      rc.drawVolumetricBeam(0f, 5.2f, -3.5f, 0f, -12f, 5.6f, 12f, env.atmosphere.shaftColor, env.atmosphere.shaftAlpha)
    }
  }

  /**
   * Call when recreating EGL context so lazy-cached showcase sky re-uploads cleanly.
   */
  fun onContextRecreated() {
    showcaseSky?.dispose()
    showcaseSky = null
  }

  fun disposeAll() {
    releaseRaceEnvironment()
    showcaseSky?.dispose()
    showcaseSky = null
  }
}
