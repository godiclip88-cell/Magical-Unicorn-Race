package com.example

import com.example.game.gl.EnvironmentAssetFactory
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.world.EnvironmentCatalog
import com.example.game.world.EnvironmentLodManager
import com.example.game.world.EnvironmentLodTier
import com.example.game.world.EnvironmentSeed
import com.example.game.world.TerrainMeshFactory
import com.example.game.world.TrackGeometryBuilder
import com.example.game.world.TrackSpline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure-JVM unit tests for Phase 4 world & environment system.
 * Does NOT require an OpenGL ES context or Android emulator.
 */
class Phase4WorldSystemTest {

  @Test
  fun allTenTracksHaveUniqueBiomesLandmarksAndPalettes() {
    val tracks = GameCatalog.tracks
    assertEquals("Expected 10 racing tracks", 10, tracks.size)

    val biomes = tracks.map { EnvironmentCatalog.forTrack(it).biome }.toSet()
    val landmarks = tracks.map { EnvironmentCatalog.forTrack(it).scenery.heroLandmark }.toSet()
    val skyTops = tracks.map { EnvironmentCatalog.forTrack(it).atmosphere.skyTopColor }.toSet()

    assertEquals("Every track must map to a unique biome", 10, biomes.size)
    assertEquals("Every track must have a distinct hero landmark", 10, landmarks.size)
    assertTrue("Sky palettes must vary distinctly across tracks", skyTops.size >= 9)

    for (track in tracks) {
      val env = EnvironmentCatalog.forTrack(track)
      assertEquals(track.id, env.trackId)
      assertEquals("Track halfWidth must stay 7.6m for gameplay compatibility", 7.6f, env.surface.halfWidth, 0.001f)
      assertTrue("Petal color list must be non-empty", env.atmosphere.petalColors.isNotEmpty())
      assertTrue("Fog density must be positive", env.lighting.fogDensity > 0f)
    }
  }

  @Test
  fun unknownTrackIdFallsBackSafely() {
    val fallback = EnvironmentCatalog.forTrackId("nonexistent_track_xyz")
    assertEquals("royal_garden", fallback.trackId)
  }

  @Test
  fun trackSplinePreservesGameplayCoordinateSystem() {
    for (track in GameCatalog.tracks) {
      val env = EnvironmentCatalog.forTrack(track)
      val spline = TrackSpline(env, track.length, samples = 120)

      val start = spline.getFrameAtDistance(0f)
      val end = spline.getFrameAtDistance(track.length)
      assertEquals("Start z must be 0", 0f, start.z, 0.01f)
      assertEquals("End z must be -length", -track.length, end.z, 0.01f)

      // Check clamping outside [0, length]
      val before = spline.getFrameAtDistance(-50f)
      val after = spline.getFrameAtDistance(track.length + 50f)
      assertEquals(start.z, before.z, 0.01f)
      assertEquals(end.z, after.z, 0.01f)

      // Sample unit-length tangent & horizontal right vector
      val mid = spline.getFrameAtDistance(track.length * 0.5f)
      val tLen = sqrt(mid.tx * mid.tx + mid.ty * mid.ty + mid.tz * mid.tz)
      val rLen = sqrt(mid.rx * mid.rx + mid.rz * mid.rz)
      assertEquals("Tangent must be unit length", 1f, tLen, 0.01f)
      assertEquals("Right vector must be unit length", 1f, rLen, 0.01f)
      assertTrue("Track moves primarily along -Z", mid.tz < -0.5f)
      assertTrue("Elevation must be finite", mid.y.isFinite())
    }
  }

