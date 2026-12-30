package com.example.game.data

import com.example.game.engine.ChampionshipProgression
import com.example.game.engine.EliminationLogic
import com.example.game.model.ChampionshipPhase
import com.example.game.model.ChampionshipReward
import com.example.game.model.EliminationChampionshipState
import com.example.game.model.EliminationCompetitor
import com.example.game.model.EliminationRecord
import com.example.game.model.EliminationRoundResult
import com.example.game.model.GameCatalog

/**
 * Pure-JVM, backward-compatible string serializer for [EliminationChampionshipState].
 * Stores only compact catalog IDs, scores, times, elimination records, and reward state
 * inside Android DataStore without external JSON dependencies or breaking v1/v2 save keys.
 */
object ChampionshipSerializer {
  private const val VERSION = "URR_CHAMP_V1"

  private fun esc(s: String): String =
    s.replace("\\", "\\\\")
      .replace("\n", "\\n")
      .replace("|", "\\p")
      .replace(";", "\\s")
      .replace("=", "\\e")

  private fun unesc(s: String): String {
    val sb = StringBuilder(s.length)
    var i = 0
    while (i < s.length) {
      val ch = s[i]
      if (ch == '\\' && i + 1 < s.length) {
        when (s[i + 1]) {
          '\\' -> sb.append('\\')
          'n' -> sb.append('\n')
          'p' -> sb.append('|')
          's' -> sb.append(';')
          'e' -> sb.append('=')
          else -> sb.append(s[i + 1])
        }
        i += 2
      } else {
        sb.append(ch)
        i++
      }
    }
    return sb.toString()
  }

  fun encode(state: EliminationChampionshipState): String {
    val lines = ArrayList<String>()
    lines.add(VERSION)
    lines.add("id=${esc(state.championshipId)}")
    lines.add("tierId=${esc(state.tierId)}")
    lines.add("round=${state.currentRound}")
    lines.add("phase=${state.phase.name}")
    lines.add("complete=${state.isComplete}")
    lines.add("rewardClaimed=${state.rewardClaimed}")
    lines.add("bonusCoins=${state.bonusCoins}")
    lines.add("trophy=${esc(state.trophyAwarded)}")
    lines.add("tracks=${state.tracks.joinToString(",") { esc(it.id) }}")
    lines.add("completedRounds=${state.completedRoundNumbers.sorted().joinToString(",")}")
    lines.add("podium=${state.finalPodium.joinToString(",") { esc(it.id) }}")

    val rw = state.reward
    lines.add(
      "reward=${esc(rw.championshipId)}|${rw.bonusCoins}|${rw.bonusTrophies}|${esc(rw.medalTier)}|${esc(rw.trophyName)}|${rw.unlocksChampionAchievement}"
    )

    for (c in state.competitors) {
      lines.add(
        "comp=" + listOf(
          esc(c.id),
          esc(c.name),
          c.isPlayer.toString(),
          esc(c.unicorn.id),
          esc(c.rider.id),
          c.aiVariance.toString(),
          c.roundRanks.joinToString(","),
          c.roundTimes.joinToString(","),
          c.roundPoints.joinToString(","),
          c.totalPoints.toString(),
          c.cumulativeTime.toString(),
          c.bestRank.toString(),
          c.eliminatedInRound?.toString() ?: ""
        ).joinToString("|")
      )
    }

    for (r in state.eliminationRecords) {
      lines.add(
        "elim=" + listOf(
          r.roundNumber.toString(),
          esc(r.trackId),
          esc(r.competitorId),
          esc(r.competitorName),
          r.rankInRound.toString(),
          r.totalPoints.toString(),
          r.cumulativeTime.toString()
        ).joinToString("|")
      )
    }

    for (h in state.roundHistory) {
      lines.add(
        "hist=" + listOf(
          h.roundNumber.toString(),
          esc(h.track.id),
          h.standings.joinToString(",") { esc(it.id) },
          h.eliminated?.id?.let { esc(it) } ?: "",
          h.advancing.joinToString(",") { esc(it.id) },
          h.playerEliminated.toString()
        ).joinToString("|")
      )
    }

    return lines.joinToString("\n")
  }

