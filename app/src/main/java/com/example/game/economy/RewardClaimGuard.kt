package com.example.game.economy

/**
 * Pure-JVM idempotent guard preventing duplicate rewards, duplicate milestone/achievement
 * claims, and duplicate purchase transactions.
 */
object RewardClaimGuard {
  fun canProcessTransaction(txId: String, processedIds: Set<String>): Boolean =
    txId.isNotBlank() && txId !in processedIds

  fun recordTransaction(txId: String, processedIds: Set<String>): Set<String> {
    if (txId.isBlank()) return processedIds
    val ordered = LinkedHashSet<String>(processedIds.size + 1)
    ordered.addAll(processedIds)
    ordered.add(txId)
    while (ordered.size > EconomyConfig.MAX_PROCESSED_TX_HISTORY) {
      val first = ordered.iterator()
      if (first.hasNext()) {
        first.next()
        first.remove()
      } else {
        break
      }
    }
    return ordered
  }

  fun canClaimMilestone(level: Int, claimedMilestones: Set<Int>): Boolean =
    level > 0 && level !in claimedMilestones

  fun canClaimAchievement(canonicalId: String, claimedIds: Set<String>): Boolean =
    canonicalId.isNotBlank() && canonicalId !in claimedIds
}
