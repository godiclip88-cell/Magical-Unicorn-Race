package com.example.game.engine

import com.example.game.model.ChampionshipPhase
import com.example.game.model.ChampionshipReward
import com.example.game.model.ChampionshipStanding
import com.example.game.model.ChampionshipTierDef
import com.example.game.model.EliminationChampionshipState
import com.example.game.model.EliminationCompetitor
import com.example.game.model.EliminationRecord
import com.example.game.model.EliminationRoundResult
import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState
import com.example.game.model.RacerFinishEntry
import com.example.game.model.RiderDef
import com.example.game.model.TrackDef
import com.example.game.model.UnicornDef
import java.util.UUID

/**
 * Pure Kotlin state engine for the Royal Elimination Championship.
 * Rules strictly enforced:
 * - Exactly 3 consecutive rounds on 3 distinct tracks (NO 4th race / NO extra final).
 * - Starts with 6 competitors:
 *   Round 1: 6 race -> 6th place eliminated (5 advance)
 *   Round 2: 5 race -> 5th place eliminated (4 advance)
 *   Round 3: 4 race -> 4th place eliminated (3 remain on Final Podium)
 * - Points per round: 1st=100, 2nd=80, 3rd=60, 4th=40, 5th=20, 6th=10.
 * - Tie-breakers: (1) cumulative points desc, (2) cumulative time asc, (3) best individual rank asc.
 * - Duplicate round submissions, eliminated re-entry, invalid transitions, and duplicate reward claims are blocked.
 */
object EliminationLogic {
  const val TOTAL_ROUNDS = 3
  const val INITIAL_PARTICIPANTS = 6
  const val ENTRY_COST_COINS = 0
  const val REQUIRED_TROPHIES = 0
  val ROUND_POINTS = listOf(100, 80, 60, 40, 20, 10)

  // Economy-aligned rewards (matches existing Unicorn Royal Racing progression values)
  const val GOLD_BONUS_COINS = 850
  const val SILVER_BONUS_COINS = 520
  const val BRONZE_BONUS_COINS = 320
  const val GOLD_BONUS_TROPHIES = 2
  const val SILVER_BONUS_TROPHIES = 1
  const val BRONZE_BONUS_TROPHIES = 0
  const val PARTICIPATION_COINS_PER_ROUND = 120

  fun pointsForRank(rank: Int): Int {
    val idx = (rank - 1).coerceIn(0, ROUND_POINTS.lastIndex)
    return ROUND_POINTS[idx]
  }

  fun expectedActiveCountForRound(roundNumber: Int): Int =
    (INITIAL_PARTICIPANTS - (roundNumber - 1)).coerceIn(4, INITIAL_PARTICIPANTS)

  fun createChampionship(
    tracks: List<TrackDef>,
    playerUnicorn: UnicornDef,
    playerRider: RiderDef,
    playerCustomName: String,
    championshipId: String = "champ_${UUID.randomUUID().toString().take(8)}",
    tier: ChampionshipTierDef = ChampionshipProgression.royalTier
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

    val competitors = ArrayList<EliminationCompetitor>(INITIAL_PARTICIPANTS)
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
    for (i in 0 until INITIAL_PARTICIPANTS - 1) {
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
      championshipId = championshipId,
      tracks = chosenTracks,
      currentRound = 1,
      phase = ChampionshipPhase.PARTICIPANTS,
      competitors = competitors,
      tierId = tier.id
    )
  }

  /**
   * Progression-guarded entry point. Returns null if [tier] is locked for [save],
   * preventing direct entry into locked championships.
   */
  fun createChampionshipIfUnlocked(
    tier: ChampionshipTierDef,
    tracks: List<TrackDef>,
    playerUnicorn: UnicornDef,
    playerRider: RiderDef,
    playerCustomName: String,
    save: PlayerSaveState,
    championshipId: String = "champ_${UUID.randomUUID().toString().take(8)}"
  ): EliminationChampionshipState? {
    if (!ChampionshipProgression.canEnterTier(tier.id, save)) return null
    return createChampionship(
      tracks = tracks,
      playerUnicorn = playerUnicorn,
      playerRider = playerRider,
      playerCustomName = playerCustomName,
      championshipId = championshipId,
      tier = tier
    )
  }

  fun activeCompetitors(state: EliminationChampionshipState): List<EliminationCompetitor> =
    state.competitors.filter { it.eliminatedInRound == null }

