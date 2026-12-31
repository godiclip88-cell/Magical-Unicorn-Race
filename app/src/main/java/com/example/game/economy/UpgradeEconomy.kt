package com.example.game.economy

import com.example.game.model.GameCatalog
import com.example.game.model.PlayerSaveState
import com.example.game.model.UpgradeDef

data class UpgradeValidation(
  val allowed: Boolean,
  val currentLevel: Int,
  val maxLevel: Int,
  val cost: Int,
  val reason: String? = null
)

/**
 * Authoritative upgrade pricing, effect previews, and purchase validation.
 * Pure integer currency calculations; never allows negative balance,
 * exceeding maxLevel, or duplicate transaction execution.
 */
object UpgradeEconomy {
  fun costForNextLevel(def: UpgradeDef, currentLevel: Int): Int {
    val safeLvl = currentLevel.coerceIn(1, def.maxLevel)
    return (def.baseCost + (safeLvl - 1) * def.stepCost).coerceAtLeast(0)
  }

  fun effectLabelForKey(key: String): String = when (key) {
    "speed" -> "+1.4% Top Speed"
    "acceleration" -> "+1.8% Acceleration"
    "stamina" -> "+2.5% Max Stamina"
    "recovery" -> "+2.6% Recovery"
    "boost" -> "+1.0% Boost Power"
    "agility" -> "+1.6% Agility"
    "flight" -> "+0.08s Flight & +0.8% Power"
    else -> "+1% Stat"
  }

  fun validateUpgrade(save: PlayerSaveState, key: String): UpgradeValidation {
    val def = GameCatalog.upgrades.find { it.key == key }
      ?: return UpgradeValidation(false, 0, EconomyConfig.MAX_UPGRADE_LEVEL, 0, "Unknown upgrade")
    val lvl = save.upgradeLevel(key)
    val maxLvl = def.maxLevel.coerceAtMost(EconomyConfig.MAX_UPGRADE_LEVEL)
    if (lvl >= maxLvl) {
      return UpgradeValidation(false, lvl, maxLvl, 0, "Max level reached")
    }
    val cost = costForNextLevel(def, lvl)
    if (save.coins < cost) {
      return UpgradeValidation(false, lvl, maxLvl, cost, "Insufficient coins")
    }
    return UpgradeValidation(true, lvl, maxLvl, cost, null)
  }

  fun purchaseUpgrade(
    save: PlayerSaveState,
    key: String,
    transactionId: String
  ): EconomyOutcome {
    if (!RewardClaimGuard.canProcessTransaction(transactionId, save.processedTransactionIds)) {
      return EconomyOutcome(false, save, failureReason = "Duplicate purchase transaction")
    }
    val def = GameCatalog.upgrades.find { it.key == key }
      ?: return EconomyOutcome(false, save, failureReason = "Unknown upgrade")
    val check = validateUpgrade(save, key)
    if (!check.allowed) {
      return EconomyOutcome(false, save, failureReason = check.reason)
    }

    val newCoins = (save.coins - check.cost).coerceAtLeast(0)
    val nextLvl = (check.currentLevel + 1).coerceAtMost(check.maxLevel)
    val updatedTx = RewardClaimGuard.recordTransaction(transactionId, save.processedTransactionIds)

    val updatedSave = when (key) {
      "speed" -> save.copy(coins = newCoins, upgradeSpeed = nextLvl, processedTransactionIds = updatedTx)
      "acceleration" -> save.copy(coins = newCoins, upgradeAcceleration = nextLvl, processedTransactionIds = updatedTx)
      "stamina" -> save.copy(coins = newCoins, upgradeStamina = nextLvl, processedTransactionIds = updatedTx)
      "recovery" -> save.copy(coins = newCoins, upgradeRecovery = nextLvl, processedTransactionIds = updatedTx)
      "boost" -> save.copy(coins = newCoins, upgradeBoost = nextLvl, processedTransactionIds = updatedTx)
      "agility" -> save.copy(coins = newCoins, upgradeAgility = nextLvl, processedTransactionIds = updatedTx)
      "flight" -> save.copy(coins = newCoins, upgradeFlight = nextLvl, processedTransactionIds = updatedTx)
      else -> return EconomyOutcome(false, save, failureReason = "Unsupported upgrade")
    }

    val tx = RewardTransaction(
      transactionId = transactionId,
      source = RewardSource.PURCHASE_UPGRADE,
      coinsDelta = -check.cost,
      xpDelta = 0,
      trophiesDelta = 0,
      label = "${def.name} Lv $nextLvl"
    )
    return EconomyOutcome(true, updatedSave, transaction = tx)
  }
}
