package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxSession
import com.suho.kmmonnx.onnxruntime.createOnnxSessionFromPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URI

internal actual suspend fun createSessionFromResource(
    resources: ResourceAccessor,
    resourcePath: String,
): OnnxSession {
    val fileName = resourcePath.substringAfterLast("/")
    val tempDir = File(System.getProperty("java.io.tmpdir"), "kmmonnx_models")
    val tempFile = File(tempDir, fileName)

    if (!tempFile.exists()) {
        tempDir.mkdirs()
        val uri = resources.getUri(resourcePath)
        withContext(Dispatchers.IO) {
            URI(uri).toURL().openStream().buffered().use { input ->
                FileOutputStream(tempFile).buffered().use { output ->
                    input.copyTo(output, bufferSize = 8192)
                }
            }
        }
    }
    return createOnnxSessionFromPath(tempFile.absolutePath)
}

internal actual suspend fun readTextFile(filePath: String): String =
    withContext(Dispatchers.IO) { File(filePath).readText() }
