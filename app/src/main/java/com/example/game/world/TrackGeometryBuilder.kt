package com.example.game.world

import com.example.game.gl.Mesh3D
import com.example.game.gl.SplineFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM indexed or non-indexed ES 2.0-compatible mesh payload (9 floats/vertex:
 * x, y, z, nx, ny, nz, r, g, b). Can be validated in JVM unit tests without OpenGL.
 */
class PureMeshData(
  val vertices: FloatArray,
  val vertexCount: Int,
  val indices: ShortArray? = null
) {
  val indexCount: Int = indices?.size ?: 0

  fun isValidForEs2(): Boolean {
    if (vertexCount <= 0 || vertexCount > 65535) return false
    if (vertices.size != vertexCount * Mesh3D.FLOATS_PER_VERTEX) return false
    for (v in vertices) {
      if (!v.isFinite()) return false
    }
    if (indices != null) {
      if (indices.isEmpty() || indices.size % 3 != 0) return false
      for (idx in indices) {
        val u = idx.toInt() and 0xFFFF
        if (u >= vertexCount) return false
      }
    }
    return true
  }

  fun toMesh3D(): Mesh3D = Mesh3D(vertices, vertexCount, indices)
}

/**
 * Mutable frame reused by hot paths to avoid per-frame allocations.
 */
class MutableSplineFrame {
  var x: Float = 0f
  var y: Float = 0f
  var z: Float = 0f
  var tx: Float = 0f
  var ty: Float = 0f
  var tz: Float = -1f
  var rx: Float = 1f
  var rz: Float = 0f

  fun toImmutable(): SplineFrame = SplineFrame(x, y, z, tx, ty, tz, rx, rz)
}

/**
 * Deterministic 3D spline matching the exact gameplay coordinate system of TrackWorld3D:
 * progress moves along -Z with biome-specific lateral curves and smooth elevation changes.
 */
class TrackSpline(
  val env: EnvironmentDefinition,
  val length: Float,
  val samples: Int = 420
) {
  val points = Array(samples + 1) { FloatArray(3) }

  init {
    require(length > 10f) { "Track length must be > 10m" }
    require(samples >= 8) { "Track spline samples must be >= 8" }
    for (i in 0..samples) {
      val t = i.toFloat() / samples
      val z = -t * length
      val (x, y) = env.evaluateSplineXY(t)
      points[i][0] = x
      points[i][1] = y
      points[i][2] = z
    }
  }

  fun sampleInto(distance: Float, out: MutableSplineFrame) {
    val u = (distance / length).coerceIn(0f, 1f)
    val fIdx = u * samples
    val i0 = fIdx.toInt().coerceIn(0, samples - 1)
    val i1 = (i0 + 1).coerceAtMost(samples)
    val frac = fIdx - i0

    out.x = points[i0][0] + (points[i1][0] - points[i0][0]) * frac
    out.y = points[i0][1] + (points[i1][1] - points[i0][1]) * frac
    out.z = points[i0][2] + (points[i1][2] - points[i0][2]) * frac

    val j0 = (i0 - 1).coerceAtLeast(0)
    val j1 = (i0 + 2).coerceAtMost(samples)
    var tx = points[j1][0] - points[j0][0]
    var ty = points[j1][1] - points[j0][1]
    var tz = points[j1][2] - points[j0][2]
    val len = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.001f)
    tx /= len; ty /= len; tz /= len

    var rx = -tz
    var rz = tx
    val rLen = sqrt(rx * rx + rz * rz).coerceAtLeast(0.001f)
    rx /= rLen; rz /= rLen

    out.tx = tx; out.ty = ty; out.tz = tz
    out.rx = rx; out.rz = rz
  }

  fun getFrameAtDistance(distance: Float): SplineFrame {
    val tmp = MutableSplineFrame()
    sampleInto(distance, tmp)
    return tmp.toImmutable()
  }
}

/**
 * Builds an indexed, high-readability track surface with:
 * - Multi-strip cross-section giving soft lane shading and crisp center/edge lines
 * - Raised beveled curbs along both boundaries
 * - Underside embankment skirt so elevated sections & sky bridges read with solid volume
 *
 * Strictly preserves gameplay width (halfWidth = 7.6f) and coordinate orientation.
 */
