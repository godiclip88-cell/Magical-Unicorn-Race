# Phase 5 — Royal Elimination Championship System

## 1. Architecture

Phase 5 extends the existing Kotlin + Jetpack Compose + OpenGL ES 2.0 championship system without migrating engines or breaking prior phases:

- **`com.example.game.model.GameModels.kt`**: Adds `ChampionshipPhase`, `EliminationRecord`, `ChampionshipReward`, `ChampionshipStanding`, and extends `EliminationChampionshipState` & `PlayerSaveState` with backward-compatible defaults (`championshipId`, `phase`, `completedRoundNumbers`, `eliminationRecords`, `reward`, `rewardClaimed`, `claimedChampionshipRewardIds`).
- **`com.example.game.engine.EliminationLogic.kt`**: Pure Kotlin deterministic state machine managing participant setup, official scoring, elimination, tie-breaking, transition validation, duplicate-result blocking, eliminated re-entry blocking, and idempotent reward claiming.
- **`com.example.game.data.ChampionshipSerializer.kt`**: Pure-JVM escaped key/value string codec storing full championship state inside Android DataStore without external JSON libraries or breaking v1/v2 save keys.
- **`com.example.game.data.GamePreferencesRepository.kt`**: Persists `active_championship_raw` and `claimed_champ_rewards` keys.
- **`com.example.GameViewModel.kt`**: Manages `savedChampionship` recovery across restarts/activity recreation/menu returns, syncs Phase 3 character showcase & Phase 4 track environments, and guarantees single-claim rewards.
- **`com.example.ui.screens.ChampionshipSetupScreens.kt` & `EliminationScreens.kt`**: Modular Compose screens for setup/resume, 6-participant lineup, round intro, round results, and final podium.

## 2. Championship State Machine

```
SETUP ──(prepareEliminationParticipants)──► PARTICIPANTS
PARTICIPANTS ──(openChampionshipRoundIntro)──► ROUND_INTRO
ROUND_INTRO ──(beginCurrentChampionshipRoundRace)──► RACING
RACING ──(applyRoundResults)──► ROUND_RESULTS
ROUND_RESULTS ──(if round < 3 && !playerEliminated)──► ROUND_INTRO (next round)
ROUND_RESULTS ──(if round == 3 || playerEliminated)──► COMPLETED (Final Podium / Summary)
```

Guardrails:
- `applyRoundResults` rejects submissions if `isComplete`, `phase == COMPLETED`, `roundNumber != currentRound`, `roundNumber > 3`, or `roundNumber in completedRoundNumbers`.
- Eliminated competitor IDs are filtered out strictly before scoring.
- `advanceAfterRoundResults` never advances past Round 3.

## 3. Official Elimination Rules

- Exactly **6 participants** start Round 1 (1 player + 5 AI opponents) across **3 distinct tracks** from Phase 4's 10-track catalog.
- **Round 1**: 6 race → **6th place eliminated** (5 advance).
- **Round 2**: 5 race → **5th place eliminated** (4 advance).
- **Round 3**: 4 race → **4th place eliminated** (3 finalists remain).
- **No 4th race or separate final race** is ever created.

## 4. Official Scoring & Tie-Breaking

| Finish Position | Points |
|---|---|
| 1st | 100 |
| 2nd | 80 |
| 3rd | 60 |
| 4th | 40 |
| 5th | 20 |
| 6th | 10 |

Standings and final podium order use deterministic tie-breaking:
1. Highest cumulative points
2. Lowest cumulative total race time
3. Best individual race position

Eliminated participants keep their accumulated points and times in championship history and cannot advance.

## 5. Economy, Rewards & Duplicate Claim Safety

Existing economy values are preserved verbatim:
- **Entry Cost**: Free (`0` Coins, `0` Trophies).
- **1st (Champion)**: `+850` Coins, `+2` Trophies, Gold Medal, `Gold Championship Trophy`, unlocks `champ_winner` achievement.
- **2nd (Runner-Up)**: `+520` Coins, `+1` Trophy, Silver Medal, `Silver Championship Trophy`.
- **3rd (Third Place)**: `+320` Coins, Bronze Medal, `Bronze Championship Trophy`.
- **Participation (if eliminated)**: `+120 × Round` Coins.

Rewards are granted strictly once via `EliminationLogic.claimFinalReward(state, save.claimedChampionshipRewardIds)`. Claimed championship IDs are persisted in DataStore so repeated taps or restarts cannot re-grant rewards.

## 6. Persistence & Recovery

Saved inside DataStore (`unicorn_royal_racing_prefs`):
- `active_championship_raw`: `championshipId`, `currentRound`, `phase`, 3 track IDs, all 6 participants (IDs, names, unicorn/rider IDs, ranks, times, points, elimination round), `completedRoundNumbers`, `eliminationRecords`, `roundHistory`, `finalPodium`, `reward`, `rewardClaimed`.
- `claimed_champ_rewards`: String set of claimed championship IDs.
- Returning to the main menu mid-championship preserves the checkpoint at `ROUND_INTRO` (safe non-racing phase) with **Resume** and **Clear** controls on the Royal Championship Main Screen.

## 7. UI Integration

- **Main Championship Screen** (`ELIMINATION_SETUP`): Entry requirements, rewards preview, Resume/Clear saved championship card, 3 distinct track selection.
- **Participant Selection** (`ELIMINATION_PARTICIPANTS`): Player's customized unicorn/rider + 5 AI opponents with live Phase 3 3D preview behind.
- **Round Intro** (`ELIMINATION_ROUND_INTRO`): Round X/3, track name, Phase 4 track environment preview behind, active racer count, qualification slots, objective, and live standings preview for R2–R3.
- **Race HUD** (`RaceHudOverlay`): Displays `Round X/3 • N Left • SAFE/DANGER` without obstructing camera or touch controls.
- **Round Results** (`ELIMINATION_ROUND_RESULT`): All round finishers, points earned, round times, elimination banner, qualified count, and previously eliminated history.
- **Final Results** (`CHAMPIONSHIP_RESULTS`): Top 3 podium, round-by-round points, total times, eliminated history, and single-claim reward confirmation.

## 8. Test Coverage & Verification

Unit tests in `app/src/test/java/com/example/Phase5ChampionshipSystemTest.kt` cover:
- Full 6→5→4→3 three-round progression & no 4th race
- Official point table `[100, 80, 60, 40, 20, 10]`
- Cumulative points & race time calculation
- Tie-breaking by lowest cumulative time and best individual rank
- Eliminated participants blocked from re-entering/advancing
- Duplicate round result blocking
- Duplicate reward claim prevention (same state & across restart)
- Full serialization/deserialization round-trip & corrupt input safety

## 9. Known Limitations

- **Player-elimination early finish**: Consistent with existing game flow, if the player is eliminated in Round 1 or 2, the championship concludes immediately with their participation reward rather than simulating AI-only remaining rounds.
- **No device UI automation**: Because this build environment has no emulator/ADB, visual layout checking, touch ergonomics, and full Activity restart flows should still be verified on a physical device in the next phase.
