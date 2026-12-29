package com.example.game.gl

import com.example.game.model.HairStyle
import com.example.game.model.HornDesign
import com.example.game.model.OutfitStyle
import com.example.game.model.RiderCustomization
import com.example.game.model.RiderDef
import com.example.game.model.UnicornCustomization
import com.example.game.model.UnicornDef
import com.example.game.model.WingStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object UnicornRenderer3D {
  private val RAINBOW_COLORS = intArrayOf(
    0xFFFF6B9D.toInt(),
    0xFFFFA756.toInt(),
    0xFFFFE066.toInt(),
    0xFF7BE495.toInt(),
    0xFF6EC6FF.toInt(),
    0xFFA685E2.toInt()
  )
  private const val GOLD_HOOF = 0xFFD4A446.toInt()
  private const val EYE_GLINT = 0xFFFFFFFF.toInt()
  private const val MUZZLE_SOFT = 0xFFFFE4EC.toInt()
  private const val RAD_TO_DEG = (180.0 / PI).toFloat()

  private val legDefs = arrayOf(
    floatArrayOf(-0.24f, 0.50f, 0f, 1f),
    floatArrayOf(0.24f, 0.50f, 0.65f, 1f),
    floatArrayOf(-0.26f, -0.54f, PI.toFloat(), 0f),
    floatArrayOf(0.26f, -0.54f, PI.toFloat() + 0.65f, 0f)
  )

  fun drawUnicornWithRider(
    rc: RenderContext,
    unicorn: UnicornDef,
    rider: RiderDef,
    time: Float,
    speedRatio: Float,
    isBoosting: Boolean,
    isFlying: Boolean,
    leanDeg: Float,
    accelPitchBias: Float = 0f,
    riderCustom: RiderCustomization? = null,
    unicornCustom: UnicornCustomization? = null
  ) {
    // Resolve customized vs default colors & styles
    val bodyCol = unicornCustom?.bodyColor ?: unicorn.bodyColor
    val maneCol = unicornCustom?.maneColor ?: unicorn.maneColor
    val tailCol = unicornCustom?.tailColor ?: unicorn.maneAccent
    val hornCol = unicornCustom?.hornColor ?: unicorn.hornColor
    val hornDesign = unicornCustom?.hornDesign ?: HornDesign.SPIRAL
    val uEyeCol = unicornCustom?.eyeColor ?: 0xFF2B1840.toInt()
    val wingStyle = unicornCustom?.wingStyle ?: WingStyle.FEATHERED
    val wingCol = unicornCustom?.wingColor ?: unicorn.wingColor
    val wingTipCol = unicorn.wingTipColor
    val saddleCol = unicornCustom?.saddleColor ?: rider.dressColor
    val bridleCol = unicornCustom?.bridleColor ?: unicorn.hornColor
    val armorCol = unicornCustom?.armorColor ?: unicorn.hornColor
    val hasArmor = unicornCustom?.hasArmor ?: true
    val gemCol = unicornCustom?.gemColor ?: unicorn.gemColor

    val rHairCol = riderCustom?.hairColor ?: rider.hairColor
    val rHairStyle = riderCustom?.hairStyle ?: rider.hairStyle
    val rEyeCol = riderCustom?.eyeColor ?: 0xFF2B1840.toInt()
    val rSkinCol = riderCustom?.skinColor ?: rider.skinColor
    val rOutfitStyle = riderCustom?.outfitStyle ?: OutfitStyle.PRINCESS_GOWN
    val rDressCol = riderCustom?.dressColor ?: rider.dressColor
    val rTrimCol = riderCustom?.trimColor ?: rider.trimColor
    val rBootCol = riderCustom?.bootColor ?: rider.trimColor
    val rGloveCol = riderCustom?.gloveColor ?: 0xFFFFF8F0.toInt()
    val rCrownGem = riderCustom?.crownGemColor ?: rider.crownGem
    val showCrown = riderCustom?.showCrown ?: true

    val strideFreq = 6.2f + speedRatio * 9.8f + (if (isBoosting) 3.4f else 0f)
    val t = time * strideFreq
    val floatHeight = if (isFlying) 1.55f + sin(time * 3.5f) * 0.24f else 0f
    val gallopBob = if (isFlying) 0f else abs(sin(t)) * (0.14f + speedRatio * 0.13f)
    val pitchDeg = if (isFlying) {
      (-0.14f + sin(time * 4f) * 0.045f) * RAD_TO_DEG
    } else {
      (cos(t) * (0.07f + speedRatio * 0.055f) - (if (isBoosting) 0.065f else 0f) + accelPitchBias) * RAD_TO_DEG
    }

    rc.push()
    rc.translate(0f, 1.28f + gallopBob + floatHeight, 0f)
    rc.rotateX(pitchDeg)
    rc.rotateZ(leanDeg)

    // Sculpted Torso, Muscular Chest, Withers & Rounded Hindquarters
    rc.push()
    rc.rotateX(90f)
    rc.scale(0.86f, 1.38f, 0.90f)
    rc.draw(SharedMeshes.cylinder, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.08f, 0.48f)
    rc.scale(0.90f, 0.98f, 0.98f)
    rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.22f, 0.36f)
    rc.scale(0.62f, 0.62f, 0.68f)
    rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.08f, -0.50f)
    rc.scale(0.92f, 0.96f, 0.98f)
    rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    // Shoulder / Haunch muscle definition
    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.30f, -0.02f, 0.46f)
      rc.scale(0.36f, 0.50f, 0.46f)
      rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      rc.push()
      rc.translate(side * 0.32f, -0.01f, -0.50f)
      rc.scale(0.38f, 0.54f, 0.48f)
      rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
      rc.pop()
    }

    // Royal Breastplate Armor & Gemstone
    if (hasArmor) {
      rc.push()
      rc.translate(0f, 0.05f, 0.56f)
      rc.rotateX(112f)
      rc.rotateZ(75f)
      rc.scale(0.90f, 0.90f, 0.76f)
      rc.draw(SharedMeshes.torusHalf, armorCol, armorCol, 0.18f, material = MaterialKind.GOLD)
      rc.pop()

      rc.push()
      rc.translate(0f, -0.05f, 0.95f)
      rc.scale(0.18f, 0.24f, 0.14f)
      rc.draw(SharedMeshes.crystal, gemCol, gemCol, 0.45f, material = MaterialKind.CRYSTAL)
      rc.pop()
    }

    // Quilted Leather Saddle & Royal Trim
    rc.push()
    rc.translate(0f, 0.45f, 0.02f)
    rc.scale(0.74f, 0.14f, 0.74f)
    rc.draw(SharedMeshes.unitBox, saddleCol, material = MaterialKind.LEATHER)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.40f, 0.02f)
    rc.scale(0.78f, 0.05f, 0.78f)
    rc.draw(SharedMeshes.unitBox, bridleCol, bridleCol, 0.22f, material = MaterialKind.GOLD)
    rc.pop()

    // Saddle Blanket / Stirrup straps
    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.41f, 0.20f, 0.02f)
      rc.rotateZ(side * -14f)
      rc.scale(0.06f, 0.44f, 0.58f)
      rc.draw(SharedMeshes.unitBox, saddleCol, material = MaterialKind.LEATHER)
      rc.pop()
    }

    // Arched Muscular Neck & Head
    rc.push()
    rc.translate(0f, 0.26f, 0.65f)
    rc.rotateX((sin(t - 0.5f) * 0.08f + (if (isBoosting) 0.11f else 0f)) * RAD_TO_DEG)

    rc.push()
    rc.translate(0f, 0.36f, 0.18f)
    rc.rotateX(26f)
    rc.scale(0.56f, 0.90f, 0.60f)
    rc.draw(SharedMeshes.taperedCyl, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    // Flowing Mane Tufts (7 layers)
    for (i in 0 until 7) {
      val mCol = if (unicorn.rainbowMane && unicornCustom == null) RAINBOW_COLORS[i % RAINBOW_COLORS.size]
      else if (i % 2 == 0) maneCol else tailCol
      val wave = sin(time * 8.5f + i * 0.65f) * (8f + speedRatio * 11f)
      rc.push()
      rc.translate(0f, 0.78f - i * 0.10f, 0.22f - i * 0.07f)
      rc.rotateX(-54f)
      rc.rotateZ(wave)
      rc.scale(0.27f - i * 0.018f, 0.50f, 0.26f - i * 0.018f)
      rc.draw(SharedMeshes.cone, mCol, material = MaterialKind.MANE)
      rc.pop()
    }

    // Detailed Head Group
    rc.push()
    rc.translate(0f, 0.76f, 0.38f)
    rc.rotateX(-sin(t - 0.3f) * 4f)

    rc.push()
    rc.scale(0.45f, 0.49f, 0.60f)
    rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    // Tapered Muzzle & Soft Nose
    rc.push()
    rc.translate(0f, -0.09f, 0.30f)
    rc.rotateX(73f)
    rc.scale(0.33f, 0.44f, 0.33f)
    rc.draw(SharedMeshes.taperedCyl, bodyCol, material = MaterialKind.COAT)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.15f, 0.49f)
    rc.scale(0.24f, 0.23f, 0.24f)
    rc.draw(SharedMeshes.unitSphere, MUZZLE_SOFT, material = MaterialKind.COAT)
    rc.pop()

    // Expressive Eyes with Glint + Nostrils + Sculpted Ears
    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.20f, 0.03f, 0.15f)
      rc.scale(0.095f, 0.10f, 0.095f)
      rc.draw(SharedMeshes.unitSphere, uEyeCol, material = MaterialKind.CRYSTAL)
      rc.pop()

      rc.push()
      rc.translate(side * 0.235f, 0.055f, 0.185f)
      rc.scale(0.032f, 0.032f, 0.032f)
      rc.draw(SharedMeshes.unitSphere, EYE_GLINT, EYE_GLINT, 0.6f, material = MaterialKind.CRYSTAL)
      rc.pop()

      // Nostril
      rc.push()
      rc.translate(side * 0.068f, -0.13f, 0.59f)
      rc.scale(0.038f, 0.03f, 0.03f)
      rc.draw(SharedMeshes.unitSphere, 0xFF8C5B6C.toInt(), material = MaterialKind.COAT)
      rc.pop()

      // Ear + inner pink ear
      rc.push()
      rc.translate(side * 0.15f, 0.25f, -0.05f)
      rc.rotateX(12f)
      rc.rotateZ(-side * 14f)
      rc.scale(0.14f, 0.25f, 0.14f)
      rc.draw(SharedMeshes.cone, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      rc.push()
      rc.translate(side * 0.15f, 0.24f, -0.01f)
      rc.rotateX(12f)
      rc.rotateZ(-side * 14f)
      rc.scale(0.08f, 0.16f, 0.07f)
      rc.draw(SharedMeshes.cone, 0xFFF4B6C9.toInt(), material = MaterialKind.COAT)
      rc.pop()
    }

    // Bridle & Brow Gem
    rc.push()
    rc.translate(0f, -0.06f, 0.27f)
    rc.rotateX(74f)
    rc.scale(0.37f, 0.37f, 0.37f)
    rc.draw(SharedMeshes.torusFull, bridleCol, bridleCol, 0.2f, material = MaterialKind.GOLD)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.17f, 0.23f)
    rc.scale(0.10f, 0.10f, 0.10f)
    rc.draw(SharedMeshes.crystal, gemCol, gemCol, 0.5f, material = MaterialKind.CRYSTAL)
    rc.pop()

    // Horn Designs
    rc.push()
    rc.translate(0f, 0.25f, 0.16f)
    rc.rotateX(32f)
    when (hornDesign) {
      HornDesign.CRYSTAL -> {
        rc.push()
        rc.translate(0f, 0.33f, 0f)
        rc.scale(0.16f, 0.68f, 0.16f)
        rc.draw(SharedMeshes.crystal, hornCol, hornCol, 0.62f, material = MaterialKind.CRYSTAL)
        rc.pop()
      }
      HornDesign.TWISTED -> {
        for (seg in 0 until 6) {
          val offset = sin(seg * 1.4f) * (0.045f - seg * 0.006f)
          rc.push()
          rc.translate(offset, 0.09f + seg * 0.10f, cos(seg * 1.4f) * 0.02f)
          rc.scale(0.13f - seg * 0.015f, 0.16f, 0.13f - seg * 0.015f)
          rc.draw(SharedMeshes.cone, hornCol, hornCol, 0.45f, material = MaterialKind.GOLD)
          rc.pop()
        }
      }
      HornDesign.SHORT -> {
        rc.push()
        rc.translate(0f, 0.21f, 0f)
        rc.scale(0.14f, 0.42f, 0.14f)
        rc.draw(SharedMeshes.cone, hornCol, hornCol, 0.48f, material = MaterialKind.GOLD)
        rc.pop()
      }
      HornDesign.SPIRAL -> {
        rc.push()
        rc.translate(0f, 0.32f, 0f)
        rc.scale(0.14f, 0.65f, 0.14f)
        rc.draw(SharedMeshes.cone, hornCol, hornCol, 0.48f, material = MaterialKind.GOLD)
        rc.pop()
        for (r in 0 until 4) {
          rc.push()
          rc.translate(0f, 0.09f + r * 0.12f, 0f)
          rc.rotateX(100f)
          val ringScale = 0.115f - r * 0.02f
          rc.scale(ringScale, ringScale, ringScale)
          rc.draw(SharedMeshes.torusFull, hornCol, hornCol, 0.38f, material = MaterialKind.GOLD)
          rc.pop()
        }
      }
    }
    rc.pop() // horn
    rc.pop() // head
    rc.pop() // neck

    // Multi-layered Flowing Tail
    rc.push()
    rc.translate(0f, 0.18f, -0.90f)
    rc.rotateX((0.25f + speedRatio * 0.48f + sin(time * 9f) * 0.15f) * RAD_TO_DEG)
    for (i in 0 until 5) {
      val tCol = if (unicorn.rainbowMane && unicornCustom == null) RAINBOW_COLORS[(i + 2) % RAINBOW_COLORS.size]
      else if (i % 2 == 0) tailCol else maneCol
      rc.push()
      rc.translate((i - 2f) * 0.045f, -0.36f - i * 0.04f, -0.22f - i * 0.055f)
      rc.rotateX(-47f)
      rc.rotateZ(sin(time * 7.8f + i * 0.75f) * (7f + speedRatio * 9.5f))
      rc.scale(0.32f - i * 0.028f, 0.98f, 0.32f - i * 0.028f)
      rc.draw(SharedMeshes.cone, tCol, material = MaterialKind.MANE)
      rc.pop()
    }
    rc.pop()

    // 4 Articulated 3-Segment Legs (Thigh -> Knee -> Fetlock -> Tapered Golden Hoof)
    for (ld in legDefs) {
      val phase = ld[2]
      val isFront = ld[3] > 0.5f
      val hipDeg: Float
      val kneeDeg: Float
      if (isFlying) {
        hipDeg = (if (isFront) -0.68f + sin(time * 3f + phase) * 0.11f else 0.78f) * RAD_TO_DEG
        kneeDeg = (if (isFront) 0.88f else 0.45f) * RAD_TO_DEG
      } else {
        val swing = sin(t + phase)
        hipDeg = swing * (0.40f + speedRatio * 0.44f) * RAD_TO_DEG
        kneeDeg = max(0f, -cos(t + phase)) * (0.58f + speedRatio * 0.42f) * RAD_TO_DEG
      }

      rc.push()
      rc.translate(ld[0], -0.18f, ld[1])
      rc.rotateX(hipDeg)

      rc.push()
      rc.translate(0f, -0.26f, 0f)
      rc.scale(0.20f, 0.56f, 0.21f)
      rc.draw(SharedMeshes.taperedCyl, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      // Knee joint ball
      rc.push()
      rc.translate(0f, -0.52f, 0f)
      rc.scale(0.18f, 0.16f, 0.18f)
      rc.draw(SharedMeshes.unitSphere, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      rc.push()
      rc.translate(0f, -0.52f, 0f)
      rc.rotateX(kneeDeg)

      rc.push()
      rc.translate(0f, -0.22f, 0f)
      rc.scale(0.145f, 0.48f, 0.145f)
      rc.draw(SharedMeshes.cylinder, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      // Golden Ankle Cuff & Gem
      rc.push()
      rc.translate(0f, -0.37f, 0f)
      rc.scale(0.18f, 0.08f, 0.18f)
      rc.draw(SharedMeshes.cylinder, armorCol, armorCol, 0.26f, material = MaterialKind.GOLD)
      rc.pop()

      // Tapered Golden Hoof
      rc.push()
      rc.translate(0f, -0.47f, 0.02f)
      rc.scale(0.19f, 0.13f, 0.21f)
      rc.draw(SharedMeshes.taperedCyl, GOLD_HOOF, GOLD_HOOF, 0.12f, material = MaterialKind.GOLD)
      rc.pop()

      rc.pop() // knee
      rc.pop() // hip
    }

    // Wings (for winged unicorns or Studio preview with selected WingStyle)
    if (unicorn.winged || unicornCustom != null) {
      val showWings = unicorn.winged || (unicornCustom != null && unicorn.id == "pearl_rose" && wingStyle != WingStyle.FEATHERED)
      if (showWings) {
        val flapFreq = if (isFlying) 8.0f else if (isBoosting) 5.8f else 2.8f
        val flapAmp = if (isFlying) 35f else if (isBoosting) 24f else 10f
        val baseSpread = if (isFlying) 12f else if (isBoosting) 7f else -9f
        val flapDeg = sin(time * flapFreq) * flapAmp + baseSpread

        for (side in intArrayOf(-1, 1)) {
          rc.push()
          rc.translate(side * 0.34f, 0.38f, 0.25f)
          rc.rotateZ(if (side < 0) flapDeg else -flapDeg)
          rc.rotateY(side * (if (isFlying) -9f else -20f))

          when (wingStyle) {
            WingStyle.BUTTERFLY -> {
              rc.push()
              rc.translate(side * 0.72f, 0.35f, -0.06f)
              rc.rotateZ(side * 22f)
              rc.scale(1.15f, 0.04f, 0.88f)
              rc.draw(SharedMeshes.unitSphere, wingCol, wingCol, 0.28f, alpha = 0.86f, material = MaterialKind.CRYSTAL)
              rc.pop()
              rc.push()
              rc.translate(side * 0.52f, -0.05f, -0.36f)
              rc.rotateZ(side * -14f)
              rc.scale(0.84f, 0.04f, 0.65f)
              rc.draw(SharedMeshes.unitSphere, wingTipCol, wingTipCol, 0.32f, alpha = 0.86f, material = MaterialKind.CRYSTAL)
              rc.pop()
            }
            WingStyle.CRYSTAL -> {
              for (f in 0 until 6) {
                rc.push()
                rc.translate(side * (0.42f + f * 0.14f), 0.34f - f * 0.10f, -0.18f - f * 0.12f)
                rc.rotateZ(side * (28f - f * 6.5f))
                rc.scale(1.02f - f * 0.08f, 0.06f, 0.22f)
                rc.draw(SharedMeshes.crystal, if (f % 2 == 0) 0xFFA8DDF5.toInt() else wingCol, 0xFFA8DDF5.toInt(), 0.45f, alpha = 0.88f, material = MaterialKind.CRYSTAL)
                rc.pop()
              }
            }
            WingStyle.GOLDEN -> {
              for (f in 0 until 8) {
                rc.push()
                rc.translate(side * (0.36f + f * 0.09f), 0.34f - f * 0.10f, -0.18f - f * 0.10f)
                rc.rotateZ(side * (26f - f * 5.2f))
                rc.scale(1.15f - f * 0.08f, 0.04f, 0.23f)
                rc.draw(SharedMeshes.unitBox, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.35f, material = MaterialKind.GOLD)
                rc.pop()
              }
            }
            WingStyle.FEATHERED -> {
              rc.push()
              rc.translate(side * 0.36f, 0.22f, -0.14f)
              rc.rotateZ(side * -66f)
              rc.scale(0.14f, 0.78f, 0.14f)
              rc.draw(SharedMeshes.cylinder, wingCol, material = MaterialKind.MANE)
              rc.pop()

              for (f in 0 until 8) {
                val len = 1.12f - f * 0.085f
                val col = if (f < 4) wingCol else wingTipCol
                val em = if (f < 4) 0f else 0.16f
                rc.push()
                rc.translate(side * (0.35f + f * 0.08f), 0.34f - f * 0.10f, -0.16f - f * 0.10f)
                rc.rotateZ(side * (27f - f * 5.4f))
                rc.rotateY(side * (-16f - f * 2.5f))
                rc.scale(len, 0.032f, 0.22f)
                rc.draw(SharedMeshes.unitBox, col, col, em, material = MaterialKind.MANE)
                rc.pop()
              }
            }
          }
          rc.pop()
        }
      }
    }

    // Stylized Princess Child Rider
    rc.push()
    rc.translate(0f, 0.50f, 0.02f)

    // Outfit Style (Princess Gown / Racing Tunic / Celestial Cape)
    when (rOutfitStyle) {
      OutfitStyle.PRINCESS_GOWN -> {
        rc.push()
        rc.translate(0f, 0.14f, -0.04f)
        rc.rotateX((-0.14f - speedRatio * 0.20f + sin(time * 10f) * 0.05f) * RAD_TO_DEG)
        rc.scale(0.88f, 0.54f, 1.06f)
        rc.draw(SharedMeshes.cone, rDressCol, material = MaterialKind.LEATHER)
        rc.pop()

        rc.push()
        rc.translate(0f, -0.09f, -0.04f)
        rc.rotateX(90f)
        rc.scale(0.82f, 0.98f, 0.45f)
        rc.draw(SharedMeshes.torusFull, rTrimCol, rTrimCol, 0.22f, material = MaterialKind.GOLD)
        rc.pop()
      }
      OutfitStyle.RACING_TUNIC -> {
        rc.push()
        rc.translate(0f, 0.14f, 0f)
        rc.scale(0.56f, 0.34f, 0.58f)
        rc.draw(SharedMeshes.taperedCyl, rDressCol, material = MaterialKind.LEATHER)
        rc.pop()
        rc.push()
        rc.translate(0f, 0.26f, 0f)
        rc.scale(0.46f, 0.07f, 0.46f)
        rc.draw(SharedMeshes.cylinder, rTrimCol, rTrimCol, 0.22f, material = MaterialKind.GOLD)
        rc.pop()
      }
      OutfitStyle.CELESTIAL_CAPE -> {
        rc.push()
        rc.translate(0f, 0.14f, -0.04f)
        rc.rotateX((-0.14f - speedRatio * 0.18f) * RAD_TO_DEG)
        rc.scale(0.76f, 0.46f, 0.88f)
        rc.draw(SharedMeshes.cone, rDressCol, material = MaterialKind.LEATHER)
        rc.pop()
        // Billowing royal star cape
        rc.push()
        rc.translate(0f, 0.42f, -0.36f)
        rc.rotateX(-44f - speedRatio * 18f + sin(time * 9f) * 6f)
        rc.scale(0.68f, 0.04f, 0.96f)
        rc.draw(SharedMeshes.unitBox, rTrimCol, rTrimCol, 0.28f, material = MaterialKind.MANE)
        rc.pop()
      }
    }

    // Rider Boots
    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.38f, -0.04f, 0.10f)
      rc.rotateX(-22f)
      rc.scale(0.11f, 0.24f, 0.14f)
      rc.draw(SharedMeshes.cylinder, rBootCol, material = MaterialKind.LEATHER)
      rc.pop()
    }

    // Rider Torso, Gloves & Arms
    rc.push()
    rc.translate(0f, 0.28f, 0.02f)
    rc.rotateX((0.12f + speedRatio * 0.19f + sin(t) * 0.06f) * RAD_TO_DEG)
    rc.rotateZ(leanDeg * 0.45f)

    rc.push()
    rc.translate(0f, 0.18f, 0f)
    rc.scale(0.32f, 0.36f, 0.30f)
    rc.draw(SharedMeshes.taperedCyl, rDressCol, material = MaterialKind.LEATHER)
    rc.pop()

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.20f, 0.31f, 0.02f)
      rc.scale(0.18f, 0.18f, 0.18f)
      rc.draw(SharedMeshes.unitSphere, rDressCol, material = MaterialKind.LEATHER)
      rc.pop()

      rc.push()
      rc.translate(side * 0.18f, 0.20f, 0.16f)
      rc.rotateX(-54f)
      rc.rotateZ(side * 13f)
      rc.scale(0.08f, 0.30f, 0.08f)
      rc.draw(SharedMeshes.cylinder, rSkinCol, material = MaterialKind.COAT)
      rc.pop()

      // Gloved Hand holding reins
      rc.push()
      rc.translate(side * 0.15f, 0.13f, 0.30f)
      rc.scale(0.09f, 0.09f, 0.09f)
      rc.draw(SharedMeshes.unitSphere, rGloveCol, material = MaterialKind.LEATHER)
      rc.pop()
    }

    // Rider Head, Expressive Eyes, Hair & Tiara
    rc.push()
    rc.translate(0f, 0.48f, 0.03f)

    rc.push()
    rc.scale(0.35f, 0.35f, 0.35f)
    rc.draw(SharedMeshes.unitSphere, rSkinCol, material = MaterialKind.COAT)
    rc.pop()

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.065f, 0.015f, 0.155f)
      rc.scale(0.055f, 0.055f, 0.055f)
      rc.draw(SharedMeshes.unitSphere, rEyeCol, material = MaterialKind.CRYSTAL)
      rc.pop()
    }

    // Hair Cap + Chosen HairStyle
    rc.push()
    rc.translate(0f, 0.05f, -0.04f)
    rc.scale(0.38f, 0.35f, 0.38f)
    rc.draw(SharedMeshes.unitSphere, rHairCol, material = MaterialKind.MANE)
    rc.pop()

    when (rHairStyle) {
      HairStyle.TWIN_BUNS -> {
        for (side in intArrayOf(-1, 1)) {
          rc.push()
          rc.translate(side * 0.19f, 0.10f, -0.06f)
          rc.scale(0.18f, 0.18f, 0.18f)
          rc.draw(SharedMeshes.unitSphere, rHairCol, material = MaterialKind.MANE)
          rc.pop()
        }
      }
      HairStyle.BRAID -> {
        for (seg in 0 until 3) {
          rc.push()
          rc.translate(0f, -0.06f - seg * 0.11f, -0.18f - seg * 0.04f)
          rc.scale(0.16f - seg * 0.025f, 0.15f, 0.16f - seg * 0.025f)
          rc.draw(SharedMeshes.unitSphere, rHairCol, material = MaterialKind.MANE)
          rc.pop()
        }
      }
      HairStyle.PONYTAIL -> {
        rc.push()
        rc.translate(0f, -0.02f, -0.22f)
        rc.rotateX(-40f - speedRatio * 14f)
        rc.scale(0.24f, 0.48f, 0.24f)
        rc.draw(SharedMeshes.cone, rHairCol, material = MaterialKind.MANE)
        rc.pop()
      }
      HairStyle.CURLS -> {
        rc.push()
        rc.translate(0f, -0.08f, -0.14f)
        rc.rotateX(-26f)
        rc.scale(0.38f, 0.46f, 0.34f)
        rc.draw(SharedMeshes.cone, rHairCol, material = MaterialKind.MANE)
        rc.pop()
      }
    }

    if (showCrown) {
      rc.push()
      rc.translate(0f, 0.16f, 0.02f)
      rc.rotateX(82f)
      rc.scale(0.25f, 0.25f, 0.25f)
      rc.draw(SharedMeshes.torusFull, rTrimCol, rTrimCol, 0.28f, material = MaterialKind.GOLD)
      rc.pop()

      rc.push()
      rc.translate(0f, 0.22f, 0.11f)
      rc.scale(0.11f, 0.11f, 0.11f)
      rc.draw(SharedMeshes.cone, rTrimCol, rTrimCol, 0.28f, material = MaterialKind.GOLD)
      rc.pop()

      rc.push()
      rc.translate(0f, 0.21f, 0.15f)
      rc.scale(0.065f, 0.065f, 0.065f)
      rc.draw(SharedMeshes.crystal, rCrownGem, rCrownGem, 0.50f, material = MaterialKind.CRYSTAL)
      rc.pop()
    }

    rc.pop() // head
    rc.pop() // torso
    rc.pop() // rider

    // Golden Reins
    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.16f, 0.56f, 0.42f)
      rc.rotateX(66f)
      rc.rotateZ(side * -7f)
      rc.scale(0.024f, 0.72f, 0.024f)
      rc.draw(SharedMeshes.cylinder, bridleCol, bridleCol, 0.2f, material = MaterialKind.GOLD)
      rc.pop()
    }

    rc.pop() // bodyPivot
  }
}
