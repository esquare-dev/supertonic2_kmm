package com.suho.kmmonnx

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.lexilabs.basic.sound.Audio
import app.lexilabs.basic.sound.ExperimentalBasicSound
import com.suho.kmmonnx.supertonic.ModelSource
import net.sergeych.sprintf.sprintf
import com.suho.kmmonnx.supertonic.SupertonicTTS
import com.suho.kmmonnx.supertonic.VoiceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalBasicSound::class)
@Composable
fun App() {
    MaterialTheme {
        // Setup states
        var voiceStyleName by remember { mutableStateOf("F1") }
        var lang by remember { mutableStateOf("ko") }
        var speed by remember { mutableFloatStateOf(1.05f) }
        var totalSteps by remember { mutableIntStateOf(5) }

        // Playback states
        var inputText by remember { mutableStateOf("안녕하세요, 수퍼토닉입니다.") }
        var status by remember { mutableStateOf("Engine not loaded") }
        var isLoadingEngine by remember { mutableStateOf(false) }
        var isSynthesizing by remember { mutableStateOf(false) }

        // Engine instances
        var ttsEngine by remember { mutableStateOf<SupertonicTTS?>(null) }
        var voiceStyle by remember { mutableStateOf<VoiceStyle?>(null) }
        var audio by remember { mutableStateOf<Audio?>(null) }

        val scope = rememberCoroutineScope()
        val isEngineReady = ttsEngine != null && voiceStyle != null
        val isBusy = isLoadingEngine || isSynthesizing

        DisposableEffect(Unit) {
            onDispose {
                audio?.release()
                ttsEngine?.close()
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Supertonic TTS",
                    style = MaterialTheme.typography.headlineMedium,
                )

                Spacer(Modifier.height(24.dp))

                // ── Setup ──
                Text(
                    text = "Setup",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = voiceStyleName,
                        onValueChange = { voiceStyleName = it },
                        label = { Text("Voice style") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        enabled = !isBusy,
                    )

                    OutlinedTextField(
                        value = lang,
                        onValueChange = { lang = it },
                        label = { Text("Language") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        enabled = !isBusy,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Speed slider
                Text(
                    text = "Speed: ${"%.2f".sprintf(speed)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Slider(
                    value = speed,
                    onValueChange = { speed = (it * 20).roundToInt() / 20f },
                    valueRange = 0.5f..2.0f,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Total steps slider
                Text(
                    text = "Quality (steps): $totalSteps",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Slider(
                    value = totalSteps.toFloat(),
                    onValueChange = { totalSteps = it.roundToInt() },
                    valueRange = 1f..10f,
                    steps = 8,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        scope.launch {
                            isLoadingEngine = true
                            try {
                                if (ttsEngine == null) {
                                    ttsEngine = withContext(Dispatchers.Default) {
                                        SupertonicTTS.create(
                                            modelSource = ModelSource.Bundled(AppResources),
                                        ) { progress -> status = progress }
                                    }
                                }

                                status = "Loading voice style '$voiceStyleName'..."
                                voiceStyle = withContext(Dispatchers.Default) {
                                    ttsEngine!!.loadVoiceStyle(voiceStyleName)
                                }

                                status = "Ready — style: $voiceStyleName"
                            } catch (e: Exception) {
                                status = "Error: ${e.message}"
                                e.printStackTrace()
                            } finally {
                                isLoadingEngine = false
                            }
                        }
                    },
                    enabled = !isBusy && voiceStyleName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (ttsEngine == null) "Load Engine & Style" else "Reload Style")
                }

                if (isLoadingEngine) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator()
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider()
                Spacer(Modifier.height(20.dp))

                // ── Playback ──
                Text(
                    text = "Playback",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Text to synthesize") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                    enabled = !isSynthesizing,
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                isSynthesizing = true
                                try {
                                    val tts = ttsEngine!!
                                    val style = voiceStyle!!

                                    status = "Synthesizing..."
                                    val pcmData = withContext(Dispatchers.Default) {
                                        tts.synthesize(
                                            text = inputText,
                                            voiceStyle = style,
                                            lang = lang,
                                            totalSteps = totalSteps,
                                            speed = speed,
                                        )
                                    }

                                    status = "Encoding audio..."
                                    val wavPath = savePcmAsWav(pcmData, tts.sampleRate)

                                    audio?.release()
                                    val duration = "%.1f".sprintf(pcmData.size / 44100.0)
                                    status = "Playing (${duration}s)"
                                    val newAudio = Audio(wavPath, autoPlay = true)
                                    newAudio.load()
                                    audio = newAudio
                                } catch (e: Exception) {
                                    status = "Error: ${e.message}"
                                    e.printStackTrace()
                                } finally {
                                    isSynthesizing = false
                                }
                            }
                        },
                        enabled = isEngineReady && !isBusy && inputText.isNotBlank(),
                    ) {
                        Text("Play")
                    }

                    Spacer(Modifier.width(12.dp))

                    OutlinedButton(
                        onClick = {
                            audio?.stop()
                            status = "Stopped"
                        },
                        enabled = audio != null && !isSynthesizing,
                    ) {
                        Text("Stop")
                    }
                }

                if (isSynthesizing) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator()
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
