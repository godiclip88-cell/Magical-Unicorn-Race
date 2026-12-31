package com.example.game.engine

import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.ai.AiDecisionInput
import com.example.game.ai.AiDecisionOutput
import com.example.game.ai.AiDifficultyProfile
import com.example.game.ai.AiPersonality
import com.example.game.ai.AiRacingController
import com.example.game.ai.RaceFairness
import com.example.game.ai.RaceFinishGuard
import com.example.game.asset.CharacterAssetRepository
import com.example.game.asset.ValidatedCharacterAsset
import com.example.game.audio.SoundEngine
import com.example.game.gl.EnvironmentLightingApplier
import com.example.game.gl.EnvironmentManager
import com.example.game.gl.MaterialKind
import com.example.game.gl.Mesh3D
import com.example.game.gl.ParticleSystem3D
import com.example.game.gl.ProceduralTextures
import com.example.game.gl.RenderContext
import com.example.game.gl.RiggedCharacterRenderer
import com.example.game.gl.ShaderProgram
import com.example.game.gl.SharedMeshes
import com.example.game.gl.WorldRenderer3D
import com.example.game.rig.CharacterAnimator
import com.example.game.rig.CpuSkinningBuffer
import com.example.game.model.EliminationCompetitor
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerSaveState
import com.example.game.model.RaceResult
import com.example.game.model.RacerDot
import com.example.game.model.RacerFinishEntry
import com.example.game.model.RiderCustomization
import com.example.game.model.RiderDef
import com.example.game.model.TrackDef
import com.example.game.model.UnicornCustomization
import com.example.game.model.UnicornDef
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class RacerEntity(
  val competitorId: String,
  val displayName: String,
  val isPlayer: Boolean,
  val unicorn: UnicornDef,
  val rider: RiderDef,
  val riderCustom: RiderCustomization?,
  val unicornCustom: UnicornCustomization?,
  val baseSpeed: Float,
  val maxSpeed: Float,
  val acceleration: Float,
  val maxStamina: Float,
  val boostPower: Float,
  val recoveryRate: Float,
  val agility: Float,
  val flightPower: Float,
  val flightDuration: Float,
  var distance: Float,
  var prevDistance: Float = distance,
  var laneX: Float,
  var targetLaneX: Float,
  var speed: Float = 0f,
  var prevSpeed: Float = 0f,
  var topSpeedRecorded: Float = 0f,
  var speedSum: Float = 0f,
  var speedSamples: Int = 0,
  var stamina: Float = maxStamina,
  var isBoosting: Boolean = false,
  var isFlying: Boolean = false,
  var flightTimer: Float = 0f,
  var flightCooldown: Float = 0f,
  var padBoostTimer: Float = 0f,
  var slowTimer: Float = 0f,
  var coinsCollected: Int = 0,
  var hoofTimer: Float = 0f,
  val aiPersonality: AiPersonality = AiPersonality.BALANCED,
  var aiDecisionTimer: Float = 0.4f,
  var aiBoostTimer: Float = 0f,
  var aiBoostCooldown: Float = 0f,
  var aiLaneChangeCooldown: Float = 0f,
  var aiRngState: Int = 1337,
  var finished: Boolean = false,
  var finishTime: Float = 0f,
  var rank: Int = 1,
  val animator: CharacterAnimator = CharacterAnimator()
)

