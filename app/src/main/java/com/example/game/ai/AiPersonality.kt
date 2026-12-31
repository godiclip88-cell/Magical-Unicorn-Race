package com.example.game.ai

/**
 * Modular racing personalities for AI opponents.
 * Personalities strictly influence tactical decisions (overtaking threshold,
 * safety margins, boost efficiency, racing-line preference) — they never grant
 * hidden speed bonuses.
 */
enum class AiPersonality(
  val displayName: String,
  val overtakeTriggerGap: Float,
  val overtakeBonusWeight: Float,
  val safetyMarginWeight: Float,
  val laneSwitchHysteresis: Float,
  val boostPadSeekWeight: Float,
  val boostMinStaminaRatio: Float,
  val boostBurstBaseSec: Float,
  val boostCooldownBaseSec: Float,
  val leadConservationBias: Float,
  val flightAggression: Float,
  val preferredLineAbs: Float
) {
  AGGRESSIVE(
    displayName = "Aggressive",
    overtakeTriggerGap = 18.0f,
    overtakeBonusWeight = 2.4f,
    safetyMarginWeight = 0.85f,
    laneSwitchHysteresis = 0.38f,
    boostPadSeekWeight = 1.0f,
    boostMinStaminaRatio = 0.44f,
    boostBurstBaseSec = 1.55f,
    boostCooldownBaseSec = 1.6f,
    leadConservationBias = 0.15f,
    flightAggression = 0.78f,
    preferredLineAbs = 2.2f
  ),
  SPEED_FOCUSED(
    displayName = "Speed-Focused",
    overtakeTriggerGap = 14.0f,
    overtakeBonusWeight = 1.35f,
    safetyMarginWeight = 1.05f,
    laneSwitchHysteresis = 0.65f,
    boostPadSeekWeight = 4.2f,
    boostMinStaminaRatio = 0.56f,
    boostBurstBaseSec = 1.85f,
    boostCooldownBaseSec = 2.1f,
    leadConservationBias = 0.30f,
    flightAggression = 0.68f,
    preferredLineAbs = 0.0f
  ),
  DEFENSIVE(
    displayName = "Defensive",
    overtakeTriggerGap = 9.5f,
    overtakeBonusWeight = 0.80f,
    safetyMarginWeight = 2.15f,
    laneSwitchHysteresis = 1.15f,
    boostPadSeekWeight = 0.75f,
    boostMinStaminaRatio = 0.64f,
    boostBurstBaseSec = 1.15f,
    boostCooldownBaseSec = 2.6f,
    leadConservationBias = 0.68f,
    flightAggression = 0.42f,
    preferredLineAbs = 0.0f
  ),
  BALANCED(
    displayName = "Balanced",
    overtakeTriggerGap = 13.5f,
    overtakeBonusWeight = 1.50f,
    safetyMarginWeight = 1.35f,
    laneSwitchHysteresis = 0.72f,
    boostPadSeekWeight = 1.35f,
    boostMinStaminaRatio = 0.52f,
    boostBurstBaseSec = 1.45f,
    boostCooldownBaseSec = 2.0f,
    leadConservationBias = 0.40f,
    flightAggression = 0.58f,
    preferredLineAbs = 0.0f
  );

  companion object {
    private val ORDER = values()

    /**
     * Deterministically assigns a varied personality to each AI competitor so
     * races always feature diverse tactical styles without relying on random state.
     */
    fun assignFor(competitorId: String, index: Int): AiPersonality {
      val slot = when (competitorId) {
        "ai_1" -> 0 // AGGRESSIVE
        "ai_2" -> 1 // SPEED_FOCUSED
        "ai_3" -> 2 // DEFENSIVE
        "ai_4" -> 3 // BALANCED
        "ai_5" -> 0 // AGGRESSIVE
        else -> (index.coerceAtLeast(0)) % ORDER.size
      }
      return ORDER[slot]
    }
  }
}
