package com.example.game.ai

import com.example.game.engine.ChampionshipProgression

/**
 * Decision-quality and reaction profile mapped directly onto the five existing
 * [ChampionshipProgression] tiers (plus Quick Race / Tournament defaults).
 *
 * Uses the existing [aiStrengthScale] verbatim and scales tactical intelligence
 * (decision cadence, lookahead, lane discipline, boost efficiency) strictly
 * monotonically from Beginner to Royal.
 */
data class AiDifficultyProfile(
  val tierId: String,
  val label: String,
  val tierOrder: Int,
  val aiStrengthScale: Float,
  val minDecisionIntervalSec: Float,
  val maxDecisionIntervalSec: Float,
  val hazardLookaheadMeters: Float,
  val boostPadLookaheadMeters: Float,
  val tacticalEfficiency: Float,
  val hesitationChance: Float,
  val overtakeSkill: Float,
  val boostDiscipline: Float,
  val laneStabilityBonus: Float
) {
  companion object {
    val BEGINNER = AiDifficultyProfile(
      tierId = ChampionshipProgression.BEGINNER_TIER_ID,
      label = "Beginner",
      tierOrder = 1,
      aiStrengthScale = 0.88f,
      minDecisionIntervalSec = 0.64f,
      maxDecisionIntervalSec = 0.90f,
      hazardLookaheadMeters = 20f,
      boostPadLookaheadMeters = 18f,
      tacticalEfficiency = 0.56f,
      hesitationChance = 0.24f,
      overtakeSkill = 0.52f,
      boostDiscipline = 0.55f,
      laneStabilityBonus = 0.35f
    )

    val AMATEUR = AiDifficultyProfile(
      tierId = ChampionshipProgression.AMATEUR_TIER_ID,
      label = "Amateur",
      tierOrder = 2,
      aiStrengthScale = 0.94f,
      minDecisionIntervalSec = 0.48f,
      maxDecisionIntervalSec = 0.68f,
      hazardLookaheadMeters = 25f,
      boostPadLookaheadMeters = 22f,
      tacticalEfficiency = 0.68f,
      hesitationChance = 0.14f,
      overtakeSkill = 0.66f,
      boostDiscipline = 0.68f,
      laneStabilityBonus = 0.48f
    )

    val ADVANCED = AiDifficultyProfile(
      tierId = ChampionshipProgression.ADVANCED_TIER_ID,
      label = "Advanced",
      tierOrder = 3,
      aiStrengthScale = 1.00f,
      minDecisionIntervalSec = 0.35f,
      maxDecisionIntervalSec = 0.50f,
      hazardLookaheadMeters = 30f,
      boostPadLookaheadMeters = 26f,
      tacticalEfficiency = 0.80f,
      hesitationChance = 0.08f,
      overtakeSkill = 0.80f,
      boostDiscipline = 0.80f,
      laneStabilityBonus = 0.60f
    )

    val PROFESSIONAL = AiDifficultyProfile(
      tierId = ChampionshipProgression.PROFESSIONAL_TIER_ID,
      label = "Professional",
      tierOrder = 4,
      aiStrengthScale = 1.06f,
      minDecisionIntervalSec = 0.25f,
      maxDecisionIntervalSec = 0.36f,
      hazardLookaheadMeters = 35f,
      boostPadLookaheadMeters = 31f,
      tacticalEfficiency = 0.91f,
      hesitationChance = 0.03f,
      overtakeSkill = 0.91f,
      boostDiscipline = 0.91f,
      laneStabilityBonus = 0.72f
    )

    val ROYAL = AiDifficultyProfile(
      tierId = ChampionshipProgression.ROYAL_TIER_ID,
      label = "Royal",
      tierOrder = 5,
      aiStrengthScale = 1.12f,
      minDecisionIntervalSec = 0.18f,
      maxDecisionIntervalSec = 0.27f,
      hazardLookaheadMeters = 40f,
      boostPadLookaheadMeters = 36f,
      tacticalEfficiency = 1.00f,
      hesitationChance = 0.00f,
      overtakeSkill = 1.00f,
      boostDiscipline = 1.00f,
      laneStabilityBonus = 0.82f
    )

    val allProfiles: List<AiDifficultyProfile> = listOf(
      BEGINNER, AMATEUR, ADVANCED, PROFESSIONAL, ROYAL
    )

    fun forTierId(tierId: String?): AiDifficultyProfile = when (tierId) {
      ChampionshipProgression.BEGINNER_TIER_ID -> BEGINNER
      ChampionshipProgression.AMATEUR_TIER_ID -> AMATEUR
      ChampionshipProgression.ADVANCED_TIER_ID -> ADVANCED
      ChampionshipProgression.PROFESSIONAL_TIER_ID -> PROFESSIONAL
      ChampionshipProgression.ROYAL_TIER_ID -> ROYAL
      else -> ADVANCED
    }

    /**
     * Resolves an appropriate AI intelligence profile for Quick Race / Tournament
     * races based on the effective AI strength scale.
     */
    fun forStrengthScale(aiStrengthScale: Float): AiDifficultyProfile = when {
      aiStrengthScale <= 0.90f -> BEGINNER
      aiStrengthScale <= 0.97f -> AMATEUR
      aiStrengthScale <= 1.03f -> ADVANCED
      aiStrengthScale <= 1.09f -> PROFESSIONAL
      else -> ROYAL
    }
  }
}
