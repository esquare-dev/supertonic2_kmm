package com.suho.kmmonnx.supertonic

import com.suho.kmmonnx.onnxruntime.OnnxSession

internal expect suspend fun createSessionFromResource(
    resources: ResourceAccessor,
    resourcePath: String,
): OnnxSession

internal expect suspend fun readTextFile(filePath: String): String
