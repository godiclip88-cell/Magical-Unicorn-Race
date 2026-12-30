package com.example.game.gl

import com.example.game.asset.ValidatedCharacterAsset
import com.example.game.model.GraphicsQuality
import com.example.game.model.HairStyle
import com.example.game.model.HornDesign
import com.example.game.model.OutfitStyle
import com.example.game.model.RiderCustomization
import com.example.game.model.RiderDef
import com.example.game.model.UnicornCustomization
import com.example.game.model.UnicornDef
import com.example.game.model.WingStyle
import com.example.game.rig.CharacterAnimator
import com.example.game.rig.CpuSkinningBuffer
import com.example.game.rig.UnicornRig
import kotlin.math.sin

/**
 * Hierarchical OpenGL ES 2.0 character renderer driven directly by [UnicornRig]'s
 * 34-bone [SkeletonPose] global matrices and sculpted [CharacterMeshFactory] geometry.
 *
 * Supports:
 * - Full preservation of all [UnicornCustomization] and [RiderCustomization] options
 * - Automatic quality LOD scaling ([GraphicsQuality.LOW]..[GraphicsQuality.ULTRA])
 * - Optional CPU-skinned external `.urr` asset override when validated assets are loaded
 * - Safe fallback to legacy [UnicornRenderer3D] if [useLegacyFallback] is enabled or on error
 */
object RiggedCharacterRenderer {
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
  private const val NOSTRIL_COL = 0xFF8C5B6C.toInt()
  private const val EAR_INNER_COL = 0xFFF4B6C9.toInt()

  /** Safety toggle allowing instant revert to the legacy procedural renderer. */
  @Volatile
  var useLegacyFallback: Boolean = false

  fun drawUnicornWithRider(
    rc: RenderContext,
    animator: CharacterAnimator,
    unicorn: UnicornDef,
    rider: RiderDef,
    time: Float,
    speedRatio: Float,
    isBoosting: Boolean,
    isFlying: Boolean,
    leanDeg: Float,
    accelPitchBias: Float = 0f,
    quality: GraphicsQuality = GraphicsQuality.HIGH,
    riderCustom: RiderCustomization? = null,
    unicornCustom: UnicornCustomization? = null,
    externalUnicornAsset: ValidatedCharacterAsset? = null,
    externalRiderAsset: ValidatedCharacterAsset? = null,
    externalUnicornSkinBuffer: CpuSkinningBuffer? = null,
    externalRiderSkinBuffer: CpuSkinningBuffer? = null
  ) {
    if (useLegacyFallback) {
      UnicornRenderer3D.drawUnicornWithRider(
        rc, unicorn, rider, time, speedRatio, isBoosting, isFlying, leanDeg,
        accelPitchBias = accelPitchBias, riderCustom = riderCustom, unicornCustom = unicornCustom
      )
      return
    }

    try {
      animator.evaluate(
        elapsedTime = time,
        speedRatio = speedRatio,
        isBoosting = isBoosting,
        isFlying = isFlying,
        leanDeg = leanDeg,
        accelPitchBias = accelPitchBias,
        quality = quality
      )
      drawEvaluatedPose(
        rc = rc,
        animator = animator,
        unicorn = unicorn,
        rider = rider,
        time = time,
        speedRatio = speedRatio,
        isBoosting = isBoosting,
        isFlying = isFlying,
        quality = quality,
        riderCustom = riderCustom,
        unicornCustom = unicornCustom,
        externalUnicornAsset = externalUnicornAsset,
        externalRiderAsset = externalRiderAsset,
        externalUnicornSkinBuffer = externalUnicornSkinBuffer,
        externalRiderSkinBuffer = externalRiderSkinBuffer
      )
    } catch (_: Throwable) {
      UnicornRenderer3D.drawUnicornWithRider(
        rc, unicorn, rider, time, speedRatio, isBoosting, isFlying, leanDeg,
        accelPitchBias = accelPitchBias, riderCustom = riderCustom, unicornCustom = unicornCustom
      )
    }
  }

