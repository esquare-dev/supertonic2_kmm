package com.suho.kmmonnx

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

actual suspend fun savePcmAsWav(samples: FloatArray, sampleRate: Int): String {
    val wavData = WavEncoder.encode(samples, sampleRate)
    val tempDir = File(System.getProperty("java.io.tmpdir"), "kmmonnx_audio")
    val file = File(tempDir, "tts_output.wav")
    withContext(Dispatchers.IO) {
        tempDir.mkdirs()
        FileOutputStream(file).buffered().use { it.write(wavData) }
    }
    return file.absolutePath
}