  fun eliminatedCompetitors(state: EliminationChampionshipState): List<EliminationCompetitor> =
    state.competitors.filter { it.eliminatedInRound != null }
      .sortedWith(compareByDescending<EliminationCompetitor> { it.eliminatedInRound ?: 0 }.then(standingComparator))

  val standingComparator = Comparator<EliminationCompetitor> { a, b ->
    val ptsCmp = b.totalPoints.compareTo(a.totalPoints)
    if (ptsCmp != 0) return@Comparator ptsCmp
    val timeCmp = a.cumulativeTime.compareTo(b.cumulativeTime)
    if (timeCmp != 0) return@Comparator timeCmp
    a.bestRank.compareTo(b.bestRank)
  }

  fun buildFullStandings(state: EliminationChampionshipState): List<ChampionshipStanding> {
    val active = activeCompetitors(state).sortedWith(standingComparator)
    val eliminated = eliminatedCompetitors(state)
    val combined = active + eliminated
    return combined.mapIndexed { idx, comp ->
      ChampionshipStanding(
        position = idx + 1,
        competitor = comp,
        isEliminated = comp.eliminatedInRound != null,
        eliminatedInRound = comp.eliminatedInRound
      )
    }
  }

  fun openRoundIntro(state: EliminationChampionshipState): EliminationChampionshipState {
    if (state.isComplete || state.currentRound > TOTAL_ROUNDS) return state
    return state.copy(phase = ChampionshipPhase.ROUND_INTRO)
  }

  fun beginRoundRace(state: EliminationChampionshipState): EliminationChampionshipState {
    if (state.isComplete || state.currentRound > TOTAL_ROUNDS) return state
    if (state.currentRound in state.completedRoundNumbers) return state
    return state.copy(phase = ChampionshipPhase.RACING)
  }

  fun advanceAfterRoundResults(state: EliminationChampionshipState): EliminationChampionshipState {
    if (state.isComplete || state.currentRound > TOTAL_ROUNDS) {
      return state.copy(phase = ChampionshipPhase.COMPLETED)
    }
    return if (state.phase == ChampionshipPhase.ROUND_RESULTS) {
      state.copy(phase = ChampionshipPhase.ROUND_INTRO)
    } else {
      state
    }
  }

