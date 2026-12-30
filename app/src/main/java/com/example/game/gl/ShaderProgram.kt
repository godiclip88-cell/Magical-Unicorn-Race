package com.example.game.gl

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(vertexCode: String, fragmentCode: String, val debugName: String = "shader") {
  val programId: Int
  val isValid: Boolean
  val errorLog: String

  private val attribCache = HashMap<String, Int>(8)
  private val uniformCache = HashMap<String, Int>(16)

  init {
    val logBuilder = StringBuilder()
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode, logBuilder)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode, logBuilder)

    if (vs == 0 || fs == 0) {
      if (vs != 0) GLES20.glDeleteShader(vs)
      if (fs != 0) GLES20.glDeleteShader(fs)
      programId = 0
      isValid = false
      errorLog = logBuilder.toString()
      Log.e(TAG, "Shader '$debugName' compilation failed:\n$errorLog")
    } else {
      val prog = GLES20.glCreateProgram()
      if (prog == 0) {
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        programId = 0
        isValid = false
        errorLog = "glCreateProgram returned 0"
        Log.e(TAG, "Shader '$debugName' creation failed: $errorLog")
      } else {
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        if (linkStatus[0] == GLES20.GL_FALSE) {
          val info = GLES20.glGetProgramInfoLog(prog).orEmpty()
          logBuilder.append("Link error: ").append(info)
          GLES20.glDeleteProgram(prog)
          programId = 0
          isValid = false
          errorLog = logBuilder.toString()
          Log.e(TAG, "Shader '$debugName' link failed:\n$errorLog")
        } else {
          programId = prog
          isValid = true
          errorLog = ""
        }
      }
    }
  }

  private fun compileShader(type: Int, code: String, logBuilder: StringBuilder): Int {
    val shader = GLES20.glCreateShader(type)
    if (shader == 0) {
      logBuilder.append("glCreateShader($type) returned 0\n")
      return 0
    }
    GLES20.glShaderSource(shader, code)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    if (compiled[0] == GLES20.GL_FALSE) {
      val kind = if (type == GLES20.GL_VERTEX_SHADER) "VERTEX" else "FRAGMENT"
      val info = GLES20.glGetShaderInfoLog(shader).orEmpty()
      logBuilder.append(kind).append(" compile error: ").append(info).append('\n')
      GLES20.glDeleteShader(shader)
      return 0
    }
    return shader
  }

  fun bind(): Boolean {
    if (!isValid || programId == 0) {
      GLES20.glUseProgram(0)
      return false
    }
    GLES20.glUseProgram(programId)
    return true
  }

  fun use() {
    bind()
  }

  fun attrib(name: String): Int {
    if (!isValid || programId == 0) return -1
    val cached = attribCache[name]
    if (cached != null) return cached
    val loc = GLES20.glGetAttribLocation(programId, name)
    attribCache[name] = loc
    return loc
  }

  fun uniform(name: String): Int {
    if (!isValid || programId == 0) return -1
    val cached = uniformCache[name]
    if (cached != null) return cached
    val loc = GLES20.glGetUniformLocation(programId, name)
    uniformCache[name] = loc
    return loc
  }

  fun dispose() {
    attribCache.clear()
    uniformCache.clear()
    if (programId != 0) {
      GLES20.glDeleteProgram(programId)
    }
  }

  companion object {
    private const val TAG = "ShaderProgram"

    const val LIT_VERTEX = """
      uniform mat4 uMVPMatrix;
      uniform mat4 uModelMatrix;
      attribute vec3 aPosition;
      attribute vec3 aNormal;
      attribute vec3 aColor;
      varying vec3 vNormal;
      varying vec3 vWorldPos;
      varying vec3 vLocalPos;
      varying vec3 vColor;
      void main() {
        vLocalPos = aPosition;
        vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
        vWorldPos = worldPos.xyz;
        vNormal = normalize(mat3(uModelMatrix) * aNormal);
        vColor = aColor;
        gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
      }
    """

    /**
     * PBR-inspired fantasy shader featuring:
     * - Procedural tangent-space normal map perturbation (coat, leather, terrain)
     * - Procedural roughness map sampling & microfacet-style specular highlight
     * - Fresnel rim lighting for dreamy sunset silhouettes
     * - Hemisphere ambient + directional warm sunlight + fantasy color grading
     * - Exponential atmospheric distance fog
     */
    const val LIT_FRAGMENT = """
      #ifdef GL_FRAGMENT_PRECISION_HIGH
      precision highp float;
      #else
      precision mediump float;
      #endif
      uniform vec3 uSunDir;
      uniform vec3 uSunColor;
      uniform vec3 uTintColor;
      uniform vec3 uEmissive;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      uniform vec3 uCameraPos;
      uniform float uAlpha;
      uniform sampler2D uNormalMap;
      uniform sampler2D uRoughnessMap;
      uniform float uNormalStrength;
      uniform float uRoughness;
      uniform float uMetalness;
      uniform float uTexScale;
      uniform vec3 uRimColor;
      uniform float uRimStrength;
      uniform float uUseWorldUV;
      uniform vec3 uAmbientLow;
      uniform vec3 uAmbientHigh;
      uniform float uSaturation;
      uniform float uWarmth;
      varying vec3 vNormal;
      varying vec3 vWorldPos;
      varying vec3 vLocalPos;
      varying vec3 vColor;
      void main() {
        vec3 baseN = normalize(vNormal);
        vec3 viewDir = normalize(uCameraPos - vWorldPos);

        // Select world-space UV for tracks/ground or object-space UV for unicorns/riders
        vec2 uv = (uUseWorldUV > 0.5)
          ? vWorldPos.xz * uTexScale
          : (vLocalPos.xy + vec2(vLocalPos.z * 0.65, vLocalPos.z * 0.35)) * uTexScale;

        // Sample procedural normal & roughness maps
        vec3 mapN = texture2D(uNormalMap, uv).rgb * 2.0 - 1.0;
        vec3 upRef = (abs(baseN.y) < 0.92) ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
        vec3 tangent = normalize(cross(upRef, baseN));
        vec3 bitangent = cross(baseN, tangent);
        vec3 n = normalize(baseN + (tangent * mapN.x + bitangent * mapN.y) * uNormalStrength);

        float mapRough = texture2D(uRoughnessMap, uv).r;
        float rough = clamp(uRoughness * 0.65 + mapRough * 0.35, 0.08, 1.0);
        float gloss = 1.0 - rough;

        vec3 sun = normalize(uSunDir);
        float ndotl = max(dot(n, sun), 0.0);
        float wrapDiff = max((dot(n, sun) + 0.25) / 1.25, 0.0);
        float hemi = 0.5 + 0.5 * n.y;
        vec3 skyAmbient = mix(uAmbientLow, uAmbientHigh, hemi);
        vec3 sunLight = uSunColor * (mix(wrapDiff, ndotl, 0.55)) * 0.92;

        // Specular (GGX-inspired tight lobe controlled by roughness & metalness)
        vec3 halfDir = normalize(sun + viewDir);
        float ndoth = max(dot(n, halfDir), 0.0);
        float specPow = mix(6.0, 68.0, gloss * gloss);
        float specIntensity = mix(0.08, 0.65, gloss) * (1.0 + uMetalness * 1.15);
        vec3 baseCol = vColor * uTintColor;
        vec3 specTint = mix(uSunColor, baseCol, uMetalness);
        vec3 spec = specTint * pow(ndoth, specPow) * specIntensity * (0.25 + 0.75 * ndotl);

        // Fresnel Rim Light for princess/sunset silhouette glow
        float ndotv = max(dot(n, viewDir), 0.0);
        float rim = pow(1.0 - ndotv, 2.8) * uRimStrength;
        vec3 rimLight = uRimColor * rim;

        vec3 diffuseCol = baseCol * (1.0 - uMetalness * 0.35);
        vec3 lit = diffuseCol * (skyAmbient * 0.78 + sunLight) + spec + rimLight + uEmissive;

        // Atmospheric distance fog
        float dist = length(uCameraPos - vWorldPos);
        float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.48)), 0.0, 1.0);
        vec3 finalCol = mix(uFogColor, lit, fogFactor);

        // Environment-specific dreamy color grading (saturation & warm/cool balance)
        float luma = dot(finalCol, vec3(0.299, 0.587, 0.114));
        vec3 graded = mix(vec3(luma), finalCol, uSaturation);
        graded *= vec3(1.0 + uWarmth * 0.45, 1.0 + uWarmth * 0.10, 1.0 - uWarmth * 0.45);
        graded *= mix(vec3(1.02, 0.98, 1.04), vec3(1.04, 1.01, 0.97), clamp(luma, 0.0, 1.0));
        gl_FragColor = vec4(clamp(graded, 0.0, 1.0), uAlpha);
      }
    """

    const val SHADOW_VERTEX = """
      uniform mat4 uMVPMatrix;
      attribute vec3 aPosition;
      varying vec2 vUV;
      void main() {
        vUV = aPosition.xz * 2.0;
        gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
      }
    """

    const val SHADOW_FRAGMENT = """
      precision mediump float;
      uniform float uAlpha;
      varying vec2 vUV;
      void main() {
        float r = length(vUV);
        if (r > 1.0) discard;
        float softness = pow(1.0 - r, 1.85);
        gl_FragColor = vec4(0.18, 0.09, 0.28, softness * uAlpha);
      }
    """

    const val VOLUMETRIC_VERTEX = """
      uniform mat4 uMVPMatrix;
      attribute vec3 aPosition;
      varying float vHeight;
      varying float vSide;
      void main() {
        vHeight = clamp(aPosition.y + 0.5, 0.0, 1.0);
        vSide = abs(aPosition.x) * 2.0;
        gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
      }
    """

    const val VOLUMETRIC_FRAGMENT = """
      precision mediump float;
      uniform vec3 uColor;
      uniform float uAlpha;
      varying float vHeight;
      varying float vSide;
      void main() {
        float vertFade = smoothstep(0.0, 0.25, vHeight) * smoothstep(1.0, 0.15, vHeight);
        float edgeFade = pow(max(0.0, 1.0 - vSide), 1.6);
        gl_FragColor = vec4(uColor, vertFade * edgeFade * uAlpha);
      }
    """

    const val POSTFX_VERTEX = """
      attribute vec2 aPos;
      varying vec2 vUV;
      void main() {
        vUV = aPos * 0.5 + 0.5;
        gl_Position = vec4(aPos, 0.0, 1.0);
      }
    """

    /**
     * Screen-space post-processing overlay pass:
     * - Depth-of-field dreamy edge softening & bokeh warmth in menus/studio/victory
     * - Radial motion-blur speed streaks during high-speed racing, boost, and flight
     * - Subtle fantasy pastel bloom vignette
     */
    const val POSTFX_FRAGMENT = """
      precision mediump float;
      uniform float uTime;
      uniform float uBoostIntensity;
      uniform float uDofIntensity;
      uniform float uFlightIntensity;
      uniform vec3 uTintColor;
      varying vec2 vUV;
      void main() {
        vec2 c = vUV - vec2(0.5);
        float r = length(c * vec2(1.0, 1.12));
        float angle = atan(c.y, c.x);

        // Motion-blur radial speed streaks during boost / flight
        float streakNoise = sin(angle * 28.0 + uTime * 2.5) * 0.5 + 0.5;
        float streakMask = pow(smoothstep(0.28, 0.72, r), 1.5);
        float streaks = pow(streakNoise, 6.0) * streakMask * (uBoostIntensity * 0.42 + uFlightIntensity * 0.35);

        // Soft Depth-of-Field edge blur veil (menus, Character Studio, finish ceremony)
        float dofEdge = smoothstep(0.30, 0.80, r) * uDofIntensity;
        vec3 dofColor = mix(vec3(1.0, 0.90, 0.96), uTintColor, 0.35);

        // Warm royal sunset edge glow during high speed
        vec3 streakCol = mix(vec3(1.0, 0.92, 0.68), vec3(0.75, 0.92, 1.0), uFlightIntensity);
        vec3 outCol = mix(dofColor, streakCol, clamp(streaks * 3.0, 0.0, 1.0));
        float outAlpha = clamp(dofEdge * 0.24 + streaks, 0.0, 0.46);
        gl_FragColor = vec4(outCol, outAlpha);
      }
    """

    const val PARTICLE_VERTEX = """
      uniform mat4 uVPMatrix;
      uniform float uPointScale;
      attribute vec3 aPosition;
      attribute vec3 aColor;
      attribute float aSize;
      attribute float aStyle;
      varying vec3 vColor;
      varying float vStyle;
      void main() {
        vColor = aColor;
        vStyle = aStyle;
        gl_Position = uVPMatrix * vec4(aPosition, 1.0);
        gl_PointSize = clamp(aSize * uPointScale / max(1.0, gl_Position.w), 3.0, 56.0);
      }
    """

    const val PARTICLE_FRAGMENT = """
      precision mediump float;
      varying vec3 vColor;
      varying float vStyle;
      void main() {
        vec2 c = gl_PointCoord - vec2(0.5);
        float r = length(c);
        if (r > 0.5) discard;
        if (vStyle > 1.5) {
          // Soft hoof dust puff
          float puff = pow(smoothstep(0.5, 0.0, r), 1.4);
          gl_FragColor = vec4(vColor, puff * 0.42);
        } else if (vStyle > 0.5) {
          // Floating flower petal / snow flake
          float oval = length(vec2(c.x * 1.45, c.y));
          if (oval > 0.48) discard;
          float soft = smoothstep(0.48, 0.08, oval);
          gl_FragColor = vec4(mix(vColor, vec3(1.0), 0.25), soft * 0.85);
        } else {
          // Star sparkle
          float glow = smoothstep(0.5, 0.0, r);
          float star = max(0.0, 1.0 - abs(c.x) * 6.0) * max(0.0, 1.0 - abs(c.y) * 2.2)
                     + max(0.0, 1.0 - abs(c.y) * 6.0) * max(0.0, 1.0 - abs(c.x) * 2.2);
          float alpha = clamp(glow * 0.85 + star * 0.52, 0.0, 1.0);
          gl_FragColor = vec4(mix(vColor, vec3(1.0), glow * 0.45), alpha);
        }
      }
    """
  }
}
