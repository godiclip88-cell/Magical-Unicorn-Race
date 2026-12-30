package com.example.game.world

import com.example.game.gl.MaterialKind
import com.example.game.gl.Mesh3D
import com.example.game.gl.MeshBatchBuilder

enum class SceneryKind {
  TREE_BROADLEAF,
  TREE_PINE,
  TREE_SAKURA,
  TREE_PALM,
  TREE_TRUNK,
  BUSH,
  FLOWER_CLUSTER,
  FERN,
  MUSHROOM_CAP,
  MUSHROOM_STEM,
  ROCK,
  CRYSTAL_SPIRE,
  ICE_SPIRE,
  GRASS_CLUSTER,
  BRIDGE_ARCH,
  FENCE_POST,
  FENCE_RAIL,
  ROSE_ARCH,
  TORII_GATE,
  PAGODA_TIER,
  PALACE_TOWER,
  DOME_TEMPLE,
  OBELISK,
  PYRAMID,
  CORAL_REEF,
  STAR_PLATFORM,
  SPECTATOR_STAND,
  BANNER_POLE,
  LIGHT_LAMP,
  CLOUD_PUFF,
  MOUNTAIN_PEAK,
  ISLAND_CRAG
}

enum class AnimatedPropType {
  BUTTERFLY,
  RAINBOW_ARCH,
  CRYSTAL_PULSE,
  CLOUD_DRIFT,
  LANTERN_BOB,
  FLOATING_ISLAND,
  BANNER_WAVE,
  SWAYING_CANOPY,
  STAR_ORBIT
}

/**
 * Placement descriptor for a static batched scenery piece.
 */
data class EnvironmentObject(
  val kind: SceneryKind,
  val x: Float,
  val y: Float,
  val z: Float,
  val yawDeg: Float,
  val sx: Float,
  val sy: Float,
  val sz: Float,
  val colorHex: Int,
  val material: MaterialKind = MaterialKind.TERRAIN
)

/**
 * Lightweight descriptor for frame-rate-independent animated world elements.
 */
data class AnimatedEnvironmentObject(
  val type: AnimatedPropType,
  val trackDistance: Float,
  val x: Float,
  val baseY: Float,
  val z: Float,
  val yawDeg: Float,
  val colorHex: Int,
  val accentHex: Int = colorHex,
  val scale: Float = 1f,
  val phase: Float = 0f,
  val speed: Float = 1f,
  val driftSpan: Float = 0f
)

/**
 * Pure-JVM batching container that groups static [EnvironmentObject] entries by
 * [MaterialKind] into a minimal set of ES 2.0-friendly static GPU meshes.
 */
class EnvironmentObjectBatch {
  private val builders = HashMap<MaterialKind, MeshBatchBuilder>(6)
  var instanceCount: Int = 0
    private set

  fun add(
    mesh: Mesh3D,
    obj: EnvironmentObject
  ) {
    val builder = builders.getOrPut(obj.material) { MeshBatchBuilder(12288) }
    builder.addInstance(mesh, obj.x, obj.y, obj.z, obj.yawDeg, obj.sx, obj.sy, obj.sz, obj.colorHex)
    instanceCount++
  }

  fun addDirect(
    material: MaterialKind,
    mesh: Mesh3D,
    x: Float, y: Float, z: Float,
    yawDeg: Float,
    sx: Float, sy: Float, sz: Float,
    colorHex: Int
  ) {
    val builder = builders.getOrPut(material) { MeshBatchBuilder(12288) }
    builder.addInstance(mesh, x, y, z, yawDeg, sx, sy, sz, colorHex)
    instanceCount++
  }

  fun totalVertexCount(): Int = builders.values.sumOf { it.vertexCount }
  fun groupCount(): Int = builders.size

  fun buildAll(): List<Pair<MaterialKind, Mesh3D>> {
    val result = ArrayList<Pair<MaterialKind, Mesh3D>>(builders.size)
    for ((mat, builder) in builders) {
      val mesh = builder.build()
      if (mesh != null && mesh.vertexCount > 0) {
        result.add(mat to mesh)
      }
    }
    return result
  }

  fun clear() {
    builders.clear()
    instanceCount = 0
  }
}
