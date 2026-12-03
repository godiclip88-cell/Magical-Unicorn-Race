package com.example.game.gl

import android.opengl.GLES20

class ShaderProgram(vertexCode: String, fragmentCode: String) {
  val programId: Int

  init {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode)
    programId = GLES20.glCreateProgram()
    GLES20.glAttachShader(programId, vs)
    GLES20.glAttachShader(programId, fs)
    GLES20.glLinkProgram(programId)
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
  }

  private fun compileShader(type: Int, code: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, code)
    GLES20.glCompileShader(shader)
    return shader
  }

  fun use() {
    GLES20.glUseProgram(programId)
  }

  fun attrib(name: String): Int = GLES20.glGetAttribLocation(programId, name)
  fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

  fun dispose() {
    GLES20.glDeleteProgram(programId)
  }

  companion object {
    const val LIT_VERTEX = """
      uniform mat4 uMVPMatrix;
      uniform mat4 uModelMatrix;
      attribute vec3 aPosition;
      attribute vec3 aNormal;
      attribute vec3 aColor;
      varying vec3 vNormal;
      varying vec3 vWorldPos;
      varying vec3 vColor;
      void main() {
        vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
        vWorldPos = worldPos.xyz;
        vNormal = normalize(mat3(uModelMatrix) * aNormal);
        vColor = aColor;
        gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
      }
    """

    const val LIT_FRAGMENT = """
      precision mediump float;
      uniform vec3 uSunDir;
      uniform vec3 uTintColor;
      uniform vec3 uEmissive;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      uniform vec3 uCameraPos;
      uniform float uAlpha;
      varying vec3 vNormal;
      varying vec3 vWorldPos;
      varying vec3 vColor;
      void main() {
        vec3 n = normalize(vNormal);
        float diff = max(dot(n, normalize(uSunDir)), 0.0);
        float hemi = 0.5 + 0.5 * n.y;
        vec3 skyAmbient = mix(vec3(0.58, 0.44, 0.72), vec3(1.0, 0.94, 0.96), hemi);
        vec3 sunLight = vec3(1.0, 0.92, 0.76) * diff * 0.85;
        vec3 viewDir = normalize(uCameraPos - vWorldPos);
        vec3 halfDir = normalize(normalize(uSunDir) + viewDir);
        float spec = pow(max(dot(n, halfDir), 0.0), 24.0) * 0.25;

        vec3 baseCol = vColor * uTintColor;
        vec3 lit = baseCol * (skyAmbient * 0.78 + sunLight) + vec3(spec) + uEmissive;

        float dist = length(uCameraPos - vWorldPos);
        float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.5)), 0.0, 1.0);
        vec3 finalCol = mix(uFogColor, lit, fogFactor);
        gl_FragColor = vec4(finalCol, uAlpha);
      }
    """

    const val PARTICLE_VERTEX = """
      uniform mat4 uVPMatrix;
      uniform float uPointScale;
      attribute vec3 aPosition;
      attribute vec3 aColor;
      attribute float aSize;
      varying vec3 vColor;
      void main() {
        vColor = aColor;
        gl_Position = uVPMatrix * vec4(aPosition, 1.0);
        gl_PointSize = clamp(aSize * uPointScale / max(1.0, gl_Position.w), 3.0, 48.0);
      }
    """

    const val PARTICLE_FRAGMENT = """
      precision mediump float;
      varying vec3 vColor;
      void main() {
        vec2 c = gl_PointCoord - vec2(0.5);
        float r = length(c);
        if (r > 0.5) discard;
        float glow = smoothstep(0.5, 0.0, r);
        float star = max(0.0, 1.0 - abs(c.x) * 6.0) * max(0.0, 1.0 - abs(c.y) * 2.2)
                   + max(0.0, 1.0 - abs(c.y) * 6.0) * max(0.0, 1.0 - abs(c.x) * 2.2);
        float alpha = clamp(glow * 0.85 + star * 0.5, 0.0, 1.0);
        gl_FragColor = vec4(mix(vColor, vec3(1.0), glow * 0.45), alpha);
      }
    """
  }
}
