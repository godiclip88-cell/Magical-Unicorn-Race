package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * ES 2.0-compatible mesh with lazy GPU-side VBO (GL_ARRAY_BUFFER) and optional
 * EBO (GL_ELEMENT_ARRAY_BUFFER, GL_UNSIGNED_SHORT) management.
 * Automatically re-uploads buffers after EGL context loss and falls back cleanly
 * to client-side arrays if buffer allocation fails.
 */
class Mesh3D(
  val rawVertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, r, g, b (9 floats per vertex)
  val vertexCount: Int,
  val indices: ShortArray? = null
) {
  val indexCount: Int = indices?.size ?: 0
  val isIndexed: Boolean = indices != null && indices.isNotEmpty()

  private val vertexBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(rawVertices.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(rawVertices)
      position(0)
    }

  private val indexBuffer: ShortBuffer? = if (isIndexed) {
    ByteBuffer
      .allocateDirect(indices!!.size * 2)
      .order(ByteOrder.nativeOrder())
      .asShortBuffer()
      .apply {
        put(indices)
        position(0)
      }
  } else {
    null
  }

  private var vboId: Int = 0
  private var eboId: Int = 0
  private var uploadedContextGen: Int = 0
  private var gpuUploadFailedGen: Int = 0

  private fun ensureGpuBuffers() {
    val curGen = contextGeneration
    if (uploadedContextGen == curGen && vboId != 0 && (!isIndexed || eboId != 0)) return
    if (gpuUploadFailedGen == curGen) return

    // Stale handles from a previous EGL context are abandoned without calling glDeleteBuffers.
    vboId = 0
    eboId = 0

    val needCount = if (isIndexed) 2 else 1
    val ids = IntArray(needCount)
    GLES20.glGenBuffers(needCount, ids, 0)
    if (ids[0] == 0 || (isIndexed && ids[1] == 0)) {
      if (ids[0] != 0) GLES20.glDeleteBuffers(1, intArrayOf(ids[0]), 0)
      if (isIndexed && ids[1] != 0) GLES20.glDeleteBuffers(1, intArrayOf(ids[1]), 0)
      gpuUploadFailedGen = curGen
      return
    }

    vboId = ids[0]
    vertexBuffer.position(0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glBufferData(
      GLES20.GL_ARRAY_BUFFER,
      rawVertices.size * 4,
      vertexBuffer,
      GLES20.GL_STATIC_DRAW
    )
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

    if (isIndexed && indexBuffer != null) {
      eboId = ids[1]
      indexBuffer.position(0)
      GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
      GLES20.glBufferData(
        GLES20.GL_ELEMENT_ARRAY_BUFFER,
        indexCount * 2,
        indexBuffer,
        GLES20.GL_STATIC_DRAW
      )
      GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    uploadedContextGen = curGen
  }

  fun draw(posAttr: Int, normAttr: Int, colAttr: Int) {
    if (vertexCount <= 0 || (isIndexed && indexCount <= 0)) return
    if (posAttr < 0) return

    ensureGpuBuffers()
    val useGpu = (uploadedContextGen == contextGeneration && vboId != 0 && (!isIndexed || eboId != 0))
    val stride = STRIDE_BYTES

    if (useGpu) {
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
      GLES20.glEnableVertexAttribArray(posAttr)
      GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, stride, 0)

      if (normAttr >= 0) {
        GLES20.glEnableVertexAttribArray(normAttr)
        GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
      }
      if (colAttr >= 0) {
        GLES20.glEnableVertexAttribArray(colAttr)
        GLES20.glVertexAttribPointer(colAttr, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
      }

      if (isIndexed) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
      } else {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
      }
      // Unbind VBO so subsequent client-side passes (quads, particles, postFX) work cleanly.
      GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    } else {
      vertexBuffer.position(0)
      GLES20.glEnableVertexAttribArray(posAttr)
      GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

      if (normAttr >= 0) {
        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(normAttr)
        GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
      }
      if (colAttr >= 0) {
        vertexBuffer.position(6)
        GLES20.glEnableVertexAttribArray(colAttr)
        GLES20.glVertexAttribPointer(colAttr, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
      }

      if (isIndexed && indexBuffer != null) {
        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
      } else {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
      }
    }
  }

  /**
   * Releases GPU buffers if they belong to the currently active GL context.
   * Safe to call multiple times or after context loss.
   */
  fun dispose() {
    if (uploadedContextGen == contextGeneration) {
      val v = vboId
      val e = eboId
      if (v != 0 && e != 0) {
        GLES20.glDeleteBuffers(2, intArrayOf(v, e), 0)
      } else if (v != 0) {
        GLES20.glDeleteBuffers(1, intArrayOf(v), 0)
      } else if (e != 0) {
        GLES20.glDeleteBuffers(1, intArrayOf(e), 0)
      }
    }
    vboId = 0
    eboId = 0
    uploadedContextGen = 0
  }

  companion object {
    const val FLOATS_PER_VERTEX = 9
    const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4

    @Volatile
    private var contextGeneration: Int = 1

    /**
     * Call inside GLSurfaceView.Renderer.onSurfaceCreated() whenever a new EGL context is created.
     */
    fun onContextRecreated() {
      contextGeneration++
    }

    fun currentContextGeneration(): Int = contextGeneration
  }
}

/**
 * Primitive growable FloatArray backing buffer to eliminate ArrayList<Float> boxing allocations.
 */
internal class PrimitiveFloatList(initialCapacity: Int = 1024) {
  private var buffer = FloatArray(initialCapacity.coerceAtLeast(16))
  var size: Int = 0
    private set

  fun ensureCapacity(minCapacity: Int) {
    if (minCapacity <= buffer.size) return
    var nextCap = buffer.size + (buffer.size shr 1)
    if (nextCap < minCapacity) nextCap = minCapacity
    buffer = buffer.copyOf(nextCap)
  }

  fun add(v: Float) {
    if (size >= buffer.size) ensureCapacity(size + 1)
    buffer[size++] = v
  }

  fun addVertex(
    x: Float, y: Float, z: Float,
    nx: Float, ny: Float, nz: Float,
    r: Float, g: Float, b: Float
  ) {
    ensureCapacity(size + 9)
    val a = buffer
    var idx = size
    a[idx++] = x; a[idx++] = y; a[idx++] = z
    a[idx++] = nx; a[idx++] = ny; a[idx++] = nz
    a[idx++] = r; a[idx++] = g; a[idx++] = b
    size = idx
  }

  fun toFloatArray(): FloatArray = buffer.copyOf(size)
}

/**
 * Primitive growable ShortArray backing buffer for ES 2.0 GL_UNSIGNED_SHORT indices.
 */
internal class PrimitiveShortList(initialCapacity: Int = 512) {
  private var buffer = ShortArray(initialCapacity.coerceAtLeast(16))
  var size: Int = 0
    private set

  fun ensureCapacity(minCapacity: Int) {
    if (minCapacity <= buffer.size) return
    var nextCap = buffer.size + (buffer.size shr 1)
    if (nextCap < minCapacity) nextCap = minCapacity
    buffer = buffer.copyOf(nextCap)
  }

  fun add(v: Short) {
    if (size >= buffer.size) ensureCapacity(size + 1)
    buffer[size++] = v
  }

  fun toShortArray(): ShortArray = buffer.copyOf(size)
}

/**
 * Minimal, ES 2.0-compatible static batch builder that combines repeated instances sharing
 * the same material into a single draw call using primitive arrays (zero float boxing).
 * Uses pure-JVM transform math so batch construction can be verified in unit tests.
 */
class MeshBatchBuilder(initialFloats: Int = 16384) {
  private val data = PrimitiveFloatList(initialFloats)

  val vertexCount: Int
    get() = data.size / Mesh3D.FLOATS_PER_VERTEX

  fun addInstance(
    mesh: Mesh3D,
    tx: Float, ty: Float, tz: Float,
    yawDeg: Float,
    sx: Float, sy: Float, sz: Float,
    colorHex: Int
  ) {
    val rad = yawDeg * (PI.toFloat() / 180f)
    val cy = cos(rad)
    val syaw = sin(rad)

    val cr = ((colorHex shr 16) and 0xFF) / 255f
    val cg = ((colorHex shr 8) and 0xFF) / 255f
    val cb = (colorHex and 0xFF) / 255f

    val src = mesh.rawVertices
    val invSx = if (sx != 0f) 1f / sx else 1f
    val invSy = if (sy != 0f) 1f / sy else 1f
    val invSz = if (sz != 0f) 1f / sz else 1f

    if (mesh.isIndexed && mesh.indices != null) {
      val idxArr = mesh.indices
      data.ensureCapacity(data.size + idxArr.size * Mesh3D.FLOATS_PER_VERTEX)
      for (k in idxArr.indices) {
        val base = (idxArr[k].toInt() and 0xFFFF) * Mesh3D.FLOATS_PER_VERTEX
        appendTransformedVertex(src, base, tx, ty, tz, cy, syaw, sx, sy, sz, invSx, invSy, invSz, cr, cg, cb)
      }
    } else {
      data.ensureCapacity(data.size + src.size)
      var i = 0
      while (i + 8 < src.size) {
        appendTransformedVertex(src, i, tx, ty, tz, cy, syaw, sx, sy, sz, invSx, invSy, invSz, cr, cg, cb)
        i += Mesh3D.FLOATS_PER_VERTEX
      }
    }
  }

  private fun appendTransformedVertex(
    src: FloatArray,
    offset: Int,
    tx: Float, ty: Float, tz: Float,
    cy: Float, syaw: Float,
    sx: Float, sy: Float, sz: Float,
    invSx: Float, invSy: Float, invSz: Float,
    cr: Float, cg: Float, cb: Float
  ) {
    // Local scale then Y-axis rotation then translation (matches Matrix.translate * rotateY * scale).
    val lx = src[offset] * sx
    val ly = src[offset + 1] * sy
    val lz = src[offset + 2] * sz
    val wx = cy * lx + syaw * lz + tx
    val wy = ly + ty
    val wz = -syaw * lx + cy * lz + tz

    // Inverse-transpose normal for non-uniform scales.
    val nlx = src[offset + 3] * invSx
    val nly = src[offset + 4] * invSy
    val nlz = src[offset + 5] * invSz
    val wnx = cy * nlx + syaw * nlz
    val wny = nly
    val wnz = -syaw * nlx + cy * nlz
    val nLen = sqrt(wnx * wnx + wny * wny + wnz * wnz).coerceAtLeast(0.001f)

    data.addVertex(
      wx, wy, wz,
      wnx / nLen, wny / nLen, wnz / nLen,
      src[offset + 6] * cr, src[offset + 7] * cg, src[offset + 8] * cb
    )
  }

  fun toFloatArray(): FloatArray = data.toFloatArray()

  fun build(): Mesh3D? {
    if (data.size == 0) return null
    val verts = data.toFloatArray()
    return Mesh3D(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
  }
}

object MeshFactory {
  private class Builder(initialFloats: Int = 1024) {
    private val data = PrimitiveFloatList(initialFloats)

    fun tri(
      x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
      x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float,
      x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float,
      r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
      data.addVertex(x1, y1, z1, nx1, ny1, nz1, r, g, b)
      data.addVertex(x2, y2, z2, nx2, ny2, nz2, r, g, b)
      data.addVertex(x3, y3, z3, nx3, ny3, nz3, r, g, b)
    }

    fun triWithColors(
      x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, r1: Float, g1: Float, b1: Float,
      x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, r2: Float, g2: Float, b2: Float,
      x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, r3: Float, g3: Float, b3: Float
    ) {
      data.addVertex(x1, y1, z1, nx1, ny1, nz1, r1, g1, b1)
      data.addVertex(x2, y2, z2, nx2, ny2, nz2, r2, g2, b2)
      data.addVertex(x3, y3, z3, nx3, ny3, nz3, r3, g3, b3)
    }

    fun build(): Mesh3D {
      val verts = data.toFloatArray()
      return Mesh3D(verts, verts.size / Mesh3D.FLOATS_PER_VERTEX)
    }
  }

  fun createBox(w: Float = 1f, h: Float = 1f, d: Float = 1f): Mesh3D {
    val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
    val b = Builder()
    fun face(
      ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
      cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float,
      nx: Float, ny: Float, nz: Float
    ) {
      b.tri(ax, ay, az, nx, ny, nz, bx, by, bz, nx, ny, nz, cx, cy, cz, nx, ny, nz)
      b.tri(ax, ay, az, nx, ny, nz, cx, cy, cz, nx, ny, nz, dx, dy, dz, nx, ny, nz)
    }
    face(-hw, -hh, hd, hw, -hh, hd, hw, hh, hd, -hw, hh, hd, 0f, 0f, 1f)
    face(hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd, 0f, 0f, -1f)
    face(hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd, hw, hh, hd, 1f, 0f, 0f)
    face(-hw, -hh, -hd, -hw, -hh, hd, -hw, hh, hd, -hw, hh, -hd, -1f, 0f, 0f)
    face(-hw, hh, hd, hw, hh, hd, hw, hh, -hd, -hw, hh, -hd, 0f, 1f, 0f)
    face(-hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd, 0f, -1f, 0f)
    return b.build()
  }

  fun createSphere(radius: Float = 0.5f, stacks: Int = 10, slices: Int = 14): Mesh3D {
    val b = Builder()
    for (i in 0 until stacks) {
      val phi1 = PI * i / stacks
      val phi2 = PI * (i + 1) / stacks
      for (j in 0 until slices) {
        val th1 = 2.0 * PI * j / slices
        val th2 = 2.0 * PI * (j + 1) / slices
        fun pt(phi: Double, th: Double): FloatArray {
          val nx = (sin(phi) * cos(th)).toFloat()
          val ny = cos(phi).toFloat()
          val nz = (sin(phi) * sin(th)).toFloat()
          return floatArrayOf(nx * radius, ny * radius, nz * radius, nx, ny, nz)
        }
        val p1 = pt(phi1, th1); val p2 = pt(phi2, th1); val p3 = pt(phi2, th2); val p4 = pt(phi1, th2)
        b.tri(p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], p3[0], p3[1], p3[2], p3[3], p3[4], p3[5])
        b.tri(p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], p4[0], p4[1], p4[2], p4[3], p4[4], p4[5])
      }
    }
    return b.build()
  }

  fun createCylinder(topR: Float, botR: Float, height: Float, slices: Int = 12): Mesh3D {
    val b = Builder()
    val hh = height * 0.5f
    for (i in 0 until slices) {
      val a1 = (2.0 * PI * i / slices).toFloat()
      val a2 = (2.0 * PI * (i + 1) / slices).toFloat()
      val c1 = cos(a1); val s1 = sin(a1)
      val c2 = cos(a2); val s2 = sin(a2)
      val tx1 = c1 * topR; val tz1 = s1 * topR
      val tx2 = c2 * topR; val tz2 = s2 * topR
      val bx1 = c1 * botR; val bz1 = s1 * botR
      val bx2 = c2 * botR; val bz2 = s2 * botR
      b.tri(bx1, -hh, bz1, c1, 0.2f, s1, bx2, -hh, bz2, c2, 0.2f, s2, tx2, hh, tz2, c2, 0.2f, s2)
      b.tri(bx1, -hh, bz1, c1, 0.2f, s1, tx2, hh, tz2, c2, 0.2f, s2, tx1, hh, tz1, c1, 0.2f, s1)
      if (topR > 0.001f) {
        b.tri(0f, hh, 0f, 0f, 1f, 0f, tx1, hh, tz1, 0f, 1f, 0f, tx2, hh, tz2, 0f, 1f, 0f)
      }
      if (botR > 0.001f) {
        b.tri(0f, -hh, 0f, 0f, -1f, 0f, bx2, -hh, bz2, 0f, -1f, 0f, bx1, -hh, bz1, 0f, -1f, 0f)
      }
    }
    return b.build()
  }

  fun createCone(radius: Float, height: Float, slices: Int = 10): Mesh3D =
    createCylinder(0f, radius, height, slices)

  fun createTorusArc(majorR: Float, minorR: Float, arcRad: Float = (2.0 * PI).toFloat(), segs: Int = 18): Mesh3D {
    val b = Builder()
    val tubeSegs = 6
    for (i in 0 until segs) {
      val u1 = arcRad * i / segs
      val u2 = arcRad * (i + 1) / segs
      for (j in 0 until tubeSegs) {
        val v1 = (2.0 * PI * j / tubeSegs).toFloat()
        val v2 = (2.0 * PI * (j + 1) / tubeSegs).toFloat()
        fun pt(u: Float, v: Float): FloatArray {
          val cu = cos(u); val su = sin(u)
          val cv = cos(v); val sv = sin(v)
          return floatArrayOf((majorR + minorR * cv) * cu, (majorR + minorR * cv) * su, minorR * sv, cv * cu, cv * su, sv)
        }
        val p1 = pt(u1, v1); val p2 = pt(u2, v1); val p3 = pt(u2, v2); val p4 = pt(u1, v2)
        b.tri(p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], p3[0], p3[1], p3[2], p3[3], p3[4], p3[5])
        b.tri(p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], p4[0], p4[1], p4[2], p4[3], p4[4], p4[5])
      }
    }
    return b.build()
  }

  fun createSkyDome(topColor: Int, horizonColor: Int): Mesh3D {
    val b = Builder()
    val topR = ((topColor shr 16) and 0xFF) / 255f
    val topG = ((topColor shr 8) and 0xFF) / 255f
    val topB = (topColor and 0xFF) / 255f
    val horR = ((horizonColor shr 16) and 0xFF) / 255f
    val horG = ((horizonColor shr 8) and 0xFF) / 255f
    val horB = (horizonColor and 0xFF) / 255f

    val stacks = 10; val slices = 20; val radius = 820f
    for (i in 0 until stacks) {
      val phi1 = PI * i / stacks
      val phi2 = PI * (i + 1) / stacks
      val t1 = (i.toFloat() / stacks).coerceIn(0f, 1f)
      val t2 = ((i + 1).toFloat() / stacks).coerceIn(0f, 1f)
      val r1 = topR + (horR - topR) * t1; val g1 = topG + (horG - topG) * t1; val b1 = topB + (horB - topB) * t1
      val r2 = topR + (horR - topR) * t2; val g2 = topG + (horG - topG) * t2; val b2 = topB + (horB - topB) * t2
      for (j in 0 until slices) {
        val th1 = 2.0 * PI * j / slices
        val th2 = 2.0 * PI * (j + 1) / slices
        fun pt(phi: Double, th: Double): FloatArray = floatArrayOf(
          (sin(phi) * cos(th) * radius).toFloat(),
          (cos(phi) * radius).toFloat(),
          (sin(phi) * sin(th) * radius).toFloat()
        )
        val p1 = pt(phi1, th1); val p2 = pt(phi2, th1); val p3 = pt(phi2, th2); val p4 = pt(phi1, th2)
        b.triWithColors(p1[0], p1[1], p1[2], 0f, 1f, 0f, r1, g1, b1, p3[0], p3[1], p3[2], 0f, 1f, 0f, r2, g2, b2, p2[0], p2[1], p2[2], 0f, 1f, 0f, r2, g2, b2)
        b.triWithColors(p1[0], p1[1], p1[2], 0f, 1f, 0f, r1, g1, b1, p4[0], p4[1], p4[2], 0f, 1f, 0f, r1, g1, b1, p3[0], p3[1], p3[2], 0f, 1f, 0f, r2, g2, b2)
      }
    }
    return b.build()
  }

  fun createRibbon(
    pointsLeft: List<FloatArray>,
    pointsRight: List<FloatArray>,
    colorsLeft: List<FloatArray>,
    colorsRight: List<FloatArray>
  ): Mesh3D {
    val b = Builder()
    for (i in 0 until pointsLeft.size - 1) {
      val l1 = pointsLeft[i]; val r1 = pointsRight[i]
      val l2 = pointsLeft[i + 1]; val r2 = pointsRight[i + 1]
      val cl1 = colorsLeft[i]; val cr1 = colorsRight[i]
      val cl2 = colorsLeft[i + 1]; val cr2 = colorsRight[i + 1]
      b.triWithColors(
        l1[0], l1[1], l1[2], 0f, 1f, 0f, cl1[0], cl1[1], cl1[2],
        r1[0], r1[1], r1[2], 0f, 1f, 0f, cr1[0], cr1[1], cr1[2],
        l2[0], l2[1], l2[2], 0f, 1f, 0f, cl2[0], cl2[1], cl2[2]
      )
      b.triWithColors(
        r1[0], r1[1], r1[2], 0f, 1f, 0f, cr1[0], cr1[1], cr1[2],
        r2[0], r2[1], r2[2], 0f, 1f, 0f, cr2[0], cr2[1], cr2[2],
        l2[0], l2[1], l2[2], 0f, 1f, 0f, cl2[0], cl2[1], cl2[2]
      )
    }
    return b.build()
  }
}

