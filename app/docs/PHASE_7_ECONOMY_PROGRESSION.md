# Phase 7: Advanced Player Progression, Rewards & Game Economy

## 1. Architecture Overview
Phase 7 consolidates all coin, XP, trophy, purchase, milestone, achievement, and daily login logic into a pure-JVM, deterministic package:

`com.example.game.economy`
- `EconomyConfig.kt` — single authoritative source of constants, reward tables, milestone definitions, daily rewards, and upgrade caps.
- `RewardTransaction.kt` — `RewardSource`, `RewardTransaction`, `EconomyOutcome`, `DailyClock`, and `SystemDailyClock` (UTC-normalized calendar day index, compatible with `minSdk = 24` without `java.time` desugaring).
- `RewardClaimGuard.kt` — idempotent transaction replay guard with bounded rolling history (`MAX_PROCESSED_TX_HISTORY = 64`), plus milestone and achievement single-claim checks.
- `RewardCalculator.kt` — strictly integer-only math for Quick Race, Tournament, and Championship round payouts (eliminates the previous floating-point `1.1f` Sofia bonus multiplier).
- `UpgradeEconomy.kt` — authoritative upgrade cost formula, stat effect preview labels, validation, and safe purchase execution.
- `ProgressionRewardSystem.kt` — player-level milestone rewards, achievement evaluation + legacy alias migration + single-claim rewards, and clock-safe 7-day daily login rewards.
- `EconomyManager.kt` — unified coordinator called by `GameViewModel` for all economy mutations.

## 2. Core Formulas (Integer-Only Currency Math)
- **Player Level** (preserved): `playerLevel = max(1, 1 + totalXp / 300)`
- **Unicorn Level** (preserved): `unicornLevel = clamp(1 + unicornXp / 120, 1, 30)`
- **Race Base XP**: `110 + max(1, 7 - rank) * 35`
- **Quick Race / Tournament Coins**:
  - `basePrize = track.rewardCoins[rank - 1]`
  - `completionCoins = 10`
  - `difficultyBonusCoins = (basePrize * difficultyCoinBonusPct) / 100`
  - `levelBonusCoins = (basePrize * min(20, (playerLevel - 1) * 2)) / 100`
  - `preRiderTotal = basePrize + collectedTrackCoins + completionCoins + difficultyBonusCoins + levelBonusCoins`
  - `riderBonusCoins = if (riderId == "sofia") (preRiderTotal * 10) / 100 else 0`
  - `totalCoins = preRiderTotal + riderBonusCoins`
- **Quick Race / Tournament XP**:
  - `xpEarned = baseXp + (baseXp * difficultyXpBonusPct) / 100`
- **Royal Elimination Championship Rounds (`isChampionshipRound = true`)**:
  - `completionCoins = 0`, `difficultyBonusCoins = 0`, `levelBonusCoins = 0`, `xpEarned = baseXp`.
  - Pre-validated Phase 5 `ChampionshipReward` bonuses are applied verbatim once (never recalculated or duplicated).

## 3. Difficulty & Tournament Reward Tables
| Track Difficulty | Coin Bonus % | XP Bonus % |
| --- | --- | --- |
| Easy | 0% | 0% |
| Medium | +5% | +8% |
| Challenging | +10% | +15% |
| Expert | +15% | +20% |

Tournament cup completion bonuses remain unchanged from `GameCatalog.tournaments`, awarded when `totalPoints >= cup.rounds.size * 4`.

## 4. Upgrade Costs & Effects
Formula (authoritative in `UpgradeEconomy.costForNextLevel`):
`cost = def.baseCost + (clamp(currentLevel, 1, maxLevel) - 1) * def.stepCost`

- Max upgrade level: `30` (`EconomyConfig.MAX_UPGRADE_LEVEL`).
- All purchases validate `txId` uniqueness, `lvl < maxLevel`, and `coins >= cost` before deducting. Balance is clamped `>= 0`.
- Effect previews:
  - `speed`: `+1.4% Top Speed`
  - `acceleration`: `+1.8% Acceleration`
  - `stamina`: `+2.5% Max Stamina`
  - `recovery`: `+2.6% Recovery`
  - `boost`: `+1.0% Boost Power`
  - `agility`: `+1.6% Agility`
  - `flight`: `+0.08s Flight & +0.8% Power`

