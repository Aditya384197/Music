package com.aditya.music.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer

data class EqualizerBandState(val index: Int, val frequencyHz: Int, val level: Int)

data class AudioEffectsState(
    val equalizerAvailable: Boolean,
    val equalizerEnabled: Boolean,
    val bands: List<EqualizerBandState>,
    val minLevel: Int,
    val maxLevel: Int,
    val bassSupported: Boolean,
    val bassEnabled: Boolean,
    val bassStrength: Int,
    val virtualizerSupported: Boolean,
    val virtualizerEnabled: Boolean,
    val virtualizerStrength: Int
)

object AudioEffectsManager {
    private const val PREFS = "audio_effect_settings"
    private var sessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    @Synchronized
    fun attach(context: Context, audioSessionId: Int) {
        if (audioSessionId <= 0 || sessionId == audioSessionId && equalizer != null) return
        release()
        sessionId = audioSessionId
        runCatching { Equalizer(0, audioSessionId) }.onSuccess { effect ->
            equalizer = effect
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            effect.enabled = prefs.getBoolean("eq_enabled", false)
            for (i in 0 until effect.numberOfBands.toInt()) {
                val saved = prefs.getInt("eq_band_$i", 0)
                val range = effect.bandLevelRange
                effect.setBandLevel(i.toShort(), saved.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
            }
        }
        runCatching { BassBoost(0, audioSessionId) }.onSuccess { effect ->
            bassBoost = effect
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (effect.strengthSupported) {
                effect.setStrength(prefs.getInt("bass_strength", 0).coerceIn(0, 1000).toShort())
                effect.enabled = prefs.getBoolean("bass_enabled", false)
            }
        }
        runCatching { Virtualizer(0, audioSessionId) }.onSuccess { effect ->
            virtualizer = effect
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (effect.strengthSupported) {
                effect.setStrength(prefs.getInt("virtualizer_strength", 0).coerceIn(0, 1000).toShort())
                effect.enabled = prefs.getBoolean("virtualizer_enabled", false)
            }
        }
    }

    @Synchronized
    fun snapshot(): AudioEffectsState {
        val eq = equalizer
        val range = runCatching { eq?.bandLevelRange }.getOrNull()
        val bands = if (eq != null && range != null) {
            (0 until eq.numberOfBands.toInt()).map { index ->
                val centerMilliHz = runCatching { eq.getCenterFreq(index.toShort()) }.getOrDefault(0)
                EqualizerBandState(
                    index,
                    (centerMilliHz / 1000).coerceAtLeast(0),
                    runCatching { eq.getBandLevel(index.toShort()).toInt() }.getOrDefault(0)
                )
            }
        } else emptyList()
        return AudioEffectsState(
            equalizerAvailable = eq != null && bands.isNotEmpty(),
            equalizerEnabled = runCatching { eq?.enabled == true }.getOrDefault(false),
            bands = bands,
            minLevel = range?.getOrNull(0)?.toInt() ?: 0,
            maxLevel = range?.getOrNull(1)?.toInt() ?: 0,
            bassSupported = bassBoost?.strengthSupported == true,
            bassEnabled = runCatching { bassBoost?.enabled == true }.getOrDefault(false),
            bassStrength = runCatching { bassBoost?.roundedStrength?.toInt() }.getOrNull() ?: 0,
            virtualizerSupported = virtualizer?.strengthSupported == true,
            virtualizerEnabled = runCatching { virtualizer?.enabled == true }.getOrDefault(false),
            virtualizerStrength = runCatching { virtualizer?.roundedStrength?.toInt() }.getOrNull() ?: 0
        )
    }

    @Synchronized
    fun setEqualizerEnabled(context: Context, enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("eq_enabled", enabled).apply()
    }

    @Synchronized
    fun setBandLevel(context: Context, index: Int, level: Int) {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val safe = level.coerceIn(range[0].toInt(), range[1].toInt())
        runCatching { eq.setBandLevel(index.toShort(), safe.toShort()) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("eq_band_$index", safe).apply()
    }

    @Synchronized
    fun setBass(context: Context, enabled: Boolean, strength: Int) {
        val effect = bassBoost ?: return
        if (!effect.strengthSupported) return
        runCatching {
            effect.setStrength(strength.coerceIn(0, 1000).toShort())
            effect.enabled = enabled
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("bass_enabled", enabled).putInt("bass_strength", strength.coerceIn(0, 1000)).apply()
    }

    @Synchronized
    fun setVirtualizer(context: Context, enabled: Boolean, strength: Int) {
        val effect = virtualizer ?: return
        if (!effect.strengthSupported) return
        runCatching {
            effect.setStrength(strength.coerceIn(0, 1000).toShort())
            effect.enabled = enabled
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("virtualizer_enabled", enabled).putInt("virtualizer_strength", strength.coerceIn(0, 1000)).apply()
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        sessionId = 0
    }
}
