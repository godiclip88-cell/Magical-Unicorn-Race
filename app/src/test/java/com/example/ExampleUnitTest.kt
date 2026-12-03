package com.example

import com.example.game.gl.TrackWorld3D
import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun catalogAndSaveDefaults_areComplete() {
    assertEquals(8, GameCatalog.unicorns.size)
    assertEquals(3, GameCatalog.unicorns.count { it.winged })
    assertEquals(6, GameCatalog.riders.size)
    assertEquals(3, GameCatalog.tracks.size)
    assertEquals(3, GameCatalog.tournaments.size)

    val defSave = PlayerSaveState()
    assertTrue(defSave.selectedUnicorn in defSave.unlockedUnicorns)
    assertTrue(defSave.selectedRider in defSave.unlockedRiders)
    assertTrue(defSave.selectedTrack in defSave.unlockedTracks)
  }

  @Test
  fun trackWorldSpline_generatesContinuousFramesAndItems() {
    for (track in GameCatalog.tracks) {
      val world = TrackWorld3D(track, qualityScale = 1.0f)
      val start = world.getFrameAtDistance(0f)
      val mid = world.getFrameAtDistance(track.length * 0.5f)
      val end = world.getFrameAtDistance(track.length)
      assertTrue(start.z > mid.z && mid.z > end.z)
      assertTrue(world.coins.size >= 30)
      assertTrue(world.boostPads.size >= 8)
      assertTrue(world.obstacles.size >= 8)
    }
  }
}
