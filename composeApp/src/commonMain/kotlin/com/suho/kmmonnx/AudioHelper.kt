package com.suho.kmmonnx

expect suspend fun savePcmAsWav(samples: FloatArray, sampleRate: Int): String
