package com.suho.kmmonnx

import com.suho.kmmonnx.supertonic.ResourceAccessor
import kmmonnx.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

@OptIn(ExperimentalResourceApi::class)
object AppResources : ResourceAccessor {
    override suspend fun readBytes(path: String): ByteArray = Res.readBytes(path)
    override fun getUri(path: String): String = Res.getUri(path)
}
