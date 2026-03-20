package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxSession
import com.suho.kmmonnx.onnxruntime.createOnnxSessionFromPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

internal actual suspend fun createSessionFromResource(
    resources: ResourceAccessor,
    resourcePath: String,
): OnnxSession {
    val context = AndroidContextHolder.appContext
    val fileName = resourcePath.substringAfterLast("/")
    val cacheFile = File(context.cacheDir, "onnx_models/$fileName")

    if (!cacheFile.exists()) {
        cacheFile.parentFile?.mkdirs()
        val uri = resources.getUri(resourcePath)
        val assetPath = uri.removePrefix("file:///android_asset/")
        withContext(Dispatchers.IO) {
            context.assets.open(assetPath).buffered().use { input ->
                FileOutputStream(cacheFile).buffered().use { output ->
                    input.copyTo(output, bufferSize = 8192)
                }
            }
        }
    }
    return createOnnxSessionFromPath(cacheFile.absolutePath)
}

internal actual suspend fun readTextFile(filePath: String): String =
    withContext(Dispatchers.IO) { File(filePath).readText() }
