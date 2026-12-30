package com.example.game.rig

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Mutable local bone transform (translation, Euler XYZ rotation in degrees, scale).
 * Designed for zero-allocation reuse inside per-character SkeletonPose buffers.
 */
class BoneTransform(
  var tx: Float = 0f,
  var ty: Float = 0f,
  var tz: Float = 0f,
  var rx: Float = 0f,
  var ry: Float = 0f,
  var rz: Float = 0f,
  var sx: Float = 1f,
  var sy: Float = 1f,
  var sz: Float = 1f
) {
  fun set(
    tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
    rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
    sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
  ) {
    this.tx = tx; this.ty = ty; this.tz = tz
    this.rx = rx; this.ry = ry; this.rz = rz
    this.sx = sx; this.sy = sy; this.sz = sz
  }

  fun copyFrom(other: BoneTransform) {
    tx = other.tx; ty = other.ty; tz = other.tz
    rx = other.rx; ry = other.ry; rz = other.rz
    sx = other.sx; sy = other.sy; sz = other.sz
  }

  fun lerpFrom(a: BoneTransform, b: BoneTransform, t: Float) {
    val f = t.coerceIn(0f, 1f)
    tx = a.tx + (b.tx - a.tx) * f
    ty = a.ty + (b.ty - a.ty) * f
    tz = a.tz + (b.tz - a.tz) * f
    rx = RigMath.lerpAngleDeg(a.rx, b.rx, f)
    ry = RigMath.lerpAngleDeg(a.ry, b.ry, f)
    rz = RigMath.lerpAngleDeg(a.rz, b.rz, f)
    sx = a.sx + (b.sx - a.sx) * f
    sy = a.sy + (b.sy - a.sy) * f
    sz = a.sz + (b.sz - a.sz) * f
  }

  fun copy(): BoneTransform = BoneTransform(tx, ty, tz, rx, ry, rz, sx, sy, sz)
}

/**
 * Pure-JVM column-major 4x4 matrix math compatible with OpenGL ES 2.0 layout.
 * Avoids android.opengl.Matrix so all skeletal math is directly unit-testable on JVM.
 */
object RigMath {
  private const val DEG_TO_RAD = (PI / 180.0).toFloat()

  fun setIdentity(m: FloatArray) {
    m[0] = 1f; m[4] = 0f; m[8] = 0f; m[12] = 0f
    m[1] = 0f; m[5] = 1f; m[9] = 0f; m[13] = 0f
    m[2] = 0f; m[6] = 0f; m[10] = 1f; m[14] = 0f
    m[3] = 0f; m[7] = 0f; m[11] = 0f; m[15] = 1f
  }

  fun copy(src: FloatArray, dst: FloatArray) {
    System.arraycopy(src, 0, dst, 0, 16)
  }

