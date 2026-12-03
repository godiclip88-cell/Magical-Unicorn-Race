package com.example.game.gl

import com.example.game.model.RiderDef
import com.example.game.model.UnicornDef
import kotlin.math.PI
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
  private const val EYE_DARK = 0xFF22162B.toInt()
  private const val RAD_TO_DEG = (180.0 / PI).toFloat()

  private val legDefs = arrayOf(
    floatArrayOf(-0.24f, 0.50f, 0f, 1f),
    floatArrayOf(0.24f, 0.50f, 0.6f, 1f),
    floatArrayOf(-0.25f, -0.52f, PI.toFloat(), 0f),
    floatArrayOf(0.25f, -0.52f, PI.toFloat() + 0.6f, 0f)
  )

  fun drawUnicornWithRider(
    rc: RenderContext,
    unicorn: UnicornDef,
    rider: RiderDef,
    time: Float,
    speedRatio: Float,
    isBoosting: Boolean,
    isFlying: Boolean,
    leanDeg: Float
  ) {
    val strideFreq = 6.5f + speedRatio * 9.5f + (if (isBoosting) 3.2f else 0f)
    val t = time * strideFreq
    val floatHeight = if (isFlying) 1.45f + sin(time * 3.5f) * 0.22f else 0f
    val gallopBob = if (isFlying) 0f else kotlin.math.abs(sin(t)) * (0.14f + speedRatio * 0.12f)
    val pitchDeg = if (isFlying) {
      (-0.12f + sin(time * 4f) * 0.04f) * RAD_TO_DEG
    } else {
      (cos(t) * (0.07f + speedRatio * 0.05f) - (if (isBoosting) 0.06f else 0f)) * RAD_TO_DEG
    }

    rc.push()
    rc.translate(0f, 1.25f + gallopBob + floatHeight, 0f)
    rc.rotateX(pitchDeg)
    rc.rotateZ(leanDeg)

    // Torso, Chest & Hindquarters
    rc.push()
    rc.rotateX(90f)
    rc.scale(0.84f, 1.35f, 0.88f)
    rc.draw(SharedMeshes.cylinder, unicorn.bodyColor)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.05f, 0.45f)
    rc.scale(0.86f, 0.96f, 0.94f)
    rc.draw(SharedMeshes.unitSphere, unicorn.bodyColor)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.06f, -0.48f)
    rc.scale(0.88f, 0.94f, 0.96f)
    rc.draw(SharedMeshes.unitSphere, unicorn.bodyColor)
    rc.pop()

    // Golden Breastplate & Pink Gem
    rc.push()
    rc.translate(0f, 0.04f, 0.56f)
    rc.rotateX(112f)
    rc.rotateZ(75f)
    rc.scale(0.86f, 0.86f, 0.72f)
    rc.draw(SharedMeshes.torusHalf, unicorn.hornColor, unicorn.hornColor, 0.2f)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.06f, 0.92f)
    rc.scale(0.16f, 0.22f, 0.12f)
    rc.draw(SharedMeshes.crystal, unicorn.gemColor, unicorn.gemColor, 0.4f)
    rc.pop()

    // Saddle
    rc.push()
    rc.translate(0f, 0.44f, 0.02f)
    rc.scale(0.68f, 0.14f, 0.66f)
    rc.draw(SharedMeshes.unitBox, rider.dressColor)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.39f, 0.02f)
    rc.scale(0.72f, 0.05f, 0.70f)
    rc.draw(SharedMeshes.unitBox, unicorn.hornColor, unicorn.hornColor, 0.2f)
    rc.pop()

    // Neck & Head
    rc.push()
    rc.translate(0f, 0.25f, 0.65f)
    rc.rotateX((sin(t - 0.5f) * 0.08f + (if (isBoosting) 0.1f else 0f)) * RAD_TO_DEG)

    rc.push()
    rc.translate(0f, 0.34f, 0.18f)
    rc.rotateX(26f)
    rc.scale(0.54f, 0.88f, 0.58f)
    rc.draw(SharedMeshes.taperedCyl, unicorn.bodyColor)
    rc.pop()

    // Flowing Mane Tufts
    for (i in 0 until 6) {
      val mCol = if (unicorn.rainbowMane) RAINBOW_COLORS[i % RAINBOW_COLORS.size]
      else if (i % 2 == 0) unicorn.maneColor else unicorn.maneAccent
      val wave = sin(time * 8f + i * 0.7f) * (8f + speedRatio * 10f)
      rc.push()
      rc.translate(0f, 0.74f - i * 0.11f, 0.22f - i * 0.07f)
      rc.rotateX(-54f)
      rc.rotateZ(wave)
      rc.scale(0.26f - i * 0.02f, 0.46f, 0.26f - i * 0.02f)
      rc.draw(SharedMeshes.cone, mCol)
      rc.pop()
    }

    // Head Group
    rc.push()
    rc.translate(0f, 0.74f, 0.38f)
    rc.rotateX(-sin(t - 0.3f) * 4f)

    rc.push()
    rc.scale(0.43f, 0.47f, 0.58f)
    rc.draw(SharedMeshes.unitSphere, unicorn.bodyColor)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.09f, 0.28f)
    rc.rotateX(73f)
    rc.scale(0.32f, 0.42f, 0.32f)
    rc.draw(SharedMeshes.taperedCyl, unicorn.bodyColor)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.15f, 0.47f)
    rc.scale(0.24f, 0.24f, 0.24f)
    rc.draw(SharedMeshes.unitSphere, unicorn.bodyColor)
    rc.pop()

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.19f, 0.03f, 0.14f)
      rc.scale(0.09f, 0.09f, 0.09f)
      rc.draw(SharedMeshes.unitSphere, EYE_DARK)
      rc.pop()

      rc.push()
      rc.translate(side * 0.14f, 0.24f, -0.05f)
      rc.rotateX(12f)
      rc.rotateZ(-side * 14f)
      rc.scale(0.13f, 0.22f, 0.13f)
      rc.draw(SharedMeshes.cone, unicorn.bodyColor)
      rc.pop()
    }

    // Golden Bridle & Brow Gem
    rc.push()
    rc.translate(0f, -0.06f, 0.26f)
    rc.rotateX(74f)
    rc.scale(0.36f, 0.36f, 0.36f)
    rc.draw(SharedMeshes.torusFull, unicorn.hornColor, unicorn.hornColor, 0.2f)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.16f, 0.22f)
    rc.scale(0.09f, 0.09f, 0.09f)
    rc.draw(SharedMeshes.crystal, unicorn.gemColor, unicorn.gemColor, 0.45f)
    rc.pop()

    // Glowing Golden Spiral Horn
    rc.push()
    rc.translate(0f, 0.24f, 0.16f)
    rc.rotateX(32f)
    rc.push()
    rc.translate(0f, 0.30f, 0f)
    rc.scale(0.14f, 0.62f, 0.14f)
    rc.draw(SharedMeshes.cone, unicorn.hornColor, unicorn.hornColor, 0.45f)
    rc.pop()
    for (r in 0 until 4) {
      rc.push()
      rc.translate(0f, 0.09f + r * 0.11f, 0f)
      rc.rotateX(100f)
      val ringScale = 0.11f - r * 0.02f
      rc.scale(ringScale, ringScale, ringScale)
      rc.draw(SharedMeshes.torusFull, unicorn.hornColor, unicorn.hornColor, 0.35f)
      rc.pop()
    }
    rc.pop() // horn
    rc.pop() // head
    rc.pop() // neck

    // Flowing Tail
    rc.push()
    rc.translate(0f, 0.16f, -0.88f)
    rc.rotateX((0.25f + speedRatio * 0.45f + sin(time * 9f) * 0.15f) * RAD_TO_DEG)
    for (i in 0 until 4) {
      val tCol = if (unicorn.rainbowMane) RAINBOW_COLORS[(i + 2) % RAINBOW_COLORS.size]
      else if (i % 2 == 0) unicorn.maneAccent else unicorn.maneColor
      rc.push()
      rc.translate((i - 1.5f) * 0.04f, -0.35f - i * 0.04f, -0.22f - i * 0.05f)
      rc.rotateX(-47f)
      rc.rotateZ(sin(time * 7.5f + i * 0.8f) * (7f + speedRatio * 9f))
      rc.scale(0.30f - i * 0.03f, 0.92f, 0.30f - i * 0.03f)
      rc.draw(SharedMeshes.cone, tCol)
      rc.pop()
    }
    rc.pop()

    // 4 Articulated Gallop Legs with Golden Cuffs & Hooves
    for (ld in legDefs) {
      val phase = ld[2]
      val isFront = ld[3] > 0.5f
      val hipDeg: Float
      val kneeDeg: Float
      if (isFlying) {
        hipDeg = (if (isFront) -0.65f + sin(time * 3f + phase) * 0.1f else 0.75f) * RAD_TO_DEG
        kneeDeg = (if (isFront) 0.85f else 0.45f) * RAD_TO_DEG
      } else {
        val swing = sin(t + phase)
        hipDeg = swing * (0.38f + speedRatio * 0.42f) * RAD_TO_DEG
        kneeDeg = max(0f, -cos(t + phase)) * (0.55f + speedRatio * 0.4f) * RAD_TO_DEG
      }

      rc.push()
      rc.translate(ld[0], -0.18f, ld[1])
      rc.rotateX(hipDeg)

      rc.push()
      rc.translate(0f, -0.26f, 0f)
      rc.scale(0.19f, 0.56f, 0.19f)
      rc.draw(SharedMeshes.taperedCyl, unicorn.bodyColor)
      rc.pop()

      rc.push()
      rc.translate(0f, -0.52f, 0f)
      rc.rotateX(kneeDeg)

      rc.push()
      rc.translate(0f, -0.22f, 0f)
      rc.scale(0.14f, 0.48f, 0.14f)
      rc.draw(SharedMeshes.cylinder, unicorn.bodyColor)
      rc.pop()

      rc.push()
      rc.translate(0f, -0.38f, 0f)
      rc.scale(0.17f, 0.07f, 0.17f)
      rc.draw(SharedMeshes.cylinder, unicorn.hornColor, unicorn.hornColor, 0.25f)
      rc.pop()

      rc.push()
      rc.translate(0f, -0.47f, 0f)
      rc.scale(0.18f, 0.12f, 0.18f)
      rc.draw(SharedMeshes.cylinder, GOLD_HOOF)
      rc.pop()

      rc.pop() // knee
      rc.pop() // hip
    }

    // Feathered Wings (for Winged Unicorns)
    if (unicorn.winged) {
      val flapFreq = if (isFlying) 7.8f else if (isBoosting) 5.6f else 2.8f
      val flapAmp = if (isFlying) 33f else if (isBoosting) 22f else 9f
      val baseSpread = if (isFlying) 10f else if (isBoosting) 6f else -10f
      val flapDeg = sin(time * flapFreq) * flapAmp + baseSpread

      for (side in intArrayOf(-1, 1)) {
        rc.push()
        rc.translate(side * 0.32f, 0.35f, 0.25f)
        rc.rotateZ(if (side < 0) flapDeg else -flapDeg)
        rc.rotateY(side * (if (isFlying) -9f else -20f))

        rc.push()
        rc.translate(side * 0.36f, 0.22f, -0.14f)
        rc.rotateZ(side * -66f)
        rc.scale(0.14f, 0.72f, 0.14f)
        rc.draw(SharedMeshes.cylinder, unicorn.wingColor)
        rc.pop()

        for (f in 0 until 7) {
          val len = 1.05f - f * 0.09f
          val col = if (f < 3) unicorn.wingColor else unicorn.wingTipColor
          val em = if (f < 3) 0f else 0.16f
          rc.push()
          rc.translate(side * (0.35f + f * 0.08f), 0.32f - f * 0.11f, -0.18f - f * 0.11f)
          rc.rotateZ(side * (27f - f * 5.8f))
          rc.rotateY(side * (-16f - f * 2.8f))
          rc.scale(len, 0.032f, 0.22f)
          rc.draw(SharedMeshes.unitBox, col, col, em)
          rc.pop()
        }
        rc.pop()
      }
    }

    // Stylized Princess Child Rider
    rc.push()
    rc.translate(0f, 0.50f, 0.02f)

    // Flowing Skirt + Gold Trim
    rc.push()
    rc.translate(0f, 0.14f, -0.04f)
    rc.rotateX((-0.12f - speedRatio * 0.18f + sin(time * 10f) * 0.04f) * RAD_TO_DEG)
    rc.scale(0.86f, 0.52f, 1.02f)
    rc.draw(SharedMeshes.cone, rider.dressColor)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.09f, -0.04f)
    rc.rotateX(90f)
    rc.scale(0.80f, 0.94f, 0.45f)
    rc.draw(SharedMeshes.torusFull, rider.trimColor, rider.trimColor, 0.2f)
    rc.pop()

    // Rider Torso & Arms
    rc.push()
    rc.translate(0f, 0.28f, 0.02f)
    rc.rotateX((0.12f + speedRatio * 0.18f + sin(t) * 0.06f) * RAD_TO_DEG)
    rc.rotateZ(leanDeg * 0.45f)

    rc.push()
    rc.translate(0f, 0.18f, 0f)
    rc.scale(0.32f, 0.36f, 0.30f)
    rc.draw(SharedMeshes.taperedCyl, rider.dressColor)
    rc.pop()

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.20f, 0.31f, 0.02f)
      rc.scale(0.18f, 0.18f, 0.18f)
      rc.draw(SharedMeshes.unitSphere, rider.dressColor)
      rc.pop()

      rc.push()
      rc.translate(side * 0.18f, 0.20f, 0.16f)
      rc.rotateX(-54f)
      rc.rotateZ(side * 13f)
      rc.scale(0.08f, 0.32f, 0.08f)
      rc.draw(SharedMeshes.cylinder, rider.skinColor)
      rc.pop()
    }

    // Rider Head, Hair & Tiara
    rc.push()
    rc.translate(0f, 0.48f, 0.03f)

    rc.push()
    rc.scale(0.35f, 0.35f, 0.35f)
    rc.draw(SharedMeshes.unitSphere, rider.skinColor)
    rc.pop()

    for (side in intArrayOf(-1, 1)) {
      rc.push()
      rc.translate(side * 0.065f, 0.015f, 0.155f)
      rc.scale(0.05f, 0.05f, 0.05f)
      rc.draw(SharedMeshes.unitSphere, EYE_DARK)
      rc.pop()
    }

    // Hair Cap & Back Flowing Hair
    rc.push()
    rc.translate(0f, 0.05f, -0.04f)
    rc.scale(0.37f, 0.34f, 0.37f)
    rc.draw(SharedMeshes.unitSphere, rider.hairColor)
    rc.pop()

    rc.push()
    rc.translate(0f, -0.08f, -0.14f)
    rc.rotateX(-26f)
    rc.scale(0.36f, 0.42f, 0.32f)
    rc.draw(SharedMeshes.cone, rider.hairColor)
    rc.pop()

    if (rider.hasTwinBuns) {
      for (side in intArrayOf(-1, 1)) {
        rc.push()
        rc.translate(side * 0.18f, 0.08f, -0.06f)
        rc.scale(0.17f, 0.17f, 0.17f)
        rc.draw(SharedMeshes.unitSphere, rider.hairColor)
        rc.pop()
      }
    }

    // Princess Tiara
    rc.push()
    rc.translate(0f, 0.16f, 0.02f)
    rc.rotateX(82f)
    rc.scale(0.25f, 0.25f, 0.25f)
    rc.draw(SharedMeshes.torusFull, rider.trimColor, rider.trimColor, 0.25f)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.22f, 0.11f)
    rc.scale(0.11f, 0.11f, 0.11f)
    rc.draw(SharedMeshes.cone, rider.trimColor, rider.trimColor, 0.25f)
    rc.pop()

    rc.push()
    rc.translate(0f, 0.21f, 0.15f)
    rc.scale(0.06f, 0.06f, 0.06f)
    rc.draw(SharedMeshes.crystal, rider.crownGem, rider.crownGem, 0.45f)
    rc.pop()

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
      rc.draw(SharedMeshes.cylinder, unicorn.hornColor, unicorn.hornColor, 0.2f)
      rc.pop()
    }

    rc.pop() // bodyPivot
  }
}
