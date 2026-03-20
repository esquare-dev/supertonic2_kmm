package com.suho.kmmonnx.onnxruntime

import kotlinx.coroutines.await
import org.khronos.webgl.Float32Array
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import kotlin.js.Promise

@JsModule("onnxruntime-web")
@JsNonModule
external val ort: dynamic

private val _bigInt64Helper: dynamic = js(
    "(function(){return{create:function(a){return BigInt64Array.from(a,function(s){return BigInt(s);})}}})()"
)

actual suspend fun createOnnxSessionFromPath(modelPath: String): OnnxSession {
    val session = (ort.InferenceSession.create(modelPath) as Promise<dynamic>).await()
    return JsOnnxSession(session)
}

actual suspend fun createOnnxSession(modelData: ByteArray): OnnxSession {
    val uint8 = Uint8Array(modelData.size)
    for (i in modelData.indices) {
        uint8[i] = modelData[i]
    }
    val session = (ort.InferenceSession.create(uint8.buffer) as Promise<dynamic>).await()
    return JsOnnxSession(session)
}

internal class JsOnnxSession(
    private val session: dynamic,
) : OnnxSession {
    override val inputNames: Set<String>
        get() = (session.inputNames as Array<String>).toSet()

    override val outputNames: Set<String>
        get() = (session.outputNames as Array<String>).toSet()

    override suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor> {
        val feeds: dynamic = js("{}")
        for ((name, input) in inputs) {
            val jsTensor = when (input) {
                is OnnxInput.FloatInput -> {
                    val float32 = Float32Array(input.data.size)
                    for (i in input.data.indices) float32[i] = input.data[i]
                    val dims = input.shape.map { it.toInt() }.toTypedArray()
                    js("Reflect").construct(ort.Tensor, arrayOf("float32", float32, dims))
                }
                is OnnxInput.LongInput -> {
                    val strs = input.data.map { it.toString() }.toTypedArray()
                    val bigIntArr = _bigInt64Helper.create(strs)
                    val dims = input.shape.map { it.toInt() }.toTypedArray()
                    js("Reflect").construct(ort.Tensor, arrayOf("int64", bigIntArr, dims))
                }
            }
            feeds[name] = jsTensor
        }

        val results = (session.run(feeds) as Promise<dynamic>).await()

        val outputMap = mutableMapOf<String, OnnxTensor>()
        for (name in outputNames) {
            val outputTensor: dynamic = results[name]
            val rawData = outputTensor.data
            val rawDims = outputTensor.dims

            val length = rawData.length as Int
            val floatArray = FloatArray(length) { i -> (rawData[i] as Number).toFloat() }

            val dimsLength = rawDims.length as Int
            val shape = LongArray(dimsLength) { i -> (rawDims[i] as Number).toLong() }

            outputMap[name] = OnnxTensor(floatArray, shape)
        }

        return outputMap
    }

    override fun close() {
        session.release()
    }
}
