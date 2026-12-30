package com.example

import com.example.game.asset.UrrAssetFormat
import com.example.game.gl.CharacterLodTier
import com.example.game.gl.CharacterMeshFactory
import com.example.game.gl.HornShape
import com.example.game.gl.SculptedMeshData
import com.example.game.model.GameCatalog
import com.example.game.model.HairStyle
import com.example.game.model.HornDesign
import com.example.game.model.OutfitStyle
import com.example.game.model.RiderCustomization
import com.example.game.model.UnicornCustomization
import com.example.game.model.WingStyle
import com.example.game.rig.AnimationClip
import com.example.game.rig.AnimatorState
import com.example.game.rig.BoneDef
import com.example.game.rig.BoneKeyframe
import com.example.game.rig.BoneTrack
import com.example.game.rig.BoneTransform
import com.example.game.rig.CharacterAnimator
import com.example.game.rig.CpuSkinningBuffer
import com.example.game.rig.RigMath
import com.example.game.rig.Skeleton
import com.example.game.rig.SkeletonPose
import com.example.game.rig.SkinnedVertexData
import com.example.game.rig.UnicornAnimationLibrary
import com.example.game.rig.UnicornRig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class Phase3CharacterSystemTest {

  private fun assertNear(expected: Float, actual: Float, eps: Float = 1e-3f) {
    assertTrue("Expected $expected ± $eps, got $actual", abs(expected - actual) <= eps)
  }

  @Test
  fun unicornRig_hierarchyTopologicalAndInverseBindValid() {
    val skel = UnicornRig.skeleton
    assertEquals(34, skel.boneCount)
    val seenNames = HashSet<String>()
    val tmpBind = FloatArray(16)
    val tmpLocal = FloatArray(16)
    val tmpProduct = FloatArray(16)
    val bindGlobals = Array(skel.boneCount) { FloatArray(16) }

    for (i in 0 until skel.boneCount) {
      val b = skel.bones[i]
      assertEquals(i, b.index)
      assertTrue("parentIndex must be < index", b.parentIndex in -1 until i)
      assertTrue("Bone name '${b.name}' must be unique", seenNames.add(b.name))

      RigMath.fromTRS(tmpLocal, b.bindLocal)
      if (b.parentIndex < 0) {
        RigMath.copy(tmpLocal, bindGlobals[i])
      } else {
        RigMath.multiply(bindGlobals[i], bindGlobals[b.parentIndex], tmpLocal)
      }
      RigMath.multiply(tmpProduct, bindGlobals[i], skel.inverseBindMatrices[i])
      // Identity check: bindGlobal * inverseBind == I
      for (row in 0 until 4) {
        for (col in 0 until 4) {
          val expected = if (row == col) 1f else 0f
          assertNear(expected, tmpProduct[col * 4 + row], 1e-3f)
        }
      }
      RigMath.copy(bindGlobals[i], tmpBind)
    }

    assertEquals(UnicornRig.HEAD, skel.findBoneIndex("head"))
    assertEquals(UnicornRig.RIDER_CAPE, skel.findBoneIndex("rider_cape"))
    assertEquals(-1, skel.findBoneIndex("non_existent_bone"))
  }

  @Test
  fun parentChildTransform_propagatesThroughChain() {
    val pose = SkeletonPose(UnicornRig.skeleton)
    pose.resetToBindPose()
    val baseHeadY = pose.globalMatrices[UnicornRig.HEAD][13]
    val baseHoofY = pose.globalMatrices[UnicornRig.LEG_FL_HOOF][13]

    // Translate pelvis up by +2.0m; head, rider, and hoof should all follow by +2.0m
    pose.localTransforms[UnicornRig.PELVIS].ty += 2.0f
    pose.evaluate()
    assertNear(baseHeadY + 2.0f, pose.globalMatrices[UnicornRig.HEAD][13], 1e-3f)
    assertNear(baseHoofY + 2.0f, pose.globalMatrices[UnicornRig.LEG_FL_HOOF][13], 1e-3f)

    // Verify rotating upper leg affects lower leg and hoof position
    val beforeHoofZ = pose.globalMatrices[UnicornRig.LEG_FL_HOOF][14]
    pose.localTransforms[UnicornRig.LEG_FL_UPPER].rx += 45f
    pose.evaluate()
    val afterHoofZ = pose.globalMatrices[UnicornRig.LEG_FL_HOOF][14]
    assertTrue("Rotating upper leg must move child hoof Z (before=$beforeHoofZ, after=$afterHoofZ)", abs(afterHoofZ - beforeHoofZ) > 0.25f)
  }

  @Test
  fun keyframeInterpolation_sortsAndInterpolatesWithAngleWrap() {
    // Deliberately unsorted keyframes including wrap across +170 -> -170 (shortest arc is +20 deg)
    val track = BoneTrack(
      boneIndex = UnicornRig.HEAD,
      keyframes = listOf(
        BoneKeyframe(time = 1.0f, ty = 10f, ry = -170f),
        BoneKeyframe(time = 0.0f, ty = 0f, ry = 170f)
      )
    )
    val out = BoneTransform()
    track.sampleInto(0.5f, out)
    assertNear(5.0f, out.ty, 1e-3f)
    // Midpoint across +170 -> -170 should wrap through ±180, never through 0
    assertTrue("Expected wrapped angle near ±180, got ${out.ry}", abs(abs(out.ry) - 180f) < 1e-2f)

    // Clamping outside keyframe edges
    track.sampleInto(-1.0f, out)
    assertNear(0f, out.ty, 1e-3f)
    track.sampleInto(5.0f, out)
    assertNear(10f, out.ty, 1e-3f)
  }

  @Test
  fun animationLoopingAndClamping_behaveCorrectly() {
    val gallop = UnicornAnimationLibrary.gallop
    assertTrue(gallop.looping)
    assertNear(0.10f, gallop.normalizeTime(gallop.duration + 0.10f), 1e-4f)
    assertNear(gallop.duration - 0.10f, gallop.normalizeTime(-0.10f), 1e-4f)

    val jump = UnicornAnimationLibrary.jumpLaunch
    assertFalse(jump.looping)
    assertNear(0f, jump.normalizeTime(-0.5f), 1e-4f)
    assertNear(jump.duration, jump.normalizeTime(jump.duration + 2.0f), 1e-4f)
  }

  @Test
  fun animatorState_blendsAndResetsSafely() {
    val pose = SkeletonPose(UnicornRig.skeleton)
    val state = AnimatorState(UnicornRig.skeleton, UnicornAnimationLibrary.idleBreathing)
    state.update(0.2f, pose)
    state.transitionTo(UnicornAnimationLibrary.flightSoar, fadeSeconds = 0.4f)
    assertEquals(UnicornAnimationLibrary.flightSoar, state.currentClip)

    // Mid-crossfade: pelvis Y should sit strictly between idle and flight heights
    state.update(0.2f, pose)
    val midY = pose.localTransforms[UnicornRig.PELVIS].ty
    assertTrue("Mid-blend pelvis Y ($midY) should exceed idle baseline (1.35)", midY > 1.35f)
    assertTrue("Mid-blend pelvis Y ($midY) should be below full flight peak (2.80)", midY < 2.80f)

    // Safe reset restores time and clip cleanly
    state.reset(UnicornAnimationLibrary.idleBreathing)
    assertEquals(UnicornAnimationLibrary.idleBreathing, state.currentClip)
    assertNear(0f, state.currentTime, 1e-4f)
    assertNear(1f, state.playbackSpeed, 1e-4f)

    // CharacterAnimator evaluates landing transition without errors
    val animator = CharacterAnimator()
    animator.evaluate(0.1f, 0.9f, isBoosting = false, isFlying = true, leanDeg = 4f)
    animator.evaluate(0.2f, 0.9f, isBoosting = false, isFlying = false, leanDeg = 0f)
    assertEquals(UnicornAnimationLibrary.landingRecovery, animator.state.currentClip)
  }

  @Test
  fun boneWeightNormalization_andCpuSkinningDeformation() {
    val weights = floatArrayOf(2f, 1f, 1f, 0f)
    RigMath.normalizeWeights4(weights, 0)
    assertNear(1.0f, weights.sum(), 1e-4f)
    assertNear(0.5f, weights[0], 1e-4f)

    val zeroWeights = floatArrayOf(0f, 0f, 0f, 0f)
    RigMath.normalizeWeights4(zeroWeights, 0)
    assertNear(1.0f, zeroWeights[0], 1e-4f)
    assertNear(1.0f, zeroWeights.sum(), 1e-4f)

    val skel = Skeleton(
      "test_two_bone",
      listOf(
        BoneDef(0, "root", -1, BoneTransform(0f, 0f, 0f)),
        BoneDef(1, "child", 0, BoneTransform(0f, 1f, 0f))
      )
    )
    val pose = SkeletonPose(skel)
    pose.resetToBindPose()

    val skinData = SkinnedVertexData(
      bindPositions = floatArrayOf(0f, 1f, 0f),
      bindNormals = floatArrayOf(0f, 1f, 0f),
      colors = floatArrayOf(1f, 1f, 1f),
      boneIndices = intArrayOf(1, 0, 0, 0),
      boneWeights = floatArrayOf(2f, 0f, 0f, 0f), // unnormalized input auto-normalized by SkinnedVertexData
      vertexCount = 1
    )
    val buf = CpuSkinningBuffer(skinData)
    buf.skin(pose)
    assertNear(0f, buf.interleaved[0])
    assertNear(1f, buf.interleaved[1])
    assertNear(0f, buf.interleaved[2])

    // Moving child bone +3.0 along X moves skinned vertex by +3.0
    pose.localTransforms[1].tx += 3f
    pose.evaluate()
    buf.skin(pose)
    assertNear(3f, buf.interleaved[0])
    assertNear(1f, buf.interleaved[1])
  }

  @Test
  fun urrAssetFormat_roundTripAndRejectsInvalid() {
    val bone = UrrAssetFormat.UrrBone(0, "root", -1, 0f, 0f, 0f, 0f, 0f, 0f)
    val validAsset = UrrAssetFormat.UrrAsset(
      header = UrrAssetFormat.UrrHeader("URR1", 1, vertexCount = 3, indexCount = 3, boneCount = 1, materialCount = 1),
      bounds = UrrAssetFormat.UrrBounds(-1f, 0f, -1f, 1f, 1f, 1f),
      materials = listOf(UrrAssetFormat.UrrMaterial("coat", 0xFFFFFFFF.toInt(), 0.5f, 0.04f, 0)),
      bones = listOf(bone),
      mesh = UrrAssetFormat.UrrMesh(
        positions = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f),
        normals = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
        colors = floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f),
        boneIndices = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        boneWeights = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f),
        indices = shortArrayOf(0, 1, 2),
        vertexCount = 3
      )
    )

    val encoded = UrrAssetFormat.encode(validAsset)
    val decoded = UrrAssetFormat.decode(encoded)
    assertTrue("Valid URR should decode cleanly", decoded.isSuccess)
    val roundTrip = decoded.getOrThrow()
    assertEquals(3, roundTrip.header.vertexCount)
    assertEquals(1, roundTrip.bones.size)
    assertEquals("root", roundTrip.bones[0].name)

    // Reject bad magic
    val badMagic = encoded.copyOf()
    badMagic[0] = 'X'.code.toByte()
    assertTrue(UrrAssetFormat.decode(badMagic).isFailure)

    // Reject truncated payload
    val truncated = encoded.copyOf(encoded.size / 2)
    assertTrue(UrrAssetFormat.decode(truncated).isFailure)

    // Reject out-of-range triangle index
    val badIndexAsset = UrrAssetFormat.UrrAsset(
      header = validAsset.header,
      bounds = validAsset.bounds,
      materials = validAsset.materials,
      bones = validAsset.bones,
      mesh = UrrAssetFormat.UrrMesh(
        positions = validAsset.mesh.positions,
        normals = validAsset.mesh.normals,
        colors = validAsset.mesh.colors,
        boneIndices = validAsset.mesh.boneIndices,
        boneWeights = validAsset.mesh.boneWeights,
        indices = shortArrayOf(0, 1, 9),
        vertexCount = 3
      )
    )
    assertTrue(UrrAssetFormat.validate(badIndexAsset) is UrrAssetFormat.ValidationResult.Invalid)
  }

  @Test
  fun sculptedCharacterMeshes_haveValidIndicesAndUnitNormals() {
    val samples: List<SculptedMeshData> = listOf(
      CharacterMeshFactory.buildUnicornTorso(CharacterLodTier.HIGH.radialSegments),
      CharacterMeshFactory.buildUnicornNeck(CharacterLodTier.MEDIUM.radialSegments),
      CharacterMeshFactory.buildUnicornHead(CharacterLodTier.LOW.radialSegments),
      CharacterMeshFactory.buildHoof(8),
      CharacterMeshFactory.buildHorn(HornShape.SPIRAL, 8),
      CharacterMeshFactory.buildWingFeather(6),
      CharacterMeshFactory.buildRiderHead(10),
      CharacterMeshFactory.buildSkirt(12, 0.65f, 0.52f, 8),
      CharacterMeshFactory.buildCrown(10)
    )
    for (mesh in samples) {
      assertTrue("Vertex count must be > 0 and <= ES 2.0 uint16 max", mesh.vertexCount in 1..65535)
      assertTrue("Index count must be divisible by 3", mesh.indices.size >= 3 && mesh.indices.size % 3 == 0)
      for (idx in mesh.indices) {
        val u = idx.toInt() and 0xFFFF
        assertTrue("Index $u out of range 0..${mesh.vertexCount - 1}", u in 0 until mesh.vertexCount)
      }
      for (v in 0 until mesh.vertexCount) {
        val o = v * 9
        val nx = mesh.vertices[o + 3]
        val ny = mesh.vertices[o + 4]
        val nz = mesh.vertices[o + 5]
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        assertNear(1.0f, len, 0.05f)
      }
    }
  }

  @Test
  fun customizationAndCatalog_preservedIntact() {
    assertEquals(8, GameCatalog.unicorns.size)
    assertEquals(6, GameCatalog.riders.size)
    assertEquals(10, GameCatalog.tracks.size)
    assertEquals(4, HornDesign.entries.size)
    assertEquals(4, WingStyle.entries.size)
    assertEquals(4, HairStyle.entries.size)
    assertEquals(3, OutfitStyle.entries.size)
    val uCustom = UnicornCustomization(hasArmor = false, hornDesign = HornDesign.CRYSTAL, wingStyle = WingStyle.BUTTERFLY)
    val rCustom = RiderCustomization(customName = "Astra", hairStyle = HairStyle.BRAID, outfitStyle = OutfitStyle.CELESTIAL_CAPE)
    assertNotNull(uCustom)
    assertNotNull(rCustom)
  }
}
