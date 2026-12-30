package com.example.game.rig

/**
 * Immutable bone definition inside a topologically sorted Skeleton (parentIndex < index).
 */
data class BoneDef(
  val index: Int,
  val name: String,
  val parentIndex: Int,
  val bindLocal: BoneTransform
)

/**
 * Lightweight hierarchical skeleton shared across character instances.
 * Enforces topological order (parentIndex < index) so forward kinematics completes
 * in a single non-recursive loop with zero heap allocations.
 */
class Skeleton(
  val name: String,
  val bones: List<BoneDef>
) {
  val boneCount: Int = bones.size
  val inverseBindMatrices: Array<FloatArray> = Array(boneCount) { FloatArray(16) }
  private val nameToIndex: HashMap<String, Int> = HashMap(boneCount * 2)

  init {
    val tempLocal = FloatArray(16)
    val bindGlobals = Array(boneCount) { FloatArray(16) }
    for (i in bones.indices) {
      val b = bones[i]
      require(b.index == i) { "Bone index mismatch at $i: got ${b.index}" }
      require(b.parentIndex in -1 until i) {
        "Skeleton '$name' bone '${b.name}' has invalid parentIndex=${b.parentIndex} (must be -1 or < $i)"
      }
      require(!nameToIndex.containsKey(b.name)) {
        "Duplicate bone name '${b.name}' in skeleton '$name'"
      }
      nameToIndex[b.name] = i

      RigMath.fromTRS(tempLocal, b.bindLocal)
      if (b.parentIndex < 0) {
        RigMath.copy(tempLocal, bindGlobals[i])
      } else {
        RigMath.multiply(bindGlobals[i], bindGlobals[b.parentIndex], tempLocal)
      }
      RigMath.invertAffine(inverseBindMatrices[i], bindGlobals[i])
    }
  }

  fun findBoneIndex(name: String): Int = nameToIndex[name] ?: -1
}

/**
 * Reusable per-character pose state holding local transforms, local/global matrices,
 * and final skinning matrices (global * inverseBind). Performs zero allocations per frame.
 */
class SkeletonPose(val skeleton: Skeleton) {
  val localTransforms: Array<BoneTransform> = Array(skeleton.boneCount) { i ->
    skeleton.bones[i].bindLocal.copy()
  }
  val localMatrices: Array<FloatArray> = Array(skeleton.boneCount) { FloatArray(16) }
  val globalMatrices: Array<FloatArray> = Array(skeleton.boneCount) { FloatArray(16) }
  val skinMatrices: Array<FloatArray> = Array(skeleton.boneCount) { FloatArray(16) }

  fun resetToBindPose() {
    for (i in 0 until skeleton.boneCount) {
      localTransforms[i].copyFrom(skeleton.bones[i].bindLocal)
    }
    evaluate()
  }

  /**
   * Computes forward kinematics for all bones and updates skinMatrices in-place.
   */
  fun evaluate() {
    val bones = skeleton.bones
    val invBind = skeleton.inverseBindMatrices
    for (i in bones.indices) {
      RigMath.fromTRS(localMatrices[i], localTransforms[i])
      val p = bones[i].parentIndex
      if (p < 0) {
        RigMath.copy(localMatrices[i], globalMatrices[i])
      } else {
        RigMath.multiply(globalMatrices[i], globalMatrices[p], localMatrices[i])
      }
      RigMath.multiply(skinMatrices[i], globalMatrices[i], invBind[i])
    }
  }
}

/**
 * Canonical 34-bone hierarchical rig shared by unicorn & rider characters.
 * Exact bone names define the authoring contract for offline glTF/Blender conversion.
 */
object UnicornRig {
  const val ROOT = 0
  const val PELVIS = 1
  const val SPINE_MID = 2
  const val CHEST = 3
  const val NECK_BASE = 4
  const val NECK_MID = 5
  const val HEAD = 6
  const val EAR_L = 7
  const val EAR_R = 8
  const val MANE_ROOT = 9
  const val TAIL_BASE = 10
  const val TAIL_MID = 11
  const val LEG_FL_UPPER = 12
  const val LEG_FL_LOWER = 13
  const val LEG_FL_HOOF = 14
  const val LEG_FR_UPPER = 15
  const val LEG_FR_LOWER = 16
  const val LEG_FR_HOOF = 17
  const val LEG_BL_UPPER = 18
  const val LEG_BL_LOWER = 19
  const val LEG_BL_HOOF = 20
  const val LEG_BR_UPPER = 21
  const val LEG_BR_LOWER = 22
  const val LEG_BR_HOOF = 23
  const val WING_L_ROOT = 24
  const val WING_L_TIP = 25
  const val WING_R_ROOT = 26
  const val WING_R_TIP = 27
  const val RIDER_PELVIS = 28
  const val RIDER_TORSO = 29
  const val RIDER_HEAD = 30
  const val RIDER_ARM_L = 31
  const val RIDER_ARM_R = 32
  const val RIDER_CAPE = 33

