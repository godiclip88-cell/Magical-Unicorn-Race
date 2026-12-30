package com.example.game.world

import com.example.game.model.GraphicsQuality
import kotlin.math.sqrt

enum class EnvironmentLodTier {
  NEAR,
  MID,
  FAR,
  CULLED
}

/**
 * Per-quality-tier world budgets targeting ~3 GB RAM devices with smooth 60 FPS on capable
 * hardware and graceful 30 FPS fallback on LOW.
 */
data class QualityWorldConfig(
  val quality: GraphicsQuality,
  val propDensity: Float,
  val batchSteps: Int,
  val terrainSegmentsAlong: Int,
  val terrainCrossRings: Int,
  val trackSamples: Int,
  val visibleAhead: Float,
  val visibleBehind: Float,
  val nearLodDist: Float,
  val midLodDist: Float,
  val farLodDist: Float,
  val maxAnimatedLandmarks: Int,
  val maxVolumetricShafts: Int,
  val particleIntervalSec: Float,
  val enableWaterShimmer: Boolean,
  val enableDynamicBanners: Boolean,
  val enableDistantHorizon: Boolean,
  val enableShadows: Boolean,
  val enableVolumetrics: Boolean,
  val enablePostFx: Boolean
)

/**
 * Pure-JVM distance-LOD, frustum culling, quality configuration, and deterministic
 * seeding utilities for the environment system.
 */
object EnvironmentLodManager {

  private val configs = mapOf(
    GraphicsQuality.LOW to QualityWorldConfig(
      quality = GraphicsQuality.LOW,
      propDensity = 0.45f,
      batchSteps = 64,
      terrainSegmentsAlong = 48,
      terrainCrossRings = 6,
      trackSamples = 210,
      visibleAhead = 190f,
      visibleBehind = 28f,
      nearLodDist = 65f,
      midLodDist = 130f,
      farLodDist = 200f,
      maxAnimatedLandmarks = 18,
      maxVolumetricShafts = 0,
      particleIntervalSec = 0.36f,
      enableWaterShimmer = false,
      enableDynamicBanners = false,
      enableDistantHorizon = true,
      enableShadows = false,
      enableVolumetrics = false,
      enablePostFx = false
    ),
    GraphicsQuality.MEDIUM to QualityWorldConfig(
      quality = GraphicsQuality.MEDIUM,
      propDensity = 0.72f,
      batchSteps = 104,
      terrainSegmentsAlong = 72,
      terrainCrossRings = 8,
      trackSamples = 300,
      visibleAhead = 250f,
      visibleBehind = 36f,
      nearLodDist = 90f,
      midLodDist = 175f,
      farLodDist = 270f,
      maxAnimatedLandmarks = 34,
      maxVolumetricShafts = 2,
      particleIntervalSec = 0.20f,
      enableWaterShimmer = true,
      enableDynamicBanners = true,
      enableDistantHorizon = true,
      enableShadows = true,
      enableVolumetrics = true,
      enablePostFx = false
    ),
    GraphicsQuality.HIGH to QualityWorldConfig(
      quality = GraphicsQuality.HIGH,
      propDensity = 0.96f,
      batchSteps = 148,
      terrainSegmentsAlong = 96,
      terrainCrossRings = 10,
      trackSamples = 420,
      visibleAhead = 320f,
      visibleBehind = 46f,
      nearLodDist = 115f,
      midLodDist = 220f,
      farLodDist = 340f,
      maxAnimatedLandmarks = 56,
      maxVolumetricShafts = 3,
      particleIntervalSec = 0.14f,
      enableWaterShimmer = true,
      enableDynamicBanners = true,
      enableDistantHorizon = true,
      enableShadows = true,
      enableVolumetrics = true,
      enablePostFx = true
    ),
    GraphicsQuality.ULTRA to QualityWorldConfig(
      quality = GraphicsQuality.ULTRA,
      propDensity = 1.25f,
      batchSteps = 192,
      terrainSegmentsAlong = 128,
      terrainCrossRings = 12,
      trackSamples = 480,
      visibleAhead = 390f,
      visibleBehind = 55f,
      nearLodDist = 140f,
      midLodDist = 270f,
      farLodDist = 420f,
      maxAnimatedLandmarks = 82,
      maxVolumetricShafts = 4,
      particleIntervalSec = 0.10f,
      enableWaterShimmer = true,
      enableDynamicBanners = true,
      enableDistantHorizon = true,
      enableShadows = true,
      enableVolumetrics = true,
      enablePostFx = true
    )
  )

  fun configFor(quality: GraphicsQuality): QualityWorldConfig =
    configs[quality] ?: configs.getValue(GraphicsQuality.HIGH)

  fun selectLod(distanceSq: Float, config: QualityWorldConfig): EnvironmentLodTier {
    val n = config.nearLodDist
    val m = config.midLodDist
    val f = config.farLodDist
    return when {
      distanceSq <= n * n -> EnvironmentLodTier.NEAR
      distanceSq <= m * m -> EnvironmentLodTier.MID
      distanceSq <= f * f -> EnvironmentLodTier.FAR
      else -> EnvironmentLodTier.CULLED
    }
  }

  fun selectLod(distanceSq: Float, quality: GraphicsQuality): EnvironmentLodTier =
    selectLod(distanceSq, configFor(quality))

  fun isInTrackWindow(objectDist: Float, playerDist: Float, config: QualityWorldConfig): Boolean {
    val delta = objectDist - playerDist
    return delta >= -config.visibleBehind && delta <= config.visibleAhead
  }

  /**
   * Conservative bounding-sphere forward-cone frustum test (zero allocation).
   * [cosHalfFov] should include margin for wide aspect ratios (e.g. ~0.35f for ~68 deg half-angle).
   */
  fun isSphereVisible(
    px: Float, py: Float, pz: Float,
    radius: Float,
    camX: Float, camY: Float, camZ: Float,
    fwdX: Float, fwdY: Float, fwdZ: Float,
    maxDist: Float,
    cosHalfFov: Float = 0.32f
  ): Boolean {
    val dx = px - camX
    val dy = py - camY
    val dz = pz - camZ
    val distSq = dx * dx + dy * dy + dz * dz
    val limit = maxDist + radius
    if (distSq > limit * limit) return false
    if (distSq <= (radius * radius * 2.25f)) return true
    val proj = dx * fwdX + dy * fwdY + dz * fwdZ
    if (proj < -radius) return false
    val dist = sqrt(distSq)
    return proj >= dist * cosHalfFov - radius
  }
}

/**
 * Deterministic lightweight PRNG (linear congruential generator) guaranteeing identical
 * scenery placement for a given track seed across runs and unit tests.
 */
class EnvironmentSeed(seed: Long) {
  private var state: Long = seed xor 0x5DEECE66DL

  fun nextInt(bound: Int): Int {
    require(bound > 0) { "bound must be > 0" }
    state = (state * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1)
    return ((state ushr 17) % bound.toLong()).toInt().let { if (it < 0) it + bound else it }
  }

  fun nextFloat(): Float {
    state = (state * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1)
    return (state ushr 24).toFloat() / (1 shl 24).toFloat()
  }

  fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()

  companion object {
    fun seedForTrack(trackId: String): Long {
      var h = 1125899906842597L
      for (ch in trackId) {
        h = 31L * h + ch.code.toLong()
      }
      return h
    }
  }
}
