package com.example.game.rig

/**
 * Single bone keyframe storing delta/local pose offset values at [time] seconds.
 */
data class BoneKeyframe(
  val time: Float,
  val tx: Float = 0f,
  val ty: Float = 0f,
  val tz: Float = 0f,
  val rx: Float = 0f,
  val ry: Float = 0f,
  val rz: Float = 0f,
  val sx: Float = 1f,
  val sy: Float = 1f,
  val sz: Float = 1f
)

/**
 * Sorted keyframe track targeting one bone index.
 */
class BoneTrack(
  val boneIndex: Int,
  keyframes: List<BoneKeyframe>
) {
  val keyframes: List<BoneKeyframe> = keyframes.sortedBy { it.time }

  /**
   * Samples interpolated transform offsets at [sampleTime] directly into [out] without allocating.
   */
  fun sampleInto(sampleTime: Float, out: BoneTransform) {
    val n = keyframes.size
    if (n == 0) {
      out.set()
      return
    }
    if (n == 1 || sampleTime <= keyframes[0].time) {
      val k = keyframes[0]
      out.set(k.tx, k.ty, k.tz, k.rx, k.ry, k.rz, k.sx, k.sy, k.sz)
      return
    }
    val last = keyframes[n - 1]
    if (sampleTime >= last.time) {
      out.set(last.tx, last.ty, last.tz, last.rx, last.ry, last.rz, last.sx, last.sy, last.sz)
      return
    }

    // Linear scan is fastest for typical 3-9 keyframe procedural/imported tracks.
    var i = 0
    while (i < n - 2 && keyframes[i + 1].time < sampleTime) {
      i++
    }
    val k0 = keyframes[i]
    val k1 = keyframes[i + 1]
    val span = (k1.time - k0.time).coerceAtLeast(1e-5f)
    val f = ((sampleTime - k0.time) / span).coerceIn(0f, 1f)

    out.set(
      tx = k0.tx + (k1.tx - k0.tx) * f,
      ty = k0.ty + (k1.ty - k0.ty) * f,
      tz = k0.tz + (k1.tz - k0.tz) * f,
      rx = RigMath.lerpAngleDeg(k0.rx, k1.rx, f),
      ry = RigMath.lerpAngleDeg(k0.ry, k1.ry, f),
      rz = RigMath.lerpAngleDeg(k0.rz, k1.rz, f),
      sx = k0.sx + (k1.sx - k0.sx) * f,
      sy = k0.sy + (k1.sy - k0.sy) * f,
      sz = k0.sz + (k1.sz - k0.sz) * f
    )
  }
}

/**
 * Reusable keyframed animation clip applying additive local pose offsets on top of bind pose.
 */
class AnimationClip(
  val name: String,
  val duration: Float,
  val looping: Boolean,
  val tracks: List<BoneTrack>
) {
  init {
    require(duration > 0f) { "AnimationClip '$name' duration must be > 0, got $duration" }
  }

  fun normalizeTime(rawTime: Float): Float {
    return if (looping) {
      val mod = rawTime % duration
      if (mod < 0f) mod + duration else mod
    } else {
      rawTime.coerceIn(0f, duration)
    }
  }

  /**
   * Resets [outPose] to bind pose and applies all interpolated bone tracks at [rawTime].
   * Uses [scratch] to avoid per-frame allocations.
   */
  fun sampleInto(rawTime: Float, outPose: SkeletonPose, scratch: BoneTransform) {
    val t = normalizeTime(rawTime)
    val skel = outPose.skeleton
    val bones = skel.bones
    for (i in bones.indices) {
      outPose.localTransforms[i].copyFrom(bones[i].bindLocal)
    }
    for (i in tracks.indices) {
      val track = tracks[i]
      val idx = track.boneIndex
      if (idx in 0 until skel.boneCount) {
        track.sampleInto(t, scratch)
        val bind = bones[idx].bindLocal
        outPose.localTransforms[idx].set(
          tx = bind.tx + scratch.tx,
          ty = bind.ty + scratch.ty,
          tz = bind.tz + scratch.tz,
          rx = bind.rx + scratch.rx,
          ry = bind.ry + scratch.ry,
          rz = bind.rz + scratch.rz,
          sx = bind.sx * scratch.sx,
          sy = bind.sy * scratch.sy,
          sz = bind.sz * scratch.sz
        )
      }
    }
  }
}

/**
 * Zero-allocation cross-fader between two SkeletonPoses.
 */
object AnimationBlender {
  fun blendInto(poseA: SkeletonPose, poseB: SkeletonPose, weightB: Float, outPose: SkeletonPose) {
    val w = weightB.coerceIn(0f, 1f)
    val count = outPose.skeleton.boneCount
    for (i in 0 until count) {
      outPose.localTransforms[i].lerpFrom(poseA.localTransforms[i], poseB.localTransforms[i], w)
    }
  }
}

/**
 * Reusable per-character animation state machine supporting smooth cross-fades,
 * playback speed control, safe reset, and direct clip time inspection.
 */
class AnimatorState(skeleton: Skeleton, initialClip: AnimationClip) {
  var currentClip: AnimationClip = initialClip
    private set
  var currentTime: Float = 0f
    private set
  var playbackSpeed: Float = 1f

  private var prevClip: AnimationClip? = null
  private var prevTime: Float = 0f
  private var blendDuration: Float = 0f
  private var blendElapsed: Float = 0f

  private val primaryPose = SkeletonPose(skeleton)
  private val secondaryPose = SkeletonPose(skeleton)
  private val scratch = BoneTransform()

  fun transitionTo(nextClip: AnimationClip, fadeSeconds: Float = 0.22f, restartIfSame: Boolean = false) {
    if (nextClip === currentClip && !restartIfSame) return
    if (fadeSeconds <= 0.001f) {
      prevClip = null
      blendDuration = 0f
      blendElapsed = 0f
    } else {
      prevClip = currentClip
      prevTime = currentTime
      blendDuration = fadeSeconds
      blendElapsed = 0f
    }
    currentClip = nextClip
    currentTime = 0f
  }

  fun setTime(time: Float) {
    currentTime = currentClip.normalizeTime(time)
  }

  fun reset(clip: AnimationClip = currentClip) {
    currentClip = clip
    currentTime = 0f
    prevClip = null
    prevTime = 0f
    blendDuration = 0f
    blendElapsed = 0f
    playbackSpeed = 1f
  }

  fun update(dt: Float, outPose: SkeletonPose) {
    val safeDt = dt.coerceAtLeast(0f)
    currentTime = currentClip.normalizeTime(currentTime + safeDt * playbackSpeed)

    val prev = prevClip
    if (prev != null && blendDuration > 0f) {
      prevTime = prev.normalizeTime(prevTime + safeDt * playbackSpeed)
      blendElapsed += safeDt
      val w = (blendElapsed / blendDuration).coerceIn(0f, 1f)
      if (w >= 1f) {
        prevClip = null
        currentClip.sampleInto(currentTime, outPose, scratch)
      } else {
        prev.sampleInto(prevTime, primaryPose, scratch)
        currentClip.sampleInto(currentTime, secondaryPose, scratch)
        AnimationBlender.blendInto(primaryPose, secondaryPose, w, outPose)
      }
    } else {
      currentClip.sampleInto(currentTime, outPose, scratch)
    }
  }
}
