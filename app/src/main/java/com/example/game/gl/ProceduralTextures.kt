package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates seamless procedural tangent-space normal maps and roughness maps
 * on the GPU so unicorn coats, leather saddles/tack, and track surfaces all
 * have distinct physically inspired micro-detail without external image files.
 */
class ProceduralTextures {
  val coatNormalTex: Int
  val coatRoughnessTex: Int
  val leatherNormalTex: Int
  val leatherRoughnessTex: Int
  val terrainNormalTex: Int
  val terrainRoughnessTex: Int

  init {
    coatNormalTex = uploadNormalMap(generateHeightField(64, ::coatHeight), strength = 1.6f)
    coatRoughnessTex = uploadRoughnessMap(generateHeightField(64) { x, y -> 0.48f + (coatHeight(x, y) - 0.5f) * 0.28f })

    leatherNormalTex = uploadNormalMap(generateHeightField(64, ::leatherHeight), strength = 3.2f)
    leatherRoughnessTex = uploadRoughnessMap(generateHeightField(64) { x, y -> 0.58f + (leatherHeight(x, y) - 0.5f) * 0.35f })

    terrainNormalTex = uploadNormalMap(generateHeightField(64, ::terrainHeight), strength = 2.6f)
    terrainRoughnessTex = uploadRoughnessMap(generateHeightField(64) { x, y -> 0.72f + (terrainHeight(x, y) - 0.5f) * 0.25f })
  }

  private fun coatHeight(u: Float, v: Float): Float {
    val a = u * Math.PI.toFloat() * 2f
    val b = v * Math.PI.toFloat() * 2f
    val strands = sin(a * 6f + sin(b * 3f) * 0.8f) * 0.25f +
      sin(b * 10f) * 0.12f +
      cos(a * 12f - b * 4f) * 0.08f
    return (0.5f + strands).coerceIn(0f, 1f)
  }

  private fun leatherHeight(u: Float, v: Float): Float {
    val a = u * Math.PI.toFloat() * 2f
    val b = v * Math.PI.toFloat() * 2f
    val quilt = kotlin.math.abs(sin(a * 4f)) * kotlin.math.abs(sin(b * 4f))
    val grain = sin(a * 17f + cos(b * 13f)) * 0.08f
    return (0.25f + quilt * 0.65f + grain).coerceIn(0f, 1f)
  }

  private fun terrainHeight(u: Float, v: Float): Float {
    val a = u * Math.PI.toFloat() * 2f
    val b = v * Math.PI.toFloat() * 2f
    val h = sin(a * 5f + b * 3f) * 0.20f +
      cos(a * 9f - b * 7f) * 0.15f +
      sin(a * 13f + b * 11f) * 0.09f
    return (0.5f + h).coerceIn(0f, 1f)
  }

  private fun generateHeightField(size: Int, fn: (Float, Float) -> Float): FloatArray {
    val out = FloatArray(size * size)
    for (y in 0 until size) {
      val v = y.toFloat() / size
      for (x in 0 until size) {
        val u = x.toFloat() / size
        out[y * size + x] = fn(u, v)
      }
    }
    return out
  }

  private fun uploadNormalMap(heights: FloatArray, strength: Float): Int {
    val size = sqrt(heights.size.toDouble()).toInt()
    val buf = ByteBuffer.allocateDirect(size * size * 4)
    for (y in 0 until size) {
      val ym = (y - 1 + size) % size
      val yp = (y + 1) % size
      for (x in 0 until size) {
        val xm = (x - 1 + size) % size
        val xp = (x + 1) % size
        val dx = (heights[y * size + xp] - heights[y * size + xm]) * strength
        val dy = (heights[yp * size + x] - heights[ym * size + x]) * strength
        val dz = 1.0f
        val inv = 1f / sqrt(dx * dx + dy * dy + dz * dz)
        val nx = (-dx * inv * 0.5f + 0.5f).coerceIn(0f, 1f)
        val ny = (-dy * inv * 0.5f + 0.5f).coerceIn(0f, 1f)
        val nz = (dz * inv * 0.5f + 0.5f).coerceIn(0f, 1f)
        buf.put((nx * 255f).toInt().toByte())
        buf.put((ny * 255f).toInt().toByte())
        buf.put((nz * 255f).toInt().toByte())
        buf.put(255.toByte())
      }
    }
    buf.position(0)
    return createTexture(size, size, buf)
  }

  private fun uploadRoughnessMap(values: FloatArray): Int {
    val size = sqrt(values.size.toDouble()).toInt()
    val buf = ByteBuffer.allocateDirect(size * size * 4)
    for (i in values.indices) {
      val g = (values[i].coerceIn(0.08f, 1.0f) * 255f).toInt().toByte()
      buf.put(g); buf.put(g); buf.put(g); buf.put(255.toByte())
    }
    buf.position(0)
    return createTexture(size, size, buf)
  }

  private fun createTexture(w: Int, h: Int, data: ByteBuffer): Int {
    val ids = IntArray(1)
    GLES20.glGenTextures(1, ids, 0)
    val id = ids[0]
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
    GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, data)
    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
    return id
  }

  fun dispose() {
    val ids = intArrayOf(
      coatNormalTex, coatRoughnessTex,
      leatherNormalTex, leatherRoughnessTex,
      terrainNormalTex, terrainRoughnessTex
    )
    GLES20.glDeleteTextures(ids.size, ids, 0)
  }
}