## 5. Player Level Milestones (Single-Claim)
| Level | Title | Reward |
| --- | --- | --- |
| 2 | Rising Star | +120 Coins |
| 3 | Garden Sprinter | +160 Coins |
| 5 | Royal Contender | +250 Coins, +1 Trophy |
| 8 | Elimination Challenger | +360 Coins, +1 Trophy |
| 10 | Starlight Rider | +450 Coins, +1 Trophy |
| 12 | Crown Veteran | +520 Coins, +1 Trophy |
| 15 | Celestial Legend | +650 Coins, +2 Trophies |
| 20 | Grand Empress | +900 Coins, +2 Trophies |

## 6. Achievements & Legacy Migration
All 8 existing IDs and 4 legacy aliases are preserved verbatim (`first_victory → first_win`, `fashion_icon → studio_artist`, `upg_master → upgrade_pro`, `elim_champion → champ_winner`). Four new progression achievements were added:
- `ten_races` (+140c), `first_cup` (+160c), `track_master` (+220c), `level_five` (+180c).

Existing achievements:
- `first_race` (+50c), `first_win` (+80c), `five_wins` (+180c), `winged_owner` (+200c), `studio_artist` (+75c), `upgrade_pro` (+220c), `champ_winner` (+350c, +1T), `all_tracks` (+240c).

## 7. Daily Login Reward Rules
| Day | Coins | XP | Trophies |
| --- | --- | --- | --- |
| 1 | 60 | 40 | 0 |
| 2 | 80 | 50 | 0 |
| 3 | 100 | 60 | 0 |
| 4 | 125 | 75 | 0 |
| 5 | 150 | 90 | 0 |
| 6 | 180 | 110 | 0 |
| 7 | 240 | 150 | 1 |

- Consecutive day (`today == last + 1`): advances streak (`1..7`, wrapping back to `1` after Day 7).
- Gap (`today > last + 1`): resets streak to Day 1.
- Same day (`today == last`): claim blocked.
- Backward clock rollback (`today < last`): claim blocked until device day advances past `lastDailyClaimEpochDay`.
- Timezone / DST safety: `SystemDailyClock` normalizes local calendar year + day-of-year to a UTC epoch day index.

## 8. DataStore Persistence (Additive, Non-Destructive)
All existing v1 and v2 keys in `GamePreferencesRepository` remain untouched. Five new keys were added:
- `claimed_level_milestones` (`StringSet` of ints)
- `claimed_achievement_rewards` (`StringSet`, migrated via `GameCatalog.migrateAchievementIds`)
- `last_daily_claim_epoch_day` (`Long`, default `-1L`)
- `daily_reward_streak` (`Int`, default `0`)
- `processed_economy_tx_ids` (`StringSet`, bounded to 64 entries)

## 9. Backward Compatibility & Migration
- Existing saves load seamlessly with safe empty/default values for all Phase 7 fields.
- Coins, trophies, medals, unlocked items, best times, upgrades, and achievements are preserved without reset.
- Phase 5 Royal Elimination rules (`6→5→4→3`, no 4th race), unlock thresholds, and rewards (`850/520/320`, `2/1/0` trophies) are completely unchanged.

## 10. Tests & Known Limitations
- Pure-JVM test suite: `app/src/test/java/com/example/Phase7EconomyProgressionTest.kt` covers race reward math, rank/difficulty/tournament scaling, player XP/level formula, milestones, duplicate guards, purchase validation, max upgrade cap, achievements & legacy migration, 7-day daily streak & clock edge cases, Phase 5 championship reward preservation, and legacy save defaults.
- Known limitation: No cloud backend, pay-to-win items, or randomized loot boxes exist by design; economy integrity is client-side local persistence via DataStore with idempotent claim guards. `ExampleRobolectricTest` depends on downloading `android-all-instrumented` from Maven Central and can be affected by external `HTTP 429` rate limits in sandboxed builds.