  /**
   * Computes out = a * b for column-major 4x4 matrices.
   * Safe even if [out] aliases [a] or [b] only when using a scratch buffer; callers should keep [out] distinct.
   */
  fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
    for (col in 0 until 4) {
      val c = col * 4
      val b0 = b[c]; val b1 = b[c + 1]; val b2 = b[c + 2]; val b3 = b[c + 3]
      out[c]     = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3
      out[c + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3
      out[c + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
      out[c + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
    }
  }

  /**
   * Builds T * Rz * Ry * Rx * S matrix into [out] (matches standard OpenGL post-multiplication order).
   */
  fun fromTRS(out: FloatArray, t: BoneTransform) {
    val xr = t.rx * DEG_TO_RAD
    val yr = t.ry * DEG_TO_RAD
    val zr = t.rz * DEG_TO_RAD
    val cx = cos(xr); val sx = sin(xr)
    val cy = cos(yr); val sy = sin(yr)
    val cz = cos(zr); val sz = sin(zr)

    // R = Rz * Ry * Rx
    val r00 = cz * cy
    val r01 = cz * sy * sx - sz * cx
    val r02 = cz * sy * cx + sz * sx

    val r10 = sz * cy
    val r11 = sz * sy * sx + cz * cx
    val r12 = sz * sy * cx - cz * sx

    val r20 = -sy
    val r21 = cy * sx
    val r22 = cy * cx

    out[0] = r00 * t.sx; out[1] = r10 * t.sx; out[2] = r20 * t.sx; out[3] = 0f
    out[4] = r01 * t.sy; out[5] = r11 * t.sy; out[6] = r21 * t.sy; out[7] = 0f
    out[8] = r02 * t.sz; out[9] = r12 * t.sz; out[10] = r22 * t.sz; out[11] = 0f
    out[12] = t.tx;      out[13] = t.ty;      out[14] = t.tz;       out[15] = 1f
  }

  /**
   * Inverts a general affine matrix (upper-left 3x3 + translation). Falls back to identity if singular.
   */
  fun invertAffine(out: FloatArray, m: FloatArray): Boolean {
    val a00 = m[0]; val a10 = m[1]; val a20 = m[2]
    val a01 = m[4]; val a11 = m[5]; val a21 = m[6]
    val a02 = m[8]; val a12 = m[9]; val a22 = m[10]

    val b00 = a11 * a22 - a12 * a21
    val b01 = -(a10 * a22 - a12 * a20)
    val b02 = a10 * a21 - a11 * a20

    val det = a00 * b00 + a01 * b01 + a02 * b02
    if (det > -1e-7f && det < 1e-7f) {
      setIdentity(out)
      return false
    }
    val invDet = 1f / det

    val i00 = b00 * invDet
    val i01 = -(a01 * a22 - a02 * a21) * invDet
    val i02 = (a01 * a12 - a02 * a11) * invDet
    val i10 = b01 * invDet
    val i11 = (a00 * a22 - a02 * a20) * invDet
    val i12 = -(a00 * a12 - a02 * a10) * invDet
    val i20 = b02 * invDet
    val i21 = -(a00 * a21 - a01 * a20) * invDet
    val i22 = (a00 * a11 - a01 * a10) * invDet

    val tx = m[12]; val ty = m[13]; val tz = m[14]
    out[0] = i00; out[1] = i10; out[2] = i20; out[3] = 0f
    out[4] = i01; out[5] = i11; out[6] = i21; out[7] = 0f
    out[8] = i02; out[9] = i12; out[10] = i22; out[11] = 0f
    out[12] = -(i00 * tx + i01 * ty + i02 * tz)
    out[13] = -(i10 * tx + i11 * ty + i12 * tz)
    out[14] = -(i20 * tx + i21 * ty + i22 * tz)
    out[15] = 1f
    return true
  }

  fun transformPoint(m: FloatArray, x: Float, y: Float, z: Float, out: FloatArray, outOffset: Int) {
    out[outOffset]     = m[0] * x + m[4] * y + m[8] * z + m[12]
    out[outOffset + 1] = m[1] * x + m[5] * y + m[9] * z + m[13]
    out[outOffset + 2] = m[2] * x + m[6] * y + m[10] * z + m[14]
  }

  fun transformDirection(m: FloatArray, x: Float, y: Float, z: Float, out: FloatArray, outOffset: Int) {
    out[outOffset]     = m[0] * x + m[4] * y + m[8] * z
    out[outOffset + 1] = m[1] * x + m[5] * y + m[9] * z
    out[outOffset + 2] = m[2] * x + m[6] * y + m[10] * z
  }

  fun lerpAngleDeg(a: Float, b: Float, t: Float): Float {
    var diff = (b - a) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return a + diff * t
  }

  fun normalizeWeights4(weights: FloatArray, offset: Int = 0): Boolean {
    var sum = 0f
    for (i in 0 until 4) {
      val w = weights[offset + i].coerceAtLeast(0f)
      weights[offset + i] = w
      sum += w
    }
    if (sum <= 1e-6f) {
      weights[offset] = 1f
      weights[offset + 1] = 0f
      weights[offset + 2] = 0f
      weights[offset + 3] = 0f
      return false
    }
    val inv = 1f / sum
    for (i in 0 until 4) {
      weights[offset + i] *= inv
    }
    return true
  }

  fun normalizeVec3(v: FloatArray, offset: Int = 0) {
    val len = sqrt(v[offset] * v[offset] + v[offset + 1] * v[offset + 1] + v[offset + 2] * v[offset + 2])
    if (len > 1e-5f) {
      val inv = 1f / len
      v[offset] *= inv
      v[offset + 1] *= inv
      v[offset + 2] *= inv
    } else {
      v[offset] = 0f
      v[offset + 1] = 1f
      v[offset + 2] = 0f
    }
  }
}
