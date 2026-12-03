package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.SoundEngine
import com.example.game.gl.ParticleSystem3D
import com.example.game.gl.RenderContext
import com.example.game.gl.ShaderProgram
import com.example.game.gl.SharedMeshes
import com.example.game.gl.TrackWorld3D
import com.example.game.gl.UnicornRenderer3D
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayerSaveState
import com.example.game.model.RaceResult
import com.example.game.model.RacerDot
import com.example.game.model.RiderDef
import com.example.game.model.TrackDef
import com.example.game.model.UnicornDef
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
  val isPlayer: Boolean,
  val unicorn: UnicornDef,
  val rider: RiderDef,
  val baseSpeed: Float,
  val maxSpeed: Float,
  val acceleration: Float,
  val maxStamina: Float,
  val boostPower: Float,
  val recoveryRate: Float,
  val flightPower: Float,
  val flightDuration: Float,
  var distance: Float,
  var laneX: Float,
  var targetLaneX: Float,
  var speed: Float = 0f,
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
  var aiDecisionTimer: Float = 0.5f,
  var aiBoostTimer: Float = 0f,
  var finished: Boolean = false,
  var finishTime: Float = 0f,
  var rank: Int = 1
)

class RaceEngine(
  private val sound: SoundEngine,
  private val onHudUpdate: (HudSnapshot) -> Unit,
  private val onRaceFinished: (RaceResult) -> Unit
) : GLSurfaceView.Renderer {

  private enum class Mode { SHOWCASE, COUNTDOWN, RACING, PAUSED, FINISHED }

  @Volatile var steerLeft = false
  @Volatile var steerRight = false
  @Volatile var boostPressed = false
  @Volatile var flightRequested = false
  @Volatile var cameraShakeEnabled = true

  private val glActions = ConcurrentLinkedQueue<() -> Unit>()

  private lateinit var litShader: ShaderProgram
  private lateinit var particleShader: ShaderProgram
  private lateinit var renderCtx: RenderContext
  private val particles = ParticleSystem3D(220)

  private var mode = Mode.SHOWCASE
  private var showcaseUnicorn = GameCatalog.unicorns.first()
  private var showcaseRider = GameCatalog.riders.first()

  private var trackWorld: TrackWorld3D? = null
  private val racers = ArrayList<RacerEntity>()
  private var player: RacerEntity? = null

  private var qualityScale = 1.0f
  private var elapsedTime = 0f
  private var raceTime = 0f
  private var lastNanoTime = System.nanoTime()
  private var hudEmitTimer = 0f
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

  fun showShowcase(unicorn: UnicornDef, rider: RiderDef) {
    glActions.add {
      showcaseUnicorn = unicorn
      showcaseRider = rider
      mode = Mode.SHOWCASE
      trackWorld = null
      racers.clear()
      player = null
    }
  }

  fun prepareRace(
    track: TrackDef,
    save: PlayerSaveState,
    aiStrengthScale: Float = 1.0f
  ) {
    val u = GameCatalog.unicornById(save.selectedUnicorn)
    val r = GameCatalog.riderById(save.selectedRider)
    qualityScale = save.graphicsQuality.renderScale
    cameraShakeEnabled = save.cameraShakeEnabled

    glActions.add {
      trackWorld = TrackWorld3D(track, qualityScale)
      racers.clear()
      raceTime = 0f
      overtakeBannerTimer = 0f
      lastPlayerRank = 1
      steerLeft = false
      steerRight = false
      boostPressed = false
      flightRequested = false

      val speedMult = 1f + (save.upgradeSpeed - 1) * 0.055f + (if (r.id == "chloe") 0.04f else 0f)
      val accelMult = 1f + (save.upgradeAcceleration - 1) * 0.07f + (if (r.id == "maya") 0.05f else 0f)
      val staminaMult = 1f + (save.upgradeStamina - 1) * 0.10f
      val recovMult = 1f + (save.upgradeStamina - 1) * 0.08f + (if (r.id == "luna") 0.06f else 0f)
      val boostMult = 1f + (save.upgradeBoost - 1) * 0.035f + (if (r.id == "zara") 0.08f else 0f)

      val pEntity = RacerEntity(
        isPlayer = true,
        unicorn = u,
        rider = r,
        baseSpeed = u.stats.baseSpeed * speedMult,
        maxSpeed = u.stats.maxSpeed * speedMult,
        acceleration = u.stats.acceleration * accelMult,
        maxStamina = u.stats.stamina * staminaMult,
        boostPower = u.stats.boostPower * boostMult,
        recoveryRate = u.stats.recoveryRate * recovMult,
        flightPower = u.stats.flightPower * boostMult,
        flightDuration = u.stats.flightDuration + (if (r.id == "zara") 0.5f else 0f),
        distance = 6f,
        laneX = 0f,
        targetLaneX = 0f
      )
      player = pEntity
      racers.add(pEntity)

      val otherRiders = GameCatalog.riders.filter { it.id != r.id }
      val otherUnicorns = GameCatalog.unicorns.filter { it.id != u.id }
      val startLanes = floatArrayOf(-4.4f, -2.6f, -0.8f, 1.4f, 3.0f, 4.5f)
      val trackScale = track.aiStrength * aiStrengthScale

      for (i in 0 until 5) {
        val aiRider = otherRiders[i % otherRiders.size]
        val uIdx = when (track.id) {
          "cloud_palace" -> (i + 3) % otherUnicorns.size
          "rainbow_kingdom" -> (i + 2) % otherUnicorns.size.coerceAtMost(6)
          else -> i % otherUnicorns.size.coerceAtMost(5)
        }
        val aiUnicorn = otherUnicorns[uIdx]
        val variance = 0.90f + i * 0.032f
        val lane = startLanes[if (i == 2) 5 else i]

        racers.add(
          RacerEntity(
            isPlayer = false,
            unicorn = aiUnicorn,
            rider = aiRider,
            baseSpeed = aiUnicorn.stats.baseSpeed * trackScale * variance,
            maxSpeed = aiUnicorn.stats.maxSpeed * trackScale * variance,
            acceleration = aiUnicorn.stats.acceleration * trackScale,
            maxStamina = aiUnicorn.stats.stamina,
            boostPower = aiUnicorn.stats.boostPower,
            recoveryRate = aiUnicorn.stats.recoveryRate,
            flightPower = aiUnicorn.stats.flightPower,
            flightDuration = aiUnicorn.stats.flightDuration,
            distance = 4f + (i % 3) * 1.4f,
            laneX = lane,
            targetLaneX = lane,
            flightCooldown = 3f + i * 1.5f,
            rank = i + 2
          )
        )
      }

      val f = trackWorld!!.getFrameAtDistance(pEntity.distance)
      camX = f.x - f.tx * 8f; camY = f.y + 4.5f; camZ = f.z - f.tz * 8f
      lookX = f.x + f.tx * 12f; lookY = f.y + 1.6f; lookZ = f.z + f.tz * 12f
      mode = Mode.COUNTDOWN
    }
  }

  fun beginRacing() {
    glActions.add { mode = Mode.RACING }
  }

  fun pause() {
    glActions.add { if (mode == Mode.RACING) mode = Mode.PAUSED }
  }

  fun resume() {
    glActions.add {
      if (mode == Mode.PAUSED) {
        lastNanoTime = System.nanoTime()
        mode = Mode.RACING
      }
    }
  }

  fun applyQuality(quality: GraphicsQuality, shake: Boolean) {
    qualityScale = quality.renderScale
    cameraShakeEnabled = shake
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    litShader = ShaderProgram(ShaderProgram.LIT_VERTEX, ShaderProgram.LIT_FRAGMENT)
    particleShader = ShaderProgram(ShaderProgram.PARTICLE_VERTEX, ShaderProgram.PARTICLE_FRAGMENT)
    renderCtx = RenderContext(litShader)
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
    Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.2f, 950f)
  }

  override fun onDrawFrame(gl: GL10?) {
    while (true) {
      val act = glActions.poll() ?: break
      act()
    }

    val now = System.nanoTime()
    val dt = ((now - lastNanoTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastNanoTime = now

    if (mode != Mode.PAUSED) {
      elapsedTime += dt
    }

    if (mode == Mode.RACING) {
      raceTime += dt
      if (overtakeBannerTimer > 0f) overtakeBannerTimer = (overtakeBannerTimer - dt).coerceAtLeast(0f)
      for (r in racers) updateRacerPhysics(r, dt)
      resolveCompetitorSeparation()
      updateRankings()
      trackWorld?.update(dt)
      particles.update(dt)

      hudEmitTimer += dt
      if (hudEmitTimer >= 0.045f) {
        hudEmitTimer = 0f
        emitHud()
      }
    } else if (mode == Mode.FINISHED) {
      for (r in racers) updateRacerPhysics(r, dt)
      trackWorld?.update(dt)
      particles.update(dt)
    }

    updateCamera(dt)
    renderScene()
  }

  private fun updateRacerPhysics(r: RacerEntity, dt: Float) {
    val tw = trackWorld ?: return
    if (r.finished) {
      r.speed += (14f - r.speed) * (dt * 2.5f).coerceAtMost(1f)
      r.distance = (r.distance + r.speed * dt).coerceAtMost(tw.length + 35f)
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
      val steerSpeed = 10.5f
      if (steerLeft) r.targetLaneX -= steerSpeed * dt
      if (steerRight) r.targetLaneX += steerSpeed * dt
      r.targetLaneX = r.targetLaneX.coerceIn(-5.6f, 5.6f)

      if (flightRequested) {
        flightRequested = false
        if (r.unicorn.winged && !r.isFlying && r.flightCooldown <= 0f) {
          r.isFlying = true
          r.flightTimer = r.flightDuration
          r.flightCooldown = 9.0f
          sound.playFlightStart()
          val f = tw.getFrameAtDistance(r.distance)
          particles.burst(f.x + f.rx * r.laneX, f.y + 1.8f, f.z + f.rz * r.laneX, 26, intArrayOf(0xFFF6D47C.toInt(), 0xFFFFFFFF.toInt(), 0xFFF4A4C7.toInt(), 0xFFA8DDF5.toInt()))
        }
      }

      if (boostPressed && r.stamina > 4f) {
        if (!r.isBoosting) sound.playBoost()
        r.isBoosting = true
        val drain = if (r.rider.id == "aria") 23f else 26f
        r.stamina = (r.stamina - drain * dt).coerceAtLeast(0f)
      } else {
        r.isBoosting = false
        r.stamina = (r.stamina + r.recoveryRate * dt).coerceAtMost(r.maxStamina)
      }
    } else {
      r.aiDecisionTimer -= dt
      if (r.aiDecisionTimer <= 0f) {
        r.aiDecisionTimer = 0.35f + Random.nextFloat() * 0.45f
        val aheadObs = tw.obstacles.find {
          it.distance > r.distance && it.distance < r.distance + 24f && abs(it.laneX - r.targetLaneX) < 2.2f
        }
        if (aheadObs != null) {
          r.targetLaneX = if (aheadObs.laneX > 0f) -3.8f else 3.8f
        } else {
          val aheadRacer = racers.find {
            it !== r && it.distance > r.distance && it.distance < r.distance + 9f && abs(it.laneX - r.laneX) < 1.8f
          }
          if (aheadRacer != null) {
            r.targetLaneX = (aheadRacer.laneX + (if (aheadRacer.laneX > 0f) -2.8f else 2.8f)).coerceIn(-5f, 5f)
          } else if (Random.nextFloat() < 0.28f) {
            r.targetLaneX = (Random.nextFloat() - 0.5f) * 8.4f
          }
        }
        if (r.aiBoostTimer <= 0f && r.stamina > 55f && Random.nextFloat() < 0.42f) {
          r.aiBoostTimer = 1.2f + Random.nextFloat() * 1.4f
        }
        if (r.unicorn.winged && !r.isFlying && r.flightCooldown <= 0f && r.distance > 180f && Random.nextFloat() < 0.35f) {
          r.isFlying = true
          r.flightTimer = r.flightDuration
          r.flightCooldown = 11.5f
        }
      }
      if (r.aiBoostTimer > 0f && r.stamina > 8f) {
        r.aiBoostTimer -= dt
        r.isBoosting = true
        r.stamina = (r.stamina - 24f * dt).coerceAtLeast(0f)
      } else {
        r.isBoosting = false
        r.stamina = (r.stamina + r.recoveryRate * dt).coerceAtMost(r.maxStamina)
      }
    }

    r.laneX += (r.targetLaneX - r.laneX) * (dt * 8.5f).coerceAtMost(1f)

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
        }
      }

      if (r.isBoosting || r.isFlying || r.padBoostTimer > 0f) {
        val col = if (r.isFlying) 0xFFA8DDF5.toInt() else if (r.unicorn.rainbowMane) 0xFFFF80AB.toInt() else 0xFFF6D47C.toInt()
        particles.spawn(
          wx + (Random.nextFloat() - 0.5f) * 0.8f,
          wy + (if (r.isFlying) 2.1f else 0.7f),
          wz + (Random.nextFloat() - 0.5f) * 0.8f,
          (Random.nextFloat() - 0.5f) * 1.5f,
          1.2f + Random.nextFloat() * 1.5f,
          (Random.nextFloat() - 0.5f) * 1.5f,
          col,
          0.55f,
          1.1f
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
          particles.burst(wx, wy + 1.2f, wz, 14, intArrayOf(0xFFF4A4C7.toInt(), 0xFFF6D47C.toInt()))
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
      r.finished = true
      r.finishTime = raceTime
      if (r.isPlayer) {
        mode = Mode.FINISHED
        finishOrbitAngle = 0f
        particles.burst(wx, wy + 2.5f, wz, 46, intArrayOf(0xFFF6D47C.toInt(), 0xFFF4A4C7.toInt(), 0xFF9570D9.toInt(), 0xFFA8DDF5.toInt()))
        sound.playVictory()
        onRaceFinished(
          RaceResult(
            rank = r.rank,
            totalRacers = racers.size,
            completionTime = r.finishTime,
            topSpeedKmh = r.topSpeedRecorded.toInt(),
            avgSpeedKmh = if (r.speedSamples > 0) (r.speedSum / r.speedSamples).toInt() else 0,
            collectedTrackCoins = r.coinsCollected,
            totalCoinsEarned = 0,
            trophiesEarned = 0
          )
        )
      }
    }
  }

  private fun resolveCompetitorSeparation() {
    for (i in racers.indices) {
      for (j in i + 1 until racers.size) {
        val a = racers[i]; val b = racers[j]
        if (abs(a.distance - b.distance) < 2.4f && abs(a.laneX - b.laneX) < 1.35f) {
          val push = (if (a.laneX >= b.laneX) 1f else -1f) * 0.08f
          a.laneX = (a.laneX + push).coerceIn(-5.6f, 5.6f)
          b.laneX = (b.laneX - push).coerceIn(-5.6f, 5.6f)
        }
      }
    }
  }

  private fun updateRankings() {
    val sorted = racers.sortedWith(Comparator { a, b ->
      when {
        a.finished && b.finished -> a.finishTime.compareTo(b.finishTime)
        a.finished -> -1
        b.finished -> 1
        else -> b.distance.compareTo(a.distance)
      }
    })
    sorted.forEachIndexed { idx, r -> r.rank = idx + 1 }
    val p = player ?: return
    if (p.rank < lastPlayerRank && raceTime > 1.5f) {
      overtakeBannerTimer = 1.2f
    }
    lastPlayerRank = p.rank
  }

  private fun emitHud() {
    val p = player ?: return
    val tw = trackWorld ?: return
    onHudUpdate(
      HudSnapshot(
        rank = p.rank,
        totalRacers = racers.size,
        elapsedTime = raceTime,
        speedKmh = (p.speed * 2.2f).toInt(),
        stamina = p.stamina,
        maxStamina = p.maxStamina,
        progress = (p.distance / tw.length).coerceIn(0f, 1f),
        racerDots = racers.map { RacerDot(it.isPlayer, (it.distance / tw.length).coerceIn(0f, 1f)) },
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
      val a = elapsedTime * 0.38f
      camX = sin(a) * 4.4f
      camY = 2.35f + sin(a * 1.5f) * 0.2f
      camZ = cos(a) * 4.4f
      lookX = 0f; lookY = 1.6f; lookZ = 0f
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
      val dy = py + 3.2f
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
      val camBack = if (boosting || flying) 8.6f else 7.4f
      val camHeight = if (flying) 4.9f else 3.85f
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
      val targetFov = baseFov + (if (flying) 11f else if (boosting) 7f else 0f)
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
    val fogColor = tw?.trackDef?.fogColor ?: 0xFFF6CDE2.toInt()
    val fogDensity = if (mode == Mode.SHOWCASE) 0.005f else 0.0022f

    GLES20.glClearColor(
      ((fogColor shr 16) and 0xFF) / 255f,
      ((fogColor shr 8) and 0xFF) / 255f,
      (fogColor and 0xFF) / 255f,
      1f
    )
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    renderCtx.beginFrame(vpMatrix, camX, camY, camZ, fogColor, fogDensity)

    if (mode == Mode.SHOWCASE) {
      // Sunlit meadow podium & blossom showcase
      renderCtx.push(); renderCtx.translate(0f, -0.25f, 0f); renderCtx.scale(52f, 0.5f, 52f)
      renderCtx.draw(SharedMeshes.cylinder, 0xFF99D99E.toInt()); renderCtx.pop()

      renderCtx.push(); renderCtx.translate(0f, 0.18f, 0f); renderCtx.scale(5.4f, 0.35f, 5.4f)
      renderCtx.draw(SharedMeshes.cylinder, 0xFFFFF8F0.toInt()); renderCtx.pop()

      renderCtx.push(); renderCtx.translate(0f, 0.36f, 0f); renderCtx.rotateX(90f); renderCtx.scale(5.3f, 5.3f, 1.5f)
      renderCtx.draw(SharedMeshes.torusFull, 0xFFF6D47C.toInt(), 0xFFF6D47C.toInt(), 0.25f); renderCtx.pop()

      for (i in 0 until 14) {
        val a = (i / 14f) * (PI.toFloat() * 2f)
        val dist = 3.6f + (i % 3) * 1.2f
        renderCtx.push()
        renderCtx.translate(cos(a) * dist, 0.2f, sin(a) * dist)
        renderCtx.scale(0.55f, 0.45f, 0.55f)
        renderCtx.draw(SharedMeshes.unitSphere, if (i % 2 == 0) 0xFFFF85B3.toInt() else 0xFFFFE066.toInt())
        renderCtx.pop()
      }

      renderCtx.push()
      renderCtx.translate(0f, 0.35f, 0f)
      UnicornRenderer3D.drawUnicornWithRider(renderCtx, showcaseUnicorn, showcaseRider, elapsedTime, 0.28f, false, false, 0f)
      renderCtx.pop()
    } else if (tw != null) {
      val pDist = player?.distance ?: 0f
      tw.draw(renderCtx, elapsedTime, pDist)

      for (r in racers) {
        val f = tw.getFrameAtDistance(r.distance)
        val yaw = atan2(f.tx, f.tz) * (180f / PI.toFloat())
        val speedRatio = (r.speed / r.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.4f)
        val leanDeg = ((r.laneX - r.targetLaneX) * 4.2f).coerceIn(-14f, 14f)

        renderCtx.push()
        renderCtx.translate(f.x + f.rx * r.laneX, f.y, f.z + f.rz * r.laneX)
        renderCtx.rotateY(yaw)
        UnicornRenderer3D.drawUnicornWithRider(
          renderCtx,
          r.unicorn,
          r.rider,
          elapsedTime,
          speedRatio,
          r.isBoosting || r.padBoostTimer > 0f,
          r.isFlying,
          leanDeg
        )
        renderCtx.pop()
      }

      particles.draw(particleShader, vpMatrix, screenHeight)
    }
  }
}