  @Test
  fun trackGeometryBuilderProducesValidEs2MeshWithCurbsAndEmbankment() {
    for (track in GameCatalog.tracks) {
      val env = EnvironmentCatalog.forTrack(track)
      val spline = TrackSpline(env, track.length, samples = 100)
      val mesh = TrackGeometryBuilder.buildTrackSurface(spline, segmentCount = 80)
      assertTrue("Track mesh invalid for ${track.id}", mesh.isValidForEs2())

      // Cross-section has 12 columns: col 0/11 embankment skirt, col 2/9 raised curb top, col 5/6 center
      val centerY = mesh.vertices[5 * 9 + 1]
      val curbY = mesh.vertices[2 * 9 + 1]
      val skirtY = mesh.vertices[0 * 9 + 1]
      assertTrue("Curb must sit above track center on ${track.id}", curbY > centerY)
      assertTrue("Embankment skirt must extend below track center on ${track.id}", skirtY < centerY)

      // Left/right road width between cols 3 and 8 matches 2 * halfWidth along spline right vector
      val leftX = mesh.vertices[3 * 9]
      val leftZ = mesh.vertices[3 * 9 + 2]
      val rightX = mesh.vertices[8 * 9]
      val rightZ = mesh.vertices[8 * 9 + 2]
      val dx = rightX - leftX
      val dz = rightZ - leftZ
      val width = sqrt(dx * dx + dz * dz)
      assertEquals("Playable width must match 2 * halfWidth on ${track.id}", env.surface.halfWidth * 2f, width, 0.05f)
    }
  }

  @Test
  fun rainbowTrackProducesDistinctLaneColors() {
    val rainbowTrack = GameCatalog.trackById("rainbow_kingdom")
    val env = EnvironmentCatalog.forTrack(rainbowTrack)
    val spline = TrackSpline(env, rainbowTrack.length, samples = 60)
    val mesh = TrackGeometryBuilder.buildTrackSurface(spline, segmentCount = 40)
    assertTrue(mesh.isValidForEs2())

    val c4 = Triple(mesh.vertices[4 * 9 + 6], mesh.vertices[4 * 9 + 7], mesh.vertices[4 * 9 + 8])
    val c5 = Triple(mesh.vertices[5 * 9 + 6], mesh.vertices[5 * 9 + 7], mesh.vertices[5 * 9 + 8])
    assertNotEquals("Rainbow lanes should differ in RGB color", c4, c5)
  }

  @Test
  fun terrainWaterAndHorizonMeshesAreValidForEs2AcrossAllBiomes() {
    for (track in GameCatalog.tracks) {
      val env = EnvironmentCatalog.forTrack(track)
      val spline = TrackSpline(env, track.length, samples = 80)

      val terrain = TerrainMeshFactory.buildCorridorTerrain(spline, segmentsAlong = 40, crossRingsPerSide = 6)
      assertTrue("Terrain mesh invalid for ${track.id}", terrain.isValidForEs2())

      // Center column under the track (col index = crossRingsPerSide = 6) must stay below road elevation
      val cols = 6 * 2 + 1
      val midRow = 20
      val centerTerrainY = terrain.vertices[(midRow * cols + 6) * 9 + 1]
      val d = (-0.03f + (midRow.toFloat() / 40f) * 1.07f) * track.length
      val trackY = spline.getFrameAtDistance(d.coerceIn(0f, track.length)).y
      assertTrue("Terrain centerline must not clip above track on ${track.id} (terrain=$centerTerrainY, track=$trackY)", centerTerrainY < trackY)

      val horizon = TerrainMeshFactory.buildHorizonRing(env, segments = 32)
      assertTrue("Horizon ring invalid for ${track.id}", horizon.isValidForEs2())

      if (env.atmosphere.waterEnabled) {
        val water = TerrainMeshFactory.buildWaterSurface(env, track.length, segsZ = 20)
        assertTrue("Water mesh invalid for ${track.id}", water.isValidForEs2())
      }
    }
  }