  private fun drawEvaluatedPose(
    rc: RenderContext,
    animator: CharacterAnimator,
    unicorn: UnicornDef,
    rider: RiderDef,
    time: Float,
    speedRatio: Float,
    isBoosting: Boolean,
    isFlying: Boolean,
    quality: GraphicsQuality,
    riderCustom: RiderCustomization?,
    unicornCustom: UnicornCustomization?,
    externalUnicornAsset: ValidatedCharacterAsset?,
    externalRiderAsset: ValidatedCharacterAsset?,
    externalUnicornSkinBuffer: CpuSkinningBuffer?,
    externalRiderSkinBuffer: CpuSkinningBuffer?
  ) {
    val g = animator.pose.globalMatrices
    val meshes = CharacterMeshFactory.getSet(quality)
    val tier = meshes.tier

    // Resolve all customized vs default colors & style flags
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

    val boostGlow = if (isBoosting) 0.35f else 0.14f

    // Optional external CPU-skinned unicorn override (only active when validated .urr asset exists)
    if (externalUnicornAsset != null && externalUnicornSkinBuffer != null) {
      externalUnicornSkinBuffer.skin(animator.pose)
      rc.drawSkinned(
        externalUnicornSkinBuffer,
        externalUnicornAsset.indexBuffer,
        externalUnicornAsset.indexCount,
        colorHex = bodyCol,
        material = MaterialKind.COAT
      )
    } else {
      // 1. Sculpted torso & hindquarters attached to PELVIS
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.PELVIS])
      rc.draw(meshes.unicornTorso, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      // 2. Saddle & Royal Breastplate attached to SPINE_MID / CHEST
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.SPINE_MID])
      rc.draw(meshes.saddlePad, saddleCol, material = MaterialKind.LEATHER)
      rc.push()
      rc.translate(0f, 0.35f, 0.0f)
      rc.scale(0.84f, 0.06f, 0.68f)
      rc.draw(SharedMeshes.unitBox, bridleCol, bridleCol, 0.22f, material = MaterialKind.GOLD)
      rc.pop()
      rc.pop()

      if (hasArmor) {
        rc.push()
        rc.multiplyMatrix(g[UnicornRig.CHEST])
        rc.draw(meshes.breastplate, armorCol, armorCol, 0.18f, material = MaterialKind.GOLD)
        rc.push()
        rc.translate(0f, -0.14f, 0.38f)
        rc.scale(0.16f, 0.22f, 0.12f)
        rc.draw(SharedMeshes.crystal, gemCol, gemCol, 0.45f, material = MaterialKind.CRYSTAL)
        rc.pop()
        rc.pop()
      }

      // 3. Arched muscular neck attached to NECK_BASE
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.NECK_BASE])
      rc.draw(meshes.unicornNeck, bodyCol, material = MaterialKind.COAT)
      rc.pop()

      // 4. Sculpted flowing mane locks attached to MANE_ROOT (follows neck motion!)
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.MANE_ROOT])
      val maneCount = tier.maneLocks
      for (i in 0 until maneCount) {
        val mCol = if (unicorn.rainbowMane && unicornCustom == null) RAINBOW_COLORS[i % RAINBOW_COLORS.size]
        else if (i % 2 == 0) maneCol else tailCol
        val sway = if (quality == GraphicsQuality.LOW) 0f else sin(time * 7.8f + i * 0.7f) * (5f + speedRatio * 7f)
        rc.push()
        rc.translate(0f, 0.22f - i * 0.09f, 0.12f - i * 0.06f)
        rc.rotateX(-34f - speedRatio * 14f)
        rc.rotateZ(sway)
        val sc = 1.0f - i * 0.045f
        rc.scale(sc, 1.05f, sc)
        rc.draw(meshes.unicornManeLock, mCol, material = MaterialKind.MANE)
        rc.pop()
      }
      rc.pop()

      // 5. Head, Muzzle, Eyes, Nostrils, Ears, Bridle & Chosen Horn
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.HEAD])
      rc.draw(meshes.unicornHead, bodyCol, material = MaterialKind.COAT)
      rc.draw(meshes.unicornMuzzleTip, MUZZLE_SOFT, material = MaterialKind.COAT)

      // Expressive eyes with crystal highlight glints + nostrils
      for (side in intArrayOf(-1, 1)) {
        rc.push()
        rc.translate(side * 0.18f, 0.06f, 0.12f)
        rc.scale(0.088f, 0.095f, 0.088f)
        rc.draw(SharedMeshes.unitSphere, uEyeCol, material = MaterialKind.CRYSTAL)
        rc.pop()

        rc.push()
        rc.translate(side * 0.21f, 0.082f, 0.155f)
        rc.scale(0.030f, 0.030f, 0.030f)
        rc.draw(SharedMeshes.unitSphere, EYE_GLINT, EYE_GLINT, 0.65f, material = MaterialKind.CRYSTAL)
        rc.pop()

        rc.push()
        rc.translate(side * 0.062f, -0.09f, 0.51f)
        rc.scale(0.032f, 0.026f, 0.026f)
        rc.draw(SharedMeshes.unitSphere, NOSTRIL_COL, material = MaterialKind.COAT)
        rc.pop()
      }

      // Royal bridle noseband & browband
      rc.push()
      rc.translate(0f, -0.03f, 0.30f)
      rc.rotateX(90f)
      rc.scale(0.30f, 0.34f, 0.22f)
      rc.draw(SharedMeshes.torusFull, bridleCol, bridleCol, 0.20f, material = MaterialKind.GOLD)
      rc.pop()

      rc.push()
      rc.translate(0f, 0.12f, 0.16f)
      rc.scale(0.08f, 0.10f, 0.06f)
      rc.draw(SharedMeshes.crystal, gemCol, gemCol, 0.45f, material = MaterialKind.CRYSTAL)
      rc.pop()

      // Forelock tuft
      rc.push()
      rc.translate(0f, 0.22f, 0.10f)
      rc.rotateX(-16f)
      rc.scale(0.75f, 0.52f, 0.72f)
      rc.draw(meshes.unicornManeLock, maneCol, material = MaterialKind.MANE)
      rc.pop()

      // Horn design selection
      val hornMesh = when (hornDesign) {
        HornDesign.SPIRAL -> meshes.hornSpiral
        HornDesign.CRYSTAL -> meshes.hornCrystal
        HornDesign.TWISTED -> meshes.hornTwisted
        HornDesign.SHORT -> meshes.hornShort
      }
      val hornMat = if (hornDesign == HornDesign.CRYSTAL) MaterialKind.CRYSTAL else MaterialKind.GOLD
      rc.push()
      rc.translate(0f, 0.21f, 0.16f)
      rc.rotateX(36f)
      rc.draw(hornMesh, hornCol, hornCol, boostGlow, material = hornMat)
      rc.pop()
      rc.pop() // HEAD

      // Ears driven directly by EAR_L / EAR_R bones
      for (boneIdx in intArrayOf(UnicornRig.EAR_L, UnicornRig.EAR_R)) {
        rc.push()
        rc.multiplyMatrix(g[boneIdx])
        rc.draw(meshes.unicornEarOuter, bodyCol, material = MaterialKind.COAT)
        rc.push()
        rc.translate(0f, 0.01f, 0.025f)
        rc.draw(meshes.unicornEarInner, EAR_INNER_COL, material = MaterialKind.COAT)
        rc.pop()
        rc.pop()
      }

      // 6. Four articulated legs driven by Upper -> Lower -> Hoof bone hierarchy
      val legTriples = arrayOf(
        intArrayOf(UnicornRig.LEG_FL_UPPER, UnicornRig.LEG_FL_LOWER, UnicornRig.LEG_FL_HOOF),
        intArrayOf(UnicornRig.LEG_FR_UPPER, UnicornRig.LEG_FR_LOWER, UnicornRig.LEG_FR_HOOF),
        intArrayOf(UnicornRig.LEG_BL_UPPER, UnicornRig.LEG_BL_LOWER, UnicornRig.LEG_BL_HOOF),
        intArrayOf(UnicornRig.LEG_BR_UPPER, UnicornRig.LEG_BR_LOWER, UnicornRig.LEG_BR_HOOF)
      )
      for (triple in legTriples) {
        rc.push()
        rc.multiplyMatrix(g[triple[0]])
        rc.draw(meshes.unicornUpperLeg, bodyCol, material = MaterialKind.COAT)
        rc.pop()

        rc.push()
        rc.multiplyMatrix(g[triple[1]])
        rc.draw(meshes.unicornLowerLeg, bodyCol, material = MaterialKind.COAT)
        rc.pop()

        rc.push()
        rc.multiplyMatrix(g[triple[2]])
        rc.draw(meshes.unicornHoof, GOLD_HOOF, GOLD_HOOF, 0.16f, material = MaterialKind.GOLD)
        if (hasArmor) {
          rc.push()
          rc.translate(0f, 0.04f, 0f)
          rc.rotateX(90f)
          rc.scale(0.16f, 0.16f, 0.18f)
          rc.draw(SharedMeshes.torusFull, armorCol, armorCol, 0.22f, material = MaterialKind.GOLD)
          rc.pop()
        }
        rc.pop()
      }

      // 7. Flowing two-segment tail driven by TAIL_BASE & TAIL_MID
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.TAIL_BASE])
      rc.draw(meshes.unicornTailPlume, tailCol, material = MaterialKind.MANE)
      rc.pop()

      rc.push()
      rc.multiplyMatrix(g[UnicornRig.TAIL_MID])
      val tailLocks = if (tier == CharacterLodTier.LOW) 1 else 2
      for (i in 0 until tailLocks) {
        val c = if (unicorn.rainbowMane && unicornCustom == null) RAINBOW_COLORS[(i + 2) % RAINBOW_COLORS.size]
        else if (i == 0) maneCol else tailCol
        rc.push()
        rc.translate((i - 0.5f) * 0.10f * tailLocks, 0f, -0.04f)
        rc.rotateX(22f + speedRatio * 14f)
        rc.scale(1.1f, 1.35f, 1.1f)
        rc.draw(meshes.unicornManeLock, c, material = MaterialKind.MANE)
        rc.pop()
      }
      rc.pop()

      // 8. Articulated Wings (Root shoulder + Tip fan hierarchy)
      if (unicorn.winged || isFlying) {
        drawWingSide(rc, g[UnicornRig.WING_L_ROOT], g[UnicornRig.WING_L_TIP], -1f, meshes, wingStyle, wingCol, wingTipCol, isFlying)
        drawWingSide(rc, g[UnicornRig.WING_R_ROOT], g[UnicornRig.WING_R_TIP], 1f, meshes, wingStyle, wingCol, wingTipCol, isFlying)
      }
    }

    // 9. Stylized Child Rider driven by RIDER_* bone hierarchy
    if (externalRiderAsset != null && externalRiderSkinBuffer != null) {
      externalRiderSkinBuffer.skin(animator.pose)
      rc.drawSkinned(
        externalRiderSkinBuffer,
        externalRiderAsset.indexBuffer,
        externalRiderAsset.indexCount,
        colorHex = rDressCol,
        material = MaterialKind.LEATHER
      )
    } else {
      drawRider(
        rc, g, meshes, rHairCol, rHairStyle, rEyeCol, rSkinCol,
        rOutfitStyle, rDressCol, rTrimCol, rBootCol, rGloveCol, rCrownGem, showCrown, bridleCol
      )
    }
  }

  private fun drawWingSide(
    rc: RenderContext,
    rootMat: FloatArray,
    tipMat: FloatArray,
    sideSign: Float,
    meshes: CharacterMeshSet,
    wingStyle: WingStyle,
    wingCol: Int,
    wingTipCol: Int,
    isFlying: Boolean
  ) {
    val tier = meshes.tier
    val emissive = if (isFlying) 0.30f else 0.08f
    when (wingStyle) {
      WingStyle.FEATHERED, WingStyle.GOLDEN -> {
        val baseCol = if (wingStyle == WingStyle.GOLDEN) 0xFFFFD875.toInt() else wingCol
        val mat = if (wingStyle == WingStyle.GOLDEN) MaterialKind.GOLD else MaterialKind.MANE

        // Inner wing shoulder feather fan
        rc.push()
        rc.multiplyMatrix(rootMat)
        val count = tier.featherCount
        for (i in 0 until count) {
          val frac = if (count > 1) i.toFloat() / (count - 1) else 0f
          val fCol = if (i >= count - 2 && wingStyle == WingStyle.FEATHERED) wingTipCol else baseCol
          rc.push()
          rc.rotateZ(sideSign * -(62f + frac * 42f))
          rc.rotateX(-12f - frac * 22f)
          rc.scale(1.0f, 0.90f + frac * 0.42f, 1.0f)
          rc.draw(meshes.wingFeather, fCol, fCol, emissive, material = mat)
          rc.pop()
        }
        rc.pop()

        // Outer articulated tip primaries
        rc.push()
        rc.multiplyMatrix(tipMat)
        val outerCount = tier.secondaryFeatherCount.coerceAtLeast(2)
        for (i in 0 until outerCount) {
          val frac = i.toFloat() / outerCount
          rc.push()
          rc.rotateZ(sideSign * -(78f + frac * 34f))
          rc.rotateX(-8f - frac * 18f)
          rc.scale(1.05f, 0.92f + frac * 0.35f, 1.0f)
          rc.draw(meshes.wingFeather, wingTipCol, wingTipCol, emissive + 0.06f, material = mat)
          rc.pop()
        }
        rc.pop()
      }
      WingStyle.BUTTERFLY -> {
        rc.push()
        rc.multiplyMatrix(rootMat)
        rc.push()
        rc.rotateZ(sideSign * -64f)
        rc.rotateX(-12f)
        rc.draw(meshes.wingButterflyUpper, wingCol, wingCol, emissive + 0.14f, material = MaterialKind.CRYSTAL)
        rc.pop()
        rc.push()
        rc.rotateZ(sideSign * -112f)
        rc.rotateX(-24f)
        rc.draw(meshes.wingButterflyLower, wingTipCol, wingTipCol, emissive + 0.18f, material = MaterialKind.CRYSTAL)
        rc.pop()
        rc.pop()
      }
      WingStyle.CRYSTAL -> {
        rc.push()
        rc.multiplyMatrix(rootMat)
        for (i in 0 until tier.featherCount.coerceAtMost(5)) {
          val frac = i / 5f
          rc.push()
          rc.rotateZ(sideSign * -(54f + frac * 48f))
          rc.rotateX(-10f - frac * 18f)
          rc.scale(1.0f, 0.85f + frac * 0.48f, 1.0f)
          rc.draw(meshes.wingCrystalBlade, if (i % 2 == 0) wingCol else wingTipCol, wingTipCol, emissive + 0.24f, material = MaterialKind.CRYSTAL)
          rc.pop()
        }
        rc.pop()
      }
    }
  }

  private fun drawRider(
    rc: RenderContext,
    g: Array<FloatArray>,
    meshes: CharacterMeshSet,
    hairCol: Int,
    hairStyle: HairStyle,
    eyeCol: Int,
    skinCol: Int,
    outfitStyle: OutfitStyle,
    dressCol: Int,
    trimCol: Int,
    bootCol: Int,
    gloveCol: Int,
    crownGem: Int,
    showCrown: Boolean,
    bridleCol: Int
  ) {
    // Pelvis: skirt/tunic + boots resting on saddle sides
    rc.push()
    rc.multiplyMatrix(g[UnicornRig.RIDER_PELVIS])
    when (outfitStyle) {
      OutfitStyle.PRINCESS_GOWN -> {
        rc.draw(meshes.riderSkirtGown, dressCol, material = MaterialKind.LEATHER)
        rc.push()
        rc.translate(0f, -0.09f, -0.05f)
        rc.rotateX(90f)
        rc.scale(0.68f, 0.78f, 0.30f)
        rc.draw(SharedMeshes.torusFull, trimCol, trimCol, 0.20f, material = MaterialKind.GOLD)
        rc.pop()
      }
      OutfitStyle.RACING_TUNIC -> {
        rc.draw(meshes.riderSkirtTunic, dressCol, material = MaterialKind.LEATHER)
        rc.push()
        rc.translate(0f, 0.16f, 0f)
        rc.scale(0.36f, 0.06f, 0.36f)
        rc.draw(SharedMeshes.cylinder, trimCol, trimCol, 0.22f, material = MaterialKind.GOLD)
        rc.pop()
      }
      OutfitStyle.CELESTIAL_CAPE -> {
        rc.draw(meshes.riderSkirtGown, dressCol, material = MaterialKind.LEATHER)
      }
    }

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.36f, -0.10f, 0.08f)
      rc.rotateX(-18f)
      rc.draw(meshes.riderBoot, bootCol, material = MaterialKind.LEATHER)
      rc.pop()
    }
    rc.pop() // RIDER_PELVIS

    // Torso
    rc.push()
    rc.multiplyMatrix(g[UnicornRig.RIDER_TORSO])
    rc.draw(meshes.riderTorso, dressCol, material = MaterialKind.LEATHER)
    rc.pop()

    // Cape (always billowing on CELESTIAL_CAPE; royal sash/ribbon accent on others)
    if (outfitStyle == OutfitStyle.CELESTIAL_CAPE) {
      rc.push()
      rc.multiplyMatrix(g[UnicornRig.RIDER_CAPE])
      rc.draw(meshes.riderCape, trimCol, trimCol, 0.24f, material = MaterialKind.MANE)
      rc.pop()
    }

    // Arms, gloves & curved reins leading toward bridle
    for ((side, armBone) in arrayOf(-1 to UnicornRig.RIDER_ARM_L, 1 to UnicornRig.RIDER_ARM_R)) {
      rc.push()
      rc.multiplyMatrix(g[armBone])
      rc.draw(meshes.riderArm, skinCol, material = MaterialKind.COAT)
      // Puff shoulder sleeve
      rc.push()
      rc.translate(0f, 0.02f, 0f)
      rc.scale(0.14f, 0.14f, 0.14f)
      rc.draw(SharedMeshes.unitSphere, dressCol, material = MaterialKind.LEATHER)
      rc.pop()
      // Gloved hand
      rc.push()
      rc.translate(0f, -0.34f, 0.03f)
      rc.draw(meshes.riderHand, gloveCol, material = MaterialKind.LEATHER)
      // Curved golden rein extending forward from gloved hand toward bridle
      rc.rotateY(side * -6f)
      rc.draw(meshes.reinCurve, bridleCol, bridleCol, 0.18f, material = MaterialKind.GOLD)
      rc.pop()
      rc.pop()
    }

    // Head, expressive eyes, hair style & sculpted tiara
    rc.push()
    rc.multiplyMatrix(g[UnicornRig.RIDER_HEAD])
    rc.draw(meshes.riderHead, skinCol, material = MaterialKind.COAT)

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.062f, 0.015f, 0.155f)
      rc.scale(0.052f, 0.052f, 0.052f)
      rc.draw(SharedMeshes.unitSphere, eyeCol, material = MaterialKind.CRYSTAL)
      rc.pop()
      rc.push()
      rc.translate(side * 0.072f, 0.028f, 0.175f)
      rc.scale(0.018f, 0.018f, 0.018f)
      rc.draw(SharedMeshes.unitSphere, EYE_GLINT, EYE_GLINT, 0.65f, material = MaterialKind.CRYSTAL)
      rc.pop()
    }

    rc.draw(meshes.riderHairCap, hairCol, material = MaterialKind.MANE)
    when (hairStyle) {
      HairStyle.TWIN_BUNS -> {
        for (side in intArrayOf(-1, 1)) {
          rc.push()
          rc.translate(side * 0.18f, 0.10f, -0.06f)
          rc.scale(0.16f, 0.16f, 0.16f)
          rc.draw(SharedMeshes.unitSphere, hairCol, material = MaterialKind.MANE)
          rc.pop()
        }
      }
      HairStyle.BRAID -> {
        for (seg in 0 until 3) {
          rc.push()
          rc.translate(0f, -0.04f - seg * 0.11f, -0.18f - seg * 0.03f)
          rc.scale(0.15f - seg * 0.025f, 0.14f, 0.15f - seg * 0.025f)
          rc.draw(SharedMeshes.unitSphere, hairCol, material = MaterialKind.MANE)
          rc.pop()
        }
      }
      HairStyle.PONYTAIL -> {
        rc.push()
        rc.translate(0f, 0.02f, -0.18f)
        rc.rotateX(-32f)
        rc.draw(meshes.riderPonytail, hairCol, material = MaterialKind.MANE)
        rc.pop()
      }
      HairStyle.CURLS -> {
        for (side in intArrayOf(-1, 0, 1)) {
          rc.push()
          rc.translate(side * 0.09f, 0.0f, -0.16f)
          rc.rotateX(-18f)
          rc.rotateZ(side * 12f)
          rc.draw(meshes.riderHairLock, hairCol, material = MaterialKind.MANE)
          rc.pop()
        }
      }
    }

    if (showCrown) {
      rc.push()
      rc.translate(0f, 0.13f, 0.01f)
      rc.rotateX(6f)
      rc.draw(meshes.riderCrown, trimCol, trimCol, 0.28f, material = MaterialKind.GOLD)
      rc.push()
      rc.translate(0f, 0.09f, 0.14f)
      rc.scale(0.055f, 0.065f, 0.048f)
      rc.draw(SharedMeshes.crystal, crownGem, crownGem, 0.52f, material = MaterialKind.CRYSTAL)
      rc.pop()
      rc.pop()
    }
    rc.pop() // RIDER_HEAD
  }
}
