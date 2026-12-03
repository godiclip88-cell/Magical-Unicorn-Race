package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Mesh3D(
  vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, r, g, b (9 floats per vertex)
  val vertexCount: Int
) {
  private val buffer: FloatBuffer = ByteBuffer
    .allocateDirect(vertices.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(vertices)
      position(0)
    }

  fun draw(posAttr: Int, normAttr: Int, colAttr: Int) {
    val stride = 9 * 4
    buffer.position(0)
    GLES20.glEnableVertexAttribArray(posAttr)
    GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(3)
    GLES20.glEnableVertexAttribArray(normAttr)
    GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(6)
    GLES20.glEnableVertexAttribArray(colAttr)
    GLES20.glVertexAttribPointer(colAttr, 3, GLES20.GL_FLOAT, false, stride, buffer)

    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
  }
}

object MeshFactory {
  private class Builder {
    private val data = ArrayList<Float>(1024)

    fun tri(
      x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
      x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float,
      x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float,
      r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
      data.add(x1); data.add(y1); data.add(z1); data.add(nx1); data.add(ny1); data.add(nz1); data.add(r); data.add(g); data.add(b)
      data.add(x2); data.add(y2); data.add(z2); data.add(nx2); data.add(ny2); data.add(nz2); data.add(r); data.add(g); data.add(b)
      data.add(x3); data.add(y3); data.add(z3); data.add(nx3); data.add(ny3); data.add(nz3); data.add(r); data.add(g); data.add(b)
    }

    fun triWithColors(
      x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, r1: Float, g1: Float, b1: Float,
      x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, r2: Float, g2: Float, b2: Float,
      x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, r3: Float, g3: Float, b3: Float
    ) {
      data.add(x1); data.add(y1); data.add(z1); data.add(nx1); data.add(ny1); data.add(nz1); data.add(r1); data.add(g1); data.add(b1)
      data.add(x2); data.add(y2); data.add(z2); data.add(nx2); data.add(ny2); data.add(nz2); data.add(r2); data.add(g2); data.add(b2)
      data.add(x3); data.add(y3); data.add(z3); data.add(nx3); data.add(ny3); data.add(nz3); data.add(r3); data.add(g3); data.add(b3)
    }

    fun build(): Mesh3D = Mesh3D(data.toFloatArray(), data.size / 9)
  }

  fun createBox(w: Float = 1f, h: Float = 1f, d: Float = 1f): Mesh3D {
    val hw = w * 0.5f
    val hh = h * 0.5f
    val hd = d * 0.5f
    val b = Builder()
    fun face(
      ax: Float, ay: Float, az: Float,
      bx: Float, by: Float, bz: Float,
      cx: Float, cy: Float, cz: Float,
      dx: Float, dy: Float, dz: Float,
      nx: Float, ny: Float, nz: Float
    ) {
      b.tri(ax, ay, az, nx, ny, nz, bx, by, bz, nx, ny, nz, cx, cy, cz, nx, ny, nz)
      b.tri(ax, ay, az, nx, ny, nz, cx, cy, cz, nx, ny, nz, dx, dy, dz, nx, ny, nz)
    }
    // Front (+Z), Back (-Z), Right (+X), Left (-X), Top (+Y), Bottom (-Y)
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

        val p1 = pt(phi1, th1)
        val p2 = pt(phi2, th1)
        val p3 = pt(phi2, th2)
        val p4 = pt(phi1, th2)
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
          val x = (majorR + minorR * cv) * cu
          val y = (majorR + minorR * cv) * su
          val z = minorR * sv
          return floatArrayOf(x, y, z, cv * cu, cv * su, sv)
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

    val stacks = 10
    val slices = 20
    val radius = 780f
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
        fun pt(phi: Double, th: Double): FloatArray {
          val x = (sin(phi) * cos(th) * radius).toFloat()
          val y = (cos(phi) * radius).toFloat()
          val z = (sin(phi) * sin(th) * radius).toFloat()
          return floatArrayOf(x, y, z)
        }
        val p1 = pt(phi1, th1); val p2 = pt(phi2, th1); val p3 = pt(phi2, th2); val p4 = pt(phi1, th2)
        // Inward winding for BackSide dome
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
  val cylinder by lazy { MeshFactory.createCylinder(0.5f, 0.5f, 1f, 12) }
  val taperedCyl by lazy { MeshFactory.createCylinder(0.35f, 0.52f, 1f, 12) }
  val cone by lazy { MeshFactory.createCone(0.5f, 1f, 10) }
  val torusFull by lazy { MeshFactory.createTorusArc(0.5f, 0.12f, (2.0 * PI).toFloat(), 18) }
  val torusHalf by lazy { MeshFactory.createTorusArc(0.5f, 0.08f, PI.toFloat(), 16) }
  val coin by lazy { MeshFactory.createCylinder(0.6f, 0.6f, 0.15f, 14) }
  val crystal by lazy { MeshFactory.createSphere(0.6f, 4, 4) }
}
