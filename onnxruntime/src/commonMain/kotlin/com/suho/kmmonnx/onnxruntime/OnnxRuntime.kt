package com.suho.kmmonnx.onnxruntime

sealed class OnnxInput(val shape: LongArray) {
    class FloatInput(val data: FloatArray, shape: LongArray) : OnnxInput(shape)
    class LongInput(val data: LongArray, shape: LongArray) : OnnxInput(shape)
}

class OnnxTensor(
    val data: FloatArray,
    val shape: LongArray,
)

interface OnnxSession : AutoCloseable {
    val inputNames: Set<String>
    val outputNames: Set<String>
    suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor>
}

expect suspend fun createOnnxSession(modelData: ByteArray): OnnxSession

expect suspend fun createOnnxSessionFromPath(modelPath: String): OnnxSession
