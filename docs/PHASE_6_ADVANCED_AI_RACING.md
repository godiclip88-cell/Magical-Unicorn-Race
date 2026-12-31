# Phase 6 — Advanced AI Racing Intelligence & Competitive Gameplay

## 1. Architecture Overview

Phase 6 introduces a modular, pure-JVM tactical AI and race fairness layer under `com.example.game.ai`, preserving the existing Kotlin + Jetpack Compose + OpenGL ES 2.0 architecture and Phases 2–5 systems:

- **`AiPersonality.kt`**: Defines 4 distinct racing personalities with immutable tactical profiles (no hidden speed bonuses).
- **`AiDifficultyProfile.kt`**: Maps all 5 existing `ChampionshipProgression` tiers monotonically onto decision-quality and reaction-consistency profiles while reusing the existing `aiStrengthScale` values verbatim.
- **`AiRacingModels.kt`**: Defines canonical lane geometry constants and reusable, allocation-free evaluation snapshots (`AiDecisionInput`, `AiDecisionOutput`, `AiCompetitorSnapshot`, `AiTrackFeature`).
- **`AiRacingController.kt`**: Deterministic tactical evaluator with pre-allocated scratch arrays, covering lane selection, obstacle avoidance, smart overtaking, boost/stamina strategy, and winged flight decisions.
- **`RaceFairness.kt`**: Sub-frame finish-line crossing interpolation, deterministic simultaneous-finish ordering, actual-simulation result building, and idempotent `RaceFinishGuard`.
- **`RaceEngine.kt` & `GameViewModel.kt`**: Reuses a single `AiRacingController` + scratch structs across all AI racers, propagates `difficultyTierId` (including on championship round replays), and guards both engine-level and ViewModel-level race completion callbacks against duplicate finish events.

## 2. Racing Personalities

Personalities shape **decisions only** — none grant hidden speed multipliers:

| Personality | Tactical Tendencies |
|---|---|
| **Aggressive** | Larger overtake trigger gap (`18m`), stronger passing bonus, lower lane hysteresis, willing to boost when chasing or approaching finish. |
| **Speed-Focused** | Strongest boost-pad attraction (`4.2x`), favors clean straight racing lines, longer efficient boost bursts when stamina is healthy. |
| **Defensive** | Highest safety margin (`2.15x`), strong lane stability (`1.15`), avoids risky overtakes and holds line against pressure, conserves stamina when leading. |
| **Balanced** | Adapts smoothly between overtaking/pushing when trailing and conserving stamina when comfortably ahead. |

AI racers receive deterministic personalities via `AiPersonality.assignFor(competitorId, index)` so every race presents varied competition.

## 3. Lane Selection & Smart Overtaking

The controller evaluates 5 canonical lanes (`-4.4f, -2.2f, 0.0f, 2.2f, 4.4f` within safe half-width `5.4f`) using:

1. **Obstacle Hazard Detection**: Penalizes/blocks lanes with upcoming ground obstacles inside the difficulty-scaled lookahead window (bypassed while flying).
2. **Competitor Occupancy Avoidance**: Marks lanes occupied by nearby racers (lateral `< 1.85m`, longitudinal `[-4.2m, +11.5m]`) so AI racers avoid sharing or steering into occupied lanes.
3. **Overtaking Corridor Bonus**: Rewards clear adjacent passing lanes when closing on a rival ahead in the current lane.
4. **Boost Pad Opportunity**: Attracts AI racers onto safe boost-pad lanes (strongest for `SPEED_FOCUSED`).
5. **Anti-Weaving Hysteresis & Cooldown**: Applies current-lane stickiness and enforces `laneChangeCooldown` (`0.45–1.35s`) so AI racers hold clean lines unless reacting to immediate danger.
6. **Physical Separation**: `RaceEngine.resolveCompetitorSeparation()` prevents overlapping/passing through racers on the same flight plane while never overriding player steering control.

## 4. Boost & Stamina Strategy

