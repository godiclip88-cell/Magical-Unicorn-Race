package com.example.game.rig

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Bind-pose vertex data for CPU-side linear blend skinning (up to 4 bone influences per vertex).
 * Acts as a reliable OpenGL ES 2.0 fallback when GPU skinning uniform limits or driver quirks
 * make shader-based matrix palettes risky on low-end (~3 GB RAM) devices.
 */
class SkinnedVertexData(
  val bindPositions: FloatArray,   // 3 floats per vertex
  val bindNormals: FloatArray,     // 3 floats per vertex
  val colors: FloatArray,          // 3 floats per vertex (r, g, b)
  val boneIndices: IntArray,       // 4 bone indices per vertex
  val boneWeights: FloatArray,     // 4 normalized weights per vertex
  val vertexCount: Int
) {
  init {
    require(bindPositions.size == vertexCount * 3)
    require(bindNormals.size == vertexCount * 3)
    require(colors.size == vertexCount * 3)
    require(boneIndices.size == vertexCount * 4)
    require(boneWeights.size == vertexCount * 4)
    // Guarantee every vertex has normalized bone weights summing to 1.0
    for (v in 0 until vertexCount) {
      RigMath.normalizeWeights4(boneWeights, v * 4)
    }
  }
}

/**
 * Reusable CPU skinning output buffer outputting interleaved 9-float vertices
 * (x, y, z, nx, ny, nz, r, g, b) matching Mesh3D layout with zero per-frame allocations.
 */
class CpuSkinningBuffer(val data: SkinnedVertexData) {
  val interleaved: FloatArray = FloatArray(data.vertexCount * 9)
  val glBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(interleaved.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()

  private val tmpPos = FloatArray(3)
  private val tmpNorm = FloatArray(3)

  fun skin(pose: SkeletonPose) {
    val skinMats = pose.skinMatrices
    val boneCount = skinMats.size
    val pos = data.bindPositions
    val norm = data.bindNormals
    val col = data.colors
    val bIdx = data.boneIndices
    val bWgt = data.boneWeights
    val out = interleaved

    for (v in 0 until data.vertexCount) {
      val v3 = v * 3
      val v4 = v * 4
      val px = pos[v3]; val py = pos[v3 + 1]; val pz = pos[v3 + 2]
      val nx = norm[v3]; val ny = norm[v3 + 1]; val nz = norm[v3 + 2]

      var sx = 0f; var sy = 0f; var sz = 0f
      var snx = 0f; var sny = 0f; var snz = 0f

      for (k in 0 until 4) {
        val w = bWgt[v4 + k]
        if (w <= 1e-5f) continue
        val bi = bIdx[v4 + k]
        if (bi < 0 || bi >= boneCount) continue
        val m = skinMats[bi]
        RigMath.transformPoint(m, px, py, pz, tmpPos, 0)
        RigMath.transformDirection(m, nx, ny, nz, tmpNorm, 0)
        sx += tmpPos[0] * w; sy += tmpPos[1] * w; sz += tmpPos[2] * w
        snx += tmpNorm[0] * w; sny += tmpNorm[1] * w; snz += tmpNorm[2] * w
      }

      tmpNorm[0] = snx; tmpNorm[1] = sny; tmpNorm[2] = snz
      RigMath.normalizeVec3(tmpNorm, 0)

      val o = v * 9
      out[o] = sx; out[o + 1] = sy; out[o + 2] = sz
      out[o + 3] = tmpNorm[0]; out[o + 4] = tmpNorm[1]; out[o + 5] = tmpNorm[2]
      out[o + 6] = col[v3]; out[o + 7] = col[v3 + 1]; out[o + 8] = col[v3 + 2]
    }

    glBuffer.position(0)
    glBuffer.put(out)
    glBuffer.position(0)
  }
}
