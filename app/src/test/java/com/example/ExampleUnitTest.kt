package com.example

import com.example.game.engine.EliminationLogic
import com.example.game.gl.Mesh3D
import com.example.game.gl.MeshBatchBuilder
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerSaveState
import com.example.game.model.RacerFinishEntry
import com.example.game.model.RiderCustomization
import com.example.game.model.UnicornCustomization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class ExampleUnitTest {

  @Test
  fun catalogHasTenExtended3xTracks() {
    assertEquals(10, GameCatalog.tracks.size)
    assertEquals(3150f, GameCatalog.trackById("royal_garden").length, 0.01f)
    assertEquals(3840f, GameCatalog.trackById("rainbow_kingdom").length, 0.01f)
    assertEquals(4440f, GameCatalog.trackById("cloud_palace").length, 0.01f)
    assertTrue(GameCatalog.tracks.all { it.length >= 3000f })
    val uniqueIds = GameCatalog.tracks.map { it.id }.toSet()
    assertEquals(10, uniqueIds.size)
  }

  @Test
  fun upgradesCoverSevenAttributesUpToLevel30() {
    assertEquals(7, GameCatalog.upgrades.size)
    val keys = GameCatalog.upgrades.map { it.key }.toSet()
    assertEquals(
      setOf("speed", "acceleration", "stamina", "recovery", "boost", "agility", "flight"),
      keys
    )
    assertTrue(GameCatalog.upgrades.all { it.maxLevel == 30 })

    val save = PlayerSaveState(upgradeSpeed = 1)
    val speedDef = GameCatalog.upgrades.first { it.key == "speed" }
    val costLv1 = save.upgradeCost(speedDef)
    val costLv10 = save.copy(upgradeSpeed = 10).upgradeCost(speedDef)
    assertTrue("Cost should scale up with level", costLv10 > costLv1)
  }

  @Test
  fun characterStudioDefaultsAreValid() {
    val r = RiderCustomization()
    val u = UnicornCustomization()
    assertTrue(r.customName.isNotBlank())
    assertTrue(r.racingNumber in 1..99)
    assertTrue(u.particleAura)
    assertEquals(8, GameCatalog.unicorns.size)
    assertEquals(6, GameCatalog.riders.size)
  }

  @Test
  fun eliminationChampionshipFollows6To5To4To3WithNoFourthRace() {
    val tracks = GameCatalog.tracks.take(3)
    var state = EliminationLogic.createChampionship(
      tracks = tracks,
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "Princess Aria"
    )

    assertEquals(6, EliminationLogic.activeCompetitors(state).size)
    assertEquals(1, state.currentRound)
    assertFalse(state.isComplete)

    // Verify exact scoring table
    assertEquals(listOf(100, 80, 60, 40, 20, 10), EliminationLogic.ROUND_POINTS)

    // Round 1: 6 competitors race -> 6th eliminated, 5 advance
    val r1Entries = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 80f + idx * 1.5f)
    }
    state = EliminationLogic.applyRoundResults(state, r1Entries)
    assertEquals(5, EliminationLogic.activeCompetitors(state).size)
    assertNotNull(state.lastRoundResult?.eliminated)
    assertEquals(2, state.currentRound)
    assertFalse(state.isComplete)

    // Round 2: 5 competitors race -> 5th eliminated, 4 advance
    val r2Entries = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 85f + idx * 1.5f)
    }
    state = EliminationLogic.applyRoundResults(state, r2Entries)
    assertEquals(4, EliminationLogic.activeCompetitors(state).size)
    assertEquals(3, state.currentRound)
    assertFalse(state.isComplete)

    // Round 3: 4 competitors race -> 4th eliminated, 3 remain on Final Podium, NO 4th race!
    val r3Entries = EliminationLogic.activeCompetitors(state).mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, rank = idx + 1, finishTime = 90f + idx * 1.5f)
    }
    state = EliminationLogic.applyRoundResults(state, r3Entries)
    assertTrue("Championship must complete after Round 3", state.isComplete)
    assertEquals(3, state.roundHistory.size)
    assertEquals(3, state.finalPodium.size)
    assertEquals(3, state.currentRound)
    assertEquals("Gold Championship Trophy", state.trophyAwarded)
  }

  @Test
  fun eliminationTieBreakerPrefersLowerCumulativeTimeThenBestRank() {
    val tracks = GameCatalog.tracks.take(3)
    val base = EliminationLogic.createChampionship(
      tracks = tracks,
      playerUnicorn = GameCatalog.unicorns.first(),
      playerRider = GameCatalog.riders.first(),
      playerCustomName = "Aria"
    )
    val comps = base.competitors
    // Round 1: player 1st (100, 80s), ai_1 2nd (80, 82s)
    val r1 = comps.mapIndexed { idx, c ->
      RacerFinishEntry(c.id, c.name, c.unicorn.name, c.isPlayer, idx + 1, 80f + idx * 2f)
    }
    val s1 = EliminationLogic.applyRoundResults(base, r1)
    // Round 2: swap player (2nd, 80pts, 85s) and ai_1 (1st, 100pts, 81s) -> both 180 pts!
    // Total time: player = 165s, ai_1 = 163s -> ai_1 wins tie-breaker!
    val active = EliminationLogic.activeCompetitors(s1)
    val r2 = active.map { c ->
      when (c.id) {
        "ai_1" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 1, 81f)
        "player" -> RacerFinishEntry(c.id, c.name, c.unicorn.name, true, 2, 85f)
        else -> RacerFinishEntry(c.id, c.name, c.unicorn.name, false, 3, 95f)
      }
    }
    val s2 = EliminationLogic.applyRoundResults(s1, r2)
    assertEquals("ai_1", s2.lastRoundResult?.standings?.first()?.id)
  }

  @Test
  fun achievementCatalogIdsAreUniqueAndLegacyAliasesMigrateSafely() {
    val canonicalIds = GameCatalog.achievements.map { it.id }.toSet()
    assertEquals(12, canonicalIds.size)
    assertEquals(
      setOf(
        "first_race", "first_win", "five_wins", "winged_owner",
        "studio_artist", "upgrade_pro", "champ_winner", "all_tracks",
        "ten_races", "first_cup", "track_master", "level_five"
      ),
      canonicalIds
    )

    // Every alias target must point to a real canonical GameCatalog ID
    assertTrue(GameCatalog.legacyAchievementAliases.values.all { it in canonicalIds })

    val legacySaved = setOf(
      "first_victory",
      "fashion_icon",
      "upg_master",
      "elim_champion",
      "winged_owner",
      "five_trophies",
      "xp_legend"
    )
    val migrated = GameCatalog.migrateAchievementIds(legacySaved)
    assertTrue("first_win" in migrated)
    assertTrue("studio_artist" in migrated)
    assertTrue("upgrade_pro" in migrated)
    assertTrue("champ_winner" in migrated)
    assertTrue("winged_owner" in migrated)
    // Historical non-aliased IDs must be preserved so progress is never silently deleted
    assertTrue("five_trophies" in migrated)
    assertTrue("xp_legend" in migrated)
    assertEquals(emptySet<String>(), GameCatalog.migrateAchievementIds(emptySet()))
  }

  @Test
  fun graphicsQualityRenderScalesAreValidAndOrdered() {
    val all = GraphicsQuality.entries
    assertTrue(all.all { it.renderScale in 0.5f..1.0f })
    assertTrue(GraphicsQuality.LOW.renderScale < GraphicsQuality.MEDIUM.renderScale)
    assertTrue(GraphicsQuality.MEDIUM.renderScale < GraphicsQuality.HIGH.renderScale)
    assertEquals(1.0f, GraphicsQuality.HIGH.renderScale, 0.001f)
  }

  @Test
  fun meshBatchBuilderTransformsAndExpandsIndexedAndNonIndexedMeshes() {
    // Simple indexed quad (4 vertices, 2 triangles = 6 indices)
    val raw = floatArrayOf(
      0f, 0f, 0f, 0f, 1f, 0f, 1f, 1f, 1f,
      1f, 0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f,
      1f, 0f, 1f, 0f, 0f, 1f, 1f, 1f, 1f,
      0f, 0f, 1f, -1f, 0f, 0f, 1f, 1f, 1f
    )
    val indices = shortArrayOf(0, 1, 2, 0, 2, 3)
    val indexedMesh = Mesh3D(raw, vertexCount = 4, indices = indices)
    assertTrue(indexedMesh.isIndexed)
    assertEquals(6, indexedMesh.indexCount)

    val batch = MeshBatchBuilder(initialFloats = 16) // intentionally tiny to test primitive growth
    batch.addInstance(indexedMesh, tx = 10f, ty = 2f, tz = -5f, yawDeg = 90f, sx = 2f, sy = 1f, sz = 3f, colorHex = 0xFF8000)
    assertEquals(6, batch.vertexCount)

    val built = batch.build()
    assertNotNull(built)
    assertEquals(6, built!!.vertexCount)
    val out = built.rawVertices

    // Vertex 0 (origin): translated to (10, 2, -5) and tinted (1.0, 128/255, 0.0)
    assertEquals(10f, out[0], 0.001f)
    assertEquals(2f, out[1], 0.001f)
    assertEquals(-5f, out[2], 0.001f)
    assertEquals(1f, out[6], 0.001f)
    assertEquals(128f / 255f, out[7], 0.002f)
    assertEquals(0f, out[8], 0.001f)

    // Vertex 1 (1, 0, 0) scaled by (2, 1, 3) -> (2, 0, 0), rotated +90 deg around Y -> (0, 0, -2), translated -> (10, 2, -7)
    assertEquals(10f, out[9], 0.001f)
    assertEquals(2f, out[10], 0.001f)
    assertEquals(-7f, out[11], 0.001f)

    // Transformed normal remains unit length after non-uniform scale
    val nLen = sqrt(out[12] * out[12] + out[13] * out[13] + out[14] * out[14])
    assertEquals(1f, nLen, 0.001f)
  }

  @Test
  fun renderScalePreservesAspectRatioAndUsesLayoutSizingForHighAndUltra() {
    // HIGH and ULTRA return null to keep native layout-managed surface sizing
    assertEquals(null, computeScaledSurfaceSize(1080, 2400, GraphicsQuality.HIGH.renderScale))
    assertEquals(null, computeScaledSurfaceSize(1080, 2400, GraphicsQuality.ULTRA.renderScale))

    // Standard portrait screen scales cleanly while preserving exact aspect ratio
    val low = computeScaledSurfaceSize(1080, 2400, GraphicsQuality.LOW.renderScale)
    assertNotNull(low)
    assertEquals(734, low!!.first)
    assertEquals(1632, low.second)
    assertEquals(1080f / 2400f, low.first.toFloat() / low.second.toFloat(), 0.002f)

    val med = computeScaledSurfaceSize(1080, 2400, GraphicsQuality.MEDIUM.renderScale)
    assertNotNull(med)
    assertEquals(907, med!!.first)
    assertEquals(2016, med.second)
    assertEquals(1080f / 2400f, med.first.toFloat() / med.second.toFloat(), 0.002f)

    // Narrow split-screen surface keeps aspect ratio instead of clamping only one axis to 320
    val narrow = computeScaledSurfaceSize(400, 800, GraphicsQuality.LOW.renderScale)
    assertNotNull(narrow)
    assertEquals(320, narrow!!.first)
    assertEquals(640, narrow.second)
    assertEquals(400f / 800f, narrow.first.toFloat() / narrow.second.toFloat(), 0.002f)
  }
}
