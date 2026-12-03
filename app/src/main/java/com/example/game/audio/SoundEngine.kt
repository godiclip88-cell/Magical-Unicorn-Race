package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var musicEnabled: Boolean = true
  @Volatile var sfxEnabled: Boolean = true
  @Volatile var mutedAll: Boolean = false

  private var musicJob: Job? = null
  private val melodyFreqs = floatArrayOf(
    523.25f, 659.25f, 783.99f, 1046.5f, 783.99f, 659.25f,
    587.33f, 698.46f, 880.0f, 1174.66f, 880.0f, 698.46f,
    523.25f, 659.25f, 783.99f, 987.77f, 783.99f, 659.25f,
    440.0f, 523.25f, 659.25f, 880.0f, 659.25f, 523.25f
  )

  private val bufButton by lazy { synthSweep(660f, 990f, 0.09f, 0.22f) }
  private val bufCoin by lazy { concat(synthTone(1046.5f, 0.07f, 0.24f), synthTone(1318.5f, 0.13f, 0.22f)) }
  private val bufHoof by lazy { synthSweep(145f, 52f, 0.06f, 0.18f) }
  private val bufBoost by lazy { synthSweep(420f, 1020f, 0.22f, 0.25f) }
  private val bufFlight by lazy { synthChord(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.36f, 0.24f, noise = true) }
  private val bufCountdown by lazy { synthTone(587.33f, 0.14f, 0.25f) }
  private val bufGo by lazy { synthChord(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.32f, 0.28f, noise = false) }
  private val bufBump by lazy { synthSweep(180f, 80f, 0.14f, 0.22f) }
  private val bufVictory by lazy {
    concat(
      synthTone(523.25f, 0.10f, 0.24f),
      synthTone(659.25f, 0.10f, 0.24f),
      synthTone(783.99f, 0.10f, 0.25f),
      synthChord(floatArrayOf(523.25f, 783.99f, 1046.5f, 1318.5f), 0.42f, 0.28f, noise = false)
    )
  }

  fun startMusic() {
    if (musicJob?.isActive == true) return
    musicJob = scope.launch {
      var step = 0
      while (isActive) {
        if (musicEnabled && !mutedAll) {
          val freq = melodyFreqs[step % melodyFreqs.size]
          val pcm = synthTone(freq, 0.28f, 0.07f)
          playBufferBlocking(pcm)
          step++
          delay(60)
        } else {
          delay(250)
        }
      }
    }
  }

  fun stopMusic() {
    musicJob?.cancel()
    musicJob = null
  }

  fun playButton() = playAsync(bufButton)
  fun playCoin() = playAsync(bufCoin)
  fun playHoofbeat() = playAsync(bufHoof)
  fun playBoost() = playAsync(bufBoost)
  fun playFlightStart() = playAsync(bufFlight)
  fun playCountdown(isGo: Boolean) = playAsync(if (isGo) bufGo else bufCountdown)
  fun playBump() = playAsync(bufBump)
  fun playVictory() = playAsync(bufVictory)

  private fun playAsync(pcm: ShortArray) {
    if (!sfxEnabled || mutedAll) return
    scope.launch { playBufferBlocking(pcm) }
  }

  private fun playBufferBlocking(pcm: ShortArray) {
    val track = runCatching {
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(pcm.size * 2)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
    }.getOrNull() ?: return

    try {
      track.write(pcm, 0, pcm.size)
      track.play()
      val ms = ((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 20L
      Thread.sleep(ms)
    } catch (_: Throwable) {
    } finally {
      runCatching {
        track.stop()
        track.release()
      }
    }
  }

  private fun synthTone(freq: Float, durationSec: Float, vol: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / sampleRate
      val env = sin((i.toFloat() / count) * PI).toFloat() * exp(-t * 3.2f)
      val wave = sin(2.0 * PI * freq * t).toFloat()
      out[i] = (wave * env * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthSweep(startFreq: Float, endFreq: Float, durationSec: Float, vol: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val p = i.toFloat() / count
      val freq = startFreq + (endFreq - startFreq) * p
      phase += 2.0 * PI * freq / sampleRate
      val env = sin(p * PI).toFloat()
      out[i] = (sin(phase) * env * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthChord(freqs: FloatArray, durationSec: Float, vol: Float, noise: Boolean): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / sampleRate
      val p = i.toFloat() / count
      val env = sin(p * PI).toFloat() * exp(-t * 1.8f)
      var sum = 0f
      for (f in freqs) {
        sum += sin(2.0 * PI * f * t).toFloat() / freqs.size
      }
      if (noise) {
        sum += (Random.nextFloat() * 2f - 1f) * 0.25f * (1f - p)
      }
      out[i] = (sum * env * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun concat(vararg arrays: ShortArray): ShortArray {
    val total = arrays.sumOf { it.size }
    val out = ShortArray(total)
    var pos = 0
    for (a in arrays) {
      a.copyInto(out, pos)
      pos += a.size
    }
    return out
  }
}
