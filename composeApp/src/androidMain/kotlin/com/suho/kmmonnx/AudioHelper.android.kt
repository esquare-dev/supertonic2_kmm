package com.suho.kmmonnx

import com.suho.kmmonnx.supertonic.AndroidContextHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

actual suspend fun savePcmAsWav(samples: FloatArray, sampleRate: Int): String {
    val wavData = WavEncoder.encode(samples, sampleRate)
    val context = AndroidContextHolder.appContext
    val file = File(context.cacheDir, "tts_output.wav")
    withContext(Dispatchers.IO) {
        FileOutputStream(file).buffered().use { it.write(wavData) }
    }
    return file.absolutePath
}
