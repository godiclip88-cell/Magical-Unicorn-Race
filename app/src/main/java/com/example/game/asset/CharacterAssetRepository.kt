package com.example.game.asset

import android.content.res.AssetManager
import com.example.game.rig.CpuSkinningBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer

/**
 * Validated runtime representation of an optional imported `.urr` character asset,
 * ready for CPU linear-blend skinning and ES 2.0 rendering.
 */
class ValidatedCharacterAsset(
  val assetPath: String,
  val asset: UrrAssetFormat.UrrAsset
) {
  val vertexCount: Int = asset.mesh.vertexCount
  val indexCount: Int = asset.mesh.indices.size
  val indexBuffer: ShortBuffer = ByteBuffer
    .allocateDirect(indexCount * 2)
    .order(ByteOrder.nativeOrder())
    .asShortBuffer()
    .apply {
      put(asset.mesh.indices)
      position(0)
    }

  fun createSkinningBuffer(): CpuSkinningBuffer =
    CpuSkinningBuffer(asset.mesh.toSkinnedVertexData())
}

/**
 * Loads optional offline-converted `.urr` binary models from Android `assets/models/`.
 * Gracefully returns `null` when assets are absent or fail validation, enabling instant
 * fallback to the sculpted procedural character geometry without crashing or pretending
 * external binary assets exist.
 */
class CharacterAssetRepository(private val assetManager: AssetManager?) {
  private val cache = HashMap<String, ValidatedCharacterAsset?>()

  @Volatile
  var lastError: String? = null
    private set

  fun loadCharacterAsset(assetPath: String): ValidatedCharacterAsset? {
    synchronized(cache) {
      if (cache.containsKey(assetPath)) return cache[assetPath]
    }
    val am = assetManager ?: return null
    val loaded = try {
      am.open(assetPath).use { stream ->
        val bytes = stream.readBytes()
        UrrAssetFormat.decode(bytes).getOrElse { err ->
          lastError = "Rejected $assetPath: ${err.message}"
          null
        }?.let { ValidatedCharacterAsset(assetPath, it) }
      }
    } catch (_: Throwable) {
      // Expected when no external `.urr` asset has been bundled yet.
      null
    }
    synchronized(cache) {
      cache[assetPath] = loaded
    }
    return loaded
  }

  fun getUnicornAsset(): ValidatedCharacterAsset? = loadCharacterAsset(UNICORN_ASSET_PATH)
  fun getRiderAsset(): ValidatedCharacterAsset? = loadCharacterAsset(RIDER_ASSET_PATH)

  fun clear() {
    synchronized(cache) {
      cache.clear()
      lastError = null
    }
  }

  companion object {
    const val UNICORN_ASSET_PATH = "models/unicorn.urr"
    const val RIDER_ASSET_PATH = "models/rider.urr"
  }
}