  fun decode(raw: String): EliminationChampionshipState? {
    if (raw.isBlank()) return null
    return runCatching {
      val lines = raw.split("\n")
      if (lines.firstOrNull() != VERSION) return null

      var champId = ""
      var tierId = ChampionshipProgression.ROYAL_TIER_ID
      var currentRound = 1
      var phase = ChampionshipPhase.SETUP
      var isComplete = false
      var rewardClaimed = false
      var bonusCoins = 0
      var trophyAwarded = ""
      var trackIds: List<String> = emptyList()
      var completedRounds: Set<Int> = emptySet()
      var podiumIds: List<String> = emptyList()
      var reward = ChampionshipReward()
      val comps = ArrayList<EliminationCompetitor>(6)
      val elimRecords = ArrayList<EliminationRecord>()
      val histRaw = ArrayList<List<String>>()

      for (i in 1 until lines.size) {
        val line = lines[i]
        val eqIdx = line.indexOf('=')
        if (eqIdx <= 0) continue
        val key = line.substring(0, eqIdx)
        val value = line.substring(eqIdx + 1)
        when (key) {
          "id" -> champId = unesc(value)
          "tierId" -> tierId = unesc(value).ifBlank { ChampionshipProgression.ROYAL_TIER_ID }
          "round" -> currentRound = (value.toIntOrNull() ?: 1).coerceIn(1, EliminationLogic.TOTAL_ROUNDS)
          "phase" -> phase = runCatching { ChampionshipPhase.valueOf(value) }.getOrDefault(ChampionshipPhase.SETUP)
          "complete" -> isComplete = value.toBoolean()
          "rewardClaimed" -> rewardClaimed = value.toBoolean()
          "bonusCoins" -> bonusCoins = value.toIntOrNull() ?: 0
          "trophy" -> trophyAwarded = unesc(value)
          "tracks" -> trackIds = value.split(",").filter { it.isNotBlank() }.map { unesc(it) }
          "completedRounds" -> completedRounds = value.split(",").mapNotNull { it.toIntOrNull() }.toSet()
          "podium" -> podiumIds = value.split(",").filter { it.isNotBlank() }.map { unesc(it) }
          "reward" -> {
            val p = value.split("|")
            if (p.size >= 6) {
              reward = ChampionshipReward(
                championshipId = unesc(p[0]),
                bonusCoins = p[1].toIntOrNull() ?: 0,
                bonusTrophies = p[2].toIntOrNull() ?: 0,
                medalTier = unesc(p[3]),
                trophyName = unesc(p[4]),
                unlocksChampionAchievement = p[5].toBoolean()
              )
            }
          }
          "comp" -> {
            val p = value.split("|")
            if (p.size >= 13) {
              comps.add(
                EliminationCompetitor(
                  id = unesc(p[0]),
                  name = unesc(p[1]),
                  isPlayer = p[2].toBoolean(),
                  unicorn = GameCatalog.unicornById(unesc(p[3])),
                  rider = GameCatalog.riderById(unesc(p[4])),
                  aiVariance = p[5].toFloatOrNull() ?: 1.0f,
                  roundRanks = p[6].split(",").mapNotNull { it.toIntOrNull() },
                  roundTimes = p[7].split(",").mapNotNull { it.toFloatOrNull() },
                  roundPoints = p[8].split(",").mapNotNull { it.toIntOrNull() },
                  totalPoints = p[9].toIntOrNull() ?: 0,
                  cumulativeTime = p[10].toFloatOrNull() ?: 0f,
                  bestRank = p[11].toIntOrNull() ?: 6,
                  eliminatedInRound = p[12].toIntOrNull()
                )
              )
            }
          }
          "elim" -> {
            val p = value.split("|")
            if (p.size >= 7) {
              elimRecords.add(
                EliminationRecord(
                  roundNumber = p[0].toIntOrNull() ?: 1,
                  trackId = unesc(p[1]),
                  competitorId = unesc(p[2]),
                  competitorName = unesc(p[3]),
                  rankInRound = p[4].toIntOrNull() ?: 6,
                  totalPoints = p[5].toIntOrNull() ?: 0,
                  cumulativeTime = p[6].toFloatOrNull() ?: 0f
                )
              )
            }
          }
          "hist" -> {
            val p = value.split("|")
            if (p.size >= 6) histRaw.add(p)
          }
        }
      }

      if (champId.isBlank() || comps.size != EliminationLogic.INITIAL_PARTICIPANTS || trackIds.size != EliminationLogic.TOTAL_ROUNDS) {
        return null
      }

      val compById = comps.associateBy { it.id }
      val tracks = trackIds.map { GameCatalog.trackById(it) }
      val podium = podiumIds.mapNotNull { compById[it] }
      val history = histRaw.map { p ->
        val rNum = p[0].toIntOrNull() ?: 1
        val track = GameCatalog.trackById(unesc(p[1]))
        val standings = p[2].split(",").filter { it.isNotBlank() }.mapNotNull { compById[unesc(it)] }
        val elim = p[3].takeIf { it.isNotBlank() }?.let { compById[unesc(it)] }
        val advancing = p[4].split(",").filter { it.isNotBlank() }.mapNotNull { compById[unesc(it)] }
        val pElim = p[5].toBoolean()
        EliminationRoundResult(rNum, track, standings, elim, advancing, pElim)
      }

      EliminationChampionshipState(
        championshipId = champId,
        tracks = tracks,
        currentRound = currentRound,
        phase = phase,
        competitors = comps,
        roundHistory = history,
        completedRoundNumbers = completedRounds,
        eliminationRecords = elimRecords,
        lastRoundResult = history.lastOrNull(),
        finalPodium = podium,
        reward = reward,
        rewardClaimed = rewardClaimed,
        bonusCoins = bonusCoins,
        trophyAwarded = trophyAwarded,
        isComplete = isComplete,
        tierId = tierId
      )
    }.getOrNull()
  }
}
