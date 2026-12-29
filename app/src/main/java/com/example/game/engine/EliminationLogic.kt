package com.example.game.engine

import com.example.game.model.EliminationChampionshipState
import com.example.game.model.EliminationCompetitor
import com.example.game.model.EliminationRoundResult
import com.example.game.model.GameCatalog
import com.example.game.model.RacerFinishEntry
import com.example.game.model.RiderDef
import com.example.game.model.TrackDef
import com.example.game.model.UnicornDef

/**
 * Pure Kotlin state engine for the Royal Elimination Championship.
 * Rules strictly enforced:
 * - Exactly 3 consecutive rounds on 3 different tracks (NO 4th race).
 * - Starts with 6 competitors:
 *   Round 1: 6 race -> 6th place eliminated (5 advance)
 *   Round 2: 5 race -> 5th place eliminated (4 advance)
 *   Round 3: 4 race -> 4th place eliminated (3 remain on Final Podium)
 * - Points per round: 1st=100, 2nd=80, 3rd=60, 4th=40, 5th=20, 6th=10.
 * - Tie-breakers: (1) cumulative points desc, (2) cumulative time asc, (3) best rank asc.
 */
object EliminationLogic {
  const val TOTAL_ROUNDS = 3
  val ROUND_POINTS = listOf(100, 80, 60, 40, 20, 10)

  fun pointsForRank(rank: Int): Int {
    val idx = (rank - 1).coerceIn(0, ROUND_POINTS.lastIndex)
    return ROUND_POINTS[idx]
  }

  fun createChampionship(
    tracks: List<TrackDef>,
    playerUnicorn: UnicornDef,
    playerRider: RiderDef,
    playerCustomName: String
  ): EliminationChampionshipState {
    val chosenTracks = tracks.distinctBy { it.id }.take(TOTAL_ROUNDS).toMutableList()
    if (chosenTracks.size < TOTAL_ROUNDS) {
      for (t in GameCatalog.tracks) {
        if (chosenTracks.none { it.id == t.id }) {
          chosenTracks.add(t)
          if (chosenTracks.size == TOTAL_ROUNDS) break
        }
      }
    }

    val competitors = ArrayList<EliminationCompetitor>(6)
    competitors.add(
      EliminationCompetitor(
        id = "player",
        name = playerCustomName.ifBlank { playerRider.name },
        isPlayer = true,
        unicorn = playerUnicorn,
        rider = playerRider,
        aiVariance = 1.0f
      )
    )

    val otherRiders = GameCatalog.riders.filter { it.id != playerRider.id }
    val otherUnicorns = GameCatalog.unicorns.filter { it.id != playerUnicorn.id }
    for (i in 0 until 5) {
      val r = otherRiders[i % otherRiders.size]
      val u = otherUnicorns[(i + 1) % otherUnicorns.size]
      competitors.add(
        EliminationCompetitor(
          id = "ai_${i + 1}",
          name = r.name,
          isPlayer = false,
          unicorn = u,
          rider = r,
          aiVariance = 0.90f + i * 0.032f
        )
      )
    }

    return EliminationChampionshipState(
      tracks = chosenTracks,
      currentRound = 1,
      competitors = competitors
    )
  }

  fun activeCompetitors(state: EliminationChampionshipState): List<EliminationCompetitor> =
    state.competitors.filter { it.eliminatedInRound == null }

  val standingComparator = Comparator<EliminationCompetitor> { a, b ->
    val ptsCmp = b.totalPoints.compareTo(a.totalPoints)
    if (ptsCmp != 0) return@Comparator ptsCmp
    val timeCmp = a.cumulativeTime.compareTo(b.cumulativeTime)
    if (timeCmp != 0) return@Comparator timeCmp
    a.bestRank.compareTo(b.bestRank)
  }

  fun applyRoundResults(
    state: EliminationChampionshipState,
    finishEntries: List<RacerFinishEntry>
  ): EliminationChampionshipState {
    if (state.isComplete || state.currentRound > TOTAL_ROUNDS) return state

    val roundNum = state.currentRound
    val track = state.tracks[roundNum - 1]
    val activeIds = activeCompetitors(state).map { it.id }.toSet()

    // Rank active competitors from finish entries (or fallback ordering if any missing)
    val entryById = finishEntries.filter { it.competitorId in activeIds }.associateBy { it.competitorId }
    val orderedActive = activeCompetitors(state).sortedWith(Comparator { a, b ->
      val ea = entryById[a.id]
      val eb = entryById[b.id]
      when {
        ea != null && eb != null -> {
          val rCmp = ea.rank.compareTo(eb.rank)
          if (rCmp != 0) rCmp else ea.finishTime.compareTo(eb.finishTime)
        }
        ea != null -> -1
        eb != null -> 1
        else -> a.id.compareTo(b.id)
      }
    })

    // Assign updated round stats + points
    val updatedMap = state.competitors.associateBy { it.id }.toMutableMap()
    val updatedActive = orderedActive.mapIndexed { idx, comp ->
      val rank = idx + 1
      val pts = pointsForRank(rank)
      val rTime = entryById[comp.id]?.finishTime ?: (95f + idx * 1.4f)
      val u = comp.copy(
        roundRanks = comp.roundRanks + rank,
        roundTimes = comp.roundTimes + rTime,
        roundPoints = comp.roundPoints + pts,
        totalPoints = comp.totalPoints + pts,
        cumulativeTime = comp.cumulativeTime + rTime,
        bestRank = minOf(comp.bestRank, rank)
      )
      updatedMap[u.id] = u
      u
    }

    // Eliminate the last-place finisher of this round (6->5, 5->4, 4->3)
    val eliminatedComp = updatedActive.lastOrNull()?.copy(eliminatedInRound = roundNum)
    if (eliminatedComp != null) {
      updatedMap[eliminatedComp.id] = eliminatedComp
    }

    val advancing = updatedActive.dropLast(1).sortedWith(standingComparator)
    val standingsThisRound = updatedActive.sortedWith(standingComparator)

    val roundResult = EliminationRoundResult(
      roundNumber = roundNum,
      track = track,
      standings = standingsThisRound,
      eliminated = eliminatedComp,
      advancing = advancing,
      playerEliminated = eliminatedComp?.isPlayer == true
    )

    val allUpdated = state.competitors.map { updatedMap[it.id] ?: it }
    val newHistory = state.roundHistory + roundResult

    val playerOut = roundResult.playerEliminated
    val finishedAllThree = roundNum >= TOTAL_ROUNDS || playerOut
    val finalPodium = if (roundNum >= TOTAL_ROUNDS) advancing.take(3) else emptyList()

    val playerStanding = finalPodium.indexOfFirst { it.isPlayer }
    val (bonusCoins, trophyName) = when (playerStanding) {
      0 -> 850 to "Gold Championship Trophy"
      1 -> 520 to "Silver Championship Trophy"
      2 -> 320 to "Bronze Championship Trophy"
      else -> (if (playerOut) 120 * roundNum else 0) to ""
    }

    return state.copy(
      currentRound = if (finishedAllThree) roundNum else roundNum + 1,
      competitors = allUpdated,
      roundHistory = newHistory,
      lastRoundResult = roundResult,
      finalPodium = finalPodium,
      bonusCoins = bonusCoins,
      trophyAwarded = trophyName,
      isComplete = finishedAllThree
    )
  }
}