  val skeleton: Skeleton = Skeleton(
    name = "unicorn_with_rider_v1",
    bones = listOf(
      BoneDef(ROOT,         "root",          -1,           BoneTransform(0f, 0f, 0f)),
      BoneDef(PELVIS,       "pelvis",        ROOT,         BoneTransform(0f, 1.32f, 0f)),
      BoneDef(SPINE_MID,    "spine_mid",     PELVIS,       BoneTransform(0f, 0.04f, 0.06f)),
      BoneDef(CHEST,        "chest",         SPINE_MID,    BoneTransform(0f, 0.05f, 0.44f)),
      BoneDef(NECK_BASE,    "neck_base",     CHEST,        BoneTransform(0f, 0.20f, 0.20f)),
      BoneDef(NECK_MID,     "neck_mid",      NECK_BASE,    BoneTransform(0f, 0.42f, 0.20f)),
      BoneDef(HEAD,         "head",          NECK_MID,     BoneTransform(0f, 0.34f, 0.18f)),
      BoneDef(EAR_L,        "ear_l",         HEAD,         BoneTransform(-0.14f, 0.23f, -0.04f, 10f, 0f, 14f)),
      BoneDef(EAR_R,        "ear_r",         HEAD,         BoneTransform(0.14f, 0.23f, -0.04f, 10f, 0f, -14f)),
      BoneDef(MANE_ROOT,    "mane_root",     NECK_MID,     BoneTransform(0f, 0.10f, -0.14f)),
      BoneDef(TAIL_BASE,    "tail_base",     PELVIS,       BoneTransform(0f, 0.16f, -0.82f)),
      BoneDef(TAIL_MID,     "tail_mid",      TAIL_BASE,    BoneTransform(0f, -0.26f, -0.24f)),

      // Front Left Leg (Upper -> Knee/Lower -> Hoof)
      BoneDef(LEG_FL_UPPER, "leg_fl_upper",  CHEST,        BoneTransform(-0.24f, -0.24f, 0.02f)),
      BoneDef(LEG_FL_LOWER, "leg_fl_lower",  LEG_FL_UPPER, BoneTransform(0f, -0.50f, 0f)),
      BoneDef(LEG_FL_HOOF,  "leg_fl_hoof",   LEG_FL_LOWER, BoneTransform(0f, -0.44f, 0.02f)),

      // Front Right Leg
      BoneDef(LEG_FR_UPPER, "leg_fr_upper",  CHEST,        BoneTransform(0.24f, -0.24f, 0.02f)),
      BoneDef(LEG_FR_LOWER, "leg_fr_lower",  LEG_FR_UPPER, BoneTransform(0f, -0.50f, 0f)),
      BoneDef(LEG_FR_HOOF,  "leg_fr_hoof",   LEG_FR_LOWER, BoneTransform(0f, -0.44f, 0.02f)),

      // Back Left Leg (Hip -> Hock/Lower -> Hoof)
      BoneDef(LEG_BL_UPPER, "leg_bl_upper",  PELVIS,       BoneTransform(-0.26f, -0.16f, -0.52f)),
      BoneDef(LEG_BL_LOWER, "leg_bl_lower",  LEG_BL_UPPER, BoneTransform(0f, -0.52f, -0.02f)),
      BoneDef(LEG_BL_HOOF,  "leg_bl_hoof",   LEG_BL_LOWER, BoneTransform(0f, -0.44f, 0.02f)),

      // Back Right Leg
      BoneDef(LEG_BR_UPPER, "leg_br_upper",  PELVIS,       BoneTransform(0.26f, -0.16f, -0.52f)),
      BoneDef(LEG_BR_LOWER, "leg_br_lower",  LEG_BR_UPPER, BoneTransform(0f, -0.52f, -0.02f)),
      BoneDef(LEG_BR_HOOF,  "leg_br_hoof",   LEG_BR_LOWER, BoneTransform(0f, -0.44f, 0.02f)),

      // Articulated Wings (Root shoulder -> Tip feather fan)
      BoneDef(WING_L_ROOT,  "wing_l_root",   CHEST,        BoneTransform(-0.30f, 0.30f, -0.14f)),
      BoneDef(WING_L_TIP,   "wing_l_tip",    WING_L_ROOT,  BoneTransform(-0.62f, 0.16f, -0.14f)),
      BoneDef(WING_R_ROOT,  "wing_r_root",   CHEST,        BoneTransform(0.30f, 0.30f, -0.14f)),
      BoneDef(WING_R_TIP,   "wing_r_tip",    WING_R_ROOT,  BoneTransform(0.62f, 0.16f, -0.14f)),

      // Rider Hierarchy mounted cleanly on spine_mid / saddle
      BoneDef(RIDER_PELVIS, "rider_pelvis",  SPINE_MID,    BoneTransform(0f, 0.44f, -0.04f)),
      BoneDef(RIDER_TORSO,  "rider_torso",   RIDER_PELVIS, BoneTransform(0f, 0.24f, 0.02f)),
      BoneDef(RIDER_HEAD,   "rider_head",    RIDER_TORSO,  BoneTransform(0f, 0.46f, 0.02f)),
      BoneDef(RIDER_ARM_L,  "rider_arm_l",   RIDER_TORSO,  BoneTransform(-0.18f, 0.30f, 0.04f)),
      BoneDef(RIDER_ARM_R,  "rider_arm_r",   RIDER_TORSO,  BoneTransform(0.18f, 0.30f, 0.04f)),
      BoneDef(RIDER_CAPE,   "rider_cape",    RIDER_TORSO,  BoneTransform(0f, 0.28f, -0.18f))
    )
  )
}