class RaceEngine(
  private val sound: SoundEngine,
  private val onHudUpdate: (HudSnapshot) -> Unit,
  private val onRaceFinished: (RaceResult) -> Unit,
  assetManager: AssetManager? = null
) : GLSurfaceView.Renderer {

  private enum class Mode { SHOWCASE, STUDIO, COUNTDOWN, RACING, PAUSED, FINISHED }

  @Volatile var steerLeft = false
  @Volatile var steerRight = false
  @Volatile var boostPressed = false
  @Volatile var flightRequested = false
  @Volatile var cameraShakeEnabled = true

  @Volatile var studioYawDeg = 28f
  @Volatile var studioZoom = 1.0f
  @Volatile var studioShowBefore = false

  private val glActions = ConcurrentLinkedQueue<() -> Unit>()

  private lateinit var litShader: ShaderProgram
  private lateinit var shadowShader: ShaderProgram
  private lateinit var volumetricShader: ShaderProgram
  private lateinit var postFxShader: ShaderProgram
  private lateinit var particleShader: ShaderProgram
  private lateinit var proceduralTextures: ProceduralTextures
  private lateinit var renderCtx: RenderContext
  private val particles = ParticleSystem3D(360)

  private var postFxTimeLoc = -1
  private var postFxBoostLoc = -1
  private var postFxFlightLoc = -1
  private var postFxDofLoc = -1
  private var postFxTintLoc = -1
  private var postFxPosAttr = -1

  private val fullQuadBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(6 * 2 * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f, -1f, 1f))
      position(0)
    }

  private var mode = Mode.SHOWCASE
  private var showcaseUnicorn = GameCatalog.unicorns.first()
  private var showcaseRider = GameCatalog.riders.first()
  private var showcaseRiderCustom: RiderCustomization? = null
  private var showcaseUnicornCustom: UnicornCustomization? = null
  private val showcaseAnimator = CharacterAnimator()

  private val characterAssets = CharacterAssetRepository(assetManager)
  private var extUnicornAsset: ValidatedCharacterAsset? = null
  private var extRiderAsset: ValidatedCharacterAsset? = null
  private var extUnicornSkin: CpuSkinningBuffer? = null
  private var extRiderSkin: CpuSkinningBuffer? = null

  private val envManager = EnvironmentManager()
  private val trackWorld: WorldRenderer3D? get() = envManager.activeWorld
  private val racers = ArrayList<RacerEntity>(6)
  private val sortedRacers = ArrayList<RacerEntity>(6)
  private val aiController = AiRacingController()
  private val aiInput = AiDecisionInput(maxCompetitors = 6, maxObstacles = 12, maxBoostPads = 8)
  private val aiOutput = AiDecisionOutput()
  private val finishGuard = RaceFinishGuard()
  private var activeRaceSessionId = 0L
  private var activeDifficulty = AiDifficultyProfile.ADVANCED
  private var activeTrackDifficultyFactor = 1.0f
  private val rankComparator = Comparator<RacerEntity> { a, b ->
    RaceFairness.compareRacers(
      a.finished, a.finishTime, a.distance, a.competitorId,
      b.finished, b.finishTime, b.distance, b.competitorId
    )
  }
  private var player: RacerEntity? = null

  private var quality = GraphicsQuality.HIGH
  private var elapsedTime = 0f
  private var raceTime = 0f
  private var prevRaceTime = 0f
  private var lastNanoTime = System.nanoTime()
  private var hudEmitTimer = 0f
  private var ambientPetalTimer = 0f
  private var lastPlayerRank = 1
  private var overtakeBannerTimer = 0f
  private var finishOrbitAngle = 0f

  private var screenWidth = 1
  private var screenHeight = 1
  private var currentFov = 62f

  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)

  private var camX = 0f; private var camY = 4f; private var camZ = 8f
  private var lookX = 0f; private var lookY = 1.6f; private var lookZ = -10f

  fun setShowcaseTrack(trackId: String) {
    glActions.add {
      envManager.selectShowcaseEnvironment(trackId)
    }
  }

  fun showShowcase(
    unicorn: UnicornDef,
    rider: RiderDef,
    riderCustom: RiderCustomization? = null,
    unicornCustom: UnicornCustomization? = null,
    studioMode: Boolean = false,
    trackId: String? = null
  ) {
    glActions.add {
      showcaseUnicorn = unicorn
      showcaseRider = rider
      showcaseRiderCustom = riderCustom
      showcaseUnicornCustom = unicornCustom
      showcaseAnimator.reset()
      if (trackId != null) envManager.selectShowcaseEnvironment(trackId)
      mode = if (studioMode) Mode.STUDIO else Mode.SHOWCASE
      envManager.releaseRaceEnvironment()
      racers.clear()
      sortedRacers.clear()
      player = null
    }
  }

  fun updateStudioPreview(
    unicorn: UnicornDef,
    rider: RiderDef,
    riderCustom: RiderCustomization,
    unicornCustom: UnicornCustomization
  ) {
    glActions.add {
      showcaseUnicorn = unicorn
      showcaseRider = rider
      showcaseRiderCustom = riderCustom
      showcaseUnicornCustom = unicornCustom
    }
  }

  fun prepareRace(
    track: TrackDef,
    save: PlayerSaveState,
    aiStrengthScale: Float = 1.0f,
    eliminationCompetitors: List<EliminationCompetitor>? = null,
    difficultyTierId: String? = null
  ) {
    val u = GameCatalog.unicornById(save.selectedUnicorn)
    val r = GameCatalog.riderById(save.selectedRider)
    val q = save.graphicsQuality
    quality = q
    cameraShakeEnabled = save.cameraShakeEnabled
    val resolvedDifficulty = if (difficultyTierId != null) {
      AiDifficultyProfile.forTierId(difficultyTierId)
    } else {
      AiDifficultyProfile.forStrengthScale(aiStrengthScale)
    }
    val trackDiffFactor = when (track.difficulty) {
      "Easy" -> 1.0f
      "Medium" -> 1.15f
      else -> 1.30f
    }

    glActions.add {
      envManager.selectShowcaseEnvironment(track.id)
      envManager.loadRaceEnvironment(track, q)
      racers.clear()
      sortedRacers.clear()
      raceTime = 0f
      prevRaceTime = 0f
      activeRaceSessionId = finishGuard.startNewRace()
      activeDifficulty = resolvedDifficulty
      activeTrackDifficultyFactor = trackDiffFactor
      overtakeBannerTimer = 0f
      lastPlayerRank = 1
      steerLeft = false
      steerRight = false
      boostPressed = false
      flightRequested = false

      // Balanced 30-level scaling across all 7 upgrade attributes
      val speedMult = 1f + (save.upgradeSpeed - 1) * 0.014f + (if (r.id == "chloe") 0.03f else 0f)
      val accelMult = 1f + (save.upgradeAcceleration - 1) * 0.018f + (if (r.id == "maya") 0.04f else 0f)
      val staminaMult = 1f + (save.upgradeStamina - 1) * 0.025f
      val recovMult = 1f + (save.upgradeRecovery - 1) * 0.026f + (if (r.id == "luna") 0.05f else 0f)
      val boostMult = 1f + (save.upgradeBoost - 1) * 0.010f + (if (r.id == "zara") 0.05f else 0f)
      val agilityMult = 1f + (save.upgradeAgility - 1) * 0.016f
      val flightBonusDur = (save.upgradeFlight - 1) * 0.08f + (if (r.id == "zara") 0.45f else 0f)
      val flightPowerMult = 1f + (save.upgradeFlight - 1) * 0.008f

      val pEntity = RacerEntity(
        competitorId = "player",
        displayName = save.riderCustom.customName.ifBlank { r.name },
        isPlayer = true,
        unicorn = u,
        rider = r,
        riderCustom = save.riderCustom,
        unicornCustom = save.unicornCustom,
        baseSpeed = u.stats.baseSpeed * speedMult,
        maxSpeed = u.stats.maxSpeed * speedMult,
        acceleration = u.stats.acceleration * accelMult,
        maxStamina = u.stats.stamina * staminaMult,
        boostPower = u.stats.boostPower * boostMult,
        recoveryRate = u.stats.recoveryRate * recovMult,
        agility = u.stats.agility * agilityMult,
        flightPower = u.stats.flightPower * flightPowerMult,
        flightDuration = u.stats.flightDuration + flightBonusDur,
        distance = 6f,
        laneX = 0f,
        targetLaneX = 0f
      )
      player = pEntity
      racers.add(pEntity)

      val startLanes = floatArrayOf(-4.5f, -2.7f, -0.9f, 1.5f, 3.1f, 4.6f)
      val trackScale = track.aiStrength * aiStrengthScale

      if (eliminationCompetitors != null) {
        val aiComps = eliminationCompetitors.filter { !it.isPlayer }
        aiComps.forEachIndexed { i, comp ->
          val lane = startLanes[i % startLanes.size]
          val personality = AiPersonality.assignFor(comp.id, i)
          val seed = (comp.id.hashCode() * 31) xor (track.number * 7919) xor (i * 1013 + 7)
          racers.add(
            RacerEntity(
              competitorId = comp.id,
              displayName = comp.name,
              isPlayer = false,
              unicorn = comp.unicorn,
              rider = comp.rider,
              riderCustom = null,
              unicornCustom = null,
              baseSpeed = comp.unicorn.stats.baseSpeed * trackScale * comp.aiVariance,
              maxSpeed = comp.unicorn.stats.maxSpeed * trackScale * comp.aiVariance,
              acceleration = comp.unicorn.stats.acceleration * trackScale,
              maxStamina = comp.unicorn.stats.stamina,
              boostPower = comp.unicorn.stats.boostPower,
              recoveryRate = comp.unicorn.stats.recoveryRate,
              agility = comp.unicorn.stats.agility,
              flightPower = comp.unicorn.stats.flightPower,
              flightDuration = comp.unicorn.stats.flightDuration,
              distance = 4f + (i % 3) * 1.4f,
              laneX = lane,
              targetLaneX = lane,
              flightCooldown = 3f + i * 1.6f,
              aiPersonality = personality,
              aiDecisionTimer = 0.20f + i * 0.08f,
              aiBoostCooldown = 1.4f + i * 0.45f,
              aiRngState = seed,
              rank = i + 2
            )
          )
        }
      } else {
        val otherRiders = GameCatalog.riders.filter { it.id != r.id }
        val otherUnicorns = GameCatalog.unicorns.filter { it.id != u.id }
        for (i in 0 until 5) {
          val compId = "ai_${i + 1}"
          val aiRider = otherRiders[i % otherRiders.size]
          val uIdx = (i + track.number) % otherUnicorns.size
          val aiUnicorn = otherUnicorns[uIdx]
          val variance = 0.90f + i * 0.032f
          val lane = startLanes[if (i == 2) 5 else i]
          val personality = AiPersonality.assignFor(compId, i)
          val seed = (compId.hashCode() * 31) xor (track.number * 7919) xor (i * 1013 + 7)
          racers.add(
            RacerEntity(
              competitorId = compId,
              displayName = aiRider.name,
              isPlayer = false,
              unicorn = aiUnicorn,
              rider = aiRider,
              riderCustom = null,
              unicornCustom = null,
              baseSpeed = aiUnicorn.stats.baseSpeed * trackScale * variance,
              maxSpeed = aiUnicorn.stats.maxSpeed * trackScale * variance,
              acceleration = aiUnicorn.stats.acceleration * trackScale,
              maxStamina = aiUnicorn.stats.stamina,
              boostPower = aiUnicorn.stats.boostPower,
              recoveryRate = aiUnicorn.stats.recoveryRate,
              agility = aiUnicorn.stats.agility,
              flightPower = aiUnicorn.stats.flightPower,
              flightDuration = aiUnicorn.stats.flightDuration,
              distance = 4f + (i % 3) * 1.4f,
              laneX = lane,
              targetLaneX = lane,
              flightCooldown = 3f + i * 1.5f,
              aiPersonality = personality,
              aiDecisionTimer = 0.20f + i * 0.08f,
              aiBoostCooldown = 1.4f + i * 0.45f,
              aiRngState = seed,
              rank = i + 2
            )
          )
        }
      }

      val f = trackWorld!!.getFrameAtDistance(pEntity.distance)
      camX = f.x - f.tx * 8f; camY = f.y + 4.5f; camZ = f.z - f.tz * 8f
      lookX = f.x + f.tx * 12f; lookY = f.y + 1.6f; lookZ = f.z + f.tz * 12f
      mode = Mode.COUNTDOWN
    }
  }

  fun beginRacing() { glActions.add { mode = Mode.RACING } }
  fun pause() { glActions.add { if (mode == Mode.RACING) mode = Mode.PAUSED } }
  fun resume() {
    glActions.add {
      if (mode == Mode.PAUSED) {
        lastNanoTime = System.nanoTime()
        mode = Mode.RACING
      }
    }
  }

  fun applyQuality(newQuality: GraphicsQuality, shake: Boolean) {
    quality = newQuality
    cameraShakeEnabled = shake
    if (::renderCtx.isInitialized) renderCtx.shadowsEnabled = newQuality.enableShadows
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    Mesh3D.onContextRecreated()
    envManager.onContextRecreated()
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    litShader = ShaderProgram(ShaderProgram.LIT_VERTEX, ShaderProgram.LIT_FRAGMENT, "lit")
    shadowShader = ShaderProgram(ShaderProgram.SHADOW_VERTEX, ShaderProgram.SHADOW_FRAGMENT, "shadow")
    volumetricShader = ShaderProgram(ShaderProgram.VOLUMETRIC_VERTEX, ShaderProgram.VOLUMETRIC_FRAGMENT, "volumetric")
    postFxShader = ShaderProgram(ShaderProgram.POSTFX_VERTEX, ShaderProgram.POSTFX_FRAGMENT, "postfx")
    particleShader = ShaderProgram(ShaderProgram.PARTICLE_VERTEX, ShaderProgram.PARTICLE_FRAGMENT, "particles")

    postFxTimeLoc = postFxShader.uniform("uTime")
    postFxBoostLoc = postFxShader.uniform("uBoostIntensity")
    postFxFlightLoc = postFxShader.uniform("uFlightIntensity")
    postFxDofLoc = postFxShader.uniform("uDofIntensity")
    postFxTintLoc = postFxShader.uniform("uTintColor")
    postFxPosAttr = postFxShader.attrib("aPos")

    proceduralTextures = ProceduralTextures()
    renderCtx = RenderContext(litShader, shadowShader, volumetricShader, proceduralTextures)
    renderCtx.shadowsEnabled = quality.enableShadows
    // Optional external URR1 character assets (returns null cleanly when unbundled)
    extUnicornAsset = characterAssets.getUnicornAsset()
    extRiderAsset = characterAssets.getRiderAsset()
    extUnicornSkin = extUnicornAsset?.createSkinningBuffer()
    extRiderSkin = extRiderAsset?.createSkinningBuffer()
    lastNanoTime = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    screenWidth = width.coerceAtLeast(1)
    screenHeight = height.coerceAtLeast(1)
    GLES20.glViewport(0, 0, screenWidth, screenHeight)
    updateProjection(if (screenWidth < screenHeight) 68f else 60f)
  }

  private fun updateProjection(fov: Float) {
    currentFov = fov
    val aspect = screenWidth.toFloat() / screenHeight.toFloat()
    Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.2f, 1000f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val frameStartNs = System.nanoTime()
    while (true) {
      val act = glActions.poll() ?: break
      act()
    }

    val dt = ((frameStartNs - lastNanoTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastNanoTime = frameStartNs

    if (mode != Mode.PAUSED) elapsedTime += dt

    if (mode == Mode.RACING) {
      prevRaceTime = raceTime
      raceTime += dt
      if (overtakeBannerTimer > 0f) overtakeBannerTimer = (overtakeBannerTimer - dt).coerceAtLeast(0f)
      for (i in racers.indices) updateRacerPhysics(racers[i], dt)
      resolveCompetitorSeparation()
      updateRankings()
      spawnAmbientBiomeParticles(dt)
      trackWorld?.update(dt)
      particles.update(dt)

      hudEmitTimer += dt
      if (hudEmitTimer >= 0.045f) {
        hudEmitTimer = 0f
        emitHud()
      }
    } else if (mode == Mode.FINISHED) {
      for (i in racers.indices) updateRacerPhysics(racers[i], dt)
      trackWorld?.update(dt)
      particles.update(dt)
    }

    updateCamera(dt)
    renderScene()

    // Stable 30 FPS pacing on LOW quality to reduce heat and memory bandwidth pressure on ~3 GB devices.
    if (quality == GraphicsQuality.LOW) {
      val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
      val sleepMs = 33L - elapsedMs
      if (sleepMs > 1L) {
        try {
          Thread.sleep(sleepMs)
        } catch (_: InterruptedException) {
        }
      }
    }
  }

  private fun spawnAmbientBiomeParticles(dt: Float) {
    val p = player ?: return
    val tw = trackWorld ?: return
    ambientPetalTimer -= dt
    if (ambientPetalTimer > 0f) return
    ambientPetalTimer = tw.config.particleIntervalSec

    val f = tw.getFrameAtDistance((p.distance + 26f + Random.nextFloat() * 34f).coerceAtMost(tw.length))
    val spread = (Random.nextFloat() - 0.5f) * 20f
    val colors = tw.env.atmosphere.petalColors
    val col = if (colors.isNotEmpty()) colors[Random.nextInt(colors.size)] else tw.trackDef.accentColor
    particles.spawnAmbientPetal(f.x + f.rx * spread, f.y + 6f + Random.nextFloat() * 5f, f.z + f.rz * spread, col)
  }

  private fun updateRacerPhysics(r: RacerEntity, dt: Float) {
    val tw = trackWorld ?: return
    r.prevSpeed = r.speed
    if (r.finished) {
      r.speed += (14f - r.speed) * (dt * 2.5f).coerceAtMost(1f)
      r.distance = (r.distance + r.speed * dt).coerceAtMost(tw.length + 38f)
      r.isBoosting = false
      r.isFlying = false
      return
    }

    if (r.flightCooldown > 0f) r.flightCooldown = (r.flightCooldown - dt).coerceAtLeast(0f)
    if (r.padBoostTimer > 0f) r.padBoostTimer = (r.padBoostTimer - dt).coerceAtLeast(0f)
    if (r.slowTimer > 0f) r.slowTimer = (r.slowTimer - dt).coerceAtLeast(0f)
    if (r.isFlying) {
      r.flightTimer -= dt
      if (r.flightTimer <= 0f) r.isFlying = false
    }

    if (r.isPlayer) {
      val steerSpeed = 10.6f * r.agility
      if (steerLeft) r.targetLaneX -= steerSpeed * dt
      if (steerRight) r.targetLaneX += steerSpeed * dt
      r.targetLaneX = r.targetLaneX.coerceIn(-5.7f, 5.7f)

      if (flightRequested) {
        flightRequested = false
        if (r.unicorn.winged && !r.isFlying && r.flightCooldown <= 0f) {
          r.isFlying = true
          r.flightTimer = r.flightDuration
          r.flightCooldown = 8.6f
          sound.playFlightStart()
          val f = tw.getFrameAtDistance(r.distance)
          particles.burst(f.x + f.rx * r.laneX, f.y + 1.8f, f.z + f.rz * r.laneX, 28, intArrayOf(0xFFF6D47C.toInt(), 0xFFFFFFFF.toInt(), 0xFFF4A4C7.toInt(), 0xFFA8DDF5.toInt()))
        }
      }

      if (boostPressed && r.stamina > 4f) {
        if (!r.isBoosting) sound.playBoost()
        r.isBoosting = true
        val drain = if (r.rider.id == "aria") 22f else 25f
        r.stamina = (r.stamina - drain * dt).coerceAtLeast(0f)
      } else {
        r.isBoosting = false
        r.stamina = (r.stamina + r.recoveryRate * dt).coerceAtMost(r.maxStamina)
      }
    } else {
      if (r.aiBoostCooldown > 0f) r.aiBoostCooldown = (r.aiBoostCooldown - dt).coerceAtLeast(0f)
      if (r.aiLaneChangeCooldown > 0f) r.aiLaneChangeCooldown = (r.aiLaneChangeCooldown - dt).coerceAtLeast(0f)
      r.aiDecisionTimer -= dt
      if (r.aiDecisionTimer <= 0f) {
        populateAiInput(r, tw)
        aiController.evaluate(aiInput, aiOutput)
        r.targetLaneX = aiOutput.targetLaneX
        r.aiDecisionTimer = aiOutput.nextDecisionIntervalSec
        r.aiLaneChangeCooldown = aiOutput.nextLaneChangeCooldownSec
        r.aiBoostCooldown = aiOutput.nextBoostCooldownSec
        r.aiRngState = aiOutput.nextRngState
        if (aiOutput.shouldBoost && r.aiBoostTimer <= 0f) {
          r.aiBoostTimer = aiOutput.boostDurationSec
        }
        if (aiOutput.shouldFly && r.unicorn.winged && !r.isFlying && r.flightCooldown <= 0f) {
          r.isFlying = true
          r.flightTimer = r.flightDuration
          r.flightCooldown = 11.5f
        }
      }
      if (r.aiBoostTimer > 0f && r.stamina > 8f) {
        r.aiBoostTimer -= dt
        r.isBoosting = true
        r.stamina = (r.stamina - 24f * dt).coerceAtLeast(0f)
        if (r.stamina <= 8f) {
          r.aiBoostTimer = 0f
          r.aiBoostCooldown = maxOf(r.aiBoostCooldown, r.aiPersonality.boostCooldownBaseSec)
        }
      } else {
        r.aiBoostTimer = 0f
        r.isBoosting = false
        r.stamina = (r.stamina + r.recoveryRate * dt).coerceAtMost(r.maxStamina)
      }
    }

    r.laneX += (r.targetLaneX - r.laneX) * (dt * 8.5f * r.agility).coerceAtMost(1f)

    var targetSpeed = r.maxSpeed
    if (r.isBoosting) targetSpeed *= r.boostPower
    if (r.isFlying) targetSpeed = maxOf(targetSpeed, r.maxSpeed * r.flightPower)
    if (r.padBoostTimer > 0f) targetSpeed *= 1.24f
    if (r.slowTimer > 0f && !r.isFlying) targetSpeed *= 0.72f

    val accel = if (r.isBoosting || r.isFlying) r.acceleration * 1.65f else r.acceleration
    if (r.speed < targetSpeed) {
      r.speed = (r.speed + accel * dt).coerceAtMost(targetSpeed)
    } else {
      r.speed += (targetSpeed - r.speed) * (dt * 3.5f).coerceAtMost(1f)
    }

    r.prevDistance = r.distance
    r.distance += r.speed * dt

    val f = tw.getFrameAtDistance(r.distance)
    val wx = f.x + f.rx * r.laneX
    val wy = f.y
    val wz = f.z + f.rz * r.laneX

    if (r.isPlayer) {
      val kmh = r.speed * 2.2f
      if (kmh > r.topSpeedRecorded) r.topSpeedRecorded = kmh
      r.speedSum += kmh
      r.speedSamples++

      if (!r.isFlying) {
        r.hoofTimer -= dt * (0.8f + (r.speed / r.maxSpeed) * 0.9f)
        if (r.hoofTimer <= 0f) {
          r.hoofTimer = 0.25f
          sound.playHoofbeat()
          particles.spawnDust(wx, wy, wz, tw.env.atmosphere.dustColor)
        }
      }

      if (r.isBoosting || r.isFlying || r.padBoostTimer > 0f) {
        val trailHex = r.unicornCustom?.trailStyle?.colorHex ?: 0xFFF6D47C.toInt()
        val col = if (r.isFlying) 0xFFA8DDF5.toInt() else trailHex
        particles.spawn(
          wx + (Random.nextFloat() - 0.5f) * 0.85f,
          wy + (if (r.isFlying) 2.1f else 0.75f),
          wz + (Random.nextFloat() - 0.5f) * 0.85f,
          (Random.nextFloat() - 0.5f) * 1.5f,
          1.2f + Random.nextFloat() * 1.5f,
          (Random.nextFloat() - 0.5f) * 1.5f,
          col,
          0.58f,
          1.15f
        )
      }
    }

    // Coin pickup
    for (c in tw.coins) {
      if (!c.collected && abs(c.distance - r.distance) < 2.3f && abs(c.laneX - r.laneX) < 1.9f) {
        c.collected = true
        if (r.isPlayer) {
          r.coinsCollected += 10
          r.stamina = (r.stamina + 8f).coerceAtMost(r.maxStamina)
          sound.playCoin()
          particles.burst(c.x, c.y, c.z, 12, intArrayOf(0xFFFFD740.toInt(), 0xFFFFF8F0.toInt()))
        }
      }
    }

    // Boost Pads
    for (pad in tw.boostPads) {
      if (pad.cooldown <= 0f && abs(pad.distance - r.distance) < 2.6f && abs(pad.laneX - r.laneX) < 2.1f) {
        pad.cooldown = 1.0f
        r.padBoostTimer = 1.25f
        if (r.isPlayer) {
          sound.playBoost()
          particles.burst(wx, wy + 1.2f, wz, 14, intArrayOf(tw.trackDef.accentColor, 0xFFF6D47C.toInt()))
        }
      }
    }

    // Forgiving obstacles
    if (!r.isFlying && r.slowTimer <= 0f) {
      for (obs in tw.obstacles) {
        if (abs(obs.distance - r.distance) < 1.6f && abs(obs.laneX - r.laneX) < 1.45f) {
          r.slowTimer = 0.85f
          r.targetLaneX = (r.laneX + (if (r.laneX >= obs.laneX) 1.8f else -1.8f)).coerceIn(-5.4f, 5.4f)
          if (r.isPlayer) sound.playBump()
          break
        }
      }
    }

    if (r.distance >= tw.length) {
      val exactFinishTime = RaceFairness.computeCrossingTime(
        prevDistance = r.prevDistance,
        newDistance = r.distance,
        trackLength = tw.length,
        prevTime = prevRaceTime,
        newTime = raceTime
      )
      if (finishGuard.tryRecordRacerFinish(r.competitorId, exactFinishTime)) {
        r.finished = true
        r.finishTime = exactFinishTime
      }
      if (r.isPlayer && finishGuard.tryEmitPlayerFinish(activeRaceSessionId)) {
        mode = Mode.FINISHED
        finishOrbitAngle = 0f
        particles.burst(wx, wy + 2.5f, wz, 56, intArrayOf(0xFFF6D47C.toInt(), 0xFFF4A4C7.toInt(), 0xFF9570D9.toInt(), 0xFFA8DDF5.toInt()))
        sound.playVictory()

        // Snapshot final standings & interpolated/projected finish times from actual simulation
        updateRankings()
        val snapshots = racers.map { ent ->
          RaceFairness.RacerSimSnapshot(
            competitorId = ent.competitorId,
            displayName = ent.displayName,
            unicornName = ent.unicorn.name,
            isPlayer = ent.isPlayer,
            finished = ent.finished,
            finishTime = ent.finishTime,
            distance = ent.distance,
            currentSpeed = ent.speed,
            maxSpeed = ent.maxSpeed
          )
        }
        val entries = RaceFairness.buildFinishEntries(snapshots, tw.length, raceTime)
        val playerRank = entries.firstOrNull { it.isPlayer }?.rank ?: r.rank
        onRaceFinished(
          RaceResult(
            rank = playerRank,
            totalRacers = racers.size,
            completionTime = r.finishTime,
            topSpeedKmh = r.topSpeedRecorded.toInt(),
            avgSpeedKmh = if (r.speedSamples > 0) (r.speedSum / r.speedSamples).toInt() else 0,
            collectedTrackCoins = r.coinsCollected,
            totalCoinsEarned = 0,
            trophiesEarned = 0,
            finisherEntries = entries
          )
        )
      }
    }
  }

  private fun populateAiInput(r: RacerEntity, tw: WorldRenderer3D) {
    aiInput.clearFeatures()
    aiInput.competitorId = r.competitorId
    aiInput.personality = r.aiPersonality
    aiInput.difficulty = activeDifficulty
    aiInput.rank = r.rank
    aiInput.totalRacers = racers.size
    aiInput.distance = r.distance
    aiInput.trackLength = tw.length
    aiInput.trackDifficultyFactor = activeTrackDifficultyFactor
    aiInput.laneX = r.laneX
    aiInput.targetLaneX = r.targetLaneX
    aiInput.speed = r.speed
    aiInput.maxSpeed = r.maxSpeed
    aiInput.stamina = r.stamina
    aiInput.maxStamina = r.maxStamina
    aiInput.isBoosting = r.isBoosting
    aiInput.isFlying = r.isFlying
    aiInput.isWinged = r.unicorn.winged
    aiInput.isSlowed = r.slowTimer > 0f
    aiInput.padBoostTimer = r.padBoostTimer
    aiInput.boostCooldown = r.aiBoostCooldown
    aiInput.flightCooldown = r.flightCooldown
    aiInput.laneChangeCooldown = r.aiLaneChangeCooldown
    aiInput.rngState = r.aiRngState

    var ci = 0
    for (i in racers.indices) {
      val other = racers[i]
      if (other === r || ci >= aiInput.competitors.size) continue
      aiInput.competitors[ci].set(
        id = other.competitorId,
        distance = other.distance,
        laneX = other.laneX,
        targetLaneX = other.targetLaneX,
        speed = other.speed,
        isFlying = other.isFlying,
        finished = other.finished
      )
      ci++
    }
    aiInput.competitorCount = ci

    val obsLookahead = activeDifficulty.hazardLookaheadMeters * 1.15f
    var oi = 0
    val obsList = tw.obstacles
    for (i in obsList.indices) {
      val obs = obsList[i]
      val dz = obs.distance - r.distance
      if (dz >= -1.0f && dz <= obsLookahead && oi < aiInput.obstacles.size) {
        aiInput.obstacles[oi].set(obs.distance, obs.laneX, true)
        oi++
      }
    }
    aiInput.obstacleCount = oi

    val padLookahead = activeDifficulty.boostPadLookaheadMeters * 1.1f
    var pi = 0
    val padList = tw.boostPads
    for (i in padList.indices) {
      val pad = padList[i]
      val dz = pad.distance - r.distance
      if (dz >= 1.0f && dz <= padLookahead && pad.cooldown <= 0.1f && pi < aiInput.boostPads.size) {
        aiInput.boostPads[pi].set(pad.distance, pad.laneX, true)
        pi++
      }
    }
    aiInput.boostPadCount = pi
  }

  private fun resolveCompetitorSeparation() {
    for (i in racers.indices) {
      for (j in i + 1 until racers.size) {
        val a = racers[i]; val b = racers[j]
        if (a.isFlying != b.isFlying) continue
        if (abs(a.distance - b.distance) < 2.5f && abs(a.laneX - b.laneX) < 1.55f) {
          val sign = if (a.laneX >= b.laneX) 1f else -1f
          val overlap = 1.55f - abs(a.laneX - b.laneX)
          val push = (overlap * 0.45f).coerceAtLeast(0.08f) * sign
          a.laneX = (a.laneX + push).coerceIn(-5.6f, 5.6f)
          b.laneX = (b.laneX - push).coerceIn(-5.6f, 5.6f)
          if (!a.isPlayer) a.targetLaneX = (a.targetLaneX + push * 0.5f).coerceIn(-5.4f, 5.4f)
          if (!b.isPlayer) b.targetLaneX = (b.targetLaneX - push * 0.5f).coerceIn(-5.4f, 5.4f)
        }
      }
    }
  }

  private fun updateRankings() {
    sortedRacers.clear()
    for (i in racers.indices) sortedRacers.add(racers[i])
    sortedRacers.sortWith(rankComparator)
    for (i in sortedRacers.indices) sortedRacers[i].rank = i + 1
    val p = player ?: return
    if (p.rank < lastPlayerRank && raceTime > 1.5f) overtakeBannerTimer = 1.2f
    lastPlayerRank = p.rank
  }

  private fun emitHud() {
    val p = player ?: return
    val tw = trackWorld ?: return
    val prog = (p.distance / tw.length).coerceIn(0f, 1f)
    val cpIdx = when {
      prog >= 0.66f -> 3
      prog >= 0.33f -> 2
      else -> 1
    }
    val dots = ArrayList<RacerDot>(racers.size)
    for (i in racers.indices) {
      val r = racers[i]
      dots.add(RacerDot(r.isPlayer, (r.distance / tw.length).coerceIn(0f, 1f)))
    }
    onHudUpdate(
      HudSnapshot(
        rank = p.rank,
        totalRacers = racers.size,
        elapsedTime = raceTime,
        speedKmh = (p.speed * 2.2f).toInt(),
        stamina = p.stamina,
        maxStamina = p.maxStamina,
        progress = prog,
        checkpointIndex = cpIdx,
        totalCheckpoints = 3,
        racerDots = dots,
        isWinged = p.unicorn.winged,
        isFlying = p.isFlying,
        flightCooldown = p.flightCooldown,
        isBoosting = p.isBoosting,
        overtaking = overtakeBannerTimer > 0f,
        coinsCollected = p.coinsCollected
      )
    )
  }

  private fun updateCamera(dt: Float) {
    if (mode == Mode.SHOWCASE) {
      val a = elapsedTime * 0.35f
      camX = sin(a) * 4.5f
      camY = 2.4f + sin(a * 1.4f) * 0.18f
      camZ = cos(a) * 4.5f
      lookX = 0f; lookY = 1.65f; lookZ = 0f
      Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
      return
    }

    if (mode == Mode.STUDIO) {
      val rad = studioYawDeg * (PI.toFloat() / 180f)
      val dist = (4.6f / studioZoom.coerceIn(0.65f, 1.85f))
      camX = sin(rad) * dist
      camY = 2.25f
      camZ = cos(rad) * dist
      lookX = 0f; lookY = 1.35f; lookZ = 0f
      Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
      return
    }

    val p = player ?: return
    val tw = trackWorld ?: return
    val f = tw.getFrameAtDistance(p.distance)
    val px = f.x + f.rx * p.laneX
    val py = f.y
    val pz = f.z + f.rz * p.laneX

    if (mode == Mode.FINISHED) {
      finishOrbitAngle += dt * 0.75f
      val dx = px + sin(finishOrbitAngle) * 6.5f
      val dy = py + 3.1f
      val dz = pz + cos(finishOrbitAngle) * 6.5f
      camX += (dx - camX) * (dt * 3.5f).coerceAtMost(1f)
      camY += (dy - camY) * (dt * 3.5f).coerceAtMost(1f)
      camZ += (dz - camZ) * (dt * 3.5f).coerceAtMost(1f)
      lookX += (px - lookX) * (dt * 4f).coerceAtMost(1f)
      lookY += (py + 1.7f - lookY) * (dt * 4f).coerceAtMost(1f)
      lookZ += (pz - lookZ) * (dt * 4f).coerceAtMost(1f)
    } else {
      val boosting = p.isBoosting || p.padBoostTimer > 0f
      val flying = p.isFlying
      val camBack = if (boosting || flying) 8.8f else 7.5f
      val camHeight = if (flying) 5.0f else 3.9f
      val overtakeSwing = if (overtakeBannerTimer > 0f) sin(elapsedTime * 5f) * 0.85f else 0f

      val dx = px - f.tx * camBack + f.rx * overtakeSwing
      val dy = py + camHeight
      val dz = pz - f.tz * camBack + f.rz * overtakeSwing
      val lx = px + f.tx * 12f
      val ly = py + (if (flying) 2.4f else 1.75f)
      val lz = pz + f.tz * 12f

      val lerpPos = (dt * 7.5f).coerceAtMost(1f)
      val lerpLook = (dt * 9.0f).coerceAtMost(1f)
      camX += (dx - camX) * lerpPos
      camY += (dy - camY) * lerpPos
      camZ += (dz - camZ) * lerpPos
      lookX += (lx - lookX) * lerpLook
      lookY += (ly - lookY) * lerpLook
      lookZ += (lz - lookZ) * lerpLook

      val baseFov = if (screenWidth < screenHeight) 68f else 60f
      val targetFov = baseFov + (if (flying) 12f else if (boosting) 7.5f else 0f)
      if (abs(currentFov - targetFov) > 0.15f) {
        updateProjection(currentFov + (targetFov - currentFov) * (dt * 6f).coerceAtMost(1f))
      }
    }

    var sx = 0f; var sy = 0f
    if (cameraShakeEnabled && mode == Mode.RACING && (p.isBoosting || p.isFlying)) {
      val mag = if (p.isFlying) 0.08f else 0.055f
      sx = (Random.nextFloat() - 0.5f) * mag
      sy = (Random.nextFloat() - 0.5f) * mag
    }
    Matrix.setLookAtM(viewMatrix, 0, camX + sx, camY + sy, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
  }

  private fun renderScene() {
    val tw = trackWorld
    val activeEnv = if (mode == Mode.SHOWCASE || mode == Mode.STUDIO || tw == null) {
      envManager.currentShowcaseEnvironment()
    } else {
      tw.env
    }
    val fogColor = activeEnv.lighting.fogColor
    val fogDensityOverride = if (mode == Mode.SHOWCASE || mode == Mode.STUDIO) 0.0042f else null

    GLES20.glClearColor(
      ((fogColor shr 16) and 0xFF) / 255f,
      ((fogColor shr 8) and 0xFF) / 255f,
      (fogColor and 0xFF) / 255f,
      1f
    )
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    EnvironmentLightingApplier.beginEnvironmentFrame(
      renderCtx, vpMatrix, camX, camY, camZ, activeEnv, fogDensityOverride
    )

    if (mode == Mode.SHOWCASE || mode == Mode.STUDIO) {
      envManager.drawShowcaseBackdrop(renderCtx, elapsedTime, quality)

      // Soft contact shadow directly under the showcase unicorn
      renderCtx.drawShadowDisc(0f, 0.36f, 0f, 2.3f, 3.2f, 0.40f)

      val rCustom = if (studioShowBefore) null else showcaseRiderCustom
      val uCustom = if (studioShowBefore) null else showcaseUnicornCustom
      renderCtx.push()
      renderCtx.translate(0f, 0.35f, 0f)
      RiggedCharacterRenderer.drawUnicornWithRider(
        rc = renderCtx,
        animator = showcaseAnimator,
        unicorn = showcaseUnicorn,
        rider = showcaseRider,
        time = elapsedTime,
        speedRatio = 0.24f,
        isBoosting = false,
        isFlying = false,
        leanDeg = 0f,
        quality = quality,
        riderCustom = rCustom,
        unicornCustom = uCustom,
        externalUnicornAsset = extUnicornAsset,
        externalRiderAsset = extRiderAsset,
        externalUnicornSkinBuffer = extUnicornSkin,
        externalRiderSkinBuffer = extRiderSkin
      )
      renderCtx.pop()

      if (quality.enablePostFx) {
        drawPostFx(boostIntensity = 0f, flightIntensity = 0f, dofIntensity = 0.85f, tintHex = activeEnv.surface.accentColor)
      }
    } else if (tw != null) {
      val pDist = player?.distance ?: 0f
      tw.draw(renderCtx, elapsedTime, pDist, quality.enableVolumetrics)

      for (r in racers) {
        val f = tw.getFrameAtDistance(r.distance)
        val wx = f.x + f.rx * r.laneX
        val wz = f.z + f.rz * r.laneX
        val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
        val speedRatio = (r.speed / r.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
        val leanDeg = ((r.laneX - r.targetLaneX) * 4.2f).coerceIn(-14f, 14f)
        val accelBias = ((r.speed - r.prevSpeed) * 0.45f).coerceIn(-0.08f, 0.08f)

        // Soft contact shadow scales smaller & lighter when flying high
        val shadowScale = if (r.isFlying) 0.72f else 1.0f
        val shadowAlpha = if (r.isFlying) 0.22f else 0.42f
        renderCtx.drawShadowDisc(wx, f.y, wz, 2.2f * shadowScale, 3.0f * shadowScale, shadowAlpha)

        renderCtx.push()
        renderCtx.translate(wx, f.y, wz)
        renderCtx.rotateY(yaw)
        RiggedCharacterRenderer.drawUnicornWithRider(
          rc = renderCtx,
          animator = r.animator,
          unicorn = r.unicorn,
          rider = r.rider,
          time = elapsedTime,
          speedRatio = speedRatio,
          isBoosting = r.isBoosting || r.padBoostTimer > 0f,
          isFlying = r.isFlying,
          leanDeg = leanDeg,
          accelPitchBias = accelBias,
          quality = quality,
          riderCustom = r.riderCustom,
          unicornCustom = r.unicornCustom,
          externalUnicornAsset = extUnicornAsset,
          externalRiderAsset = extRiderAsset,
          externalUnicornSkinBuffer = extUnicornSkin,
          externalRiderSkinBuffer = extRiderSkin
        )
        renderCtx.pop()
      }

      particles.draw(particleShader, vpMatrix, screenHeight)

      if (quality.enablePostFx) {
        val p = player
        val boostInt = if (p != null && (p.isBoosting || p.padBoostTimer > 0f)) 1.0f else 0f
        val flightInt = if (p?.isFlying == true) 1.0f else 0f
        val dofInt = if (mode == Mode.FINISHED) 0.85f else 0.14f
        drawPostFx(boostInt, flightInt, dofInt, tw.trackDef.accentColor)
      }
    }
  }

  private fun drawPostFx(boostIntensity: Float, flightIntensity: Float, dofIntensity: Float, tintHex: Int) {
    if (!postFxShader.isValid || postFxPosAttr < 0) return
    if (boostIntensity <= 0.01f && flightIntensity <= 0.01f && dofIntensity <= 0.05f) return
    if (!postFxShader.bind()) return
    if (postFxTimeLoc >= 0) GLES20.glUniform1f(postFxTimeLoc, elapsedTime)
    if (postFxBoostLoc >= 0) GLES20.glUniform1f(postFxBoostLoc, boostIntensity)
    if (postFxFlightLoc >= 0) GLES20.glUniform1f(postFxFlightLoc, flightIntensity)
    if (postFxDofLoc >= 0) GLES20.glUniform1f(postFxDofLoc, dofIntensity)
    if (postFxTintLoc >= 0) {
      GLES20.glUniform3f(
        postFxTintLoc,
        ((tintHex shr 16) and 0xFF) / 255f,
        ((tintHex shr 8) and 0xFF) / 255f,
        (tintHex and 0xFF) / 255f
      )
    }
    fullQuadBuffer.position(0)
    GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnableVertexAttribArray(postFxPosAttr)
    GLES20.glVertexAttribPointer(postFxPosAttr, 2, GLES20.GL_FLOAT, false, 0, fullQuadBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
  }
}
