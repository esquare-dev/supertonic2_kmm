package com.suho.kmmonnx.onnxruntime

import kotlinx.coroutines.await
import kotlin.js.JsAny
import kotlin.js.JsArray
import kotlin.js.JsNumber
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.toJsString

@JsModule("onnxruntime-web")
external val ortWasm: JsAny

@JsFun("(ort, buffer) => ort.InferenceSession.create(buffer)")
external fun jsCreateSession(ort: JsAny, buffer: JsAny): Promise<JsAny>

@JsFun("(ort, url) => ort.InferenceSession.create(url)")
external fun jsCreateSessionFromUrl(ort: JsAny, url: JsString): Promise<JsAny>

@JsFun("(ort, type, data, dims) => new ort.Tensor(type, data, dims)")
external fun jsCreateTensor(ort: JsAny, type: JsString, data: JsAny, dims: JsAny): JsAny

@JsFun("(session, feeds) => session.run(feeds)")
external fun jsRunSession(session: JsAny, feeds: JsAny): Promise<JsAny>

@JsFun("(session) => session.inputNames")
external fun jsInputNames(session: JsAny): JsArray<JsString>

@JsFun("(session) => session.outputNames")
external fun jsOutputNames(session: JsAny): JsArray<JsString>

@JsFun("(session) => { session.release(); }")
external fun jsReleaseSession(session: JsAny)

@JsFun("(result, name) => result[name]")
external fun jsGetResult(result: JsAny, name: JsString): JsAny

@JsFun("() => ({})")
external fun jsEmptyObject(): JsAny

@JsFun("(obj, key, value) => { obj[key] = value; }")
external fun jsSetProp(obj: JsAny, key: JsString, value: JsAny)

@JsFun("(tensor) => tensor.data")
external fun jsTensorData(tensor: JsAny): JsAny

@JsFun("(tensor) => tensor.dims")
external fun jsTensorDims(tensor: JsAny): JsArray<JsNumber>

@JsFun("(size) => new Float32Array(size)")
external fun jsFloat32Array(size: Int): JsAny

@JsFun("(arr, i, v) => { arr[i] = v; }")
external fun jsSetF32(arr: JsAny, i: Int, v: Float)

@JsFun("(arr, i) => arr[i]")
external fun jsGetF32(arr: JsAny, i: Int): Float

@JsFun("(arr) => arr.length")
external fun jsLen(arr: JsAny): Int

@JsFun("(size) => new Uint8Array(size)")
external fun jsUint8Array(size: Int): JsAny

@JsFun("(arr, i, v) => { arr[i] = v; }")
external fun jsSetU8(arr: JsAny, i: Int, v: Int)

@JsFun("(arr) => arr.buffer")
external fun jsBuffer(arr: JsAny): JsAny

@JsFun("() => []")
external fun jsNewArray(): JsAny

@JsFun("(arr, v) => { arr.push(v); }")
external fun jsPush(arr: JsAny, v: JsNumber)

@JsFun("(arr, v) => { arr.push(v); }")
external fun jsPushStr(arr: JsAny, v: JsString)

@JsFun("(strArr) => BigInt64Array.from(strArr, s => BigInt(s))")
external fun jsBigInt64ArrayFromStrings(strArr: JsAny): JsAny

actual suspend fun createOnnxSessionFromPath(modelPath: String): OnnxSession {
    val session: JsAny = jsCreateSessionFromUrl(ortWasm, modelPath.toJsString()).await<JsAny>()
    return WasmJsOnnxSession(session)
}

actual suspend fun createOnnxSession(modelData: ByteArray): OnnxSession {
    val uint8 = jsUint8Array(modelData.size)
    for (i in modelData.indices) {
        jsSetU8(uint8, i, modelData[i].toInt() and 0xFF)
    }
    val session: JsAny = jsCreateSession(ortWasm, jsBuffer(uint8)).await<JsAny>()
    return WasmJsOnnxSession(session)
}

internal class WasmJsOnnxSession(
    private val session: JsAny,
) : OnnxSession {
    override val inputNames: Set<String>
        get() {
            val names = jsInputNames(session)
            return buildSet {
                for (i in 0 until names.length) {
                    add(names[i].toString())
                }
            }
        }

    override val outputNames: Set<String>
        get() {
            val names = jsOutputNames(session)
            return buildSet {
                for (i in 0 until names.length) {
                    add(names[i].toString())
                }
            }
        }

    override suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor> {
        val feeds = jsEmptyObject()
        for ((name, input) in inputs) {
            val jsTensor = when (input) {
                is OnnxInput.FloatInput -> {
                    val float32 = jsFloat32Array(input.data.size)
                    for (i in input.data.indices) jsSetF32(float32, i, input.data[i])
                    val dims = jsNewArray()
                    for (d in input.shape) jsPush(dims, d.toInt().toJsNumber())
                    jsCreateTensor(ortWasm, "float32".toJsString(), float32, dims)
                }
                is OnnxInput.LongInput -> {
                    val strArr = jsNewArray()
                    for (v in input.data) jsPushStr(strArr, v.toString().toJsString())
                    val bigIntArr = jsBigInt64ArrayFromStrings(strArr)
                    val dims = jsNewArray()
                    for (d in input.shape) jsPush(dims, d.toInt().toJsNumber())
                    jsCreateTensor(ortWasm, "int64".toJsString(), bigIntArr, dims)
                }
            }
            jsSetProp(feeds, name.toJsString(), jsTensor)
        }

        val results: JsAny = jsRunSession(session, feeds).await<JsAny>()

        val outputMap = mutableMapOf<String, OnnxTensor>()
        for (name in outputNames) {
            val outTensor = jsGetResult(results, name.toJsString())
            val rawData = jsTensorData(outTensor)
            val rawDims = jsTensorDims(outTensor)

            val length = jsLen(rawData)
            val floatArray = FloatArray(length) { i -> jsGetF32(rawData, i) }
            val shape = LongArray(rawDims.length) { i -> rawDims[i]!!.toDouble().toLong() }

            outputMap[name] = OnnxTensor(floatArray, shape)
        }

        return outputMap
    }

    override fun close() {
        jsReleaseSession(session)
    }
}