- **Strict Stamina Gate**: Never activates boost below the personality threshold (minimum hard floor `12f` stamina) or while already boosting, flying, or riding a boost pad.
- **Recovery Cooldown**: Enforces `boostCooldown` after each burst (and when hitting low stamina mid-burst) so AI never activates boost continuously.
- **Situational Activation**: Accounts for finish-line sprint (`<= 260m`), overtaking opportunity, position urgency, clear lane safety, and leading-position conservation.
- **Safe Burst Sizing**: Clamps boost duration within the available stamina budget so reserves remain available.
- **Winged Flight Strategy**: Triggers flight to bypass blocked lanes, overtake in mid/late race, or sprint toward the finish while respecting existing cooldown and duration limits.

## 5. Difficulty Scaling Integration

Reuses the exact `aiStrengthScale` values from `ChampionshipProgression` (no second progression curve):

| Tier | `aiStrengthScale` | Decision Interval | Hazard Lookahead | Tactical Efficiency | Hesitation |
|---|---|---|---|---|---|
| Beginner | `0.88f` | `0.64–0.90s` | `20m` | `0.56` | `0.24` |
| Amateur | `0.94f` | `0.48–0.68s` | `25m` | `0.68` | `0.14` |
| Advanced | `1.00f` | `0.35–0.50s` | `30m` | `0.80` | `0.08` |
| Professional | `1.06f` | `0.25–0.36s` | `35m` | `0.91` | `0.03` |
| Royal | `1.12f` | `0.18–0.27s` | `40m` | `1.00` | `0.00` |

## 6. Race Fairness & Duplicate-Finish Safety

- **Sub-frame Crossing Time**: `RaceFairness.computeCrossingTime()` linearly interpolates `(prevDistance -> newDistance)` across `trackLength` within `[prevRaceTime, raceTime]`.
- **Stable Ranking**: Finished racers always precede active racers; exact ties break deterministically by `competitorId`.
- **No Predetermined Outcomes**: Results derive strictly from actual race distance, speed, and finish timestamps. Unfinished racers when the player finishes receive monotonic projected times from remaining distance and effective speed.
- **Duplicate-Finish Protection**: `RaceFinishGuard` records each racer's first crossing time once per session and emits the player finish callback at most once per race session; `GameViewModel.raceFinishHandled` provides a matching ViewModel-side guard.
- **Phase 5 Preservation**: Elimination rules (`6 → 5 → 4 → 3`, no 4th race, immediate finish if player is eliminated) and tier rewards/unlocks are completely preserved.

## 7. Performance Considerations (~3 GB RAM Target)

- **Zero per-frame allocations** in `AiRacingController.evaluate()` (reuses fixed `FloatArray`/`BooleanArray` scratch buffers and caller-owned `AiDecisionInput`/`AiDecisionOutput`).
- **Configurable decision intervals** (`0.18–0.90s`) decouple AI evaluation from every rendered frame.
- **Bounded feature scans**: Populates at most 6 competitors, 12 upcoming obstacles, and 8 upcoming boost pads inside the lookahead window.
- **Rendering unchanged**: Existing ES 2.0 shaders, `LOW`/`MEDIUM`/`HIGH`/`ULTRA` quality tiers, and 30 FPS LOW pacing are untouched.

## 8. Test Coverage

`app/src/test/java/com/example/Phase6AdvancedAiRacingTest.kt` covers:
1. Distinct decision tendencies across Aggressive, Speed-Focused, Defensive, and Balanced personalities.
2. Obstacle avoidance lane selection.
3. Occupied-lane avoidance during overtaking.
4. Anti-weaving stability & lane-change cooldown enforcement.
5. Stamina floor, cooldown, and blocked-lane boost guards.
6. Strict monotonicity across all 5 `ChampionshipProgression` difficulty tiers.
7. Valid gameplay bounds for all AI outputs across all personality/difficulty combinations.
8. Interpolated finish-line timing, simultaneous-finish ordering, and projected unfinished times.
9. Duplicate finish event rejection across active and reset race sessions.

## 9. Known Limitations

- **Projected times for lagging AI**: Consistent with the existing flow, the race concludes visually when the player crosses the finish line; AI racers still behind receive fair projected finish times based on current distance and effective speed rather than running hidden background simulation.
- **No physical-device profiling**: On-device frame-time and touch-feel verification should be performed during device QA in a subsequent phase.