  /**
   * Processes results for [roundNumber] (defaults to [state.currentRound]).
   * Guards against duplicate submissions, invalid round numbers, and eliminated re-entry.
   */
  fun applyRoundResults(
    state: EliminationChampionshipState,
    finishEntries: List<RacerFinishEntry>,
    roundNumber: Int = state.currentRound
  ): EliminationChampionshipState {
    if (state.isComplete || state.phase == ChampionshipPhase.COMPLETED) return state
    if (roundNumber != state.currentRound || roundNumber < 1 || roundNumber > TOTAL_ROUNDS) return state
    if (roundNumber in state.completedRoundNumbers) return state

    val active = activeCompetitors(state)
    if (active.size < 2) return state

    val track = state.tracks[(roundNumber - 1).coerceIn(0, state.tracks.lastIndex)]
    val activeIds = active.map { it.id }.toSet()

    // Strictly ignore any eliminated competitor IDs if accidentally present in finishEntries
    val entryById = finishEntries
      .filter { it.competitorId in activeIds }
      .associateBy { it.competitorId }

    val orderedActive = active.sortedWith(Comparator { a, b ->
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

    // Assign updated round stats + official points
    val updatedMap = state.competitors.associateBy { it.id }.toMutableMap()
    val updatedActive = orderedActive.mapIndexed { idx, comp ->
      val rank = idx + 1
      val pts = pointsForRank(rank)
      val rTime = (entryById[comp.id]?.finishTime ?: (95f + idx * 1.4f)).coerceAtLeast(0.01f)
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
    val lastPlaceIdx = updatedActive.lastIndex
    val eliminatedComp = updatedActive.lastOrNull()?.copy(eliminatedInRound = roundNumber)
    if (eliminatedComp != null) {
      updatedMap[eliminatedComp.id] = eliminatedComp
    }

    val newEliminationRecords = if (eliminatedComp != null) {
      state.eliminationRecords + EliminationRecord(
        roundNumber = roundNumber,
        trackId = track.id,
        competitorId = eliminatedComp.id,
        competitorName = eliminatedComp.name,
        rankInRound = lastPlaceIdx + 1,
        totalPoints = eliminatedComp.totalPoints,
        cumulativeTime = eliminatedComp.cumulativeTime
      )
    } else {
      state.eliminationRecords
    }

    val advancing = updatedActive.dropLast(1).sortedWith(standingComparator)
    val standingsThisRound = updatedActive.sortedWith(standingComparator)

    val roundResult = EliminationRoundResult(
      roundNumber = roundNumber,
      track = track,
      standings = standingsThisRound,
      eliminated = eliminatedComp,
      advancing = advancing,
      playerEliminated = eliminatedComp?.isPlayer == true
    )

    val allUpdated = state.competitors.map { updatedMap[it.id] ?: it }
    val newHistory = state.roundHistory + roundResult
    val newCompletedRounds = state.completedRoundNumbers + roundNumber

    val playerOut = roundResult.playerEliminated
    val finishedAllThree = roundNumber >= TOTAL_ROUNDS || playerOut
    val finalPodium = if (roundNumber >= TOTAL_ROUNDS) advancing.take(3) else emptyList()

    val tier = ChampionshipProgression.tierById(state.tierId)
    val reward = buildReward(state.championshipId, tier, finalPodium, playerOut, roundNumber)

    return state.copy(
      currentRound = if (finishedAllThree) roundNumber else roundNumber + 1,
      phase = ChampionshipPhase.ROUND_RESULTS,
      competitors = allUpdated,
      roundHistory = newHistory,
      completedRoundNumbers = newCompletedRounds,
      eliminationRecords = newEliminationRecords,
      lastRoundResult = roundResult,
      finalPodium = finalPodium,
      reward = reward,
      bonusCoins = reward.bonusCoins,
      trophyAwarded = reward.trophyName,
      isComplete = finishedAllThree
    )
  }

  private fun buildReward(
    championshipId: String,
    tier: ChampionshipTierDef,
    finalPodium: List<EliminationCompetitor>,
    playerOut: Boolean,
    roundNumber: Int
  ): ChampionshipReward {
    val playerStanding = finalPodium.indexOfFirst { it.isPlayer }
    return when (playerStanding) {
      0 -> ChampionshipReward(
        championshipId = championshipId,
        bonusCoins = tier.goldBonusCoins,
        bonusTrophies = tier.goldBonusTrophies,
        medalTier = "GOLD",
        trophyName = if (tier.unlocksChampionAchievement) "Gold Championship Trophy" else "${tier.shortName} Gold Trophy",
        unlocksChampionAchievement = tier.unlocksChampionAchievement
      )
      1 -> ChampionshipReward(
        championshipId = championshipId,
        bonusCoins = tier.silverBonusCoins,
        bonusTrophies = tier.silverBonusTrophies,
        medalTier = "SILVER",
        trophyName = if (tier.unlocksChampionAchievement) "Silver Championship Trophy" else "${tier.shortName} Silver Trophy",
        unlocksChampionAchievement = false
      )
      2 -> ChampionshipReward(
        championshipId = championshipId,
        bonusCoins = tier.bronzeBonusCoins,
        bonusTrophies = tier.bronzeBonusTrophies,
        medalTier = "BRONZE",
        trophyName = if (tier.unlocksChampionAchievement) "Bronze Championship Trophy" else "${tier.shortName} Bronze Trophy",
        unlocksChampionAchievement = false
      )
      else -> ChampionshipReward(
        championshipId = championshipId,
        bonusCoins = if (playerOut) tier.participationCoinsPerRound * roundNumber else 0,
        bonusTrophies = 0,
        medalTier = "",
        trophyName = "",
        unlocksChampionAchievement = false
      )
    }
  }

  /**
   * Idempotently claims the championship completion reward. Returns null if the reward was
   * already claimed in this state or already recorded in [alreadyClaimedIds].
   */
  fun claimFinalReward(
    state: EliminationChampionshipState,
    alreadyClaimedIds: Set<String>
  ): Pair<EliminationChampionshipState, ChampionshipReward?> {
    if (!state.isComplete) return state to null
    if (state.rewardClaimed || state.championshipId in alreadyClaimedIds) {
      return state.copy(rewardClaimed = true) to null
    }
    val claimed = state.copy(rewardClaimed = true)
    return claimed to state.reward
  }
}
