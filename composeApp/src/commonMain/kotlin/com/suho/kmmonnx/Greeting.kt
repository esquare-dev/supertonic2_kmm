package com.suho.kmmonnx

import com.suho.kmmonnx.supertonic.ModelSource
import com.suho.kmmonnx.supertonic.SupertonicTTS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Greeting {
    private val platform = getPlatform()

    fun greet(): String {
        CoroutineScope(Dispatchers.Default).launch {
            val tts = SupertonicTTS.create(
                modelSource = ModelSource.Bundled(AppResources),
            ) { progress -> println(progress) }

            val style = tts.loadVoiceStyle("F1")

            val audioData: FloatArray = tts.synthesize(
                text = "안녕하세요, 수퍼토닉입니다.",
                voiceStyle = style,
                lang = "ko",
                totalSteps = 5,
                speed = 1.05f,
            )

            println("Generated ${audioData.size} samples (${audioData.size / 44100.0}초)")
        }
        return "Hello, ${platform.name}!"
    }
}
