package com.suho.kmmonnx

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
actual suspend fun savePcmAsWav(samples: FloatArray, sampleRate: Int): String {
    val wavData = WavEncoder.encode(samples, sampleRate)
    val base64 = Base64.Default.encode(wavData)
    return "data:audio/wav;base64,$base64"
}
