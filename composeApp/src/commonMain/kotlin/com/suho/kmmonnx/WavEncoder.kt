package com.suho.kmmonnx

object WavEncoder {

    fun encode(samples: FloatArray, sampleRate: Int, channels: Int = 1, bitsPerSample: Int = 16): ByteArray {
        val dataSize = samples.size * (bitsPerSample / 8)
        val fileSize = 36 + dataSize
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8

        val buffer = ByteArray(44 + dataSize)
        var offset = 0

        writeString(buffer, offset, "RIFF"); offset += 4
        writeInt32LE(buffer, offset, fileSize); offset += 4
        writeString(buffer, offset, "WAVE"); offset += 4

        writeString(buffer, offset, "fmt "); offset += 4
        writeInt32LE(buffer, offset, 16); offset += 4
        writeInt16LE(buffer, offset, 1); offset += 2
        writeInt16LE(buffer, offset, channels); offset += 2
        writeInt32LE(buffer, offset, sampleRate); offset += 4
        writeInt32LE(buffer, offset, byteRate); offset += 4
        writeInt16LE(buffer, offset, blockAlign); offset += 2
        writeInt16LE(buffer, offset, bitsPerSample); offset += 2

        writeString(buffer, offset, "data"); offset += 4
        writeInt32LE(buffer, offset, dataSize); offset += 4

        for (sample in samples) {
            val s = (sample * 32767f).toInt().coerceIn(-32768, 32767)
            buffer[offset++] = (s and 0xFF).toByte()
            buffer[offset++] = ((s shr 8) and 0xFF).toByte()
        }

        return buffer
    }

    private fun writeString(buf: ByteArray, off: Int, value: String) {
        for (i in value.indices) buf[off + i] = value[i].code.toByte()
    }

    private fun writeInt32LE(buf: ByteArray, off: Int, value: Int) {
        buf[off] = (value and 0xFF).toByte()
        buf[off + 1] = ((value shr 8) and 0xFF).toByte()
        buf[off + 2] = ((value shr 16) and 0xFF).toByte()
        buf[off + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeInt16LE(buf: ByteArray, off: Int, value: Int) {
        buf[off] = (value and 0xFF).toByte()
        buf[off + 1] = ((value shr 8) and 0xFF).toByte()
    }
}