  @Test
  fun allProceduralSceneryAssetBuildersAreValidForEs2() {
    val assets = listOf(
      "treeTrunk" to EnvironmentAssetFactory.buildTreeTrunkData(),
      "broadleafCanopy" to EnvironmentAssetFactory.buildBroadleafCanopyData(),
      "pineCanopy" to EnvironmentAssetFactory.buildPineCanopyData(),
      "sakuraCanopy" to EnvironmentAssetFactory.buildSakuraCanopyData(),
      "palmCrown" to EnvironmentAssetFactory.buildPalmCrownData(),
      "crystalCluster" to EnvironmentAssetFactory.buildCrystalClusterData(),
      "rockBoulder" to EnvironmentAssetFactory.buildRockBoulderData(),
      "flowerCluster" to EnvironmentAssetFactory.buildFlowerClusterData(),
      "grassTuft" to EnvironmentAssetFactory.buildGrassTuftData(),
      "mushroomCap" to EnvironmentAssetFactory.buildMushroomCapData(),
      "domeTemple" to EnvironmentAssetFactory.buildDomeTempleData(),
      "pagodaTier" to EnvironmentAssetFactory.buildPagodaTierData(),
      "cloudFormation" to EnvironmentAssetFactory.buildCloudFormationData(),
      "starOrnament" to EnvironmentAssetFactory.buildStarOrnamentData(),
      "bannerFlag" to EnvironmentAssetFactory.buildBannerFlagData()
    )

    for ((name, data) in assets) {
      assertTrue("Procedural asset '$name' failed ES 2.0 validation", data.isValidForEs2())
      assertTrue("Procedural asset '$name' must have non-trivial geometry", data.vertexCount >= 6)
    }
  }

  @Test
  fun lodQualityBudgetsScaleMonotonicallyAndCullCorrectly() {
    val low = EnvironmentLodManager.configFor(GraphicsQuality.LOW)
    val med = EnvironmentLodManager.configFor(GraphicsQuality.MEDIUM)
    val high = EnvironmentLodManager.configFor(GraphicsQuality.HIGH)
    val ultra = EnvironmentLodManager.configFor(GraphicsQuality.ULTRA)

    assertTrue(low.batchSteps < med.batchSteps)
    assertTrue(med.batchSteps < high.batchSteps)
    assertTrue(high.batchSteps < ultra.batchSteps)

    assertTrue(low.visibleAhead < med.visibleAhead)
    assertTrue(med.visibleAhead < high.visibleAhead)
    assertTrue(high.visibleAhead < ultra.visibleAhead)

    assertTrue(low.maxAnimatedLandmarks < med.maxAnimatedLandmarks)
    assertTrue(med.maxAnimatedLandmarks < high.maxAnimatedLandmarks)
    assertTrue(high.maxAnimatedLandmarks < ultra.maxAnimatedLandmarks)

    assertEquals(EnvironmentLodTier.NEAR, EnvironmentLodManager.selectLod(10f * 10f, high))
    assertEquals(EnvironmentLodTier.MID, EnvironmentLodManager.selectLod(160f * 160f, high))
    assertEquals(EnvironmentLodTier.FAR, EnvironmentLodManager.selectLod(280f * 280f, high))
    assertEquals(EnvironmentLodTier.CULLED, EnvironmentLodManager.selectLod(500f * 500f, high))

    assertTrue(EnvironmentLodManager.isInTrackWindow(150f, 100f, low))
    assertFalse(EnvironmentLodManager.isInTrackWindow(500f, 100f, low))
    assertFalse(EnvironmentLodManager.isInTrackWindow(50f, 100f, low))

    // Frustum sphere check: directly ahead visible, far behind culled, beyond maxDist culled
    assertTrue(EnvironmentLodManager.isSphereVisible(0f, 0f, -50f, 3f, 0f, 0f, 0f, 0f, 0f, -1f, 200f))
    assertFalse(EnvironmentLodManager.isSphereVisible(0f, 0f, 50f, 3f, 0f, 0f, 0f, 0f, 0f, -1f, 200f))
    assertFalse(EnvironmentLodManager.isSphereVisible(0f, 0f, -300f, 3f, 0f, 0f, 0f, 0f, 0f, -1f, 200f))
  }

  @Test
  fun environmentSeedIsDeterministicPerTrack() {
    val a1 = EnvironmentSeed(EnvironmentSeed.seedForTrack("sakura_kingdom"))
    val a2 = EnvironmentSeed(EnvironmentSeed.seedForTrack("sakura_kingdom"))
    val b = EnvironmentSeed(EnvironmentSeed.seedForTrack("golden_desert"))

    val seqA1 = List(8) { a1.nextFloat() }
    val seqA2 = List(8) { a2.nextFloat() }
    val seqB = List(8) { b.nextFloat() }

    assertEquals("Same track seed must yield identical sequence", seqA1, seqA2)
    assertNotEquals("Different track seeds must differ", seqA1, seqB)
  }
}