object TrackGeometryBuilder {

  private fun r(hex: Int): Float = ((hex shr 16) and 0xFF) / 255f
  private fun g(hex: Int): Float = ((hex shr 8) and 0xFF) / 255f
  private fun b(hex: Int): Float = (hex and 0xFF) / 255f

  private val RAINBOW_STRIPS = intArrayOf(
    0xFFFF9EC4.toInt(),
    0xFFFFD180.toInt(),
    0xFFA7F3A0.toInt(),
    0xFF9BE7FF.toInt(),
    0xFFD1B3FF.toInt()
  )

  fun buildTrackSurface(spline: TrackSpline, segmentCount: Int = spline.samples.coerceAtMost(380)): PureMeshData {
    val env = spline.env
    val surf = env.surface
    val hw = surf.halfWidth
    val cw = surf.curbWidth
    val ch = surf.curbHeight
    val ed = surf.embankmentDepth

    // 10 cross-section profile points:
    // 0: left bottom skirt, 1: left outer curb, 2: left curb top, 3: left lane edge,
    // 4: left-mid, 5: center-left, 6: center-right, 7: right-mid, 8: right lane edge,
    // 9: right curb top, 10: right outer curb, 11: right bottom skirt
    val cols = 12
    val rows = segmentCount + 1
    // Cap rows so total vertices strictly stay within ES 2.0 uint16 index limit (<= 65535)
    val safeRows = rows.coerceAtMost(65535 / cols)
    val vertCount = safeRows * cols
    val vertices = FloatArray(vertCount * Mesh3D.FLOATS_PER_VERTEX)
    val indices = ShortArray((safeRows - 1) * (cols - 1) * 6)

    val offsets = floatArrayOf(
      -(hw + cw + 0.9f), -(hw + cw), -(hw + cw * 0.25f), -hw,
      -hw * 0.52f, -0.35f, 0.35f, hw * 0.52f,
      hw, hw + cw * 0.25f, hw + cw, hw + cw + 0.9f
    )
    val yOffsets = floatArrayOf(
      -ed, 0f, ch, 0.02f,
      0.03f, 0.04f, 0.04f, 0.03f,
      0.02f, ch, 0f, -ed
    )
    val nxArr = floatArrayOf(-0.85f, -0.7f, -0.25f, 0f, 0f, 0f, 0f, 0f, 0f, 0.25f, 0.7f, 0.85f)
    val nyArr = floatArrayOf(0.52f, 0.71f, 0.97f, 1f, 1f, 1f, 1f, 1f, 1f, 0.97f, 0.71f, 0.52f)

    val baseR = r(surf.trackBaseColor); val baseG = g(surf.trackBaseColor); val baseB = b(surf.trackBaseColor)
    val edgeR = r(surf.trackEdgeColor); val edgeG = g(surf.trackEdgeColor); val edgeB = b(surf.trackEdgeColor)
    val curbR = r(surf.curbColor); val curbG = g(surf.curbColor); val curbB = b(surf.curbColor)
    val accR = r(surf.accentColor); val accG = g(surf.accentColor); val accB = b(surf.accentColor)
    val skirtR = r(surf.groundColor) * 0.82f
    val skirtG = g(surf.groundColor) * 0.82f
    val skirtB = b(surf.groundColor) * 0.82f

    val frame = MutableSplineFrame()
    var vCursor = 0
    for (i in 0 until safeRows) {
      val d = (i.toFloat() / (safeRows - 1)) * spline.length
      spline.sampleInto(d, frame)

      val stripePhase = (i / 4) % 2
      val stripeMul = if (stripePhase == 0) 1.0f else 0.94f
      val isRainbow = surf.surfaceStyle == TrackSurfaceStyle.RAINBOW_PRISM
      val isArena = surf.surfaceStyle == TrackSurfaceStyle.ARENA_TURF
      val isStar = surf.surfaceStyle == TrackSurfaceStyle.STAR_BRIDGE

      for (j in 0 until cols) {
        val px = frame.x + frame.rx * offsets[j]
        val py = frame.y + yOffsets[j]
        val pz = frame.z + frame.rz * offsets[j]

        // Rotate local cross-section normal by track right vector
        val wx = frame.rx * nxArr[j]
        val wy = nyArr[j]
        val wz = frame.rz * nxArr[j]
        val nLen = sqrt(wx * wx + wy * wy + wz * wz).coerceAtLeast(1e-4f)

        var cr = baseR
        var cg = baseG
        var cb = baseB

        when (j) {
          0, 11 -> {
            cr = skirtR; cg = skirtG; cb = skirtB
          }
          1, 10 -> {
            cr = curbR * 0.86f; cg = curbG * 0.86f; cb = curbB * 0.86f
          }
          2, 9 -> {
            val alt = if (stripePhase == 0) 1f else 0.84f
            if (isArena || isStar || surf.surfaceStyle == TrackSurfaceStyle.PETAL_PATH) {
              cr = if (stripePhase == 0) curbR else accR
              cg = if (stripePhase == 0) curbG else accG
              cb = if (stripePhase == 0) curbB else accB
            } else {
              cr = curbR * alt; cg = curbG * alt; cb = curbB * alt
            }
          }
          3, 8 -> {
            cr = edgeR * stripeMul; cg = edgeG * stripeMul; cb = edgeB * stripeMul
          }
          5, 6 -> {
            // Subtle center guide line for crisp high-speed track readability
            if (isRainbow) {
              val rcHex = RAINBOW_STRIPS[(i / 3 + j) % RAINBOW_STRIPS.size]
              cr = r(rcHex); cg = g(rcHex); cb = b(rcHex)
            } else if (isArena || isStar) {
              cr = baseR * 0.90f + accR * 0.14f
              cg = baseG * 0.90f + accG * 0.14f
              cb = baseB * 0.90f + accB * 0.14f
            } else {
              val centerBoost = if (i % 6 < 3) 1.02f else 0.95f
              cr = (baseR * centerBoost).coerceAtMost(1f)
              cg = (baseG * centerBoost).coerceAtMost(1f)
              cb = (baseB * centerBoost).coerceAtMost(1f)
            }
          }
          else -> {
            if (isRainbow) {
              val rcHex = RAINBOW_STRIPS[(i / 3 + j) % RAINBOW_STRIPS.size]
              cr = r(rcHex); cg = g(rcHex); cb = b(rcHex)
            } else {
              cr = baseR * stripeMul; cg = baseG * stripeMul; cb = baseB * stripeMul
            }
          }
        }

        // Gentle banking shimmer on frost/ocean tracks
        if (surf.surfaceStyle == TrackSurfaceStyle.FROST_LANE && j in 4..7) {
          val glint = 0.96f + 0.04f * sin(i * 0.55f + j * 1.2f)
          cr = (cr * glint).coerceAtMost(1f)
          cg = (cg * glint).coerceAtMost(1f)
          cb = (cb * glint).coerceAtMost(1f)
        }

        vertices[vCursor++] = px
        vertices[vCursor++] = py
        vertices[vCursor++] = pz
        vertices[vCursor++] = wx / nLen
        vertices[vCursor++] = wy / nLen
        vertices[vCursor++] = wz / nLen
        vertices[vCursor++] = cr.coerceIn(0f, 1f)
        vertices[vCursor++] = cg.coerceIn(0f, 1f)
        vertices[vCursor++] = cb.coerceIn(0f, 1f)
      }
    }

    var idxCursor = 0
    for (i in 0 until safeRows - 1) {
      val row0 = i * cols
      val row1 = (i + 1) * cols
      for (j in 0 until cols - 1) {
        val a = row0 + j
        val b = row0 + j + 1
        val c = row1 + j + 1
        val d = row1 + j
        indices[idxCursor++] = a.toShort()
        indices[idxCursor++] = b.toShort()
        indices[idxCursor++] = c.toShort()
        indices[idxCursor++] = a.toShort()
        indices[idxCursor++] = c.toShort()
        indices[idxCursor++] = d.toShort()
      }
    }

    return PureMeshData(vertices, vertCount, indices)
  }

  /**
   * Computes a normalized yaw angle (degrees) matching RaceEngine's orientation convention.
   */
  fun frameYawDeg(frame: SplineFrame): Float =
    kotlin.math.atan2(frame.tx, frame.tz) * (180f / PI.toFloat())
}
