package com.example.game.gl

import com.example.game.world.AnimatedEnvironmentObject
import com.example.game.world.AnimatedPropType
import com.example.game.world.EnvironmentLodManager
import com.example.game.world.EnvironmentLodTier
import com.example.game.world.QualityWorldConfig
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, frame-rate-independent animation pass for dynamic world landmarks:
 * butterflies, rainbow arches, crystal glow pulses, drifting clouds, lantern bobs,
 * floating islands, waving arena banners, swaying canopies, and orbiting stars.
 * Zero per-frame heap allocations.
 */
object EnvironmentAnimationSystem {
  private val RAINBOW_ARCH_COLORS = intArrayOf(
    0xFFFF6B9D.toInt(),
    0xFFFFB347.toInt(),
    0xFFFFF375.toInt(),
    0xFF7BE495.toInt(),
    0xFF6EC6FF.toInt(),
    0xFFA685E2.toInt()
  )

  fun draw(
    rc: RenderContext,
    items: List<AnimatedEnvironmentObject>,
    time: Float,
    playerDist: Float,
    config: QualityWorldConfig
  ) {
    var drawn = 0
    val maxCount = config.maxAnimatedLandmarks

    for (i in items.indices) {
      if (drawn >= maxCount) break
      val item = items[i]
      if (!EnvironmentLodManager.isInTrackWindow(item.trackDistance, playerDist, config)) continue

      val dist = item.trackDistance - playerDist
      val lod = EnvironmentLodManager.selectLod(dist * dist, config)
      if (lod == EnvironmentLodTier.CULLED) continue

      val t = time * item.speed + item.phase
      when (item.type) {
        AnimatedPropType.BUTTERFLY -> {
          val by = item.baseY + sin(t * 2.5f) * 0.65f
          val bx = item.x + cos(t * 1.4f) * 1.2f
          val flap = sin(t * 12.5f) * 36f
          for (s in intArrayOf(-1, 1)) {
            rc.push()
            rc.translate(bx + s * 0.18f, by, item.z)
            rc.rotateZ(s * flap)
            rc.scale(0.42f * item.scale, 0.05f, 0.50f * item.scale)
            rc.draw(SharedMeshes.unitBox, item.colorHex, item.colorHex, 0.34f, material = MaterialKind.CRYSTAL)
            rc.pop()
          }
          drawn++
        }

        AnimatedPropType.RAINBOW_ARCH -> {
          rc.push()
          rc.translate(item.x, item.baseY, item.z)
          rc.rotateY(item.yawDeg)
          val bands = if (lod == EnvironmentLodTier.FAR) 3 else RAINBOW_ARCH_COLORS.size
          val step = if (bands == 3) 2 else 1
          var idx = 0
          while (idx < RAINBOW_ARCH_COLORS.size) {
            val col = RAINBOW_ARCH_COLORS[idx]
            val sc = 22.5f - idx * 1.15f
            rc.push()
            rc.scale(sc, sc, 3.8f)
            rc.draw(SharedMeshes.torusHalf, col, col, 0.36f, material = MaterialKind.CRYSTAL)
            rc.pop()
            idx += step
          }
          rc.pop()
          drawn++
        }

        AnimatedPropType.CRYSTAL_PULSE -> {
          val pulse = 0.28f + (sin(t * 2.8f) * 0.5f + 0.5f) * 0.32f
          val bob = sin(t * 1.5f) * 0.42f
          rc.push()
          rc.translate(item.x, item.baseY + bob, item.z)
          rc.rotateY(t * 24f)
          rc.scale(0.85f * item.scale, item.scale, 0.85f * item.scale)
          rc.draw(EnvironmentAssetFactory.crystalCluster, item.colorHex, item.colorHex, pulse, material = MaterialKind.CRYSTAL)
          rc.pop()
          drawn++
        }

        AnimatedPropType.CLOUD_DRIFT -> {
          val dx = sin(t * 0.45f) * item.driftSpan
          rc.push()
          rc.translate(item.x + dx, item.baseY + sin(t * 0.8f) * 0.6f, item.z)
          rc.rotateY(item.yawDeg)
          rc.scale(item.scale, item.scale * 0.55f, item.scale * 0.72f)
          rc.draw(EnvironmentAssetFactory.cloudFormation, item.colorHex, item.accentHex, 0.08f, alpha = 0.92f, material = MaterialKind.SKY)
          rc.pop()
          drawn++
        }

        AnimatedPropType.LANTERN_BOB -> {
          val glow = 0.45f + (sin(t * 3.2f) * 0.5f + 0.5f) * 0.30f
          rc.push()
          rc.translate(item.x, item.baseY + sin(t * 2.0f) * 0.22f, item.z)
          rc.scale(item.scale, item.scale * 1.15f, item.scale)
          rc.draw(SharedMeshes.unitSphere, item.colorHex, item.colorHex, glow, material = MaterialKind.CRYSTAL)
          rc.pop()
          drawn++
        }

        AnimatedPropType.FLOATING_ISLAND -> {
          val by = item.baseY + sin(t * 1.15f) * 0.95f
          rc.push()
          rc.translate(item.x, by, item.z)
          rc.rotateY(item.yawDeg)
          rc.push()
          rc.rotateX(180f)
          rc.scale(5.2f * item.scale, 5.2f * item.scale, 5.2f * item.scale)
          rc.draw(EnvironmentAssetFactory.rockBoulder, item.colorHex, material = MaterialKind.TERRAIN)
          rc.pop()
          rc.push()
          rc.translate(0f, 3.8f * item.scale, 0f)
          rc.scale(2.1f * item.scale, 7.6f * item.scale, 2.1f * item.scale)
          rc.draw(SharedMeshes.cylinder, item.accentHex, item.accentHex, 0.18f, material = MaterialKind.GOLD)
          rc.pop()
          rc.push()
          rc.translate(0f, 9.2f * item.scale, 0f)
          rc.scale(2.9f * item.scale, 4.4f * item.scale, 2.9f * item.scale)
          rc.draw(SharedMeshes.cone, item.colorHex, item.colorHex, 0.20f, material = MaterialKind.CRYSTAL)
          rc.pop()
          rc.pop()
          drawn++
        }

        AnimatedPropType.BANNER_WAVE -> {
          if (config.enableDynamicBanners) {
            val flutter = sin(t * 4.8f) * 14f
            rc.push()
            rc.translate(item.x, item.baseY, item.z)
            rc.rotateY(item.yawDeg + flutter)
            rc.scale(item.scale, item.scale, item.scale)
            rc.draw(EnvironmentAssetFactory.bannerFlag, item.colorHex, item.colorHex, 0.16f, material = MaterialKind.MANE)
            rc.pop()
            drawn++
          }
        }

        AnimatedPropType.SWAYING_CANOPY -> {
          val sway = sin(t * 1.4f) * 3.8f
          rc.push()
          rc.translate(item.x, item.baseY, item.z)
          rc.rotateZ(sway)
          rc.scale(item.scale, item.scale, item.scale)
          rc.draw(EnvironmentAssetFactory.sakuraCanopy, item.colorHex, material = MaterialKind.MANE)
          rc.pop()
          drawn++
        }

        AnimatedPropType.STAR_ORBIT -> {
          val pulse = 0.50f + (sin(t * 3.4f) * 0.5f + 0.5f) * 0.36f
          val ox = cos(t * 0.9f) * item.driftSpan
          val oz = sin(t * 0.9f) * item.driftSpan
          rc.push()
          rc.translate(item.x + ox, item.baseY + sin(t * 1.8f) * 0.55f, item.z + oz)
          rc.rotateY(t * 42f)
          rc.scale(item.scale, item.scale, item.scale)
          rc.draw(EnvironmentAssetFactory.starOrnament, item.colorHex, item.colorHex, pulse, material = MaterialKind.GOLD)
          rc.pop()
          drawn++
        }
      }
    }
  }
}
