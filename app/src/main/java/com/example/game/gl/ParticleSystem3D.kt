package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class ParticleSystem3D(private val maxParticles: Int = 220) {
  private val px = FloatArray(maxParticles)
  private val py = FloatArray(maxParticles)
  private val pz = FloatArray(maxParticles)
  private val vx = FloatArray(maxParticles)
  private val vy = FloatArray(maxParticles)
  private val vz = FloatArray(maxParticles)
  private val cr = FloatArray(maxParticles)
  private val cg = FloatArray(maxParticles)
  private val cb = FloatArray(maxParticles)
  private val life = FloatArray(maxParticles)
  private val sizes = FloatArray(maxParticles)
  private var cursor = 0

  private val vertexFloats = FloatArray(maxParticles * 7) // x, y, z, r, g, b, size
  private val buffer: FloatBuffer = ByteBuffer
    .allocateDirect(vertexFloats.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()

  fun spawn(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, hexColor: Int, duration: Float = 0.65f, size: Float = 1.0f) {
    val idx = cursor
    cursor = (cursor + 1) % maxParticles
    px[idx] = x; py[idx] = y; pz[idx] = z
    vx[idx] = dx; vy[idx] = dy; vz[idx] = dz
    cr[idx] = ((hexColor shr 16) and 0xFF) / 255f
    cg[idx] = ((hexColor shr 8) and 0xFF) / 255f
    cb[idx] = (hexColor and 0xFF) / 255f
    life[idx] = duration
    sizes[idx] = size
  }

  fun burst(x: Float, y: Float, z: Float, count: Int, colors: IntArray) {
    for (i in 0 until count) {
      val a = Random.nextFloat() * (Math.PI.toFloat() * 2f)
      val spd = 1.6f + Random.nextFloat() * 4.4f
      spawn(
        x + (Random.nextFloat() - 0.5f) * 0.6f,
        y + Random.nextFloat() * 0.6f,
        z + (Random.nextFloat() - 0.5f) * 0.6f,
        cos(a) * spd,
        2.0f + Random.nextFloat() * 4.2f,
        sin(a) * spd,
        colors[i % colors.size],
        0.6f + Random.nextFloat() * 0.55f,
        1.15f
      )
    }
  }

  fun update(dt: Float) {
    for (i in 0 until maxParticles) {
      if (life[i] > 0f) {
        life[i] -= dt
        px[i] += vx[i] * dt
        py[i] += vy[i] * dt
        pz[i] += vz[i] * dt
        vy[i] -= 2.8f * dt
      }
    }
  }

  fun draw(shader: ShaderProgram, vpMatrix: FloatArray, screenHeight: Int) {
    var activeCount = 0
    for (i in 0 until maxParticles) {
      if (life[i] > 0f) {
        val base = activeCount * 7
        vertexFloats[base] = px[i]
        vertexFloats[base + 1] = py[i]
        vertexFloats[base + 2] = pz[i]
        vertexFloats[base + 3] = cr[i]
        vertexFloats[base + 4] = cg[i]
        vertexFloats[base + 5] = cb[i]
        vertexFloats[base + 6] = sizes[i] * (0.4f + life[i].coerceIn(0f, 1f) * 0.8f)
        activeCount++
      }
    }
    if (activeCount == 0) return

    buffer.position(0)
    buffer.put(vertexFloats, 0, activeCount * 7)
    buffer.position(0)

    shader.use()
    GLES20.glUniformMatrix4fv(shader.uniform("uVPMatrix"), 1, false, vpMatrix, 0)
    GLES20.glUniform1f(shader.uniform("uPointScale"), screenHeight * 0.35f)

    val posAttr = shader.attrib("aPosition")
    val colAttr = shader.attrib("aColor")
    val sizeAttr = shader.attrib("aSize")
    val stride = 7 * 4

    buffer.position(0)
    GLES20.glEnableVertexAttribArray(posAttr)
    GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(3)
    GLES20.glEnableVertexAttribArray(colAttr)
    GLES20.glVertexAttribPointer(colAttr, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(6)
    GLES20.glEnableVertexAttribArray(sizeAttr)
    GLES20.glVertexAttribPointer(sizeAttr, 1, GLES20.GL_FLOAT, false, stride, buffer)

    GLES20.glDepthMask(false)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
    GLES20.glDrawArrays(GLES20.GL_POINTS, 0, activeCount)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    GLES20.glDepthMask(true)
  }
}
