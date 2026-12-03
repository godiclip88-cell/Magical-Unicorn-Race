package com.example.game.gl

import android.opengl.GLES20
import android.opengl.Matrix

class RenderContext(private val shader: ShaderProgram) {
  val vpMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)
  private val stack = Array(16) { FloatArray(16) }
  private var stackDepth = 0

  val posAttr = shader.attrib("aPosition")
  val normAttr = shader.attrib("aNormal")
  val colAttr = shader.attrib("aColor")

  private val uMVP = shader.uniform("uMVPMatrix")
  private val uModel = shader.uniform("uModelMatrix")
  private val uSunDir = shader.uniform("uSunDir")
  private val uTint = shader.uniform("uTintColor")
  private val uEmissive = shader.uniform("uEmissive")
  private val uFogColor = shader.uniform("uFogColor")
  private val uFogDensity = shader.uniform("uFogDensity")
  private val uCamPos = shader.uniform("uCameraPos")
  private val uAlpha = shader.uniform("uAlpha")

  fun beginFrame(
    vp: FloatArray,
    camX: Float, camY: Float, camZ: Float,
    fogColor: Int, fogDensity: Float
  ) {
    System.arraycopy(vp, 0, vpMatrix, 0, 16)
    shader.use()
    GLES20.glUniform3f(uSunDir, 0.45f, 0.85f, 0.32f)
    GLES20.glUniform3f(uCamPos, camX, camY, camZ)
    GLES20.glUniform3f(
      uFogColor,
      ((fogColor shr 16) and 0xFF) / 255f,
      ((fogColor shr 8) and 0xFF) / 255f,
      (fogColor and 0xFF) / 255f
    )
    GLES20.glUniform1f(uFogDensity, fogDensity)
    stackDepth = 0
    Matrix.setIdentityM(stack[0], 0)
  }

  fun current(): FloatArray = stack[stackDepth]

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

  fun draw(mesh: Mesh3D, colorHex: Int, emissiveHex: Int = 0, emissiveStrength: Float = 0f, alpha: Float = 1f) {
    val model = stack[stackDepth]
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
    GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)

    GLES20.glUniform3f(
      uTint,
      ((colorHex shr 16) and 0xFF) / 255f,
      ((colorHex shr 8) and 0xFF) / 255f,
      (colorHex and 0xFF) / 255f
    )
    if (emissiveStrength > 0f) {
      GLES20.glUniform3f(
        uEmissive,
        (((emissiveHex shr 16) and 0xFF) / 255f) * emissiveStrength,
        (((emissiveHex shr 8) and 0xFF) / 255f) * emissiveStrength,
        ((emissiveHex and 0xFF) / 255f) * emissiveStrength
      )
    } else {
      GLES20.glUniform3f(uEmissive, 0f, 0f, 0f)
    }
    GLES20.glUniform1f(uAlpha, alpha)
    mesh.draw(posAttr, normAttr, colAttr)
  }
}
