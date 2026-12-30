package com.example.game.gl

import com.example.game.world.EnvironmentDefinition
import com.example.game.world.EnvironmentLighting

/**
 * Applies per-environment hemisphere ambient, directional sunlight, rim glow, distance fog,
 * and dreamy color grading parameters to [RenderContext] for both racing and showcase modes.
 */
object EnvironmentLightingApplier {
  fun beginEnvironmentFrame(
    rc: RenderContext,
    vpMatrix: FloatArray,
    camX: Float, camY: Float, camZ: Float,
    env: EnvironmentDefinition,
    fogDensityOverride: Float? = null
  ) {
    val l: EnvironmentLighting = env.lighting
    rc.beginFrame(
      vp = vpMatrix,
      camX = camX,
      camY = camY,
      camZ = camZ,
      fogColor = l.fogColor,
      fogDensity = fogDensityOverride ?: l.fogDensity,
      sunColor = l.sunColor,
      rimColor = l.rimColor,
      sunDirX = l.sunDirX,
      sunDirY = l.sunDirY,
      sunDirZ = l.sunDirZ,
      ambientLowColor = l.ambientLowColor,
      ambientHighColor = l.ambientHighColor,
      rimStrength = l.rimStrength,
      saturation = l.saturation,
      warmth = l.warmth
    )
  }
}
