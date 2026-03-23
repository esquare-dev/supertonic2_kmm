@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.suho.kmmonnx

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.create
import platform.Foundation.writeToFile

actual suspend fun savePcmAsWav(samples: FloatArray, sampleRate: Int): String {
    val wavData = WavEncoder.encode(samples, sampleRate)
    val filePath = "${NSTemporaryDirectory()}tts_output.wav"
    wavData.usePinned { pinned ->
        val nsData = NSData.create(bytes = pinned.addressOf(0), length = wavData.size.toULong())
        nsData.writeToFile(filePath, atomically = true)
    }
    return filePath
}
