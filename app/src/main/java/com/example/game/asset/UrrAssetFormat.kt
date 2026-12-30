package com.example.game.asset

import com.example.game.rig.BoneDef
import com.example.game.rig.BoneTransform
import com.example.game.rig.RigMath
import com.example.game.rig.Skeleton
import com.example.game.rig.SkinnedVertexData
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Compact little-endian binary asset container (`.urr` — Unicorn Royal Racing Asset v1)
 * designed for fast, zero-dependency, OpenGL ES 2.0-safe loading on ~3 GB RAM devices.
 *
 * All multi-byte numbers are stored in little-endian order.
 * Pure Kotlin/JVM implementation so unit tests can round-trip encode, decode, and reject
 * malformed/truncated assets off-device.
 */
object UrrAssetFormat {
  val MAGIC: ByteArray = byteArrayOf('U'.code.toByte(), 'R'.code.toByte(), 'R'.code.toByte(), '1'.code.toByte())
  const val VERSION: Int = 1
  const val MAX_VERTICES_ES2: Int = 65535
  const val MAX_BONES: Int = 64
  const val MAX_INDICES: Int = 196605 // 65535 triangles max guard
  const val WEIGHT_SUM_EPSILON: Float = 0.05f

  data class UrrHeader(
    val magic: String,
    val version: Int,
    val vertexCount: Int,
    val indexCount: Int,
    val boneCount: Int,
    val materialCount: Int,
    val flags: Int = 0
  )

  data class UrrBounds(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
  ) {
    fun isValid(): Boolean {
      val finite = minX.isFinite() && minY.isFinite() && minZ.isFinite() &&
        maxX.isFinite() && maxY.isFinite() && maxZ.isFinite()
      return finite && minX <= maxX && minY <= maxY && minZ <= maxZ
    }
  }

  data class UrrMaterial(
    val name: String,
    val baseColorHex: Int,
    val roughness: Float,
    val metalness: Float,
    val materialKindIndex: Int
  )

  data class UrrBone(
    val index: Int,
    val name: String,
    val parentIndex: Int,
    val tx: Float,
    val ty: Float,
    val tz: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val sx: Float = 1f,
    val sy: Float = 1f,
    val sz: Float = 1f
  ) {
    fun toBoneDef(): BoneDef = BoneDef(
      index = index,
      name = name,
      parentIndex = parentIndex,
      bindLocal = BoneTransform(tx, ty, tz, rx, ry, rz, sx, sy, sz)
    )
  }

  class UrrMesh(
    val positions: FloatArray,   // vertexCount * 3
    val normals: FloatArray,     // vertexCount * 3
    val colors: FloatArray,      // vertexCount * 3
    val boneIndices: IntArray,   // vertexCount * 4 (stored as uint16 on disk)
    val boneWeights: FloatArray, // vertexCount * 4
    val indices: ShortArray,     // indexCount (GL_UNSIGNED_SHORT)
    val vertexCount: Int
  ) {
    fun toSkinnedVertexData(): SkinnedVertexData = SkinnedVertexData(
      bindPositions = positions.copyOf(),
      bindNormals = normals.copyOf(),
      colors = colors.copyOf(),
      boneIndices = boneIndices.copyOf(),
      boneWeights = boneWeights.copyOf(),
      vertexCount = vertexCount
    )
  }

  class UrrAsset(
    val header: UrrHeader,
    val bounds: UrrBounds,
    val materials: List<UrrMaterial>,
    val bones: List<UrrBone>,
    val mesh: UrrMesh
  ) {
    fun toSkeleton(skeletonName: String): Skeleton =
      Skeleton(skeletonName, bones.map { it.toBoneDef() })
  }

  sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()
  }

  /**
   * Strictly validates header limits, finite bounds, bone hierarchy topological order,
   * ES 2.0 unsigned-short index bounds, and bone weight normalization.
   */
  fun validate(asset: UrrAsset): ValidationResult {
    val h = asset.header
    if (h.magic != "URR1") return ValidationResult.Invalid("Invalid magic '${h.magic}' (expected 'URR1')")
    if (h.version != VERSION) return ValidationResult.Invalid("Unsupported version ${h.version} (expected $VERSION)")
    if (h.vertexCount <= 0 || h.vertexCount > MAX_VERTICES_ES2) {
      return ValidationResult.Invalid("vertexCount ${h.vertexCount} outside ES 2.0 range 1..$MAX_VERTICES_ES2")
    }
    if (h.indexCount <= 0 || h.indexCount > MAX_INDICES || h.indexCount % 3 != 0) {
      return ValidationResult.Invalid("indexCount ${h.indexCount} invalid or not divisible by 3")
    }
    if (h.boneCount <= 0 || h.boneCount > MAX_BONES) {
      return ValidationResult.Invalid("boneCount ${h.boneCount} outside range 1..$MAX_BONES")
    }
    if (h.materialCount < 0 || h.materialCount != asset.materials.size) {
      return ValidationResult.Invalid("materialCount mismatch: header=${h.materialCount}, actual=${asset.materials.size}")
    }
    if (!asset.bounds.isValid()) {
      return ValidationResult.Invalid("Bounding box contains non-finite or inverted coordinates")
    }
    if (asset.bones.size != h.boneCount) {
      return ValidationResult.Invalid("bones size ${asset.bones.size} != header boneCount ${h.boneCount}")
    }

    val seenBoneNames = HashSet<String>(h.boneCount * 2)
    for (i in asset.bones.indices) {
      val b = asset.bones[i]
      if (b.index != i) return ValidationResult.Invalid("Bone index mismatch at $i: got ${b.index}")
      if (b.parentIndex !in -1 until i) {
        return ValidationResult.Invalid("Bone '${b.name}' parentIndex=${b.parentIndex} violates topological order")
      }
      if (!seenBoneNames.add(b.name)) {
        return ValidationResult.Invalid("Duplicate bone name '${b.name}'")
      }
      val allFinite = b.tx.isFinite() && b.ty.isFinite() && b.tz.isFinite() &&
        b.rx.isFinite() && b.ry.isFinite() && b.rz.isFinite() &&
        b.sx.isFinite() && b.sy.isFinite() && b.sz.isFinite()
      if (!allFinite) return ValidationResult.Invalid("Bone '${b.name}' contains non-finite transform")
    }

    val m = asset.mesh
    if (m.vertexCount != h.vertexCount) {
      return ValidationResult.Invalid("Mesh vertexCount ${m.vertexCount} != header ${h.vertexCount}")
    }
    if (m.positions.size != h.vertexCount * 3 ||
      m.normals.size != h.vertexCount * 3 ||
      m.colors.size != h.vertexCount * 3 ||
      m.boneIndices.size != h.vertexCount * 4 ||
      m.boneWeights.size != h.vertexCount * 4
    ) {
      return ValidationResult.Invalid("Mesh array sizes do not match vertexCount=${h.vertexCount}")
    }
    if (m.indices.size != h.indexCount) {
      return ValidationResult.Invalid("Mesh indices size ${m.indices.size} != header ${h.indexCount}")
    }

    for (k in m.indices.indices) {
      val idx = m.indices[k].toInt() and 0xFFFF
      if (idx >= h.vertexCount) {
        return ValidationResult.Invalid("Index[$k]=$idx out of range 0..${h.vertexCount - 1}")
      }
    }

    for (v in 0 until h.vertexCount) {
      val v4 = v * 4
      var sum = 0f
      for (k in 0 until 4) {
        val bi = m.boneIndices[v4 + k]
        val w = m.boneWeights[v4 + k]
        if (!w.isFinite() || w < 0f) {
          return ValidationResult.Invalid("Invalid bone weight $w at vertex $v slot $k")
        }
        if (w > 0f && bi !in 0 until h.boneCount) {
          return ValidationResult.Invalid("Bone index $bi out of range at vertex $v slot $k")
        }
        sum += w
      }
      if (abs(sum - 1f) > WEIGHT_SUM_EPSILON) {
        return ValidationResult.Invalid("Vertex $v bone weights sum to $sum (expected ~1.0)")
      }
    }

    for (f in m.positions) {
      if (!f.isFinite()) return ValidationResult.Invalid("Vertex position contains non-finite value")
    }
    for (f in m.normals) {
      if (!f.isFinite()) return ValidationResult.Invalid("Vertex normal contains non-finite value")
    }

    return ValidationResult.Valid
  }

  /**
   * Encodes a [UrrAsset] into the compact little-endian `.urr` binary representation.
   */
  fun encode(asset: UrrAsset): ByteArray {
    val validation = validate(asset)
    require(validation is ValidationResult.Valid) {
      "Cannot encode invalid UrrAsset: ${(validation as ValidationResult.Invalid).reason}"
    }

    val out = ByteArrayOutputStream(1024 + asset.mesh.vertexCount * 68 + asset.mesh.indices.size * 2)
    fun writeIntLE(v: Int) {
      out.write(v and 0xFF)
      out.write((v shr 8) and 0xFF)
      out.write((v shr 16) and 0xFF)
      out.write((v shr 24) and 0xFF)
    }
    fun writeShortLE(v: Int) {
      out.write(v and 0xFF)
      out.write((v shr 8) and 0xFF)
    }
    fun writeFloatLE(v: Float) = writeIntLE(java.lang.Float.floatToRawIntBits(v))
    fun writeString(s: String) {
      val bytes = s.toByteArray(Charsets.UTF_8)
      writeShortLE(bytes.size)
      out.write(bytes)
    }

    val h = asset.header
    out.write(MAGIC)
    writeIntLE(h.version)
    writeIntLE(h.vertexCount)
    writeIntLE(h.indexCount)
    writeIntLE(h.boneCount)
    writeIntLE(h.materialCount)
    writeIntLE(h.flags)

    val b = asset.bounds
    writeFloatLE(b.minX); writeFloatLE(b.minY); writeFloatLE(b.minZ)
    writeFloatLE(b.maxX); writeFloatLE(b.maxY); writeFloatLE(b.maxZ)

    for (mat in asset.materials) {
      writeString(mat.name)
      writeIntLE(mat.baseColorHex)
      writeFloatLE(mat.roughness)
      writeFloatLE(mat.metalness)
      writeIntLE(mat.materialKindIndex)
    }

    for (bone in asset.bones) {
      writeIntLE(bone.index)
      writeString(bone.name)
      writeIntLE(bone.parentIndex)
      writeFloatLE(bone.tx); writeFloatLE(bone.ty); writeFloatLE(bone.tz)
      writeFloatLE(bone.rx); writeFloatLE(bone.ry); writeFloatLE(bone.rz)
      writeFloatLE(bone.sx); writeFloatLE(bone.sy); writeFloatLE(bone.sz)
    }

    val m = asset.mesh
    for (v in m.positions) writeFloatLE(v)
    for (v in m.normals) writeFloatLE(v)
    for (v in m.colors) writeFloatLE(v)
    for (bi in m.boneIndices) writeShortLE(bi)
    for (bw in m.boneWeights) writeFloatLE(bw)
    for (idx in m.indices) writeShortLE(idx.toInt() and 0xFFFF)

    return out.toByteArray()
  }

  /**
   * Decodes and strictly validates a `.urr` byte array. Returns `Result.failure` on any
   * truncation, invalid magic/version, or schema violation.
   */
  fun decode(bytes: ByteArray): Result<UrrAsset> {
    return try {
      if (bytes.size < 4 + 6 * 4 + 6 * 4) {
        return Result.failure(IllegalArgumentException("URR file truncated before header/bounds"))
      }
      val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
      val magicBytes = ByteArray(4)
      buf.get(magicBytes)
      val magic = String(magicBytes, Charsets.US_ASCII)
      if (magic != "URR1") {
        return Result.failure(IllegalArgumentException("Invalid URR magic '$magic'"))
      }
      val version = buf.int
      if (version != VERSION) {
        return Result.failure(IllegalArgumentException("Unsupported URR version $version"))
      }
      val vertexCount = buf.int
      val indexCount = buf.int
      val boneCount = buf.int
      val materialCount = buf.int
      val flags = buf.int

      if (vertexCount !in 1..MAX_VERTICES_ES2) {
        return Result.failure(IllegalArgumentException("Invalid vertexCount=$vertexCount"))
      }
      if (indexCount !in 3..MAX_INDICES || indexCount % 3 != 0) {
        return Result.failure(IllegalArgumentException("Invalid indexCount=$indexCount"))
      }
      if (boneCount !in 1..MAX_BONES) {
        return Result.failure(IllegalArgumentException("Invalid boneCount=$boneCount"))
      }
      if (materialCount !in 0..256) {
        return Result.failure(IllegalArgumentException("Invalid materialCount=$materialCount"))
      }

      val bounds = UrrBounds(
        minX = buf.float, minY = buf.float, minZ = buf.float,
        maxX = buf.float, maxY = buf.float, maxZ = buf.float
      )

      fun readString(): String {
        if (buf.remaining() < 2) throw IllegalArgumentException("Truncated string length")
        val len = buf.short.toInt() and 0xFFFF
        if (len > buf.remaining()) throw IllegalArgumentException("Truncated string payload ($len bytes)")
        val sBytes = ByteArray(len)
        buf.get(sBytes)
        return String(sBytes, Charsets.UTF_8)
      }

      val materials = ArrayList<UrrMaterial>(materialCount)
      for (i in 0 until materialCount) {
        val name = readString()
        if (buf.remaining() < 16) throw IllegalArgumentException("Truncated material entry $i")
        materials.add(
          UrrMaterial(
            name = name,
            baseColorHex = buf.int,
            roughness = buf.float,
            metalness = buf.float,
            materialKindIndex = buf.int
          )
        )
      }

      val bones = ArrayList<UrrBone>(boneCount)
      for (i in 0 until boneCount) {
        if (buf.remaining() < 4) throw IllegalArgumentException("Truncated bone index $i")
        val idx = buf.int
        val name = readString()
        if (buf.remaining() < 40) throw IllegalArgumentException("Truncated bone payload '$name'")
        val parentIdx = buf.int
        bones.add(
          UrrBone(
            index = idx,
            name = name,
            parentIndex = parentIdx,
            tx = buf.float, ty = buf.float, tz = buf.float,
            rx = buf.float, ry = buf.float, rz = buf.float,
            sx = buf.float, sy = buf.float, sz = buf.float
          )
        )
      }

      val expectedMeshBytes = vertexCount.toLong() * (3 * 4 * 3 + 4 * 2 + 4 * 4) + indexCount.toLong() * 2
      if (buf.remaining().toLong() < expectedMeshBytes) {
        return Result.failure(
          IllegalArgumentException("Truncated mesh section: need $expectedMeshBytes bytes, have ${buf.remaining()}")
        )
      }

      val positions = FloatArray(vertexCount * 3) { buf.float }
      val normals = FloatArray(vertexCount * 3) { buf.float }
      val colors = FloatArray(vertexCount * 3) { buf.float }
      val boneIndices = IntArray(vertexCount * 4) { buf.short.toInt() and 0xFFFF }
      val boneWeights = FloatArray(vertexCount * 4) { buf.float }
      val indices = ShortArray(indexCount) { buf.short }

      // Normalize weights defensively only if already near 1.0 (validation checks tolerance)
      val asset = UrrAsset(
        header = UrrHeader(magic, version, vertexCount, indexCount, boneCount, materialCount, flags),
        bounds = bounds,
        materials = materials,
        bones = bones,
        mesh = UrrMesh(positions, normals, colors, boneIndices, boneWeights, indices, vertexCount)
      )
      when (val vr = validate(asset)) {
        is ValidationResult.Valid -> Result.success(asset)
        is ValidationResult.Invalid -> Result.failure(IllegalArgumentException(vr.reason))
      }
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }

  /** Helper ensuring vertex weight normalization when preparing assets in Kotlin tools/tests. */
  fun normalizeMeshWeights(weights: FloatArray) {
    var i = 0
    while (i + 3 < weights.size) {
      RigMath.normalizeWeights4(weights, i)
      i += 4
    }
  }
}
