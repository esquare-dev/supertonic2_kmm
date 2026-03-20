package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxSession
import com.suho.kmmonnx.onnxruntime.createOnnxSessionFromPath
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSURL
import platform.Foundation.stringWithContentsOfFile

internal actual suspend fun createSessionFromResource(
    resources: ResourceAccessor,
    resourcePath: String,
): OnnxSession {
    val uri = resources.getUri(resourcePath)
    val nsUrl = NSURL(string = uri)
    val filePath = nsUrl.path ?: error("Failed to resolve resource path: $resourcePath")
    return createOnnxSessionFromPath(filePath)
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
internal actual suspend fun readTextFile(filePath: String): String {
    @Suppress("CAST_NEVER_SUCCEEDS")
    return (NSString.stringWithContentsOfFile(filePath, NSUTF8StringEncoding, null) as? String)
        ?: error("Failed to read file: $filePath")
}
