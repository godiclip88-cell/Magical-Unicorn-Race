package com.example.game.gl

import com.example.game.world.AnimatedEnvironmentObject
import com.example.game.world.AnimatedPropType
import com.example.game.world.EnvironmentBiome
import com.example.game.world.EnvironmentDefinition
import com.example.game.world.EnvironmentSeed
import com.example.game.world.HeroLandmarkStyle
import com.example.game.world.MutableSplineFrame
import com.example.game.world.QualityWorldConfig
import com.example.game.world.SceneryKind
import com.example.game.world.TrackSpline
import com.example.game.world.EnvironmentObjectBatch
import kotlin.math.PI
import kotlin.math.atan2

/**
 * Populates distinct multi-layered foreground/midground/background scenery batches and
 * animated landmarks for all 10 fantasy environments using deterministic seeding.
 */
object EnvironmentSceneryBuilder {

  fun populate(
    env: EnvironmentDefinition,
    spline: TrackSpline,
    config: QualityWorldConfig,
    batch: EnvironmentObjectBatch,
    animated: MutableList<AnimatedEnvironmentObject>
  ) {
    val seed = EnvironmentSeed(EnvironmentSeed.seedForTrack(env.trackId))
    val steps = (config.batchSteps * env.scenery.propDensityScale).toInt().coerceIn(48, 220)
    val hw = env.surface.halfWidth
    val frame = MutableSplineFrame()
    val sc = env.scenery

    for (i in 0 until steps) {
      val d = ((i + 0.35f) / steps) * spline.length
      spline.sampleInto(d, frame)
      val yaw = atan2(frame.tx, frame.tz) * (180f / PI.toFloat())
      val side = if (i % 2 == 0) 1f else -1f

      // Crisp, continuous track boundaries on every biome
      for (s in floatArrayOf(-1f, 1f)) {
        val px = frame.x + frame.rx * s * (hw + 1.05f)
        val pz = frame.z + frame.rz * s * (hw + 1.05f)
        if (sc.hasFences) {
          batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.lowCylinder, px, frame.y + 0.72f, pz, yaw, 0.28f, 1.45f, 0.28f, env.surface.borderColor)
          batch.addDirect(MaterialKind.GOLD, SharedMeshes.lowSphere, px, frame.y + 1.52f, pz, yaw, 0.34f, 0.34f, 0.34f, sc.secondaryAccentColor)
        } else {
          batch.addDirect(MaterialKind.GOLD, SharedMeshes.lowCylinder, px, frame.y + 0.65f, pz, yaw, 0.26f, 1.32f, 0.26f, env.surface.borderColor)
        }
        if (sc.hasTrackLamps && i % 6 == 0) {
          batch.addDirect(MaterialKind.GOLD, SharedMeshes.lowCylinder, px + frame.rx * s * 0.4f, frame.y + 2.4f, pz + frame.rz * s * 0.4f, yaw, 0.20f, 4.4f, 0.20f, 0xFFF6D47C.toInt())
          animated.add(
            AnimatedEnvironmentObject(
              type = AnimatedPropType.LANTERN_BOB,
              trackDistance = d,
              x = px + frame.rx * s * 0.4f,
              baseY = frame.y + 4.8f,
              z = pz + frame.rz * s * 0.4f,
              yawDeg = yaw,
              colorHex = sc.primaryAccentColor,
              scale = 0.72f,
              phase = i * 0.5f,
              speed = 1.0f
            )
          )
        }
      }

      when (env.biome) {
        EnvironmentBiome.ROYAL_GARDEN -> {
          // Layered flower beds, grass tufts, royal fences, rose arches & broadleaf trees
          for (s in floatArrayOf(-1f, 1f)) {
            val flDist = hw + 2.8f + seed.range(0f, 6.2f)
            val fCol = sc.flowerColors[i % sc.flowerColors.size]
            batch.addDirect(MaterialKind.COAT, EnvironmentAssetFactory.flowerCluster, frame.x + frame.rx * s * flDist, frame.y - 0.1f, frame.z + frame.rz * s * flDist, seed.range(0f, 360f), 1.8f, 1.5f, 1.8f, fCol)
            if (i % 2 == 0) {
              val grDist = hw + 2.2f + seed.range(0f, 3.0f)
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.grassTuft, frame.x + frame.rx * s * grDist, frame.y - 0.1f, frame.z + frame.rz * s * grDist, seed.range(0f, 360f), 1.4f, 1.3f, 1.4f, 0xFF66BA6E.toInt())
            }
          }
          if (i % 14 == 0) {
            // Rose trellis arch spanning the track
            batch.addDirect(MaterialKind.MANE, SharedMeshes.torusHalf, frame.x, frame.y, frame.z, yaw, hw * 2.15f, 18.5f, 1.8f, 0xFFFF80AB.toInt())
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.torusHalf, frame.x, frame.y + 0.15f, frame.z, yaw, hw * 2.22f, 19.0f, 1.1f, 0xFF58BA6B.toInt())
          }
          if (i % 3 == 0) {
            val tx = frame.x + frame.rx * side * (hw + 12f + seed.range(0f, 18f))
            val tz = frame.z + frame.rz * side * (hw + 12f + seed.range(0f, 18f))
            val scT = seed.range(0.95f, 1.55f)
            batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.treeTrunk, tx, frame.y - 0.5f, tz, seed.range(0f, 360f), scT, scT * 1.15f, scT, 0xFF8C6148.toInt())
            batch.addDirect(MaterialKind.COAT, EnvironmentAssetFactory.broadleafCanopy, tx, frame.y + 4.2f * scT, tz, seed.range(0f, 360f), scT * 1.35f, scT * 1.25f, scT * 1.35f, sc.foliageColors[i % sc.foliageColors.size])
          }
          if (i % 12 == 0) {
            // Midground decorative stone bridge pillar
            val bx = frame.x + frame.rx * side * (hw + 19f)
            val bz = frame.z + frame.rz * side * (hw + 19f)
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.torusHalf, bx, frame.y - 4.2f, bz, yaw + 90f, 12f, 8f, 4.2f, sc.structureColor)
          }
          if (i % 5 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.BUTTERFLY, d, frame.x + seed.range(-6f, 6f), frame.y + seed.range(2.2f, 4.2f), frame.z, yaw, if (i % 2 == 0) 0xFFFFD76A.toInt() else 0xFFFF80AB.toInt(), scale = 1.0f, phase = i * 0.7f, speed = 1.1f))
          }
        }

        EnvironmentBiome.RAINBOW_KINGDOM -> {
          val cx = frame.x + frame.rx * side * (hw + 6.5f + seed.range(0f, 9f))
          val cz = frame.z + frame.rz * side * (hw + 6.5f + seed.range(0f, 9f))
          if (i % 2 == 0) {
            batch.addDirect(MaterialKind.CRYSTAL, EnvironmentAssetFactory.crystalCluster, cx, frame.y - 0.5f, cz, seed.range(0f, 360f), 1.4f, seed.range(1.2f, 2.3f), 1.4f, sc.flowerColors[i % sc.flowerColors.size])
          }
          if (i % 4 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.CRYSTAL_PULSE, d, cx + frame.rx * side * 3f, frame.y + 2.4f, cz + frame.rz * side * 3f, yaw, sc.flowerColors[(i + 1) % sc.flowerColors.size], scale = 1.45f, phase = i * 0.6f, speed = 1.1f))
          }
          if (i % 15 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.RAINBOW_ARCH, d, frame.x, frame.y, frame.z, yaw, 0xFFFFFFFF.toInt(), scale = 1.0f, phase = i.toFloat(), speed = 1.0f))
          }
          if (i % 8 == 0) {
            val tx = frame.x + frame.rx * -side * (hw + 22f + seed.range(0f, 16f))
            val tz = frame.z + frame.rz * -side * (hw + 22f + seed.range(0f, 16f))
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.cylinder, tx, frame.y + 6f, tz, yaw, 4.4f, 16f, 4.4f, sc.structureColor)
            batch.addDirect(MaterialKind.CRYSTAL, SharedMeshes.cone, tx, frame.y + 16.5f, tz, yaw, 5.4f, 9f, 5.4f, sc.flowerColors[i % sc.flowerColors.size])
          }
        }

        EnvironmentBiome.CLOUD_PALACE -> {
          val cx = frame.x + frame.rx * side * (hw + 8.5f + seed.range(0f, 15f))
          val cz = frame.z + frame.rz * side * (hw + 8.5f + seed.range(0f, 15f))
          batch.addDirect(MaterialKind.SKY, EnvironmentAssetFactory.cloudFormation, cx, frame.y - 2.6f + seed.range(-1.5f, 2.2f), cz, seed.range(0f, 360f), 2.3f, 1.5f, 2.0f, env.atmosphere.cloudColor)
          if (i % 5 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.CLOUD_DRIFT, d, cx, frame.y + 4.5f, cz, yaw, 0xFFFFFFFF.toInt(), env.atmosphere.cloudTint, scale = 1.85f, phase = i * 0.8f, speed = 0.7f, driftSpan = 4.2f))
          }
          if (i % 8 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.FLOATING_ISLAND, d, cx + frame.rx * side * 12f, frame.y + seed.range(-2f, 6f), cz + frame.rz * side * 12f, yaw, 0xFFF4A4C7.toInt(), 0xFFF6D47C.toInt(), scale = seed.range(0.95f, 1.55f), phase = i * 0.9f, speed = 0.9f))
          }
        }

        EnvironmentBiome.ENCHANTED_FOREST -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val tx = frame.x + frame.rx * s * (hw + 5.8f + seed.range(0f, 12f))
            val tz = frame.z + frame.rz * s * (hw + 5.8f + seed.range(0f, 12f))
            val scT = seed.range(1.1f, 1.85f)
            batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.treeTrunk, tx, frame.y - 0.8f, tz, seed.range(0f, 360f), scT * 0.95f, scT * 1.45f, scT * 0.95f, 0xFF5A3D31.toInt())
            if ((i + if (s > 0) 1 else 0) % 3 == 0) {
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.broadleafCanopy, tx, frame.y + 5.8f * scT, tz, seed.range(0f, 360f), scT * 1.45f, scT * 1.3f, scT * 1.45f, sc.foliageColors[2])
            } else {
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.pineCanopy, tx, frame.y + 2.8f * scT, tz, seed.range(0f, 360f), scT * 1.25f, scT * 1.45f, scT * 1.25f, sc.foliageColors[i % 2])
            }
            if (i % 2 == 0) {
              val mx = frame.x + frame.rx * s * (hw + 2.8f + seed.range(0f, 3.5f))
              val mz = frame.z + frame.rz * s * (hw + 2.8f + seed.range(0f, 3.5f))
              batch.addDirect(MaterialKind.COAT, SharedMeshes.lowCylinder, mx, frame.y + 0.45f, mz, 0f, 0.35f, 0.9f, 0.35f, 0xFFFFF4E0.toInt())
              batch.addDirect(MaterialKind.CRYSTAL, EnvironmentAssetFactory.mushroomCap, mx, frame.y + 0.85f, mz, 0f, 0.85f, 0.85f, 0.85f, sc.flowerColors[i % sc.flowerColors.size])
            }
            if (i % 3 == 1) {
              val rx = frame.x + frame.rx * s * (hw + 3.6f + seed.range(0f, 6f))
              val rz = frame.z + frame.rz * s * (hw + 3.6f + seed.range(0f, 6f))
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.rockBoulder, rx, frame.y - 0.3f, rz, seed.range(0f, 360f), 1.3f, 0.9f, 1.3f, 0xFF6B8074.toInt())
            }
          }
        }

        EnvironmentBiome.GOLDEN_DESERT -> {
          val tx = frame.x + frame.rx * side * (hw + 9f + seed.range(0f, 18f))
          val tz = frame.z + frame.rz * side * (hw + 9f + seed.range(0f, 18f))
          when (i % 4) {
            0 -> {
              batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.lowCone, tx, frame.y + 7.5f, tz, 45f, 11.5f, 16f, 11.5f, 0xFFE3B266.toInt())
            }
            1 -> {
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.domeTemple, tx, frame.y - 0.5f, tz, yaw, 1.35f, 1.45f, 1.35f, sc.structureColor)
              batch.addDirect(MaterialKind.GOLD, SharedMeshes.lowCone, tx, frame.y + 12.2f, tz, yaw, 1.2f, 2.6f, 1.2f, sc.primaryAccentColor)
            }
            2 -> {
              // Oasis desert palm
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.treeTrunk, tx, frame.y - 0.3f, tz, seed.range(0f, 360f), 0.72f, 1.55f, 0.72f, 0xFFA6784B.toInt())
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.palmCrown, tx, frame.y + 6.2f, tz, seed.range(0f, 360f), 1.35f, 1.2f, 1.35f, sc.foliageColors[i % sc.foliageColors.size])
            }
            else -> {
              batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.rockBoulder, tx, frame.y - 0.8f, tz, seed.range(0f, 360f), 4.2f, 2.6f, 3.8f, 0xFFD99E5C.toInt())
            }
          }
          if (sc.hasBanners && i % 9 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.BANNER_WAVE, d, frame.x + frame.rx * side * (hw + 2.6f), frame.y + 4.4f, frame.z + frame.rz * side * (hw + 2.6f), yaw + 90f, sc.secondaryAccentColor, scale = 1.15f, phase = i * 0.4f, speed = 1.0f))
          }
        }

        EnvironmentBiome.CRYSTAL_ICE -> {
          val tx = frame.x + frame.rx * side * (hw + 6.2f + seed.range(0f, 14f))
          val tz = frame.z + frame.rz * side * (hw + 6.2f + seed.range(0f, 14f))
          if (i % 2 == 0) {
            batch.addDirect(MaterialKind.CRYSTAL, EnvironmentAssetFactory.crystalCluster, tx, frame.y - 0.8f, tz, seed.range(0f, 360f), 1.9f, seed.range(2.2f, 3.6f), 1.9f, if (i % 4 == 0) 0xFF9EE6FF.toInt() else 0xFFD9F7FF.toInt())
          } else {
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.lowCone, tx, frame.y + 5.6f, tz, seed.range(0f, 360f), 5.2f, 12.8f, 5.2f, 0xFFDFF4FF.toInt())
          }
          if (i % 5 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.CRYSTAL_PULSE, d, tx, frame.y + 3.2f, tz, yaw, 0xFF81D4FA.toInt(), scale = 1.4f, phase = i * 0.5f, speed = 0.9f))
          }
        }

        EnvironmentBiome.CRYSTAL_OCEAN -> {
          val tx = frame.x + frame.rx * side * (hw + 5.6f + seed.range(0f, 14f))
          val tz = frame.z + frame.rz * side * (hw + 5.6f + seed.range(0f, 14f))
          batch.addDirect(MaterialKind.CRYSTAL, EnvironmentAssetFactory.crystalCluster, tx, frame.y - 1.2f, tz, seed.range(0f, 360f), 1.6f, 1.8f, 1.6f, sc.foliageColors[i % sc.foliageColors.size])
          if (i % 4 == 0) {
            // Coastal crag & island spire
            val ix = frame.x + frame.rx * side * (hw + 22f + seed.range(0f, 18f))
            val iz = frame.z + frame.rz * side * (hw + 22f + seed.range(0f, 18f))
            batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.rockBoulder, ix, env.atmosphere.waterY - 1.0f, iz, seed.range(0f, 360f), 6.5f, 7.5f, 6.5f, 0xFF288D9C.toInt())
          }
          if (i % 14 == 0) {
            batch.addDirect(MaterialKind.CRYSTAL, SharedMeshes.torusHalf, frame.x, frame.y, frame.z, yaw, hw * 2.2f, 18.5f, 2.2f, 0xFF64FFDA.toInt())
          }
          if (i % 6 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.CRYSTAL_PULSE, d, tx, frame.y + 2.8f, tz, yaw, 0xFF64FFDA.toInt(), scale = 1.2f, phase = i * 0.7f, speed = 1.2f))
          }
        }

        EnvironmentBiome.SAKURA_KINGDOM -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val tx = frame.x + frame.rx * s * (hw + 7.2f + seed.range(0f, 11f))
            val tz = frame.z + frame.rz * s * (hw + 7.2f + seed.range(0f, 11f))
            val scT = seed.range(1.05f, 1.6f)
            batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.treeTrunk, tx, frame.y - 0.5f, tz, seed.range(0f, 360f), scT * 0.85f, scT * 1.2f, scT * 0.85f, 0xFF6B4249.toInt())
            batch.addDirect(MaterialKind.MANE, EnvironmentAssetFactory.sakuraCanopy, tx, frame.y + 4.8f * scT, tz, seed.range(0f, 360f), scT * 1.35f, scT * 1.25f, scT * 1.35f, sc.foliageColors[i % 2])
          }
          if (i % 12 == 0) {
            // Vermilion torii archway lining the sanctuary path
            val gx = frame.x; val gz = frame.z
            for (s in floatArrayOf(-1f, 1f)) {
              batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.lowCylinder, gx + frame.rx * s * (hw + 1.8f), frame.y + 4.6f, gz + frame.rz * s * (hw + 1.8f), yaw, 0.72f, 9.2f, 0.72f, 0xFFD93B3B.toInt())
            }
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.unitBox, gx, frame.y + 9.2f, gz, yaw, hw * 2.5f + 4.2f, 0.9f, 1.0f, 0xFFD93B3B.toInt())
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.unitBox, gx, frame.y + 7.6f, gz, yaw, hw * 2.3f + 2.2f, 0.55f, 0.65f, 0xFF422126.toInt())
          }
          if (i % 8 == 0) {
            val bx = frame.x + frame.rx * side * (hw + 20f)
            val bz = frame.z + frame.rz * side * (hw + 20f)
            batch.addDirect(MaterialKind.TERRAIN, EnvironmentAssetFactory.pagodaTier, bx, frame.y - 0.4f, bz, yaw, 1.3f, 1.4f, 1.3f, 0xFFD93B3B.toInt())
          }
        }

        EnvironmentBiome.CELESTIAL_KINGDOM -> {
          val tx = frame.x + frame.rx * side * (hw + 8.5f + seed.range(0f, 16f))
          val tz = frame.z + frame.rz * side * (hw + 8.5f + seed.range(0f, 16f))
          if (i % 2 == 0) {
            batch.addDirect(MaterialKind.GOLD, EnvironmentAssetFactory.starOrnament, tx, frame.y + 2.5f + seed.range(0f, 5f), tz, yaw, 1.55f, 1.55f, 1.55f, 0xFFF6D47C.toInt())
          }
          if (i % 4 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.STAR_ORBIT, d, tx, frame.y + 4.2f, tz, yaw, 0xFFFFE066.toInt(), scale = 1.45f, phase = i * 0.7f, speed = 1.0f, driftSpan = 3.0f))
          }
          if (i % 7 == 0) {
            animated.add(AnimatedEnvironmentObject(AnimatedPropType.FLOATING_ISLAND, d, tx + frame.rx * side * 9f, frame.y + seed.range(-3f, 5f), tz + frame.rz * side * 9f, yaw, 0xFF9570D9.toInt(), 0xFFF6D47C.toInt(), scale = 1.25f, phase = i * 0.6f, speed = 0.85f))
          }
        }

        EnvironmentBiome.ROYAL_GRAND_ARENA -> {
          for (s in floatArrayOf(-1f, 1f)) {
            val sx = frame.x + frame.rx * s * (hw + 6.4f)
            val sz = frame.z + frame.rz * s * (hw + 6.4f)
            // Tiered spectator seating + colorful royal awning
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.unitBox, sx, frame.y + 1.5f, sz, yaw, 5.4f, 3.6f, 8.8f, 0xFFFFF4E6.toInt())
            batch.addDirect(MaterialKind.TERRAIN, SharedMeshes.unitBox, sx + frame.rx * s * 2.2f, frame.y + 3.4f, sz + frame.rz * s * 2.2f, yaw, 3.6f, 2.8f, 8.8f, 0xFFEEE0D0.toInt())
            batch.addDirect(MaterialKind.COAT, SharedMeshes.unitBox, sx + frame.rx * s * 1.4f, frame.y + 5.6f, sz + frame.rz * s * 1.4f, yaw, 6.2f, 0.75f, 9.0f, if (i % 2 == 0) 0xFFF4A4C7.toInt() else 0xFF9570D9.toInt())
            if (i % 3 == 0) {
              batch.addDirect(MaterialKind.GOLD, SharedMeshes.lowCylinder, sx, frame.y + 8.6f, sz, yaw, 0.34f, 6.8f, 0.34f, 0xFFF6D47C.toInt())
              animated.add(
                AnimatedEnvironmentObject(
                  type = AnimatedPropType.BANNER_WAVE,
                  trackDistance = d,
                  x = sx,
                  baseY = frame.y + 11.4f,
                  z = sz,
                  yawDeg = yaw + (if (s > 0) 90f else -90f),
                  colorHex = if (i % 2 == 0) 0xFFF6D47C.toInt() else sc.primaryAccentColor,
                  scale = 1.45f,
                  phase = i * 0.5f,
                  speed = 1.25f
                )
              )
            }
          }
        }
      }
    }
  }

  /**
   * Draws a biome-distinct hero landmark beyond the finish line for memorable course framing.
   */
  fun drawHeroLandmark(rc: RenderContext, env: EnvironmentDefinition, x: Float, y: Float, z: Float) {
    val sc = env.scenery
    rc.push()
    rc.translate(x, y, z)
    rc.scale(2.2f, 2.2f, 2.2f)
    when (sc.heroLandmark) {
      HeroLandmarkStyle.SUN_TEMPLE -> {
        rc.push(); rc.translate(0f, 10f, 0f); rc.scale(22f, 16f, 20f); rc.draw(SharedMeshes.unitBox, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
        rc.push(); rc.translate(0f, 17f, 0f); rc.scale(3.6f, 3.2f, 3.6f); rc.draw(EnvironmentAssetFactory.domeTemple, sc.primaryAccentColor, sc.primaryAccentColor, 0.18f, material = MaterialKind.GOLD); rc.pop()
        for (ox in floatArrayOf(-12f, 12f)) {
          rc.push(); rc.translate(ox, 16f, 4f); rc.scale(3.6f, 30f, 3.6f); rc.draw(SharedMeshes.cylinder, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
          rc.push(); rc.translate(ox, 33f, 4f); rc.scale(4.2f, 7f, 4.2f); rc.draw(SharedMeshes.cone, sc.primaryAccentColor, sc.primaryAccentColor, 0.24f, material = MaterialKind.GOLD); rc.pop()
        }
      }
      HeroLandmarkStyle.SAKURA_PAGODA -> {
        for (tier in 0 until 4) {
          val s = 3.2f - tier * 0.55f
          rc.push(); rc.translate(0f, tier * 8.5f, 0f); rc.scale(s, 2.4f, s)
          rc.draw(EnvironmentAssetFactory.pagodaTier, if (tier % 2 == 0) 0xFFD93B3B.toInt() else 0xFFFFF0F5.toInt(), material = MaterialKind.TERRAIN)
          rc.pop()
        }
        rc.push(); rc.translate(0f, 40f, 0f); rc.scale(1.6f, 10f, 1.6f); rc.draw(SharedMeshes.cone, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.35f, material = MaterialKind.GOLD); rc.pop()
      }
      HeroLandmarkStyle.ICE_CITADEL -> {
        rc.push(); rc.scale(6.8f, 12.5f, 6.8f); rc.draw(EnvironmentAssetFactory.crystalCluster, 0xFFB3E5FC.toInt(), 0xFF64B5F6.toInt(), 0.28f, material = MaterialKind.CRYSTAL); rc.pop()
        for (ox in floatArrayOf(-11f, 11f)) {
          rc.push(); rc.translate(ox, 0f, 5f); rc.scale(4.2f, 8.2f, 4.2f); rc.draw(EnvironmentAssetFactory.crystalCluster, 0xFFE1F5FE.toInt(), 0xFF81D4FA.toInt(), 0.25f, material = MaterialKind.CRYSTAL); rc.pop()
        }
      }
      HeroLandmarkStyle.ASTRAL_OBSERVATORY -> {
        rc.push(); rc.translate(0f, 14f, 0f); rc.scale(3.8f, 3.8f, 3.8f); rc.draw(EnvironmentAssetFactory.domeTemple, 0xFF6C5CE7.toInt(), 0xFFD1B3FF.toInt(), 0.28f, material = MaterialKind.CRYSTAL); rc.pop()
        rc.push(); rc.translate(0f, 46f, 0f); rc.scale(5.5f, 5.5f, 5.5f); rc.draw(EnvironmentAssetFactory.starOrnament, 0xFFFFE066.toInt(), 0xFFFFE066.toInt(), 0.65f, material = MaterialKind.GOLD); rc.pop()
        rc.push(); rc.translate(0f, 22f, 0f); rc.rotateX(68f); rc.scale(22f, 22f, 1.8f); rc.draw(SharedMeshes.torusFull, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.32f, material = MaterialKind.GOLD); rc.pop()
      }
      HeroLandmarkStyle.GRAND_COLOSSEUM -> {
        rc.push(); rc.translate(0f, 12f, 0f); rc.rotateX(90f); rc.scale(36f, 36f, 26f); rc.draw(SharedMeshes.torusFull, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
        rc.push(); rc.translate(0f, 24f, 0f); rc.rotateX(90f); rc.scale(38f, 38f, 5f); rc.draw(SharedMeshes.torusFull, sc.primaryAccentColor, sc.primaryAccentColor, 0.28f, material = MaterialKind.GOLD); rc.pop()
      }
      else -> {
        // Royal Castle / Sky Palace / Prism Citadel / Sanctuary / Coral Palace with biome palettes
        val roofCol = sc.primaryAccentColor
        rc.push(); rc.translate(0f, 10f, 0f); rc.scale(16f, 20f, 14f); rc.draw(SharedMeshes.unitBox, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
        rc.push(); rc.translate(0f, 18f, 0f); rc.scale(7.2f, 30f, 7.2f); rc.draw(SharedMeshes.cylinder, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
        rc.push(); rc.translate(0f, 38f, 0f); rc.scale(8.8f, 12f, 8.8f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.24f, material = MaterialKind.CRYSTAL); rc.pop()
        rc.push(); rc.translate(0f, 45f, 0f); rc.scale(2.4f, 2.4f, 2.4f); rc.draw(EnvironmentAssetFactory.starOrnament, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.55f, material = MaterialKind.GOLD); rc.pop()
        for (t in arrayOf(floatArrayOf(-9f, 6f, 22f), floatArrayOf(9f, 6f, 22f), floatArrayOf(-9f, -6f, 20f), floatArrayOf(9f, -6f, 20f))) {
          rc.push(); rc.translate(t[0], t[2] * 0.5f, t[1]); rc.scale(4.8f, t[2], 4.8f); rc.draw(SharedMeshes.cylinder, sc.structureColor, material = MaterialKind.TERRAIN); rc.pop()
          rc.push(); rc.translate(t[0], t[2] + 4f, t[1]); rc.scale(6f, 8f, 6f); rc.draw(SharedMeshes.cone, roofCol, roofCol, 0.22f, material = MaterialKind.CRYSTAL); rc.pop()
        }
      }
    }
    rc.pop()
  }
}
