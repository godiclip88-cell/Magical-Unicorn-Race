package com.example.game.gl

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.game.rig.CpuSkinningBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

enum class MaterialKind(
  val normalStrength: Float,
  val roughness: Float,
  val metalness: Float,
  val texScale: Float,
  val useWorldUV: Boolean
) {
  COAT(0.28f, 0.52f, 0.04f, 2.2f, false),
  MANE(0.32f, 0.36f, 0.08f, 3.4f, false),
  LEATHER(0.46f, 0.58f, 0.06f, 3.2f, false),
  GOLD(0.22f, 0.22f, 0.88f, 2.8f, false),
  CRYSTAL(0.35f, 0.14f, 0.32f, 2.0f, false),
  TERRAIN(0.42f, 0.78f, 0.02f, 0.08f, true),
  SKY(0.0f, 1.0f, 0.0f, 0.02f, true)
}

class RenderContext(
  private val shader: ShaderProgram,
  private val shadowShader: ShaderProgram,
  private val volumetricShader: ShaderProgram,
  private val textures: ProceduralTextures
) {
  val vpMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)
  private val scratchMatrix = FloatArray(16)
  private val stack = Array(20) { FloatArray(16) }
  private var stackDepth = 0

  val posAttr = shader.attrib("aPosition")
  val normAttr = shader.attrib("aNormal")
  val colAttr = shader.attrib("aColor")

  private val uMVP = shader.uniform("uMVPMatrix")
  private val uModel = shader.uniform("uModelMatrix")
  private val uSunDir = shader.uniform("uSunDir")
  private val uSunColor = shader.uniform("uSunColor")
  private val uTint = shader.uniform("uTintColor")
  private val uEmissive = shader.uniform("uEmissive")
  private val uFogColor = shader.uniform("uFogColor")
  private val uFogDensity = shader.uniform("uFogDensity")
  private val uCamPos = shader.uniform("uCameraPos")
  private val uAlpha = shader.uniform("uAlpha")
  private val uNormalMap = shader.uniform("uNormalMap")
  private val uRoughnessMap = shader.uniform("uRoughnessMap")
  private val uNormalStrength = shader.uniform("uNormalStrength")
  private val uRoughness = shader.uniform("uRoughness")
  private val uMetalness = shader.uniform("uMetalness")
  private val uTexScale = shader.uniform("uTexScale")
  private val uRimColor = shader.uniform("uRimColor")
  private val uRimStrength = shader.uniform("uRimStrength")
  private val uUseWorldUV = shader.uniform("uUseWorldUV")
  private val uAmbientLow = shader.uniform("uAmbientLow")
  private val uAmbientHigh = shader.uniform("uAmbientHigh")
  private val uSaturation = shader.uniform("uSaturation")
  private val uWarmth = shader.uniform("uWarmth")

  private val shadowPosAttr = shadowShader.attrib("aPosition")
  private val shadowUMVP = shadowShader.uniform("uMVPMatrix")
  private val shadowUAlpha = shadowShader.uniform("uAlpha")

  private val volPosAttr = volumetricShader.attrib("aPosition")
  private val volUMVP = volumetricShader.uniform("uMVPMatrix")
  private val volUColor = volumetricShader.uniform("uColor")
  private val volUAlpha = volumetricShader.uniform("uAlpha")

  private var activeMaterial: MaterialKind? = null

  private val quadBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(6 * 3 * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(
        floatArrayOf(
          -0.5f, 0f, -0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f,
          -0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f
        )
      )
      position(0)
    }

  private val shaftBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(6 * 3 * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(
        floatArrayOf(
          -0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.3f, 0.5f, 0f,
          -0.5f, -0.5f, 0f, 0.3f, 0.5f, 0f, -0.3f, 0.5f, 0f
        )
      )
      position(0)
    }

  var shadowsEnabled = true

  fun beginFrame(
    vp: FloatArray,
    camX: Float, camY: Float, camZ: Float,
    fogColor: Int, fogDensity: Float,
    sunColor: Int = 0xFFFFE7B8.toInt(),
    rimColor: Int = 0xFFFFD6EC.toInt(),
    sunDirX: Float = 0.48f, sunDirY: Float = 0.78f, sunDirZ: Float = 0.38f,
    ambientLowColor: Int = 0xFF8F6EB8.toInt(),
    ambientHighColor: Int = 0xFFFFF2F7.toInt(),
    rimStrength: Float = 0.42f,
    saturation: Float = 1.10f,
    warmth: Float = 0.0f
  ) {
    System.arraycopy(vp, 0, vpMatrix, 0, 16)
    activeMaterial = null
    stackDepth = 0
    Matrix.setIdentityM(stack[0], 0)
    if (!shader.bind()) return

    if (uSunDir >= 0) GLES20.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
    if (uSunColor >= 0) GLES20.glUniform3f(uSunColor, r(sunColor), g(sunColor), b(sunColor))
    if (uAmbientLow >= 0) GLES20.glUniform3f(uAmbientLow, r(ambientLowColor), g(ambientLowColor), b(ambientLowColor))
    if (uAmbientHigh >= 0) GLES20.glUniform3f(uAmbientHigh, r(ambientHighColor), g(ambientHighColor), b(ambientHighColor))
    if (uRimColor >= 0) GLES20.glUniform3f(uRimColor, r(rimColor), g(rimColor), b(rimColor))
    if (uRimStrength >= 0) GLES20.glUniform1f(uRimStrength, rimStrength)
    if (uSaturation >= 0) GLES20.glUniform1f(uSaturation, saturation)
    if (uWarmth >= 0) GLES20.glUniform1f(uWarmth, warmth)
    if (uCamPos >= 0) GLES20.glUniform3f(uCamPos, camX, camY, camZ)
    if (uFogColor >= 0) GLES20.glUniform3f(uFogColor, r(fogColor), g(fogColor), b(fogColor))
    if (uFogDensity >= 0) GLES20.glUniform1f(uFogDensity, fogDensity)
    if (uNormalMap >= 0) GLES20.glUniform1i(uNormalMap, 0)
    if (uRoughnessMap >= 0) GLES20.glUniform1i(uRoughnessMap, 1)
  }

  private fun bindMaterial(kind: MaterialKind) {
    if (activeMaterial == kind) return
    activeMaterial = kind
    val (nTex, rTex) = when (kind) {
      MaterialKind.LEATHER -> textures.leatherNormalTex to textures.leatherRoughnessTex
      MaterialKind.TERRAIN -> textures.terrainNormalTex to textures.terrainRoughnessTex
      else -> textures.coatNormalTex to textures.coatRoughnessTex
    }
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, nTex)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, rTex)

    GLES20.glUniform1f(uNormalStrength, kind.normalStrength)
    GLES20.glUniform1f(uRoughness, kind.roughness)
    GLES20.glUniform1f(uMetalness, kind.metalness)
    GLES20.glUniform1f(uTexScale, kind.texScale)
    GLES20.glUniform1f(uUseWorldUV, if (kind.useWorldUV) 1f else 0f)
  }

  fun push(): FloatArray {
    if (stackDepth < stack.lastIndex) {
      System.arraycopy(stack[stackDepth], 0, stack[stackDepth + 1], 0, 16)
      stackDepth++
    }
    return stack[stackDepth]
  }

  fun pop() {
    if (stackDepth > 0) stackDepth--
  }

  fun translate(x: Float, y: Float, z: Float) {
    Matrix.translateM(stack[stackDepth], 0, x, y, z)
  }

  fun rotateX(deg: Float) {
    Matrix.rotateM(stack[stackDepth], 0, deg, 1f, 0f, 0f)
  }

  fun rotateY(deg: Float) {
    Matrix.rotateM(stack[stackDepth], 0, deg, 0f, 1f, 0f)
  }

  fun rotateZ(deg: Float) {
    Matrix.rotateM(stack[stackDepth], 0, deg, 0f, 0f, 1f)
  }

  fun scale(sx: Float, sy: Float, sz: Float) {
    Matrix.scaleM(stack[stackDepth], 0, sx, sy, sz)
  }

  /**
   * Post-multiplies the current model matrix by a column-major 4x4 bone transform
   * without heap allocation.
   */
  fun multiplyMatrix(m: FloatArray) {
    Matrix.multiplyMM(scratchMatrix, 0, stack[stackDepth], 0, m, 0)
    System.arraycopy(scratchMatrix, 0, stack[stackDepth], 0, 16)
  }

  /**
   * Draws an interleaved 9-float CPU-skinned vertex buffer via OpenGL ES 2.0.
   * Supports optional GL_UNSIGNED_SHORT index buffer.
   */
  fun drawSkinned(
    skinBuffer: CpuSkinningBuffer,
    indexBuffer: ShortBuffer?,
    indexCount: Int,
    colorHex: Int,
    emissiveHex: Int = 0,
    emissiveStrength: Float = 0f,
    alpha: Float = 1f,
    material: MaterialKind = MaterialKind.COAT
  ) {
    if (!shader.isValid || posAttr < 0 || skinBuffer.data.vertexCount <= 0) return
    bindMaterial(material)
    val model = stack[stackDepth]
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
    if (uMVP >= 0) GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
    if (uModel >= 0) GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
    if (uTint >= 0) GLES20.glUniform3f(uTint, r(colorHex), g(colorHex), b(colorHex))
    if (uEmissive >= 0) {
      if (emissiveStrength > 0f) {
        GLES20.glUniform3f(
          uEmissive,
          r(emissiveHex) * emissiveStrength,
          g(emissiveHex) * emissiveStrength,
          b(emissiveHex) * emissiveStrength
        )
      } else {
        GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      }
    }
    if (uAlpha >= 0) GLES20.glUniform1f(uAlpha, alpha)

    val buf = skinBuffer.glBuffer
    val stride = Mesh3D.STRIDE_BYTES
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    buf.position(0)
    GLES20.glEnableVertexAttribArray(posAttr)
    GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, stride, buf)
    if (normAttr >= 0) {
      buf.position(3)
      GLES20.glEnableVertexAttribArray(normAttr)
      GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, stride, buf)
    }
    if (colAttr >= 0) {
      buf.position(6)
      GLES20.glEnableVertexAttribArray(colAttr)
      GLES20.glVertexAttribPointer(colAttr, 3, GLES20.GL_FLOAT, false, stride, buf)
    }
    if (indexBuffer != null && indexCount > 0) {
      indexBuffer.position(0)
      GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    } else {
      GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skinBuffer.data.vertexCount)
    }
  }

  fun draw(
    mesh: Mesh3D,
    colorHex: Int,
    emissiveHex: Int = 0,
    emissiveStrength: Float = 0f,
    alpha: Float = 1f,
    material: MaterialKind = MaterialKind.COAT
  ) {
    if (!shader.isValid) return
    bindMaterial(material)
    val model = stack[stackDepth]
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
    if (uMVP >= 0) GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
    if (uModel >= 0) GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)

    if (uTint >= 0) GLES20.glUniform3f(uTint, r(colorHex), g(colorHex), b(colorHex))
    if (uEmissive >= 0) {
      if (emissiveStrength > 0f) {
        GLES20.glUniform3f(uEmissive, r(emissiveHex) * emissiveStrength, g(emissiveHex) * emissiveStrength, b(emissiveHex) * emissiveStrength)
      } else {
        GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
      }
    }
    if (uAlpha >= 0) GLES20.glUniform1f(uAlpha, alpha)
    mesh.draw(posAttr, normAttr, colAttr)
  }

  fun drawShadowDisc(x: Float, y: Float, z: Float, scaleX: Float, scaleZ: Float, alpha: Float = 0.42f) {
    if (!shadowsEnabled || !shadowShader.isValid || shadowPosAttr < 0) return
    Matrix.setIdentityM(scratchMatrix, 0)
    Matrix.translateM(scratchMatrix, 0, x, y + 0.05f, z)
    Matrix.scaleM(scratchMatrix, 0, scaleX, 1f, scaleZ)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, scratchMatrix, 0)

    if (!shadowShader.bind()) return
    if (shadowUMVP >= 0) GLES20.glUniformMatrix4fv(shadowUMVP, 1, false, mvpMatrix, 0)
    if (shadowUAlpha >= 0) GLES20.glUniform1f(shadowUAlpha, alpha)
    quadBuffer.position(0)
    GLES20.glDepthMask(false)
    GLES20.glEnableVertexAttribArray(shadowPosAttr)
    GLES20.glVertexAttribPointer(shadowPosAttr, 3, GLES20.GL_FLOAT, false, 0, quadBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    GLES20.glDepthMask(true)

    shader.bind()
    activeMaterial = null
  }

  fun drawVolumetricBeam(
    x: Float, y: Float, z: Float,
    yawDeg: Float, tiltDeg: Float,
    width: Float, height: Float,
    colorHex: Int, alpha: Float
  ) {
    if (!volumetricShader.isValid || volPosAttr < 0) return
    Matrix.setIdentityM(scratchMatrix, 0)
    Matrix.translateM(scratchMatrix, 0, x, y, z)
    Matrix.rotateM(scratchMatrix, 0, yawDeg, 0f, 1f, 0f)
    Matrix.rotateM(scratchMatrix, 0, tiltDeg, 0f, 0f, 1f)
    Matrix.scaleM(scratchMatrix, 0, width, height, 1f)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, scratchMatrix, 0)

    if (!volumetricShader.bind()) return
    if (volUMVP >= 0) GLES20.glUniformMatrix4fv(volUMVP, 1, false, mvpMatrix, 0)
    if (volUColor >= 0) GLES20.glUniform3f(volUColor, r(colorHex), g(colorHex), b(colorHex))
    if (volUAlpha >= 0) GLES20.glUniform1f(volUAlpha, alpha)

    shaftBuffer.position(0)
    GLES20.glDepthMask(false)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
    GLES20.glEnableVertexAttribArray(volPosAttr)
    GLES20.glVertexAttribPointer(volPosAttr, 3, GLES20.GL_FLOAT, false, 0, shaftBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    GLES20.glDepthMask(true)

    shader.bind()
    activeMaterial = null
  }

  private fun r(hex: Int): Float = ((hex shr 16) and 0xFF) / 255f
  private fun g(hex: Int): Float = ((hex shr 8) and 0xFF) / 255f
  private fun b(hex: Int): Float = (hex and 0xFF) / 255f
}