object SharedMeshes {
  val unitBox by lazy { MeshFactory.createBox(1f, 1f, 1f) }
  val unitSphere by lazy { MeshFactory.createSphere(0.5f, 10, 14) }
  val lowSphere by lazy { MeshFactory.createSphere(0.5f, 5, 7) }
  val cylinder by lazy { MeshFactory.createCylinder(0.5f, 0.5f, 1f, 12) }
  val lowCylinder by lazy { MeshFactory.createCylinder(0.5f, 0.5f, 1f, 6) }
  val taperedCyl by lazy { MeshFactory.createCylinder(0.35f, 0.52f, 1f, 12) }
  val cone by lazy { MeshFactory.createCone(0.5f, 1f, 10) }
  val lowCone by lazy { MeshFactory.createCone(0.5f, 1f, 6) }
  val torusFull by lazy { MeshFactory.createTorusArc(0.5f, 0.12f, (2.0 * PI).toFloat(), 18) }
  val torusHalf by lazy { MeshFactory.createTorusArc(0.5f, 0.08f, PI.toFloat(), 16) }
  val coin by lazy { MeshFactory.createCylinder(0.6f, 0.6f, 0.15f, 14) }
  val crystal by lazy { MeshFactory.createSphere(0.6f, 4, 4) }
}
