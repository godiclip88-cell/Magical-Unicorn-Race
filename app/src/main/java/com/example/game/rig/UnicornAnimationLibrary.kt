package com.example.game.rig

import com.example.game.model.GraphicsQuality
import kotlin.math.abs
import kotlin.math.sin

/**
 * Reusable keyframed animation clip library for the 34-bone UnicornRig hierarchy.
 * Covers idle breathing, four-beat gallop, boost charge, flight soar, jump launch,
 * and landing recovery — including rider lean, arm rein posture, head stabilization,
 * mane/tail waves, wing folding/flapping, and cape billow.
 */
object UnicornAnimationLibrary {

  val idleBreathing: AnimationClip = AnimationClip(
    name = "idle_breathing",
    duration = 2.6f,
    looping = true,
    tracks = listOf(
      BoneTrack(
        UnicornRig.PELVIS, listOf(
          BoneKeyframe(0.0f, ty = 0.00f),
          BoneKeyframe(1.3f, ty = 0.025f),
          BoneKeyframe(2.6f, ty = 0.00f)
        )
      ),
      BoneTrack(
        UnicornRig.CHEST, listOf(
          BoneKeyframe(0.0f, sx = 1.00f, sy = 1.00f, sz = 1.00f),
          BoneKeyframe(1.3f, sx = 1.03f, sy = 1.025f, sz = 1.01f),
          BoneKeyframe(2.6f, sx = 1.00f, sy = 1.00f, sz = 1.00f)
        )
      ),
      BoneTrack(
        UnicornRig.NECK_BASE, listOf(
          BoneKeyframe(0.0f, rx = 0f),
          BoneKeyframe(1.3f, rx = 4.5f),
          BoneKeyframe(2.6f, rx = 0f)
        )
      ),
      BoneTrack(
        UnicornRig.HEAD, listOf(
          BoneKeyframe(0.0f, rx = 0f, ry = 0f),
          BoneKeyframe(0.8f, rx = -3.5f, ry = 4f),
          BoneKeyframe(1.7f, rx = 2.5f, ry = -3f),
          BoneKeyframe(2.6f, rx = 0f, ry = 0f)
        )
      ),
      BoneTrack(
        UnicornRig.EAR_L, listOf(
          BoneKeyframe(0.0f, rx = 0f),
          BoneKeyframe(1.8f, rx = 0f),
          BoneKeyframe(2.0f, rx = -14f),
          BoneKeyframe(2.25f, rx = 0f),
          BoneKeyframe(2.6f, rx = 0f)
        )
      ),
      BoneTrack(
        UnicornRig.EAR_R, listOf(
          BoneKeyframe(0.0f, rx = 0f),
          BoneKeyframe(1.1f, rx = 0f),
          BoneKeyframe(1.3f, rx = -11f),
          BoneKeyframe(1.55f, rx = 0f),
          BoneKeyframe(2.6f, rx = 0f)
        )
      ),
      BoneTrack(
        UnicornRig.TAIL_BASE, listOf(
          BoneKeyframe(0.0f, rx = 4f, rz = -5f),
          BoneKeyframe(1.3f, rx = 8f, rz = 6f),
          BoneKeyframe(2.6f, rx = 4f, rz = -5f)
        )
      ),
      BoneTrack(
        UnicornRig.TAIL_MID, listOf(
          BoneKeyframe(0.0f, rx = 6f, rz = -6f),
          BoneKeyframe(1.3f, rx = 10f, rz = 8f),
          BoneKeyframe(2.6f, rx = 6f, rz = -6f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_L_ROOT, listOf(
          BoneKeyframe(0.0f, ry = -28f, rz = -12f),
          BoneKeyframe(1.3f, ry = -24f, rz = -4f),
          BoneKeyframe(2.6f, ry = -28f, rz = -12f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_R_ROOT, listOf(
          BoneKeyframe(0.0f, ry = 28f, rz = 12f),
          BoneKeyframe(1.3f, ry = 24f, rz = 4f),
          BoneKeyframe(2.6f, ry = 28f, rz = 12f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_L_TIP, listOf(
          BoneKeyframe(0.0f, rz = -14f),
          BoneKeyframe(1.3f, rz = -6f),
          BoneKeyframe(2.6f, rz = -14f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_R_TIP, listOf(
          BoneKeyframe(0.0f, rz = 14f),
          BoneKeyframe(1.3f, rz = 6f),
          BoneKeyframe(2.6f, rz = 14f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_TORSO, listOf(
          BoneKeyframe(0.0f, rx = 4f),
          BoneKeyframe(1.3f, rx = 6.5f),
          BoneKeyframe(2.6f, rx = 4f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_HEAD, listOf(
          BoneKeyframe(0.0f, rx = -2f, ry = 0f),
          BoneKeyframe(1.3f, rx = -4f, ry = 4f),
          BoneKeyframe(2.6f, rx = -2f, ry = 0f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_L, listOf(
          BoneKeyframe(0.0f, rx = -48f, rz = -10f),
          BoneKeyframe(1.3f, rx = -51f, rz = -10f),
          BoneKeyframe(2.6f, rx = -48f, rz = -10f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_R, listOf(
          BoneKeyframe(0.0f, rx = -48f, rz = 10f),
          BoneKeyframe(1.3f, rx = -51f, rz = 10f),
          BoneKeyframe(2.6f, rx = -48f, rz = 10f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_CAPE, listOf(
          BoneKeyframe(0.0f, rx = -14f),
          BoneKeyframe(1.3f, rx = -22f),
          BoneKeyframe(2.6f, rx = -14f)
        )
      )
    )
  )

  val gallop: AnimationClip = AnimationClip(
    name = "gallop",
    duration = 0.64f,
    looping = true,
    tracks = listOf(
      BoneTrack(
        UnicornRig.PELVIS, listOf(
          BoneKeyframe(0.00f, ty = 0.00f, rx = 5f),
          BoneKeyframe(0.16f, ty = 0.16f, rx = -4f),
          BoneKeyframe(0.32f, ty = 0.04f, rx = -8f),
          BoneKeyframe(0.48f, ty = 0.18f, rx = 2f),
          BoneKeyframe(0.64f, ty = 0.00f, rx = 5f)
        )
      ),
      BoneTrack(
        UnicornRig.SPINE_MID, listOf(
          BoneKeyframe(0.00f, rx = -3f),
          BoneKeyframe(0.32f, rx = 6f),
          BoneKeyframe(0.64f, rx = -3f)
        )
      ),
      BoneTrack(
        UnicornRig.NECK_BASE, listOf(
          BoneKeyframe(0.00f, rx = 8f),
          BoneKeyframe(0.32f, rx = -8f),
          BoneKeyframe(0.64f, rx = 8f)
        )
      ),
      BoneTrack(
        UnicornRig.HEAD, listOf(
          BoneKeyframe(0.00f, rx = -5f),
          BoneKeyframe(0.32f, rx = 6f),
          BoneKeyframe(0.64f, rx = -5f)
        )
      ),
      BoneTrack(
        UnicornRig.MANE_ROOT, listOf(
          BoneKeyframe(0.00f, rx = -14f, rz = -8f),
          BoneKeyframe(0.32f, rx = -24f, rz = 8f),
          BoneKeyframe(0.64f, rx = -14f, rz = -8f)
        )
      ),
      BoneTrack(
        UnicornRig.TAIL_BASE, listOf(
          BoneKeyframe(0.00f, rx = 32f, rz = -6f),
          BoneKeyframe(0.32f, rx = 44f, rz = 6f),
          BoneKeyframe(0.64f, rx = 32f, rz = -6f)
        )
      ),
      BoneTrack(
        UnicornRig.TAIL_MID, listOf(
          BoneKeyframe(0.00f, rx = 18f, rz = -10f),
          BoneKeyframe(0.32f, rx = 30f, rz = 10f),
          BoneKeyframe(0.64f, rx = 18f, rz = -10f)
        )
      ),
      // Four-beat asymmetric horse gallop: FL, FR slightly offset, BL/BR trailing
      BoneTrack(
        UnicornRig.LEG_FL_UPPER, listOf(
          BoneKeyframe(0.00f, rx = -38f),
          BoneKeyframe(0.16f, rx = 12f),
          BoneKeyframe(0.32f, rx = 42f),
          BoneKeyframe(0.48f, rx = -6f),
          BoneKeyframe(0.64f, rx = -38f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_FL_LOWER, listOf(
          BoneKeyframe(0.00f, rx = 14f),
          BoneKeyframe(0.16f, rx = 6f),
          BoneKeyframe(0.32f, rx = 46f),
          BoneKeyframe(0.48f, rx = 58f),
          BoneKeyframe(0.64f, rx = 14f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_FR_UPPER, listOf(
          BoneKeyframe(0.00f, rx = -18f),
          BoneKeyframe(0.16f, rx = -42f),
          BoneKeyframe(0.32f, rx = 16f),
          BoneKeyframe(0.48f, rx = 44f),
          BoneKeyframe(0.64f, rx = -18f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_FR_LOWER, listOf(
          BoneKeyframe(0.00f, rx = 42f),
          BoneKeyframe(0.16f, rx = 12f),
          BoneKeyframe(0.32f, rx = 8f),
          BoneKeyframe(0.48f, rx = 48f),
          BoneKeyframe(0.64f, rx = 42f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_BL_UPPER, listOf(
          BoneKeyframe(0.00f, rx = 44f),
          BoneKeyframe(0.16f, rx = -14f),
          BoneKeyframe(0.32f, rx = -44f),
          BoneKeyframe(0.48f, rx = 18f),
          BoneKeyframe(0.64f, rx = 44f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_BL_LOWER, listOf(
          BoneKeyframe(0.00f, rx = 18f),
          BoneKeyframe(0.16f, rx = -28f),
          BoneKeyframe(0.32f, rx = -10f),
          BoneKeyframe(0.48f, rx = 38f),
          BoneKeyframe(0.64f, rx = 18f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_BR_UPPER, listOf(
          BoneKeyframe(0.00f, rx = 20f),
          BoneKeyframe(0.16f, rx = 44f),
          BoneKeyframe(0.32f, rx = -16f),
          BoneKeyframe(0.48f, rx = -42f),
          BoneKeyframe(0.64f, rx = 20f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_BR_LOWER, listOf(
          BoneKeyframe(0.00f, rx = 36f),
          BoneKeyframe(0.16f, rx = 16f),
          BoneKeyframe(0.32f, rx = -28f),
          BoneKeyframe(0.48f, rx = -8f),
          BoneKeyframe(0.64f, rx = 36f)
        )
      ),
      // Hoof articulation (subtle extension/flexion)
      BoneTrack(
        UnicornRig.LEG_FL_HOOF, listOf(
          BoneKeyframe(0.00f, rx = -12f),
          BoneKeyframe(0.32f, rx = 22f),
          BoneKeyframe(0.64f, rx = -12f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_FR_HOOF, listOf(
          BoneKeyframe(0.00f, rx = 14f),
          BoneKeyframe(0.32f, rx = -14f),
          BoneKeyframe(0.64f, rx = 14f)
        )
      ),
      // Gentle wing rhythm during ground gallop
      BoneTrack(
        UnicornRig.WING_L_ROOT, listOf(
          BoneKeyframe(0.00f, ry = -20f, rz = -8f),
          BoneKeyframe(0.32f, ry = -16f, rz = 12f),
          BoneKeyframe(0.64f, ry = -20f, rz = -8f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_R_ROOT, listOf(
          BoneKeyframe(0.00f, ry = 20f, rz = 8f),
          BoneKeyframe(0.32f, ry = 16f, rz = -12f),
          BoneKeyframe(0.64f, ry = 20f, rz = 8f)
        )
      ),
      // Rider stabilizes naturally with forward racing lean
      BoneTrack(
        UnicornRig.RIDER_TORSO, listOf(
          BoneKeyframe(0.00f, rx = 18f),
          BoneKeyframe(0.16f, rx = 23f),
          BoneKeyframe(0.32f, rx = 19f),
          BoneKeyframe(0.48f, rx = 24f),
          BoneKeyframe(0.64f, rx = 18f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_HEAD, listOf(
          BoneKeyframe(0.00f, rx = -14f),
          BoneKeyframe(0.32f, rx = -16f),
          BoneKeyframe(0.64f, rx = -14f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_L, listOf(
          BoneKeyframe(0.00f, rx = -56f, rz = -12f),
          BoneKeyframe(0.32f, rx = -50f, rz = -12f),
          BoneKeyframe(0.64f, rx = -56f, rz = -12f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_R, listOf(
          BoneKeyframe(0.00f, rx = -56f, rz = 12f),
          BoneKeyframe(0.32f, rx = -50f, rz = 12f),
          BoneKeyframe(0.64f, rx = -56f, rz = 12f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_CAPE, listOf(
          BoneKeyframe(0.00f, rx = -54f),
          BoneKeyframe(0.32f, rx = -66f),
          BoneKeyframe(0.64f, rx = -54f)
        )
      )
    )
  )

  val boostCharge: AnimationClip = AnimationClip(
    name = "boost_charge",
    duration = 0.50f,
    looping = true,
    tracks = gallop.tracks.map { tr ->
      when (tr.boneIndex) {
        UnicornRig.NECK_BASE -> BoneTrack(
          tr.boneIndex, listOf(
            BoneKeyframe(0.00f, rx = 22f),
            BoneKeyframe(0.25f, rx = 15f),
            BoneKeyframe(0.50f, rx = 22f)
          )
        )
        UnicornRig.RIDER_TORSO -> BoneTrack(
          tr.boneIndex, listOf(
            BoneKeyframe(0.00f, rx = 32f),
            BoneKeyframe(0.25f, rx = 36f),
            BoneKeyframe(0.50f, rx = 32f)
          )
        )
        UnicornRig.WING_L_ROOT -> BoneTrack(
          tr.boneIndex, listOf(
            BoneKeyframe(0.00f, ry = -14f, rz = -18f),
            BoneKeyframe(0.25f, ry = -10f, rz = 26f),
            BoneKeyframe(0.50f, ry = -14f, rz = -18f)
          )
        )
        UnicornRig.WING_R_ROOT -> BoneTrack(
          tr.boneIndex, listOf(
            BoneKeyframe(0.00f, ry = 14f, rz = 18f),
            BoneKeyframe(0.25f, ry = 10f, rz = -26f),
            BoneKeyframe(0.50f, ry = 14f, rz = 18f)
          )
        )
        UnicornRig.RIDER_CAPE -> BoneTrack(
          tr.boneIndex, listOf(
            BoneKeyframe(0.00f, rx = -70f),
            BoneKeyframe(0.25f, rx = -78f),
            BoneKeyframe(0.50f, rx = -70f)
          )
        )
        else -> tr
      }
    }
  )

  val flightSoar: AnimationClip = AnimationClip(
    name = "flight_soar",
    duration = 0.82f,
    looping = true,
    tracks = listOf(
      BoneTrack(
        UnicornRig.PELVIS, listOf(
          BoneKeyframe(0.00f, ty = 1.48f, rx = -9f),
          BoneKeyframe(0.41f, ty = 1.72f, rx = -5f),
          BoneKeyframe(0.82f, ty = 1.48f, rx = -9f)
        )
      ),
      BoneTrack(
        UnicornRig.NECK_BASE, listOf(
          BoneKeyframe(0.00f, rx = 14f),
          BoneKeyframe(0.41f, rx = 18f),
          BoneKeyframe(0.82f, rx = 14f)
        )
      ),
      BoneTrack(
        UnicornRig.HEAD, listOf(
          BoneKeyframe(0.00f, rx = -6f),
          BoneKeyframe(0.41f, rx = -10f),
          BoneKeyframe(0.82f, rx = -6f)
        )
      ),
      BoneTrack(
        UnicornRig.TAIL_BASE, listOf(
          BoneKeyframe(0.00f, rx = 46f, rz = -4f),
          BoneKeyframe(0.41f, rx = 56f, rz = 4f),
          BoneKeyframe(0.82f, rx = 46f, rz = -4f)
        )
      ),
      BoneTrack(
        UnicornRig.LEG_FL_UPPER, listOf(BoneKeyframe(0f, rx = -34f), BoneKeyframe(0.41f, rx = -42f), BoneKeyframe(0.82f, rx = -34f))
      ),
      BoneTrack(
        UnicornRig.LEG_FL_LOWER, listOf(BoneKeyframe(0f, rx = 56f), BoneKeyframe(0.82f, rx = 56f))
      ),
      BoneTrack(
        UnicornRig.LEG_FR_UPPER, listOf(BoneKeyframe(0f, rx = -38f), BoneKeyframe(0.41f, rx = -30f), BoneKeyframe(0.82f, rx = -38f))
      ),
      BoneTrack(
        UnicornRig.LEG_FR_LOWER, listOf(BoneKeyframe(0f, rx = 56f), BoneKeyframe(0.82f, rx = 56f))
      ),
      BoneTrack(
        UnicornRig.LEG_BL_UPPER, listOf(BoneKeyframe(0f, rx = 48f), BoneKeyframe(0.82f, rx = 48f))
      ),
      BoneTrack(
        UnicornRig.LEG_BL_LOWER, listOf(BoneKeyframe(0f, rx = 24f), BoneKeyframe(0.82f, rx = 24f))
      ),
      BoneTrack(
        UnicornRig.LEG_BR_UPPER, listOf(BoneKeyframe(0f, rx = 44f), BoneKeyframe(0.82f, rx = 44f))
      ),
      BoneTrack(
        UnicornRig.LEG_BR_LOWER, listOf(BoneKeyframe(0f, rx = 24f), BoneKeyframe(0.82f, rx = 24f))
      ),
      BoneTrack(
        UnicornRig.WING_L_ROOT, listOf(
          BoneKeyframe(0.00f, ry = -6f, rz = -34f),
          BoneKeyframe(0.41f, ry = -12f, rz = 42f),
          BoneKeyframe(0.82f, ry = -6f, rz = -34f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_L_TIP, listOf(
          BoneKeyframe(0.00f, rz = -22f),
          BoneKeyframe(0.41f, rz = 26f),
          BoneKeyframe(0.82f, rz = -22f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_R_ROOT, listOf(
          BoneKeyframe(0.00f, ry = 6f, rz = 34f),
          BoneKeyframe(0.41f, ry = 12f, rz = -42f),
          BoneKeyframe(0.82f, ry = 6f, rz = 34f)
        )
      ),
      BoneTrack(
        UnicornRig.WING_R_TIP, listOf(
          BoneKeyframe(0.00f, rz = 22f),
          BoneKeyframe(0.41f, rz = -26f),
          BoneKeyframe(0.82f, rz = 22f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_TORSO, listOf(
          BoneKeyframe(0.00f, rx = 24f),
          BoneKeyframe(0.41f, rx = 20f),
          BoneKeyframe(0.82f, rx = 24f)
        )
      ),
      BoneTrack(
        UnicornRig.RIDER_HEAD, listOf(BoneKeyframe(0f, rx = -14f), BoneKeyframe(0.82f, rx = -14f))
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_L, listOf(BoneKeyframe(0f, rx = -58f, rz = -12f), BoneKeyframe(0.82f, rx = -58f, rz = -12f))
      ),
      BoneTrack(
        UnicornRig.RIDER_ARM_R, listOf(BoneKeyframe(0f, rx = -58f, rz = 12f), BoneKeyframe(0.82f, rx = -58f, rz = 12f))
      ),
      BoneTrack(
        UnicornRig.RIDER_CAPE, listOf(
          BoneKeyframe(0.00f, rx = -72f),
          BoneKeyframe(0.41f, rx = -84f),
          BoneKeyframe(0.82f, rx = -72f)
        )
      )
    )
  )

  val jumpLaunch: AnimationClip = AnimationClip(
    name = "jump_launch",
    duration = 0.45f,
    looping = false,
    tracks = listOf(
      BoneTrack(UnicornRig.PELVIS, listOf(BoneKeyframe(0f, ty = 0f, rx = 0f), BoneKeyframe(0.22f, ty = 0.36f, rx = -18f), BoneKeyframe(0.45f, ty = 0.55f, rx = -12f))),
      BoneTrack(UnicornRig.LEG_FL_UPPER, listOf(BoneKeyframe(0f, rx = -10f), BoneKeyframe(0.45f, rx = -46f))),
      BoneTrack(UnicornRig.LEG_FR_UPPER, listOf(BoneKeyframe(0f, rx = -10f), BoneKeyframe(0.45f, rx = -46f))),
      BoneTrack(UnicornRig.LEG_BL_UPPER, listOf(BoneKeyframe(0f, rx = 12f), BoneKeyframe(0.45f, rx = 44f))),
      BoneTrack(UnicornRig.LEG_BR_UPPER, listOf(BoneKeyframe(0f, rx = 12f), BoneKeyframe(0.45f, rx = 44f))),
      BoneTrack(UnicornRig.WING_L_ROOT, listOf(BoneKeyframe(0f, rz = -10f), BoneKeyframe(0.45f, rz = 38f))),
      BoneTrack(UnicornRig.WING_R_ROOT, listOf(BoneKeyframe(0f, rz = 10f), BoneKeyframe(0.45f, rz = -38f)))
    )
  )

  val landingRecovery: AnimationClip = AnimationClip(
    name = "landing_recovery",
    duration = 0.40f,
    looping = false,
    tracks = listOf(
      BoneTrack(UnicornRig.PELVIS, listOf(BoneKeyframe(0f, ty = 0.14f, rx = 10f), BoneKeyframe(0.18f, ty = -0.10f, rx = 4f), BoneKeyframe(0.40f, ty = 0f, rx = 0f))),
      BoneTrack(UnicornRig.LEG_FL_LOWER, listOf(BoneKeyframe(0f, rx = 38f), BoneKeyframe(0.20f, rx = 18f), BoneKeyframe(0.40f, rx = 8f))),
      BoneTrack(UnicornRig.LEG_FR_LOWER, listOf(BoneKeyframe(0f, rx = 38f), BoneKeyframe(0.20f, rx = 18f), BoneKeyframe(0.40f, rx = 8f))),
      BoneTrack(UnicornRig.NECK_BASE, listOf(BoneKeyframe(0f, rx = 12f), BoneKeyframe(0.20f, rx = 20f), BoneKeyframe(0.40f, rx = 6f))),
      BoneTrack(UnicornRig.RIDER_TORSO, listOf(BoneKeyframe(0f, rx = 28f), BoneKeyframe(0.20f, rx = 32f), BoneKeyframe(0.40f, rx = 18f)))
    )
  )

  val allClips: List<AnimationClip> = listOf(
    idleBreathing, gallop, boostCharge, flightSoar, jumpLaunch, landingRecovery
  )
}

/**
 * Per-character runtime rig controller that selects & blends clips based on race telemetry
 * and evaluates the full hierarchical SkeletonPose with zero per-frame allocations.
 */
class CharacterAnimator(val skeleton: Skeleton = UnicornRig.skeleton) {
  val pose = SkeletonPose(skeleton)
  val state = AnimatorState(skeleton, UnicornAnimationLibrary.idleBreathing)

  private var wasFlying = false
  private var landingTimer = 0f
  private var lastTime = Float.NaN

  fun reset() {
    wasFlying = false
    landingTimer = 0f
    lastTime = Float.NaN
    state.reset(UnicornAnimationLibrary.idleBreathing)
    pose.resetToBindPose()
  }

  /**
   * Evaluates the pose for the current frame using actual race state & quality LOD.
   */
  fun evaluate(
    elapsedTime: Float,
    speedRatio: Float,
    isBoosting: Boolean,
    isFlying: Boolean,
    leanDeg: Float,
    accelPitchBias: Float = 0f,
    quality: GraphicsQuality = GraphicsQuality.HIGH
  ) {
    val dt = if (lastTime.isNaN() || elapsedTime < lastTime) {
      0.016f
    } else {
      (elapsedTime - lastTime).coerceIn(0f, 0.05f)
    }
    lastTime = elapsedTime

    // Trigger one-shot landing recovery when exiting flight
    if (wasFlying && !isFlying) {
      landingTimer = UnicornAnimationLibrary.landingRecovery.duration
      state.transitionTo(UnicornAnimationLibrary.landingRecovery, fadeSeconds = 0.08f, restartIfSame = true)
    } else if (landingTimer > 0f) {
      landingTimer = (landingTimer - dt).coerceAtLeast(0f)
    }
    wasFlying = isFlying

    val targetClip = when {
      isFlying -> UnicornAnimationLibrary.flightSoar
      landingTimer > 0f -> UnicornAnimationLibrary.landingRecovery
      isBoosting -> UnicornAnimationLibrary.boostCharge
      speedRatio > 0.30f -> UnicornAnimationLibrary.gallop
      else -> UnicornAnimationLibrary.idleBreathing
    }

    if (targetClip !== state.currentClip) {
      state.transitionTo(targetClip, fadeSeconds = if (isFlying) 0.16f else 0.22f)
    }

    state.playbackSpeed = when (targetClip) {
      UnicornAnimationLibrary.gallop -> (0.72f + speedRatio * 0.72f).coerceIn(0.65f, 1.85f)
      UnicornAnimationLibrary.boostCharge -> (1.15f + speedRatio * 0.45f).coerceIn(1.0f, 2.0f)
      UnicornAnimationLibrary.flightSoar -> if (isBoosting) 1.25f else 1.0f
      else -> 1.0f
    }

    state.update(dt, pose)

    // Apply live steering lean, acceleration pitch & secondary organic sway
    val pelvis = pose.localTransforms[UnicornRig.PELVIS]
    pelvis.rz += leanDeg
    pelvis.rx += (accelPitchBias * 57.3f).coerceIn(-10f, 10f)

    val riderTorso = pose.localTransforms[UnicornRig.RIDER_TORSO]
    riderTorso.rz += leanDeg * 0.42f

    // Higher quality tiers add subtle continuous secondary mane/tail/wing shimmer
    if (quality != GraphicsQuality.LOW) {
      val sway = sin(elapsedTime * (5.2f + speedRatio * 4.5f)) * (3f + speedRatio * 5f)
      pose.localTransforms[UnicornRig.MANE_ROOT].rz += sway
      pose.localTransforms[UnicornRig.TAIL_MID].rz += sway * 0.9f
      pose.localTransforms[UnicornRig.RIDER_CAPE].rx -= abs(sway) * 0.6f
    }

    pose.evaluate()
  }
}
