package com.aditya.music.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.music.playback.AudioEffectsManager
import com.aditya.music.playback.AudioEffectsState

class EqualizerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionId = getSharedPreferences("aditya_music_audio", MODE_PRIVATE).getInt("audio_session_id", 0)
        AudioEffectsManager.attach(this, sessionId)
        setContent {
            MusicTheme(dynamicColors = false) {
                var state by remember { mutableStateOf(AudioEffectsManager.snapshot()) }
                BackHandler { finish() }
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sound & Equalizer", color = Color.White, fontSize = 22.sp)
                            Text("Changes apply to the current playback", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                    if (sessionId <= 0 || (!state.equalizerAvailable && !state.bassSupported && !state.virtualizerSupported)) {
                        Text(
                            "Audio effects are unavailable for this playback session on this device.",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )
                    } else {
                        EffectCard("Equalizer", state.equalizerAvailable, state.equalizerEnabled, { enabled ->
                            AudioEffectsManager.setEqualizerEnabled(this@EqualizerActivity, enabled)
                            state = AudioEffectsManager.snapshot()
                        }) {
                            state.bands.forEach { band ->
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(frequencyLabel(band.frequencyHz), color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                                        Text(if (band.level >= 0) "+${band.level} dB" else "${band.level} dB", color = Color.LightGray, fontSize = 11.sp)
                                    }
                                    Slider(
                                        value = band.level.toFloat(),
                                        onValueChange = { value ->
                                            AudioEffectsManager.setBandLevel(this@EqualizerActivity, band.index, value.toInt())
                                            state = AudioEffectsManager.snapshot()
                                        },
                                        valueRange = state.minLevel.toFloat()..state.maxLevel.toFloat(),
                                        enabled = state.equalizerEnabled
                                    )
                                }
                            }
                        }
                        EffectCard("Bass Boost", state.bassSupported, state.bassEnabled, { enabled ->
                            AudioEffectsManager.setBass(this@EqualizerActivity, enabled, state.bassStrength)
                            state = AudioEffectsManager.snapshot()
                        }) {
                            if (state.bassSupported) {
                                Slider(
                                    value = state.bassStrength.toFloat(),
                                    onValueChange = { value ->
                                        AudioEffectsManager.setBass(this@EqualizerActivity, state.bassEnabled, value.toInt())
                                        state = AudioEffectsManager.snapshot()
                                    },
                                    valueRange = 0f..1000f,
                                    enabled = state.bassEnabled
                                )
                            } else {
                                Text("Not supported by this device's audio effect engine.", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                        EffectCard("Surround / Virtualizer", state.virtualizerSupported, state.virtualizerEnabled, { enabled ->
                            AudioEffectsManager.setVirtualizer(this@EqualizerActivity, enabled, state.virtualizerStrength)
                            state = AudioEffectsManager.snapshot()
                        }) {
                            if (state.virtualizerSupported) {
                                Slider(
                                    value = state.virtualizerStrength.toFloat(),
                                    onValueChange = { value ->
                                        AudioEffectsManager.setVirtualizer(this@EqualizerActivity, state.virtualizerEnabled, value.toInt())
                                        state = AudioEffectsManager.snapshot()
                                    },
                                    valueRange = 0f..1000f,
                                    enabled = state.virtualizerEnabled
                                )
                            } else {
                                Text("Not supported by this device's audio effect engine.", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun frequencyLabel(hz: Int): String = when {
        hz >= 1000 -> "${hz / 1000.0} kHz"
        else -> "${hz} Hz"
    }
}

@androidx.compose.runtime.Composable
private fun EffectCard(
    title: String,
    available: Boolean,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    content: @androidx.compose.runtime.Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171923))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 15.sp)
                    Text(if (available) "Available" else "Not supported", color = Color.LightGray, fontSize = 10.sp)
                }
                Switch(checked = enabled, onCheckedChange = onEnabledChange, enabled = available)
            }
            content()
        }
    }
}
