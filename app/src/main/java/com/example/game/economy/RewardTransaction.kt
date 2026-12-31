package com.example.game.economy

import com.example.game.model.PlayerSaveState
import java.util.Calendar
import java.util.TimeZone

enum class RewardSource {
  RACE,
  TOURNAMENT,
  CHAMPIONSHIP,
  LEVEL_MILESTONE,
  ACHIEVEMENT,
  DAILY_REWARD,
  PURCHASE_UPGRADE,
  PURCHASE_UNICORN,
  PURCHASE_RIDER,
  PURCHASE_TRACK
}

data class RewardTransaction(
  val transactionId: String,
  val source: RewardSource,
  val coinsDelta: Int,
  val xpDelta: Int,
  val trophiesDelta: Int,
  val label: String,
  val epochDay: Long = 0L
)

data class EconomyOutcome(
  val success: Boolean,
  val save: PlayerSaveState,
  val transaction: RewardTransaction? = null,
  val failureReason: String? = null
)

/**
 * Testable calendar-day clock abstraction (compatible with Android minSdk 24
 * without requiring java.time desugaring).
 */
interface DailyClock {
  fun currentEpochDay(): Long
}

class SystemDailyClock(
  private val timeZone: TimeZone = TimeZone.getDefault()
) : DailyClock {
  override fun currentEpochDay(): Long {
    val cal = Calendar.getInstance(timeZone)
    val year = cal.get(Calendar.YEAR)
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    // Pure UTC-normalized calendar day index so DST transitions never shorten/lengthen a day
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.clear()
    utc.set(year, Calendar.JANUARY, 1)
    utc.add(Calendar.DAY_OF_YEAR, dayOfYear - 1)
    return utc.timeInMillis / 86_400_000L
  }
}
