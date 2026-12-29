package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Multi-style particle system supporting:
 * 0f = magical sparkle/star, 1f = drifting petal/snow/bubble, 2f = soft hoof dust puff.
 */
class ParticleSystem3D(private val maxParticles: Int = 360) {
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
  private val styles = FloatArray(maxParticles)
  private val grav = FloatArray(maxParticles)
  private var cursor = 0

  private val vertexFloats = FloatArray(maxParticles * 8) // x, y, z, r, g, b, size, style
  private val buffer: FloatBuffer = ByteBuffer
    .allocateDirect(vertexFloats.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()

  private var cachedProgramId: Int = -1
  private var uVPMatrix: Int = -1
  private var uPointScale: Int = -1
  private var aPosition: Int = -1
  private var aColor: Int = -1
  private var aSize: Int = -1
  private var aStyle: Int = -1

  fun spawn(
    x: Float, y: Float, z: Float,
    dx: Float, dy: Float, dz: Float,
    hexColor: Int,
    duration: Float = 0.65f,
    size: Float = 1.0f,
    style: Float = 0f,
    gravity: Float = 2.6f
  ) {
    val idx = cursor
    cursor = (cursor + 1) % maxParticles
    px[idx] = x; py[idx] = y; pz[idx] = z
    vx[idx] = dx; vy[idx] = dy; vz[idx] = dz
    cr[idx] = ((hexColor shr 16) and 0xFF) / 255f
    cg[idx] = ((hexColor shr 8) and 0xFF) / 255f
    cb[idx] = (hexColor and 0xFF) / 255f
    life[idx] = duration
    sizes[idx] = size
    styles[idx] = style
    grav[idx] = gravity
  }

  fun burst(x: Float, y: Float, z: Float, count: Int, colors: IntArray, style: Float = 0f) {
    for (i in 0 until count) {
      val a = Random.nextFloat() * (Math.PI.toFloat() * 2f)
      val spd = 1.6f + Random.nextFloat() * 4.6f
      spawn(
        x + (Random.nextFloat() - 0.5f) * 0.65f,
        y + Random.nextFloat() * 0.6f,
        z + (Random.nextFloat() - 0.5f) * 0.65f,
        cos(a) * spd,
        2.0f + Random.nextFloat() * 4.4f,
        sin(a) * spd,
        colors[i % colors.size],
        0.65f + Random.nextFloat() * 0.6f,
        1.15f,
        style,
        2.6f
      )
    }
  }

  fun spawnDust(x: Float, y: Float, z: Float, colorHex: Int = 0xFFEEDBC5.toInt()) {
    spawn(
      x + (Random.nextFloat() - 0.5f) * 0.5f,
      y + 0.15f,
      z + (Random.nextFloat() - 0.5f) * 0.5f,
      (Random.nextFloat() - 0.5f) * 1.1f,
      0.55f + Random.nextFloat() * 0.55f,
      (Random.nextFloat() - 0.5f) * 1.1f,
      colorHex,
      0.48f + Random.nextFloat() * 0.25f,
      1.35f,
      2f,
      0.2f
    )
  }

  fun spawnAmbientPetal(x: Float, y: Float, z: Float, colorHex: Int) {
    spawn(
      x, y, z,
      (Random.nextFloat() - 0.5f) * 1.8f,
      -0.8f - Random.nextFloat() * 0.9f,
      (Random.nextFloat() - 0.5f) * 1.4f,
      colorHex,
      2.4f + Random.nextFloat() * 1.6f,
      0.85f + Random.nextFloat() * 0.5f,
      1f,
      0.0f
    )
  }

  fun update(dt: Float) {
    for (i in 0 until maxParticles) {
      if (life[i] > 0f) {
        life[i] -= dt
        px[i] += vx[i] * dt
        py[i] += vy[i] * dt
        pz[i] += vz[i] * dt
        vy[i] -= grav[i] * dt
      }
    }
  }

  fun draw(shader: ShaderProgram, vpMatrix: FloatArray, screenHeight: Int) {
    if (!shader.isValid) return
    var activeCount = 0
    for (i in 0 until maxParticles) {
      if (life[i] > 0f) {
        val base = activeCount * 8
        vertexFloats[base] = px[i]
        vertexFloats[base + 1] = py[i]
        vertexFloats[base + 2] = pz[i]
        vertexFloats[base + 3] = cr[i]
        vertexFloats[base + 4] = cg[i]
        vertexFloats[base + 5] = cb[i]
        val fade = life[i].coerceIn(0f, 1.2f)
        vertexFloats[base + 6] = sizes[i] * (0.45f + fade * 0.65f)
        vertexFloats[base + 7] = styles[i]
        activeCount++
      }
    }
    if (activeCount == 0) return

    if (cachedProgramId != shader.programId) {
      cachedProgramId = shader.programId
      uVPMatrix = shader.uniform("uVPMatrix")
      uPointScale = shader.uniform("uPointScale")
      aPosition = shader.attrib("aPosition")
      aColor = shader.attrib("aColor")
      aSize = shader.attrib("aSize")
      aStyle = shader.attrib("aStyle")
    }
    if (aPosition < 0 || !shader.bind()) return

    buffer.position(0)
    buffer.put(vertexFloats, 0, activeCount * 8)
    buffer.position(0)

    if (uVPMatrix >= 0) GLES20.glUniformMatrix4fv(uVPMatrix, 1, false, vpMatrix, 0)
    if (uPointScale >= 0) GLES20.glUniform1f(uPointScale, screenHeight * 0.36f)

    val stride = 8 * 4
    buffer.position(0)
    GLES20.glEnableVertexAttribArray(aPosition)
    GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, buffer)

    if (aColor >= 0) {
      buffer.position(3)
      GLES20.glEnableVertexAttribArray(aColor)
      GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)
    }
    if (aSize >= 0) {
      buffer.position(6)
      GLES20.glEnableVertexAttribArray(aSize)
      GLES20.glVertexAttribPointer(aSize, 1, GLES20.GL_FLOAT, false, stride, buffer)
    }
    if (aStyle >= 0) {
      buffer.position(7)
      GLES20.glEnableVertexAttribArray(aStyle)
      GLES20.glVertexAttribPointer(aStyle, 1, GLES20.GL_FLOAT, false, stride, buffer)
    }

    GLES20.glDepthMask(false)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
    GLES20.glDrawArrays(GLES20.GL_POINTS, 0, activeCount)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    GLES20.glDepthMask(true)
  }
}
