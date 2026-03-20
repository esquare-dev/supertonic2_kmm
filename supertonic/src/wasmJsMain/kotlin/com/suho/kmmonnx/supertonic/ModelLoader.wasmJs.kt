package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxSession
import com.suho.kmmonnx.onnxruntime.createOnnxSessionFromPath

internal actual suspend fun createSessionFromResource(
    resources: ResourceAccessor,
    resourcePath: String,
): OnnxSession {
    val uri = resources.getUri(resourcePath)
    return createOnnxSessionFromPath(uri)
}

internal actual suspend fun readTextFile(filePath: String): String {
    throw UnsupportedOperationException("File system access not supported on WasmJS. Use ModelSource.Bundled instead.")
}
