package com.suho.kmmonnx.onnxruntime

import ai.onnxruntime.OnnxTensor as OrtTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession as OrtSessionJava
import java.nio.FloatBuffer
import java.nio.LongBuffer

actual suspend fun createOnnxSession(modelData: ByteArray): OnnxSession {
    val env = OrtEnvironment.getEnvironment()
    val session = env.createSession(modelData)
    return AndroidOnnxSession(env, session)
}

actual suspend fun createOnnxSessionFromPath(modelPath: String): OnnxSession {
    val env = OrtEnvironment.getEnvironment()
    val session = env.createSession(modelPath)
    return AndroidOnnxSession(env, session)
}

internal class AndroidOnnxSession(
    private val env: OrtEnvironment,
    private val session: OrtSessionJava,
) : OnnxSession {
    override val inputNames: Set<String> = session.inputNames
    override val outputNames: Set<String> = session.outputNames

    override suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor> {
        val ortInputs = inputs.mapValues { (_, input) ->
            when (input) {
                is OnnxInput.FloatInput ->
                    OrtTensor.createTensor(env, FloatBuffer.wrap(input.data), input.shape)
                is OnnxInput.LongInput ->
                    OrtTensor.createTensor(env, LongBuffer.wrap(input.data), input.shape)
            }
        }
        val result = session.run(ortInputs)

        val outputMap = mutableMapOf<String, OnnxTensor>()
        for ((name, value) in result) {
            if (value is OrtTensor) {
                val buffer = value.floatBuffer
                val data = FloatArray(buffer.remaining())
                buffer.get(data)
                outputMap[name] = OnnxTensor(data, value.info.shape)
            }
        }

        ortInputs.values.forEach { it.close() }
        result.close()
        return outputMap
    }

    override fun close() {
        session.close()
    }
}
