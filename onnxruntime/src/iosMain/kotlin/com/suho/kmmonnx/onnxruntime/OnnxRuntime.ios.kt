@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package com.suho.kmmonnx.onnxruntime

import cocoapods.onnxruntime_objc.ORTEnv
import cocoapods.onnxruntime_objc.ORTLoggingLevel
import cocoapods.onnxruntime_objc.ORTSession
import cocoapods.onnxruntime_objc.ORTSessionOptions
import cocoapods.onnxruntime_objc.ORTTensorElementDataType
import cocoapods.onnxruntime_objc.ORTValue
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSMutableData
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.appendData
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.posix.memcpy

actual suspend fun createOnnxSession(modelData: ByteArray): OnnxSession {
    val env: ORTEnv = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        ORTEnv(loggingLevel = ORTLoggingLevel.ORTLoggingLevelWarning, error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTEnv: ${error.value?.localizedDescription}")
    }

    val tempPath = NSTemporaryDirectory() + "onnx_model_${NSUUID().UUIDString}.onnx"
    val nsData = modelData.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = modelData.size.toULong())
    }
    nsData.writeToFile(tempPath, atomically = true)

    val session: ORTSession = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val options = ORTSessionOptions(error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTSessionOptions: ${error.value?.localizedDescription}")
        ORTSession(env = env, modelPath = tempPath, sessionOptions = options, error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTSession: ${error.value?.localizedDescription}")
    }

    return IosOnnxSession(env, session)
}

actual suspend fun createOnnxSessionFromPath(modelPath: String): OnnxSession {
    val env: ORTEnv = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        ORTEnv(loggingLevel = ORTLoggingLevel.ORTLoggingLevelWarning, error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTEnv: ${error.value?.localizedDescription}")
    }
    val session: ORTSession = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val options = ORTSessionOptions(error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTSessionOptions: ${error.value?.localizedDescription}")
        ORTSession(env = env, modelPath = modelPath, sessionOptions = options, error = error.ptr)
            ?: throw RuntimeException("Failed to create ORTSession: ${error.value?.localizedDescription}")
    }
    return IosOnnxSession(env, session)
}

private fun createMutableData(bytes: ByteArray): NSMutableData {
    val nsData = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }
    val mutableData = NSMutableData()
    mutableData.appendData(nsData)
    return mutableData
}

private fun floatArrayToMutableData(floatArray: FloatArray): NSMutableData {
    val nsData = floatArray.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = (floatArray.size * Float.SIZE_BYTES).toULong())
    }
    val mutableData = NSMutableData()
    mutableData.appendData(nsData)
    return mutableData
}

private fun longArrayToMutableData(longArray: LongArray): NSMutableData {
    val nsData = longArray.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = (longArray.size * Long.SIZE_BYTES).toULong())
    }
    val mutableData = NSMutableData()
    mutableData.appendData(nsData)
    return mutableData
}

private fun readFloatArrayFromData(data: NSData): FloatArray {
    val floatCount = data.length.toInt() / Float.SIZE_BYTES
    val result = FloatArray(floatCount)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return result
}

internal class IosOnnxSession(
    private val env: ORTEnv,
    private val session: ORTSession,
) : OnnxSession {

    override val inputNames: Set<String> by lazy {
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            @Suppress("UNCHECKED_CAST")
            val names = session.inputNamesWithError(error.ptr) as? List<String>
            names?.toSet() ?: emptySet()
        }
    }

    override val outputNames: Set<String> by lazy {
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            @Suppress("UNCHECKED_CAST")
            val names = session.outputNamesWithError(error.ptr) as? List<String>
            names?.toSet() ?: emptySet()
        }
    }

    override suspend fun run(inputs: Map<String, OnnxInput>): Map<String, OnnxTensor> {
        return memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()

            val ortInputs = mutableMapOf<Any?, Any?>()
            for ((name, input) in inputs) {
                val (mutableData, elementType) = when (input) {
                    is OnnxInput.FloatInput -> floatArrayToMutableData(input.data) to
                            ORTTensorElementDataType.ORTTensorElementDataTypeFloat
                    is OnnxInput.LongInput -> longArrayToMutableData(input.data) to
                            ORTTensorElementDataType.ORTTensorElementDataTypeInt64
                }
                val shape = input.shape.map { NSNumber(longLong = it) }
                val ortValue = ORTValue(
                    tensorData = mutableData,
                    elementType = elementType,
                    shape = shape,
                    error = error.ptr,
                ) ?: throw RuntimeException("Failed to create ORTValue: ${error.value?.localizedDescription}")

                ortInputs[name] = ortValue
            }

            @Suppress("UNCHECKED_CAST")
            val results = session.runWithInputs(
                inputs = ortInputs as Map<Any?, *>,
                outputNames = outputNames as Set<Any?>,
                runOptions = null,
                error = error.ptr,
            ) as? Map<String, ORTValue>
                ?: throw RuntimeException("Failed to run session: ${error.value?.localizedDescription}")

            val outputMap = mutableMapOf<String, OnnxTensor>()
            for ((name, ortValue) in results) {
                val tensorData = ortValue.tensorDataWithError(error.ptr)
                    ?: throw RuntimeException("Failed to get tensor data: ${error.value?.localizedDescription}")

                val floatArray = readFloatArrayFromData(tensorData)

                val typeInfo = ortValue.tensorTypeAndShapeInfoWithError(error.ptr)
                @Suppress("UNCHECKED_CAST")
                val shapeNums = typeInfo?.shape as? List<NSNumber>
                val shape = shapeNums?.map { it.longLongValue }?.toLongArray() ?: longArrayOf()

                outputMap[name] = OnnxTensor(floatArray, shape)
            }

            outputMap
        }
    }

    override fun close() {}
}
