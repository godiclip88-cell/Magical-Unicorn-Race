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
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
    val linkLog = GLES20.glGetProgramInfoLog(programId)
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
    if (linkStatus[0] == 0) {
      GLES20.glDeleteProgram(programId)
      throw IllegalStateException("Shader program link failed: $linkLog")
    }
  }

  private fun compileShader(type: Int, code: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, code)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    val log = GLES20.glGetShaderInfoLog(shader)
    if (status[0] == 0) {
      GLES20.glDeleteShader(shader)
      throw IllegalStateException("Shader compilation failed: $log")
    }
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

      // ACES approximation keeps highlights controlled instead of clipping to white.
      vec3 acesToneMap(vec3 x) {
        const float a = 2.51;
        const float b = 0.03;
        const float c = 2.43;
        const float d = 0.59;
        const float e = 0.14;
        return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
      }

      void main() {
        vec3 n = normalize(vNormal);
        vec3 lightDir = normalize(uSunDir);
        vec3 viewDir = normalize(uCameraPos - vWorldPos);
        vec3 halfDir = normalize(lightDir + viewDir);

        float ndl = max(dot(n, lightDir), 0.0);
        float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);

        // More neutral daylight and restrained sky fill for a natural look.
        vec3 skyAmbient = mix(vec3(0.34, 0.37, 0.42), vec3(0.78, 0.84, 0.91), hemi);
        vec3 sunLight = vec3(1.0, 0.96, 0.88) * ndl * 1.05;

        // Approximate a moderately rough dielectric surface until material maps are available.
        float roughness = 0.48;
        float specPower = mix(72.0, 12.0, roughness);
        float spec = pow(max(dot(n, halfDir), 0.0), specPower) * (1.0 - roughness) * 0.20;

        // Subtle Fresnel rim light. It separates silhouettes without a cartoon outline.
        float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0);
        vec3 rimLight = vec3(0.78, 0.84, 0.92) * fresnel * 0.16;

        vec3 baseCol = max(vColor * uTintColor, vec3(0.0));
        vec3 lit = baseCol * (skyAmbient * 0.72 + sunLight) +
                   vec3(spec) + rimLight + uEmissive;

        float dist = length(uCameraPos - vWorldPos);
        float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.5)), 0.0, 1.0);
        vec3 fogged = mix(uFogColor, lit, fogFactor);

        // Gentle saturation restraint prevents candy-like oversaturation.
        float luminance = dot(fogged, vec3(0.2126, 0.7152, 0.0722));
        vec3 restrained = mix(vec3(luminance), fogged, 0.88);
        vec3 mapped = acesToneMap(max(restrained, vec3(0.0)));

        // Convert linear lighting to display gamma.
        vec3 displayColor = pow(mapped, vec3(1.0 / 2.2));
        gl_FragColor = vec4(displayColor, uAlpha);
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
